package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.presentation.ui.components.AcaoDeGravar
import app.jammes.boletim.presentation.ui.components.AtalhoDaData
import app.jammes.boletim.presentation.ui.components.AcompanharAoAbrir
import app.jammes.boletim.presentation.ui.components.BarraDeGravar
import app.jammes.boletim.presentation.ui.components.CabecalhoDaFolha
import app.jammes.boletim.presentation.ui.components.CampoDoNome
import app.jammes.boletim.presentation.ui.components.DivisoriaDoCabecalho
import app.jammes.boletim.presentation.ui.components.FORMA_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.LinhaDaData
import app.jammes.boletim.presentation.ui.components.LinhaDaDescricao
import app.jammes.boletim.presentation.ui.components.MARGEM_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.SeloDoIcone
import app.jammes.boletim.presentation.ui.components.rememberFecharFolha
import app.jammes.boletim.presentation.ui.disciplina.diaCurto
import app.jammes.boletim.presentation.ui.disciplina.resumoDaData
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.time.LocalDate

/**
 * A atividade numa folha, para editar, marcar como feita ou excluir. Só monta a atividade; quem grava
 * e exclui é a tela, pelos callbacks. O conteúdo é o [FormularioDaAtividade], que a folha de agendar
 * também usa para criar uma.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtividadeBottomSheet(
    atividade: AtividadeDomain,
    disciplina: DisciplinaDomain,
    periodos: List<PeriodoDomain>, // os do ano: o calendário vai do começo dele ao fim do ano
    onDismiss: () -> Unit,
    onSalvar: (AtividadeDomain) -> Unit,
    onExcluir: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fechar = rememberFecharFolha(sheetState, onDismiss)
    // rememberSaveable: o que já foi digitado sobrevive a girar a tela
    var formulario by rememberSaveable { mutableStateOf(FormularioAtividade.de(atividade)) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = FORMA_DA_FOLHA) {
        FormularioDaAtividade(
            formulario = formulario,
            onFormulario = { formulario = it },
            atividade = atividade,
            disciplina = disciplina,
            periodos = periodos,
            fechar = fechar,
            onSalvar = onSalvar,
            onExcluir = onExcluir,
        )
    }
}

/**
 * O formulário de atividade dentro de uma folha, com as mesmas peças do de avaliação: o cabeçalho, o
 * nome, a data e a descrição, que abrem ali mesmo, e o botão de gravar, fixo embaixo. Editando, também
 * dá para marcar como feita. Os campos ([formulario]) ficam com quem chama.
 *
 * [topo] vem antes dos campos (a folha de agendar põe ali a escolha entre avaliação e atividade e a da
 * matéria), e [fechar] desce a folha antes de tirá-la da tela.
 */
@Composable
internal fun ColumnScope.FormularioDaAtividade(
    formulario: FormularioAtividade,
    onFormulario: (FormularioAtividade) -> Unit,
    atividade: AtividadeDomain,
    disciplina: DisciplinaDomain,
    periodos: List<PeriodoDomain>,
    fechar: (depois: () -> Unit) -> Unit,
    onSalvar: (AtividadeDomain) -> Unit,
    onExcluir: () -> Unit,
    titulo: String = if (atividade.id == 0L) "Nova atividade" else "Editar atividade",
    topo: @Composable ColumnScope.() -> Unit = {},
    atalhoDaData: AtalhoDaData? = null,
) {
    val nova = atividade.id == 0L
    val haptico = LocalHapticFeedback.current
    // Lido aqui dentro, é o foco da janela da folha: o da tela de baixo não tiraria o foco dos campos
    val foco = LocalFocusManager.current
    val hoje = remember { LocalDate.now() }

    var secaoAberta by rememberSaveable { mutableStateOf<SecaoDaAtividade?>(null) }
    var confirmandoExclusao by rememberSaveable { mutableStateOf(false) }
    // O nome vazio só fica vermelho depois de tentar gravar: ao abrir, não é erro
    var tentouGravar by rememberSaveable { mutableStateOf(false) }
    val focoNome = remember { FocusRequester() }
    val rolagem = rememberScrollState()
    AcompanharAoAbrir(rolagem, secaoAberta)

    // Uma seção aberta por vez; o teclado sai da frente do que abriu
    fun abrir(secao: SecaoDaAtividade?) {
        foco.clearFocus()
        secaoAberta = secao
    }

    // O botão nunca fica desligado: sem o nome, ele leva até o campo
    fun gravar() {
        val pronta = formulario.paraGravar(atividade)
        if (pronta == null) {
            tentouGravar = true
            haptico.performHapticFeedback(HapticFeedbackType.Reject)
            focoNome.requestFocus()
            return
        }
        onSalvar(pronta)
        fechar {}
    }

    CabecalhoDaFolha(
        titulo = titulo,
        subtitulo = "${disciplina.nome} · para ${diaCurto(formulario.data, hoje)}",
        cor = CoresDisciplina.de(disciplina.cor),
        icone = IconesDisciplina.de(disciplina.icone),
        rotuloDeExcluir = "Excluir atividade",
        onExcluir = if (nova) null else ({ confirmandoExclusao = true }),
        onFechar = { fechar {} },
    )
    DivisoriaDoCabecalho(rolagem)

    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rolagem)
            .padding(horizontal = MARGEM_DA_FOLHA)
            .padding(top = Espacos.s, bottom = Espacos.xs),
        verticalArrangement = Arrangement.spacedBy(Espacos.m),
    ) {
        topo()

        CampoDoNome(
            nome = formulario.nome,
            erro = tentouGravar && formulario.nome.isBlank(),
            foco = focoNome,
            exemplos = "Ler o capítulo 5, lista de exercícios…",
            textoDoErro = "Dê um nome à atividade",
            onNome = { onFormulario(formulario.copy(nome = it)) },
            onProximo = { foco.clearFocus() },
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            LinhaDaData(
                data = formulario.data,
                resumo = resumoDaData(formulario.data, hoje),
                dias = diasDasAtividades(periodos),
                hoje = hoje,
                aberta = secaoAberta == SecaoDaAtividade.DATA,
                onAbrir = { abrir(if (it) SecaoDaAtividade.DATA else null) },
                onEscolher = { dia ->
                    onFormulario(formulario.copy(data = dia))
                    abrir(null)
                },
                atalho = atalhoDaData,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaDaDescricao(
                descricao = formulario.descricao,
                aberta = secaoAberta == SecaoDaAtividade.DESCRICAO,
                onAbrir = { abrir(if (it) SecaoDaAtividade.DESCRICAO else null) },
                onDescricao = { onFormulario(formulario.copy(descricao = it)) },
                convite = "Opcional · as páginas, o que entregar",
                exemplos = "Páginas 30 a 35, entregar impresso…",
            )
            if (!nova) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LinhaDeFeita(feita = formulario.feita, onFeita = { onFormulario(formulario.copy(feita = it)) })
            }
        }
    }

    // Fixo embaixo: com o teclado aberto, fica logo acima dele
    val acao = formulario.acao(atividade)
    BarraDeGravar(
        acao = AcaoDeGravar(
            texto = acao.texto,
            icone = if (acao == FormularioAtividade.Acao.AGENDAR) Icons.Outlined.Event else Icons.Filled.Check,
        ),
        onGravar = { gravar() },
    )

    if (confirmandoExclusao) {
        AlertDialog(
            onDismissRequest = { confirmandoExclusao = false },
            title = { Text("Excluir atividade?") },
            text = { Text("\"${atividade.nome}\" será apagada, e não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmandoExclusao = false
                    // Exclui só depois de fechar: se a atividade sumisse da lista antes, a folha sairia
                    // da tela sem a animação
                    fechar(onExcluir)
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmandoExclusao = false }) { Text("Cancelar") }
            },
        )
    }
}

/** As partes do formulário que abrem ali mesmo, uma de cada vez. */
private enum class SecaoDaAtividade { DATA, DESCRICAO }

/** "Feita", com a chave: a linha inteira liga e desliga. */
@Composable
private fun LinhaDeFeita(feita: Boolean, onFeita: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = feita, role = Role.Switch, onValueChange = onFeita)
            .padding(horizontal = Espacos.l, vertical = Espacos.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeloDoIcone(Icons.Outlined.TaskAlt)
        Spacer(Modifier.width(Espacos.m))
        Column(Modifier.weight(1f)) {
            Text(text = "Feita", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (feita) "Já foi entregue" else "Marque quando entregar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = feita, onCheckedChange = null)
    }
}
