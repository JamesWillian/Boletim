package app.jammes.boletim.presentation.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.repository.AtividadeRepository
import app.jammes.boletim.domain.repository.AvaliacaoRepository
import app.jammes.boletim.domain.repository.ContextoRepository
import app.jammes.boletim.domain.repository.HorarioRepository
import app.jammes.boletim.domain.usecase.ConviteParaAvaliar
import app.jammes.boletim.domain.usecase.ObterAgenda
import app.jammes.boletim.presentation.ui.disciplina.ConviteAoFechar
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AgendaUiState {
    data object Carregando : AgendaUiState
    data object SemDisciplinas : AgendaUiState
    /** A [grade] de horários do ano vai junto: o agendar oferece a próxima aula da matéria. */
    data class Pronta(val agenda: Agenda, val grade: GradeHoraria = GradeHoraria()) : AgendaUiState
}

/**
 * Os dados da agenda e o que se grava nela. O dia escolhido, a visão (dia, semana ou mês) e o filtro
 * da aba ficam com a tela e com a moldura: aqui só chegam as avaliações e as atividades para gravar.
 */
@HiltViewModel
class AgendaViewModel @Inject constructor(
    contextoRepo: ContextoRepository,
    obterAgenda: ObterAgenda,
    private val avaliacaoRepo: AvaliacaoRepository,
    private val atividadeRepo: AtividadeRepository,
    horarioRepo: HorarioRepository,
    conviteParaAvaliar: ConviteParaAvaliar,
) : ViewModel() {

    private val contexto = contextoRepo.contexto.filterNotNull()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<AgendaUiState> = combine(
        obterAgenda(contexto),
        contexto.map { it.anoLetivoId }.distinctUntilChanged().flatMapLatest(horarioRepo::observeGrade),
    ) { agenda, grade ->
        if (agenda.disciplinas.isEmpty()) AgendaUiState.SemDisciplinas else AgendaUiState.Pronta(agenda, grade)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AgendaUiState.Carregando)

    // Uma nota boa lançada pela agenda também pode trazer o convite para avaliar o app, como no detalhe
    private val conviteAoFechar = ConviteAoFechar(viewModelScope, conviteParaAvaliar)

    /** Se o convite para avaliar o app na loja está aberto. */
    val conviteAberto: StateFlow<Boolean> = conviteAoFechar.aberto

    fun salvar(avaliacao: AvaliacaoDomain, regra: RegraAvaliacaoDomain) {
        val gravacao = viewModelScope.launch { avaliacaoRepo.upsert(avaliacao) }
        conviteAoFechar.gravando(avaliacao, regra, gravacao)
    }

    fun excluir(avaliacao: AvaliacaoDomain) {
        viewModelScope.launch { avaliacaoRepo.delete(avaliacao) }
    }

    /** A folha com uma avaliação fechou: se for a hora, abre o convite para avaliar o app na loja. */
    fun formularioDeAvaliacaoFechou() = conviteAoFechar.formularioFechou()

    /** A pessoa aceitou o convite: a tela abre a página do app na loja. */
    fun avaliarNaLoja() = conviteAoFechar.avaliar()

    fun conviteRecusado() = conviteAoFechar.agoraNao()

    fun salvar(atividade: AtividadeDomain) {
        viewModelScope.launch { atividadeRepo.upsert(atividade) }
    }

    fun excluir(atividade: AtividadeDomain) {
        viewModelScope.launch { atividadeRepo.delete(atividade) }
    }

    /** Marca a atividade como feita, ou desfaz, direto na lista. */
    fun marcarFeita(atividade: AtividadeDomain, feita: Boolean) {
        viewModelScope.launch { atividadeRepo.setConcluida(atividade.id, feita) }
    }
}
