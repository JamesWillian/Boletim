package app.jammes.boletim.domain.usecase

import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.Contexto
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.Etapa
import app.jammes.boletim.domain.model.FaltaDomain
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.etapaDaSerie
import app.jammes.boletim.domain.repository.AnoLetivoRepository
import app.jammes.boletim.domain.repository.FaltaRepository
import app.jammes.boletim.domain.repository.HorarioRepository
import app.jammes.boletim.domain.repository.Transacao
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * O que a seção dos horários mostra: a grade do ano, a agenda (as provas e as atividades de cada aula),
 * a etapa da série (que dá o nome da pausa) e as faltas (para a presença e a falta de um dia).
 */
data class Horarios(
    val grade: GradeHoraria,
    val agenda: Agenda,
    val etapa: Etapa?,
    val faltas: List<FaltaDomain>,
) {
    val disciplinas: List<DisciplinaDomain> get() = agenda.disciplinas
    val periodos: List<PeriodoDomain> get() = agenda.periodos
}

/** Os horários do ano letivo aberto. Como a agenda, vem tudo de uma vez: trocar de dia ou de aba só refaz a conta. */
class ObterHorarios @Inject constructor(
    private val horarioRepository: HorarioRepository,
    private val obterAgenda: ObterAgenda,
    private val anoLetivoRepository: AnoLetivoRepository,
    private val faltaRepository: FaltaRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(contexto: Flow<Contexto>): Flow<Horarios> =
        contexto.map { it.anoLetivoId }
            .distinctUntilChanged()
            .flatMapLatest { anoLetivoId ->
                combine(
                    horarioRepository.observeGrade(anoLetivoId),
                    obterAgenda.doAno(anoLetivoId),
                    anoLetivoRepository.observeById(anoLetivoId),
                    faltaRepository.observeByAnoLetivo(anoLetivoId),
                ) { grade, agenda, anoLetivo, faltas ->
                    Horarios(grade = grade, agenda = agenda, etapa = etapaDaSerie(anoLetivo?.serie), faltas = faltas)
                }
            }
            .distinctUntilChanged()
}

/**
 * Grava as faltas de um dia de uma vez, no [periodoId] dele: para cada disciplina, quantas aulas ela
 * perdeu. A disciplina que já tem falta nesse dia fica com o número novo, sem ganhar outra: é uma
 * falta por dia, como no detalhe.
 */
class LancarFaltasDoDia @Inject constructor(
    private val faltaRepository: FaltaRepository,
    private val transacao: Transacao,
) {
    suspend operator fun invoke(
        data: LocalDate,
        periodoId: Long,
        faltas: Map<Long, Int>, // id da disciplina → aulas
        existentes: List<FaltaDomain>,
    ) {
        transacao {
            faltas.forEach { (disciplinaId, aulas) ->
                val doDia = existentes.firstOrNull { it.disciplinaId == disciplinaId && it.data == data }
                faltaRepository.upsert(
                    doDia?.copy(qtdAulas = aulas)
                        ?: FaltaDomain(disciplinaId = disciplinaId, periodoId = periodoId, data = data, qtdAulas = aulas)
                )
            }
        }
    }
}
