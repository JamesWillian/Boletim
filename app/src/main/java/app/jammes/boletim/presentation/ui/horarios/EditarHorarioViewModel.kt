package app.jammes.boletim.presentation.ui.horarios

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.Etapa
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.Turno
import app.jammes.boletim.domain.model.comAula
import app.jammes.boletim.domain.model.comAulaNoFim
import app.jammes.boletim.domain.model.comHorario
import app.jammes.boletim.domain.model.comTurno
import app.jammes.boletim.domain.model.copiandoDia
import app.jammes.boletim.domain.model.dias
import app.jammes.boletim.domain.model.mudancasAte
import app.jammes.boletim.domain.model.problema
import app.jammes.boletim.domain.model.semLinha
import app.jammes.boletim.domain.repository.ContextoRepository
import app.jammes.boletim.domain.repository.HorarioRepository
import app.jammes.boletim.domain.usecase.ObterHorarios
import app.jammes.boletim.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime

/**
 * A grade em edição: a [original], como está gravada, e o [rascunho], com o que foi mudado até agora.
 * Nada vai para o banco antes do Salvar.
 */
data class EdicaoDoHorario(
    val anoLetivoId: Long,
    val original: GradeHoraria,
    val rascunho: GradeHoraria,
    val disciplinas: List<DisciplinaDomain>,
    val etapa: Etapa?,
    val comSabado: Boolean, // o sábado aparece na edição mesmo sem aula, para dar onde pôr as dele
) {
    val alteracoes: Int get() = original.mudancasAte(rascunho)

    /** O que impede de salvar, para a barra de salvar dizer; null quando dá. */
    val problema: String? get() = rascunho.problema(etapa)

    val dias: List<DayOfWeek> get() = rascunho.dias(comSabado)
}

sealed interface EdicaoUiState {
    data object Carregando : EdicaoUiState
    data class Pronta(val edicao: EdicaoDoHorario) : EdicaoUiState
}

/** Andamento do Salvar: Salvo fecha a tela. */
enum class SalvamentoDoHorario { PARADO, SALVANDO, SALVO }

/**
 * A edição da grade de horários do ano aberto. Lê a grade uma vez e mexe numa cópia: pintar as aulas,
 * mudar os horários, montar pelo turno, copiar um dia. O Salvar grava a grade inteira de uma vez.
 */
@HiltViewModel
class EditarHorarioViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    contextoRepo: ContextoRepository,
    obterHorarios: ObterHorarios,
    private val horarioRepository: HorarioRepository,
) : ViewModel() {

    private val rota = savedStateHandle.toRoute<Routes.EditarHorario>()

    /** A matéria que já vem no pincel: a da aba aberta, quando a edição foi aberta dela. */
    val pincelInicial: Long? = rota.pincel

    /** Se a edição abriu para montar a grade do zero, com a folha dos horários do turno já aberta. */
    val montar: Boolean = rota.montar

    private val _state = MutableStateFlow<EdicaoUiState>(EdicaoUiState.Carregando)
    val state: StateFlow<EdicaoUiState> = _state.asStateFlow()

    private val _salvamento = MutableStateFlow(SalvamentoDoHorario.PARADO)
    val salvamento: StateFlow<SalvamentoDoHorario> = _salvamento.asStateFlow()

    init {
        // Lê uma vez só: a tela edita uma cópia até o Salvar
        viewModelScope.launch {
            val contexto = contextoRepo.contexto.filterNotNull().first()
            val horarios = obterHorarios(flowOf(contexto)).first()
            _state.value = EdicaoUiState.Pronta(
                EdicaoDoHorario(
                    anoLetivoId = contexto.anoLetivoId,
                    original = horarios.grade,
                    rascunho = horarios.grade,
                    disciplinas = horarios.disciplinas,
                    etapa = horarios.etapa,
                    comSabado = DayOfWeek.SATURDAY in horarios.grade.dias(),
                )
            )
        }
    }

    private fun mudar(mudanca: (EdicaoDoHorario) -> EdicaoDoHorario) {
        _state.update { estado -> if (estado is EdicaoUiState.Pronta) EdicaoUiState.Pronta(mudanca(estado.edicao)) else estado }
    }

    private fun mudarGrade(mudanca: (GradeHoraria) -> GradeHoraria) = mudar { it.copy(rascunho = mudanca(it.rascunho)) }

    /**
     * O toque numa casa com o [pincel]: põe a matéria dele; numa casa que já é dela, tira. Sem pincel
     * (a aba Apagar), deixa a casa vaga.
     */
    fun pintar(linha: Int, dia: DayOfWeek, pincel: Long?) = mudarGrade { grade ->
        val atual = grade.horarios.getOrNull(linha)?.aulas?.get(dia)
        grade.comAula(linha, dia, pincel.takeIf { it != atual })
    }

    fun mudarHorario(linha: Int, inicio: LocalTime, fim: LocalTime) = mudarGrade { it.comHorario(linha, inicio, fim) }

    fun tirarLinha(linha: Int) = mudarGrade { it.semLinha(linha) }

    fun adicionarAula() = mudarGrade { it.comAulaNoFim() }

    /** As linhas do [turno] no lugar das de agora, com as matérias de cada aula; e o sábado, ligado ou não. */
    fun aplicarTurno(turno: Turno, comSabado: Boolean) = mudar { it.copy(rascunho = it.rascunho.comTurno(turno), comSabado = comSabado) }

    fun copiarDia(de: DayOfWeek, para: Set<DayOfWeek>) = mudarGrade { it.copiandoDia(de, para) }

    /** Tira todas as matérias e deixa os horários: para pintar a grade de novo. */
    fun limparMaterias() = mudarGrade { grade -> GradeHoraria(grade.horarios.map { it.copy(aulas = emptyMap()) }) }

    /** Volta ao que está gravado. */
    fun descartar() = mudar { it.copy(rascunho = it.original) }

    fun salvar() {
        val edicao = (_state.value as? EdicaoUiState.Pronta)?.edicao ?: return
        if (edicao.problema != null || _salvamento.value != SalvamentoDoHorario.PARADO) return // toque duplo no Salvar
        _salvamento.value = SalvamentoDoHorario.SALVANDO
        viewModelScope.launch {
            horarioRepository.salvarGrade(edicao.anoLetivoId, edicao.rascunho)
            _salvamento.value = SalvamentoDoHorario.SALVO
        }
    }
}
