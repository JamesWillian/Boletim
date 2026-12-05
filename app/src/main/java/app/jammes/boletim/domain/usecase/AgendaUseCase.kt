package app.jammes.boletim.domain.usecase

import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.Contexto
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.TipoPeriodo
import app.jammes.boletim.domain.model.intervalo
import app.jammes.boletim.domain.model.periodoDe
import app.jammes.boletim.domain.repository.AnoLetivoRepository
import app.jammes.boletim.domain.repository.AtividadeRepository
import app.jammes.boletim.domain.repository.AvaliacaoRepository
import app.jammes.boletim.domain.repository.DisciplinaRepository
import app.jammes.boletim.domain.repository.RegraAvaliacaoRepository
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A agenda do ano letivo aberto. Como no ObterBoletim, as avaliações e as atividades do ano vêm de uma
 * vez: trocar de dia, de semana, de mês ou de filtro só refaz a conta em memória.
 */
class ObterAgenda @Inject constructor(
    private val disciplinaRepository: DisciplinaRepository,
    private val avaliacaoRepository: AvaliacaoRepository,
    private val atividadeRepository: AtividadeRepository,
    private val regraRepository: RegraAvaliacaoRepository,
    private val anoLetivoRepository: AnoLetivoRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(contexto: Flow<Contexto>): Flow<Agenda> =
        contexto.map { it.anoLetivoId }
            .distinctUntilChanged()
            .flatMapLatest(::doAno)
            // O Room reemite a cada escrita nas tabelas, mesmo quando nada do ano mudou
            .distinctUntilChanged()

    /** A agenda de um ano letivo. Os horários usam a mesma, para pôr as provas e as atividades nas aulas. */
    fun doAno(anoLetivoId: Long): Flow<Agenda> =
        combine(
            disciplinaRepository.observeByAnoLetivo(anoLetivoId),
            avaliacaoRepository.observeByAnoLetivo(anoLetivoId),
            atividadeRepository.observeByAnoLetivo(anoLetivoId),
            regraRepository.observeByAnoLetivo(anoLetivoId),
            anoLetivoRepository.observeById(anoLetivoId),
        ) { disciplinas, avaliacoes, atividades, regras, anoLetivo ->
            montarAgenda(
                disciplinas = disciplinas,
                avaliacoes = avaliacoes,
                atividades = atividades,
                regras = regras,
                periodos = anoLetivo?.periodo.orEmpty(),
                tipoPeriodo = anoLetivo?.tipoPeriodo ?: TipoPeriodo.UNIDADE,
            )
        }
}

/**
 * Junta tudo na [Agenda]. Avaliação sem data não tem dia onde ficar, e fica de fora dos itens (mas
 * não de [Agenda.avaliacoes]). A média de cada avaliação é a mesma conta do Boletim: a do período dela,
 * com a recuperação se for maior; na final, a do ano.
 */
internal fun montarAgenda(
    disciplinas: List<DisciplinaDomain>,
    avaliacoes: List<AvaliacaoDomain>,
    atividades: List<AtividadeDomain>,
    regras: List<RegraAvaliacaoDomain>,
    periodos: List<PeriodoDomain>,
    tipoPeriodo: TipoPeriodo,
): Agenda {
    val porId = disciplinas.associateBy { it.id }
    val avaliacoesPorDisciplina = avaliacoes.groupBy { it.disciplinaId }

    val deAvaliacoes = avaliacoesPorDisciplina.flatMap { (disciplinaId, daDisciplina) ->
        val disciplina = porId[disciplinaId] ?: return@flatMap emptyList()
        val regra = regras.paraDisciplina(disciplinaId)
        // Uma conta por período, para todas as avaliações dele
        val mediasDosPeriodos = mediasDosPeriodos(daDisciplina, periodos, regra).associate { it.periodo.id to it.media }
        val mediaDoAno by lazy { CalcularMediaAnual(daDisciplina, regra).media }

        daDisciplina.mapNotNull { avaliacao ->
            val data = avaliacao.data ?: return@mapNotNull null
            // A final é do ano; uma avaliação antiga sem período fica no da data
            val periodo = if (avaliacao.tipo == TipoAvaliacao.FINAL) {
                null
            } else {
                periodos.find { it.id == avaliacao.periodoId } ?: periodos.periodoDe(data)
            }
            ItemDaAgenda.Avaliacao(
                avaliacao = avaliacao,
                disciplina = disciplina,
                data = data,
                periodo = periodo,
                regra = regra,
                media = if (periodo == null) mediaDoAno else mediasDosPeriodos[periodo.id],
            )
        }
    }
    val deAtividades = atividades.mapNotNull { atividade ->
        porId[atividade.disciplinaId]?.let { ItemDaAgenda.Atividade(atividade, it) }
    }

    return Agenda(
        disciplinas = disciplinas,
        periodos = periodos,
        tipoPeriodo = tipoPeriodo,
        itens = (deAvaliacoes + deAtividades).sortedWith(ORDEM_DA_AGENDA),
        regras = regras,
        avaliacoes = avaliacoes,
    )
}

// No mesmo dia, as avaliações antes das atividades, e as matérias na ordem das abas
private val ORDEM_DA_AGENDA = compareBy<ItemDaAgenda>(
    { it.data },
    { if (it is ItemDaAgenda.Avaliacao) 0 else 1 },
    { it.disciplina.ordem },
    { it.disciplina.id },
    { (it as? ItemDaAgenda.Avaliacao)?.avaliacao?.id ?: (it as ItemDaAgenda.Atividade).atividade.id },
)

/**
 * A avaliação nova de um dia da agenda: valendo 10, com peso 1. O dia fica dentro dos [periodos] (um
 * dia de férias vai para o mais perto com aula), e o período é o dele.
 */
fun avaliacaoNoDia(
    disciplinaId: Long,
    dia: LocalDate,
    periodos: List<PeriodoDomain>,
    agora: Instant = Clock.System.now(),
): AvaliacaoDomain {
    val dentro = periodos.intervalo()?.let { dia.coerceIn(it) } ?: dia
    return AvaliacaoDomain(
        disciplinaId = disciplinaId,
        periodoId = periodos.periodoDe(dentro)?.id,
        nome = "",
        nota = null,
        notaMaxima = 10.0,
        peso = 1.0,
        data = dentro,
        criadoEm = agora,
    )
}

/** A atividade nova de um dia da agenda, ainda por fazer. */
fun atividadeNoDia(disciplinaId: Long, dia: LocalDate, agora: Instant = Clock.System.now()): AtividadeDomain =
    AtividadeDomain(disciplinaId = disciplinaId, nome = "", data = dia, criadoEm = agora)
