package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.model.intervalo
import app.jammes.boletim.domain.model.proximaAula
import app.jammes.boletim.domain.usecase.atividadeNoDia
import app.jammes.boletim.domain.usecase.avaliacaoNoDia
import app.jammes.boletim.domain.usecase.paraDisciplina
import app.jammes.boletim.presentation.ui.components.AtalhoDaData
import app.jammes.boletim.presentation.ui.components.FORMA_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.OpcaoDoSeletor
import app.jammes.boletim.presentation.ui.components.Rotulo
import app.jammes.boletim.presentation.ui.components.SeletorEmPilula
import app.jammes.boletim.presentation.ui.components.rememberFecharFolha
import app.jammes.boletim.presentation.ui.disciplina.FormularioAvaliacao
import app.jammes.boletim.presentation.ui.disciplina.FormularioDaAvaliacao
import app.jammes.boletim.presentation.ui.disciplina.diaCurto
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.time.LocalDate
import java.time.LocalDateTime

/** O que a folha de agendar cria. */
enum class TipoDoAgendamento(val nome: String) {
    AVALIACAO("Avaliação"),
    ATIVIDADE("Atividade"),
}

/**
 * Agendar uma avaliação ou uma atividade no [dia] escolhido na agenda. Em cima, a escolha entre as duas
 * e a da matéria, entre as que aceitam lançamentos; com a agenda filtrada por uma aba, a matéria é a
 * dela, e a escolha não aparece. Embaixo, o formulário de cada uma, o mesmo da edição.
 *
 * Trocar de avaliação para atividade (e de volta) leva junto o nome, a data e a descrição; trocar de
 * matéria não apaga nada. Com a matéria na [grade], a data oferece a próxima aula dela num toque: "para
 * a próxima aula" é como o professor costuma marcar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendarBottomSheet(
    agenda: Agenda,
    dia: LocalDate,
    disciplinaDoFiltro: Long?,
    onDismiss: () -> Unit,
    onSalvarAvaliacao: (AvaliacaoDomain, RegraAvaliacaoDomain) -> Unit,
    onSalvarAtividade: (AtividadeDomain) -> Unit,
    grade: GradeHoraria = GradeHoraria(),
) {
    val abertas = agenda.disciplinasAbertas
    val fixa = abertas.find { it.id == disciplinaDoFiltro }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fechar = rememberFecharFolha(sheetState, onDismiss)

    var tipo by rememberSaveable { mutableStateOf(TipoDoAgendamento.AVALIACAO) }
    var disciplinaId by rememberSaveable { mutableLongStateOf((fixa ?: abertas.first()).id) }
    val disciplina = abertas.find { it.id == disciplinaId } ?: abertas.first()
    val regra = agenda.regras.paraDisciplina(disciplina.id)
    // As novas, que os formulários completam; mudam junto com a matéria
    val avaliacao = remember(disciplina.id) { avaliacaoNoDia(disciplina.id, dia, agenda.periodos) }
    val atividade = remember(disciplina.id) { atividadeNoDia(disciplina.id, dia) }
    var formularioDaAvaliacao by rememberSaveable { mutableStateOf(FormularioAvaliacao.de(avaliacao)) }
    var formularioDaAtividade by rememberSaveable { mutableStateOf(FormularioAtividade.de(atividade)) }
    val agora = remember { LocalDateTime.now() }
    val proximaAula = remember(grade, disciplina, agenda.periodos) {
        grade.proximaAula(disciplina, agora, agenda.periodos)?.let { (dia, _) ->
            AtalhoDaData(rotulo = "Próxima aula · ${diaCurto(dia, agora.toLocalDate())}", data = dia)
        }
    }

    // O que já foi escrito num vai para o outro. A avaliação fica nos dias com aula: a data da atividade
    // vai para o mais perto deles
    fun trocarPara(novo: TipoDoAgendamento) {
        if (novo == tipo) return
        when (novo) {
            TipoDoAgendamento.ATIVIDADE -> formularioDaAtividade = formularioDaAtividade.copy(
                nome = formularioDaAvaliacao.nome,
                descricao = formularioDaAvaliacao.descricao,
                data = formularioDaAvaliacao.data ?: formularioDaAtividade.data,
            )
            TipoDoAgendamento.AVALIACAO -> {
                val data = agenda.periodos.intervalo()?.let { formularioDaAtividade.data.coerceIn(it) } ?: formularioDaAtividade.data
                formularioDaAvaliacao = formularioDaAvaliacao
                    .copy(nome = formularioDaAtividade.nome, descricao = formularioDaAtividade.descricao)
                    .comData(data, agenda.periodos)
            }
        }
        tipo = novo
    }

    val topo: @Composable ColumnScope.() -> Unit = {
        SeletorEmPilula(
            opcoes = OPCOES_DO_TIPO,
            selecionada = tipo.ordinal,
            onSelecionar = { trocarPara(TipoDoAgendamento.entries[it]) },
            papel = Role.RadioButton,
        )
        if (fixa == null && abertas.size > 1) {
            EscolhaDaMateria(disciplinas = abertas, escolhida = disciplina.id, onEscolher = { disciplinaId = it })
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = FORMA_DA_FOLHA) {
        when (tipo) {
            TipoDoAgendamento.AVALIACAO -> FormularioDaAvaliacao(
                formulario = formularioDaAvaliacao,
                onFormulario = { formularioDaAvaliacao = it },
                avaliacao = avaliacao,
                disciplina = disciplina,
                regra = regra,
                periodos = agenda.periodos,
                lancadas = agenda.avaliacoes.filter { it.disciplinaId == disciplina.id },
                // Na agenda, o período vem da data, como no ano letivo inteiro
                escolherPeriodo = true,
                tipoPeriodo = agenda.tipoPeriodo,
                fechar = fechar,
                onSalvar = { onSalvarAvaliacao(it, regra) },
                onExcluir = {},
                titulo = "Agendar",
                topo = topo,
                atalhoDaData = proximaAula,
            )
            TipoDoAgendamento.ATIVIDADE -> FormularioDaAtividade(
                formulario = formularioDaAtividade,
                onFormulario = { formularioDaAtividade = it },
                atividade = atividade,
                disciplina = disciplina,
                periodos = agenda.periodos,
                fechar = fechar,
                onSalvar = onSalvarAtividade,
                onExcluir = {},
                titulo = "Agendar",
                topo = topo,
                atalhoDaData = proximaAula,
            )
        }
    }
}

private val OPCOES_DO_TIPO = TipoDoAgendamento.entries.map { OpcaoDoSeletor(it.nome) }

/**
 * As matérias, em chips que rolam para o lado, cada uma com o ícone na cor dela; a escolhida fica
 * marcada e, ao abrir, à vista.
 */
@Composable
private fun EscolhaDaMateria(
    disciplinas: List<DisciplinaDomain>,
    escolhida: Long,
    onEscolher: (Long) -> Unit,
) {
    val lista = rememberLazyListState()
    LaunchedEffect(Unit) {
        disciplinas.indexOfFirst { it.id == escolhida }.takeIf { it > 0 }?.let { lista.scrollToItem(it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Espacos.s)) {
        Rotulo("Matéria")
        LazyRow(state = lista, horizontalArrangement = Arrangement.spacedBy(Espacos.s)) {
            items(disciplinas, key = { it.id }) { disciplina ->
                FilterChip(
                    selected = disciplina.id == escolhida,
                    onClick = { onEscolher(disciplina.id) },
                    label = { Text(disciplina.nome) },
                    leadingIcon = {
                        Icon(
                            imageVector = IconesDisciplina.de(disciplina.icone),
                            contentDescription = null,
                            tint = CoresDisciplina.de(disciplina.cor),
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                )
            }
        }
    }
}
