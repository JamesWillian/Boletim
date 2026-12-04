package app.jammes.boletim.presentation.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.repository.AtividadeRepository
import app.jammes.boletim.domain.repository.AvaliacaoRepository
import app.jammes.boletim.domain.repository.ContextoRepository
import app.jammes.boletim.domain.usecase.ObterAgenda
import app.jammes.boletim.domain.usecase.PedirAvaliacaoNaLoja
import app.jammes.boletim.presentation.ui.disciplina.PedidoNaLojaAoFechar
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AgendaUiState {
    data object Carregando : AgendaUiState
    data object SemDisciplinas : AgendaUiState
    data class Pronta(val agenda: Agenda) : AgendaUiState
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
    pedirAvaliacaoNaLoja: PedirAvaliacaoNaLoja,
) : ViewModel() {

    val state: StateFlow<AgendaUiState> = obterAgenda(contextoRepo.contexto.filterNotNull())
        .map { agenda ->
            if (agenda.disciplinas.isEmpty()) AgendaUiState.SemDisciplinas else AgendaUiState.Pronta(agenda)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AgendaUiState.Carregando)

    // Uma nota boa lançada pela agenda também pode trazer o pedido de avaliação na loja, como no detalhe
    private val pedidoNaLoja = PedidoNaLojaAoFechar(viewModelScope, pedirAvaliacaoNaLoja)

    fun salvar(avaliacao: AvaliacaoDomain, regra: RegraAvaliacaoDomain) {
        val gravacao = viewModelScope.launch { avaliacaoRepo.upsert(avaliacao) }
        pedidoNaLoja.gravando(avaliacao, regra, gravacao)
    }

    fun excluir(avaliacao: AvaliacaoDomain) {
        viewModelScope.launch { avaliacaoRepo.delete(avaliacao) }
    }

    /** A folha com uma avaliação fechou: se for a hora, a loja mostra o cartão de avaliação do app. */
    fun formularioDeAvaliacaoFechou() = pedidoNaLoja.formularioFechou()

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
