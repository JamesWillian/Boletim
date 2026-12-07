package app.jammes.boletim.presentation.ui.disciplina

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.DisciplinaDetalhe
import app.jammes.boletim.domain.model.FaltaDomain
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.aulasEm
import app.jammes.boletim.domain.model.diaDaFalta
import app.jammes.boletim.domain.model.intervalo
import app.jammes.boletim.domain.model.periodoDe
import app.jammes.boletim.domain.repository.AvaliacaoRepository
import app.jammes.boletim.domain.repository.ContextoRepository
import app.jammes.boletim.domain.repository.DisciplinaRepository
import app.jammes.boletim.domain.repository.FaltaRepository
import app.jammes.boletim.domain.repository.HorarioRepository
import app.jammes.boletim.domain.usecase.ConviteParaAvaliar
import app.jammes.boletim.domain.usecase.ObterDisciplinaDetalhe
import app.jammes.boletim.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.time.Clock

sealed interface DisciplinaUiState {
    data object Carregando : DisciplinaUiState
    data object NaoEncontrada : DisciplinaUiState
    data class Sucesso(val detalhe: DisciplinaDetalhe) : DisciplinaUiState
}

@HiltViewModel
class DisciplinaViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val contextoRepo: ContextoRepository,
    obterDisciplinaDetalhe: ObterDisciplinaDetalhe,
    private val avaliacaoRepo: AvaliacaoRepository,
    private val faltaRepo: FaltaRepository,
    private val disciplinaRepo: DisciplinaRepository,
    horarioRepo: HorarioRepository,
    conviteParaAvaliar: ConviteParaAvaliar,
): ViewModel() {

    // Argumentos da rota que abriu a tela. Cada disciplina aberta ganha seu próprio ViewModel,
    // então eles não mudam durante a vida dele.
    private val rota = savedStateHandle.toRoute<Routes.Boletim.Disciplina>()
    private val disciplinaId = rota.disciplinaId

    /** A avaliação que a tela já abre no formulário, quando ela veio de uma notificação; senão, null. */
    val avaliacaoAoAbrir: Long? = rota.avaliacaoId

    /** A tela abre na aba das faltas, quando veio de um aviso de faltas. */
    val abrirNasFaltas: Boolean = rota.abaDeFaltas

    val state: StateFlow<DisciplinaUiState> =
        obterDisciplinaDetalhe(disciplinaId, contextoRepo.contexto.filterNotNull())
            .map { detalhe ->
                if (detalhe == null)
                    DisciplinaUiState.NaoEncontrada
                else
                    DisciplinaUiState.Sucesso(detalhe)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = DisciplinaUiState.Carregando
            )

    /**
     * A grade de horários do ano da disciplina: a falta nova começa no dia e na quantidade das aulas
     * dela. Sem grade, vazia, e a falta começa como sempre: uma, hoje.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val grade: StateFlow<GradeHoraria> = state
        .map { (it as? DisciplinaUiState.Sucesso)?.detalhe?.disciplina?.anoLetivoId }
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest(horarioRepo::observeGrade)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GradeHoraria())

    /**
     * Ponto de partida do formulário: valendo 10, com peso 1 e a data de hoje. Se hoje cai fora
     * dos períodos da tela (outro período, ou o ano já acabou), começa no dia mais perto dentro
     * deles, como a falta. Fica no período que está na tela; no ano letivo inteiro, no da data.
     */
    fun novaAvaliacao(detalhe: DisciplinaDetalhe): AvaliacaoDomain {
        val hoje = LocalDate.now()
        val dia = detalhe.periodosNoFiltro.intervalo()?.let { hoje.coerceIn(it) } ?: hoje
        return AvaliacaoDomain(
            disciplinaId = disciplinaId,
            periodoId = detalhe.periodoId ?: detalhe.periodos.periodoDe(dia)?.id,
            nome = "",
            nota = null,
            notaMaxima = 10.0,
            peso = 1.0,
            data = dia,
            criadoEm = Clock.System.now(),
        )
    }

    private val conviteAoFechar = ConviteAoFechar(viewModelScope, conviteParaAvaliar)

    /** Se o convite para avaliar o app na loja está aberto. */
    val conviteAberto: StateFlow<Boolean> = conviteAoFechar.aberto

    /**
     * Grava a avaliação. A final é do ano: gravada com a tela num período, a tela passa para o ano
     * letivo inteiro, que é onde ela aparece (no grupo dela) e muda a média.
     */
    fun salvar(avaliacao: AvaliacaoDomain) {
        val detalhe = (state.value as? DisciplinaUiState.Sucesso)?.detalhe
        val numPeriodo = detalhe?.periodoId != null
        val gravacao = viewModelScope.launch {
            avaliacaoRepo.upsert(avaliacao)
            if (avaliacao.tipo == TipoAvaliacao.FINAL && numPeriodo) contextoRepo.selecionarPeriodo(null)
        }
        conviteAoFechar.gravando(avaliacao, detalhe?.regra, gravacao)
    }

    /** O formulário da avaliação fechou: se for a hora, abre o convite para avaliar o app na loja. */
    fun formularioDeAvaliacaoFechou() = conviteAoFechar.formularioFechou()

    /** A pessoa aceitou o convite: a tela abre a página do app na loja. */
    fun avaliarNaLoja() = conviteAoFechar.avaliar()

    fun conviteRecusado() = conviteAoFechar.agoraNao()

    fun excluir(avaliacao: AvaliacaoDomain) {
        viewModelScope.launch {
            avaliacaoRepo.delete(avaliacao)
        }
    }

    /**
     * Ponto de partida do formulário de falta: hoje, com as aulas que a [grade] dá nele (uma, sem
     * grade). Se hoje cai fora dos períodos da tela (outro período, ou o ano já acabou), começa no dia
     * mais perto dentro deles. Num dia sem aula da disciplina, volta para a última que ela teve (no
     * sábado, a de sexta). O período sai da data. null quando a tela não tem período onde a falta
     * possa contar.
     */
    fun novaFalta(detalhe: DisciplinaDetalhe, grade: GradeHoraria): FaltaDomain? {
        val periodos = detalhe.periodosNoFiltro
        val intervalo = periodos.intervalo() ?: return null
        val dia = grade.diaDaFalta(
            disciplina = detalhe.disciplina,
            dia = LocalDate.now().coerceIn(intervalo),
            periodos = detalhe.periodos,
            desde = intervalo.start,
        )
        val periodo = periodos.periodoDe(dia) ?: return null
        return FaltaDomain(
            disciplinaId = disciplinaId,
            periodoId = periodo.id,
            data = dia,
            qtdAulas = grade.aulasEm(detalhe.disciplina, dia, detalhe.periodos).coerceAtLeast(1),
        )
    }

    fun salvar(falta: FaltaDomain) {
        viewModelScope.launch {
            faltaRepo.upsert(falta)
        }
    }

    fun excluir(falta: FaltaDomain) {
        viewModelScope.launch {
            faltaRepo.delete(falta)
        }
    }

    /**
     * Fecha o ano da disciplina (ativa = 0): ela continua no boletim, aprovada ou reprovada, mas não
     * aceita mais notas nem faltas. Sem nota em nenhum período não há o que fechar, e nada é gravado.
     */
    fun finalizar(detalhe: DisciplinaDetalhe) {
        if (detalhe.fechamento == null) return
        viewModelScope.launch {
            disciplinaRepo.setAtiva(disciplinaId, ativa = false)
        }
    }

    /** Desfaz o [finalizar]: a disciplina volta a aceitar notas e faltas, e fica sem situação. */
    fun reabrir() {
        viewModelScope.launch {
            disciplinaRepo.setAtiva(disciplinaId, ativa = true)
        }
    }
}
