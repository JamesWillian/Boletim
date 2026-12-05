package app.jammes.boletim.presentation.ui.horarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.FaltaDomain
import app.jammes.boletim.domain.repository.ContextoRepository
import app.jammes.boletim.domain.repository.DisciplinaRepository
import app.jammes.boletim.domain.usecase.Horarios
import app.jammes.boletim.domain.usecase.LancarFaltasDoDia
import app.jammes.boletim.domain.usecase.ObterHorarios
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface HorariosUiState {
    data object Carregando : HorariosUiState
    data object SemDisciplinas : HorariosUiState
    data class Prontos(val horarios: Horarios) : HorariosUiState
}

/**
 * Os horários do ano aberto e o que se grava a partir deles: o total de aulas da disciplina, pela grade,
 * e as faltas de um dia. O dia escolhido, a visão e o filtro da aba ficam com a tela e com a moldura. A
 * grade em si só muda na edição, que tem o próprio ViewModel.
 */
@HiltViewModel
class HorariosViewModel @Inject constructor(
    contextoRepo: ContextoRepository,
    obterHorarios: ObterHorarios,
    private val disciplinaRepo: DisciplinaRepository,
    private val lancarFaltasDoDia: LancarFaltasDoDia,
) : ViewModel() {

    val state: StateFlow<HorariosUiState> = obterHorarios(contextoRepo.contexto.filterNotNull())
        .map { horarios ->
            if (horarios.disciplinas.isEmpty()) HorariosUiState.SemDisciplinas else HorariosUiState.Prontos(horarios)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HorariosUiState.Carregando)

    /** O total de aulas da disciplina passa a ser o que a grade prevê para o ano. */
    fun usarComoTotal(disciplina: DisciplinaDomain, total: Int) {
        viewModelScope.launch { disciplinaRepo.upsert(disciplina.copy(totalAulas = total)) }
    }

    /** As faltas do [dia], de uma vez: disciplina → aulas. */
    fun lancarFaltas(dia: LocalDate, periodoId: Long, faltas: Map<Long, Int>, existentes: List<FaltaDomain>) {
        viewModelScope.launch { lancarFaltasDoDia(dia, periodoId, faltas, existentes) }
    }
}
