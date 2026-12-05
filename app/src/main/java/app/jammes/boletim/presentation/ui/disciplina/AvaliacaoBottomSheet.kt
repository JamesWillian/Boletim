package app.jammes.boletim.presentation.ui.disciplina

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.model.StatusDisciplina
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.TipoMedia
import app.jammes.boletim.domain.model.TipoPeriodo
import app.jammes.boletim.domain.model.intervalo
import app.jammes.boletim.domain.usecase.impedimentoDoTipo
import app.jammes.boletim.presentation.ui.anoletivo.LinhaQueAbre
import app.jammes.boletim.presentation.ui.anoletivo.SetaDeAbrir
import app.jammes.boletim.presentation.ui.anoletivo.nomeDoPeriodo
import app.jammes.boletim.presentation.ui.boletim.corDoStatus
import app.jammes.boletim.presentation.ui.components.AtalhoDaData
import app.jammes.boletim.presentation.ui.components.AcaoDeGravar
import app.jammes.boletim.presentation.ui.components.AcompanharAoAbrir
import app.jammes.boletim.presentation.ui.components.DivisoriaDoCabecalho
import app.jammes.boletim.presentation.ui.components.BarraDeGravar
import app.jammes.boletim.presentation.ui.components.CabecalhoDaFolha
import app.jammes.boletim.presentation.ui.components.CampoDoNome
import app.jammes.boletim.presentation.ui.components.FORMA_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.LinhaDaData
import app.jammes.boletim.presentation.ui.components.LinhaDaDescricao
import app.jammes.boletim.presentation.ui.components.MARGEM_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.OpcaoDoSeletor
import app.jammes.boletim.presentation.ui.components.Pilula
import app.jammes.boletim.presentation.ui.components.PilulaAgendada
import app.jammes.boletim.presentation.ui.components.Rotulo
import app.jammes.boletim.presentation.ui.components.SeletorEmPilula
import app.jammes.boletim.presentation.ui.components.SeloDoIcone
import app.jammes.boletim.presentation.ui.components.opcaoDoPeriodo
import app.jammes.boletim.presentation.ui.components.rememberFecharFolha
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Formulário de avaliação numa folha: cria quando o id é 0, senão edita e permite excluir. Só monta a
 * avaliação; quem grava e exclui é a tela, pelos callbacks. O conteúdo é o [FormularioDaAvaliacao],
 * que a agenda também põe na folha dela.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvaliacaoBottomSheet(
    avaliacao: AvaliacaoDomain,
    disciplina: DisciplinaDomain,
    regra: RegraAvaliacaoDomain,
    periodos: List<PeriodoDomain>, // todos os do ano: o cabeçalho diz em qual a avaliação fica
    lancadas: List<AvaliacaoDomain>, // todas as da disciplina no ano: dizem se cabe recuperação ou final
    escolherPeriodo: Boolean,
    tipoPeriodo: TipoPeriodo,
    onDismiss: () -> Unit,
    onSalvar: (AvaliacaoDomain) -> Unit,
    onExcluir: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fechar = rememberFecharFolha(sheetState, onDismiss)
    // rememberSaveable: o que já foi digitado sobrevive a girar a tela
    var formulario by rememberSaveable { mutableStateOf(FormularioAvaliacao.de(avaliacao)) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = FORMA_DA_FOLHA) {
        FormularioDaAvaliacao(
            formulario = formulario,
            onFormulario = { formulario = it },
            avaliacao = avaliacao,
            disciplina = disciplina,
            regra = regra,
            periodos = periodos,
            lancadas = lancadas,
            escolherPeriodo = escolherPeriodo,
            tipoPeriodo = tipoPeriodo,
            fechar = fechar,
            onSalvar = onSalvar,
            onExcluir = onExcluir,
        )
    }
}

/**
 * O formulário de avaliação dentro de uma folha: o cabeçalho, os campos, que rolam, e o botão de gravar,
 * fixo embaixo. Os campos ([formulario]) ficam com quem chama, que guarda e troca eles; aqui fica o
 * resto, como a seção aberta e o erro depois de tentar gravar.
 *
 * A nota fica no meio, grande, e o próprio card vira o campo ao ser tocado. Vazia, a avaliação
 * fica agendada: o card fica tracejado e o botão diz "Agendar avaliação". Uma avaliação depois de
 * hoje só pode ficar agendada, então a nota não abre.
 *
 * A data, a descrição (os assuntos da prova) e "Mais opções" abrem ali mesmo, uma de cada vez. O
 * calendário só mostra os dias que dá para escolher, e um toque no dia já escolhe. "Mais opções" tem o
 * tipo, quanto a avaliação vale, o peso (só na média ponderada) e o período (só com [escolherPeriodo],
 * no ano letivo inteiro, onde o período também acompanha a data).
 *
 * A recuperação e a final tomam o lugar da média (do período e do ano), então não têm peso. Elas só
 * cabem com essa média abaixo da mínima, e uma de cada: [lancadas] dizem se cabem. O tipo que não
 * cabe fica apagado, e tocar nele mostra o motivo embaixo. A final é do ano e não tem período; dá
 * para lançar de um período também, e quem grava leva a tela para o ano letivo.
 *
 * Numa avaliação nova, "Outra" grava e deixa o formulário pronto para a próxima, com a mesma
 * data, período, tipo, valor e peso: é o caminho para lançar as notas de várias provas seguidas.
 *
 * [topo] vem antes dos campos (a agenda põe ali a escolha entre avaliação e atividade e a da matéria),
 * e [fechar] desce a folha antes de tirá-la da tela (ver rememberFecharFolha).
 */
@Composable
internal fun ColumnScope.FormularioDaAvaliacao(
    formulario: FormularioAvaliacao,
    onFormulario: (FormularioAvaliacao) -> Unit,
    avaliacao: AvaliacaoDomain,
    disciplina: DisciplinaDomain,
    regra: RegraAvaliacaoDomain,
    periodos: List<PeriodoDomain>,
    lancadas: List<AvaliacaoDomain>,
    escolherPeriodo: Boolean,
    tipoPeriodo: TipoPeriodo,
    fechar: (depois: () -> Unit) -> Unit,
    onSalvar: (AvaliacaoDomain) -> Unit,
    onExcluir: () -> Unit,
    titulo: String = if (avaliacao.id == 0L) "Nova avaliação" else "Editar avaliação",
    topo: @Composable ColumnScope.() -> Unit = {},
    atalhoDaData: AtalhoDaData? = null,
) {
    val nova = avaliacao.id == 0L
    val scope = rememberCoroutineScope()
    val haptico = LocalHapticFeedback.current
    // Lido aqui dentro, é o foco da janela da folha: o da tela de baixo não tiraria o foco dos campos
    val foco = LocalFocusManager.current
    val hoje = remember { LocalDate.now() }

    // O peso só muda a conta da normal na média ponderada; fora dela ele fica escondido e não muda
    val comPeso = regra.tipoMedia == TipoMedia.PONDERADA && formulario.tipo == TipoAvaliacao.NORMAL
    // O período da avaliação. Num período, é o da tela: a data e a troca de tipo ficam dentro dele.
    val periodo = periodos.find { it.id == formulario.periodoId }
    val periodosDaData = if (escolherPeriodo) periodos else listOfNotNull(periodo)
    // Por que a recuperação ou a final não cabe agora (a vaga, ou a média que não pede), só as que
    // não cabem. Não muda enquanto se digita, só com o período ou com as avaliações.
    val impedimentos = remember(lancadas, formulario.periodoId, regra) {
        TipoAvaliacao.entries
            .mapNotNull { tipo -> lancadas.impedimentoDoTipo(tipo, formulario.periodoId, avaliacao, regra)?.let { tipo to it } }
            .toMap()
    }
    // O escolhido pode deixar de caber depois: no ano letivo, trocando o período ou a data
    val impedimentoAtual = impedimentos[formulario.tipo]
    // O tipo apagado que acabou de ser tocado: o motivo dele aparece embaixo do seletor
    var tipoTocado by remember { mutableStateOf<TipoAvaliacao?>(null) }
    var secaoAberta by rememberSaveable { mutableStateOf<Secao?>(null) }
    // Quanto a avaliação vale: "Outro" fica escolhido quando a nota máxima não é uma das prontas
    var outraMaxima by rememberSaveable { mutableStateOf(!formulario.notaMaximaComum) }
    var confirmandoExclusao by rememberSaveable { mutableStateOf(false) }
    // O nome e a data vazios só ficam vermelhos depois de tentar gravar: ao abrir, não é erro
    var tentouGravar by rememberSaveable { mutableStateOf(false) }
    // "Nota lançada: Prova 2", no cabeçalho por um instante depois de "Outra"
    var confirmacao by remember { mutableStateOf<String?>(null) }

    val focoNome = remember { FocusRequester() }
    val focoNota = remember { FocusRequester() }
    val rolagem = rememberScrollState()

    AcompanharAoAbrir(rolagem, secaoAberta)
    LaunchedEffect(confirmacao) {
        if (confirmacao != null) {
            delay(DURACAO_DA_CONFIRMACAO)
            confirmacao = null
        }
    }

    // Uma seção aberta por vez; o teclado sai da frente do que abriu
    fun abrir(secao: Secao?) {
        foco.clearFocus()
        secaoAberta = secao
    }

    /**
     * O botão nunca fica desligado: com algo errado, ele leva até o campo e diz o que é. Com
     * [eOutra], grava e recomeça o formulário para a próxima avaliação, sem fechar.
     */
    fun gravar(eOutra: Boolean = false) {
        val pronta = formulario.paraGravar(avaliacao, comPeso, hoje, tipoIndisponivel = impedimentoAtual != null)
        if (pronta == null) {
            tentouGravar = true
            haptico.performHapticFeedback(HapticFeedbackType.Reject)
            when (formulario.problema(comPeso, hoje, tipoIndisponivel = impedimentoAtual != null)) {
                FormularioAvaliacao.Problema.SEM_NOME -> focoNome.requestFocus()
                FormularioAvaliacao.Problema.NOTA_FORA_DA_ESCALA,
                FormularioAvaliacao.Problema.NOTA_NO_FUTURO -> focoNota.requestFocus()
                FormularioAvaliacao.Problema.SEM_DATA -> abrir(Secao.DATA)
                FormularioAvaliacao.Problema.TIPO_INDISPONIVEL,
                FormularioAvaliacao.Problema.NOTA_MAXIMA,
                FormularioAvaliacao.Problema.PESO -> abrir(Secao.OPCOES)
                null -> Unit
            }
            return
        }
        onSalvar(pronta)
        if (!eOutra) {
            fechar {}
            return
        }
        confirmacao = if (pronta.nota == null) "Agendada: ${pronta.nome}" else "Nota lançada: ${pronta.nome}"
        onFormulario(formulario.paraAProxima(periodosDaData))
        tentouGravar = false
        secaoAberta = null
        scope.launch { rolagem.animateScrollTo(0) }
        focoNome.requestFocus()
    }

    // No ano letivo inteiro dá para escolher qualquer dia dos períodos, e o período vai junto com a
    // data; num período, só os dias dele. A final pode cair depois do último período.
    val intervalo = when {
        formulario.tipo == TipoAvaliacao.FINAL -> intervaloDaFinal(periodos)
        escolherPeriodo -> periodos.intervalo()
        else -> periodo?.let { it.dataInicio..it.dataFim }
    }
    val opcoesDePeriodo = remember(periodos, tipoPeriodo) { periodos.map { opcaoDoPeriodo(it.periodo, tipoPeriodo) } }

    CabecalhoDaFolha(
        titulo = titulo,
        subtitulo = listOfNotNull(
            disciplina.nome,
            // A final é do ano inteiro, não de um período
            if (formulario.tipo == TipoAvaliacao.FINAL) "Ano letivo"
            else periodo?.let { nomeDoPeriodo(it.periodo, tipoPeriodo) },
        ).joinToString(" · "),
        confirmacao = confirmacao,
        cor = CoresDisciplina.de(disciplina.cor),
        icone = IconesDisciplina.de(disciplina.icone),
        rotuloDeExcluir = "Excluir avaliação",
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
            exemplos = "Prova 1, trabalho, seminário…",
            textoDoErro = "Dê um nome à avaliação",
            onNome = { onFormulario(formulario.copy(nome = it)) },
            onProximo = {
                // Do nome direto para a nota, a não ser que ela esteja fechada (avaliação no futuro)
                if (formulario.notaBloqueada(hoje)) foco.clearFocus() else focoNota.requestFocus()
            },
        )

        val notaValor = formulario.notaValor
        val maxima = formulario.notaMaximaValor
        val aviso = avisoDaNota(
            formulario = formulario,
            hoje = hoje,
            soma = regra.tipoMedia == TipoMedia.SOMA,
            doPeriodo = periodo?.let { doPeriodo(it, tipoPeriodo) },
        )
        CartaoDaNota(
            nota = formulario.nota,
            maxima = maxima?.let(::formatarNumero) ?: formulario.notaMaxima,
            corDoNumero = when {
                aviso.erro -> MaterialTheme.colorScheme.error
                notaValor != null && maxima != null -> corDaNota(notaValor, maxima, regra, formulario.tipo)
                else -> MaterialTheme.colorScheme.onSurface
            },
            agendada = formulario.agendada,
            bloqueada = formulario.notaBloqueada(hoje),
            status = if (notaValor != null && maxima != null) {
                statusDaNota(notaValor, maxima, regra, formulario.tipo)
            } else {
                null
            },
            aviso = aviso,
            foco = focoNota,
            onNota = { onFormulario(formulario.copy(nota = it)) },
            onConcluir = { foco.clearFocus() },
            // Ao sair do campo, "9.5" vira "9,5", como o app mostra os números
            onFocoPerdido = { onFormulario(formulario.notaArrumada()) },
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            LinhaDaData(
                data = formulario.data,
                resumo = resumoDaData(formulario.data, hoje),
                dias = formulario.diasDoCalendario(intervalo, hoje),
                hoje = hoje,
                aberta = secaoAberta == Secao.DATA,
                onAbrir = { abrir(if (it) Secao.DATA else null) },
                onEscolher = { dia ->
                    onFormulario(formulario.comData(dia, periodosDaData))
                    abrir(null)
                },
                aviso = if (tentouGravar && formulario.data == null) "A avaliação precisa de uma data" else null,
                avisoDoCalendario = if (formulario.agendada) null else "Com nota lançada, a data vai até hoje.",
                atalho = atalhoDaData,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinhaDaDescricao(
                descricao = formulario.descricao,
                aberta = secaoAberta == Secao.DESCRICAO,
                onAbrir = { abrir(if (it) Secao.DESCRICAO else null) },
                onDescricao = { onFormulario(formulario.copy(descricao = it)) },
                convite = "Opcional · os assuntos, o que estudar",
                exemplos = "Capítulos 3 e 4, frações, o que cai na prova…",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val opcoesAbertas = secaoAberta == Secao.OPCOES
            LinhaQueAbre(
                titulo = "Mais opções",
                rotuloDoClique = if (opcoesAbertas) "Fechar mais opções" else "Abrir mais opções",
                onClick = { abrir(if (opcoesAbertas) null else Secao.OPCOES) },
                resumo = formulario.resumoDasOpcoes(comPeso),
                // Aberta, o erro já aparece no campo; fechada, a linha avisa
                aviso = if (opcoesAbertas) null else formulario.avisoDasOpcoes(
                    comPeso = comPeso,
                    avisoDoTipo = impedimentoAtual?.let { resumoDoImpedimento(formulario.tipo, it) },
                ),
                fim = { SetaDeAbrir(aberta = opcoesAbertas) },
            ) { SeloDoIcone(Icons.Outlined.Tune) }
            AnimatedVisibility(visible = opcoesAbertas) {
                MaisOpcoes(
                    tipo = formulario.tipo,
                    indisponiveis = impedimentos.keys - formulario.tipo,
                    // O do escolhido, se ele deixou de caber; senão, o do apagado que foi tocado
                    alertaDoTipo = (formulario.tipo.takeIf { impedimentoAtual != null } ?: tipoTocado)
                        ?.let { tipo -> impedimentos[tipo]?.let { tipo to it } }
                        ?.let { (tipo, motivo) -> textoDoImpedimento(tipo, motivo, periodo?.let { noPeriodo(it, tipoPeriodo) }) },
                    notaMaxima = formulario.notaMaxima,
                    notaMaximaValor = formulario.notaMaximaValor,
                    outraMaxima = outraMaxima,
                    peso = if (comPeso) formulario.pesoValor ?: 1.0 else null,
                    periodoSelecionado = periodos.indexOfFirst { it.id == formulario.periodoId },
                    // A final não tem período: o seletor sai enquanto ela estiver escolhida
                    opcoesDePeriodo = if (escolherPeriodo && formulario.tipo != TipoAvaliacao.FINAL) {
                        opcoesDePeriodo
                    } else {
                        emptyList()
                    },
                    onTipo = {
                        tipoTocado = null
                        onFormulario(formulario.comTipo(it, periodosDaData))
                    },
                    onTipoIndisponivel = { tipoTocado = it },
                    onMaximaPronta = { valor ->
                        outraMaxima = false
                        onFormulario(formulario.copy(notaMaxima = formatarNumero(valor)))
                    },
                    onOutraMaxima = { outraMaxima = true },
                    onNotaMaxima = { onFormulario(formulario.copy(notaMaxima = it)) },
                    onPassoNoPeso = { onFormulario(formulario.comPassoNoPeso(it)) },
                    onPeriodo = { i -> onFormulario(formulario.comPeriodo(periodos[i])) },
                )
            }
        }
    }

    // Fixo embaixo: com o teclado aberto, fica logo acima dele
    val acao = formulario.acao(avaliacao)
    BarraDeGravar(
        acao = AcaoDeGravar(
            texto = acao.texto,
            icone = if (acao == FormularioAvaliacao.Acao.AGENDAR) Icons.Outlined.Event else Icons.Filled.Check,
        ),
        onGravar = { gravar() },
        comOutra = nova,
        onGravarEOutra = { gravar(eOutra = true) },
    )

    if (confirmandoExclusao) {
        AlertDialog(
            onDismissRequest = { confirmandoExclusao = false },
            title = { Text("Excluir avaliação?") },
            text = { Text("\"${avaliacao.nome}\" será apagada, e não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmandoExclusao = false
                    // Exclui só depois de fechar: se a avaliação sumisse da lista antes,
                    // a folha sairia da tela sem a animação
                    fechar(onExcluir)
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmandoExclusao = false }) { Text("Cancelar") }
            }
        )
    }
}

/** As partes do formulário que abrem ali mesmo, uma de cada vez. */
private enum class Secao { DATA, DESCRICAO, OPCOES }

// Quanto o "Nota lançada: Prova 2" fica no cabeçalho depois de "Outra"
private const val DURACAO_DA_CONFIRMACAO = 2500L

/** O que a pílula da nota mostra: "Agendada", a situação perto da mínima, ou nada. */
private sealed interface PilulaDaNota {
    data object Agendada : PilulaDaNota
    data class DaSituacao(val status: StatusDisciplina) : PilulaDaNota
}

/**
 * A nota no meio do formulário: o número grande "de 10", a pílula e a frase do que ela faz na
 * média. O card inteiro é o campo: tocar nele abre o teclado numérico ali mesmo. [bloqueada]
 * (avaliação depois de hoje, sem nota), o toque só vibra, e a frase diz quando a nota abre.
 *
 * As mudanças de estado são animadas (borda, cor do número, pílula e frase), e passar de uma
 * situação para outra digitando (de "Perto da mínima" para "Com folga") dá um tique no dedo.
 */
@Composable
private fun CartaoDaNota(
    nota: String,
    maxima: String,
    corDoNumero: Color,
    agendada: Boolean,
    bloqueada: Boolean,
    status: StatusDisciplina?,
    aviso: AvisoDaNota,
    foco: FocusRequester,
    onNota: (String) -> Unit,
    onConcluir: () -> Unit,
    onFocoPerdido: () -> Unit,
) {
    val cores = MaterialTheme.colorScheme
    val haptico = LocalHapticFeedback.current
    val teclado = LocalSoftwareKeyboardController.current
    var focada by remember { mutableStateOf(false) }

    // A borda conta o estado: azul digitando, vermelha com erro, tracejada sem nota. A cor e a
    // espessura são lidas só no desenho, então a animação não recompõe o card a cada quadro.
    val corDaBorda by animateColorAsState(
        targetValue = when {
            aviso.erro -> cores.error
            focada -> cores.primary
            agendada -> cores.outline
            else -> cores.outlineVariant
        },
        label = "corDaBorda",
    )
    val espessura by animateDpAsState(if (focada || aviso.erro) 2.dp else 1.dp, label = "espessuraDaBorda")
    val corAnimadaDoNumero by animateColorAsState(corDoNumero, label = "corDoNumero")
    // Sem textAlign: o campo já tem o tamanho do número, e numa linha só o campo mede o texto
    // com largura infinita, então centralizar empurrava o número para fora (sumia o "9" de "9,5")
    val estiloDoNumero = MaterialTheme.typography.displayMedium.copy(
        fontWeight = FontWeight.SemiBold,
        color = corAnimadaDoNumero,
    )

    // Um tique quando a situação muda digitando; aparecer ou sumir (nota vazia) não conta
    var situacaoAnterior by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (status != null && situacaoAnterior != null && status != situacaoAnterior) {
            haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        situacaoAnterior = status
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(cores.surfaceContainerLowest)
            .borda({ corDaBorda }, { espessura }, tracejada = agendada && !focada && !aviso.erro)
            .clickable(onClickLabel = if (bloqueada) null else "Lançar nota") {
                if (bloqueada) {
                    haptico.performHapticFeedback(HapticFeedbackType.Reject)
                } else {
                    foco.requestFocus()
                    teclado?.show()
                }
            }
            .padding(horizontal = MARGEM_DA_FOLHA, vertical = Espacos.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Nota",
            style = MaterialTheme.typography.labelLarge,
            color = when {
                aviso.erro -> cores.error
                focada -> cores.primary
                else -> cores.onSurfaceVariant
            },
        )
        Spacer(Modifier.height(Espacos.xs))
        Row {
            BasicTextField(
                value = nota,
                onValueChange = { if (FormularioAvaliacao.aceitaComoNota(it)) onNota(it) },
                enabled = !bloqueada,
                singleLine = true,
                textStyle = estiloDoNumero,
                cursorBrush = SolidColor(if (aviso.erro) cores.error else cores.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onConcluir() }),
                modifier = Modifier
                    .alignByBaseline()
                    // Do tamanho do número numa linha, para o "de 10" ficar colado nele
                    .width(IntrinsicSize.Max)
                    .focusRequester(foco)
                    .onFocusChanged { estado ->
                        if (focada && !estado.isFocused) onFocoPerdido()
                        focada = estado.isFocused
                    }
                    .semantics { contentDescription = "Nota, de 0 a $maxima" },
                decorationBox = { campo ->
                    Box(contentAlignment = Alignment.Center) {
                        // Vazia, o traço segura o lugar do número; digitando, fica só o cursor
                        if (nota.isEmpty() && !focada) {
                            Text("—", style = estiloDoNumero.copy(color = cores.outline))
                        }
                        campo()
                    }
                },
            )
            Spacer(Modifier.width(Espacos.s))
            Text(
                text = "de $maxima",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                color = cores.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Spacer(Modifier.height(Espacos.m))
        val pilula = when {
            agendada -> PilulaDaNota.Agendada
            status != null -> PilulaDaNota.DaSituacao(status)
            else -> null
        }
        // A pílula nova entra crescendo de leve, por cima da que sai
        AnimatedContent(
            targetState = pilula,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() using SizeTransform(clip = false)
            },
            contentAlignment = Alignment.Center,
            label = "pilulaDaNota",
        ) { atual ->
            when (atual) {
                PilulaDaNota.Agendada -> PilulaAgendada()
                is PilulaDaNota.DaSituacao -> Pilula(
                    texto = textoDoStatusDaNota(atual.status),
                    cor = corDoStatus(atual.status),
                )
                null -> Unit
            }
        }
        Spacer(Modifier.height(6.dp))
        AnimatedContent(
            targetState = aviso,
            transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(clip = false) },
            label = "avisoDaNota",
        ) { atual ->
            Text(
                text = atual.texto,
                style = MaterialTheme.typography.bodySmall,
                color = if (atual.erro) cores.error else cores.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * A borda do card da nota, por cima do conteúdo; [tracejada] quando a avaliação está sem nota. A
 * [cor] e a [espessura] vêm em funções para serem lidas no desenho: animando, só redesenha.
 */
private fun Modifier.borda(cor: () -> Color, espessura: () -> Dp, tracejada: Boolean): Modifier = drawWithCache {
    val tracos = if (tracejada) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null
    onDrawWithContent {
        drawContent()
        // O traço fica todo para dentro, com o raio do card (shapes.medium)
        val largura = espessura().toPx()
        drawRoundRect(
            color = cor(),
            topLeft = Offset(largura / 2, largura / 2),
            size = Size(size.width - largura, size.height - largura),
            cornerRadius = CornerRadius(16.dp.toPx() - largura / 2),
            style = Stroke(width = largura, pathEffect = tracos),
        )
    }
}

/**
 * O que quase sempre fica como está: o tipo, quanto a avaliação vale (10, 5, 100 ou outro valor),
 * o peso, com − e + (só com [peso], na média ponderada) e o período (só com [opcoesDePeriodo], no
 * ano letivo inteiro). O tipo e o período usam o mesmo seletor do topo do app. Os tipos
 * [indisponiveis] ficam apagados, e tocar num deles chama [onTipoIndisponivel]; o [alertaDoTipo]
 * vem embaixo do seletor.
 */
@Composable
private fun MaisOpcoes(
    tipo: TipoAvaliacao,
    indisponiveis: Set<TipoAvaliacao>,
    alertaDoTipo: String?,
    notaMaxima: String,
    notaMaximaValor: Double?,
    outraMaxima: Boolean,
    peso: Double?,
    periodoSelecionado: Int,
    opcoesDePeriodo: List<OpcaoDoSeletor>,
    onTipo: (TipoAvaliacao) -> Unit,
    onTipoIndisponivel: (TipoAvaliacao) -> Unit,
    onMaximaPronta: (Double) -> Unit,
    onOutraMaxima: () -> Unit,
    onNotaMaxima: (String) -> Unit,
    onPassoNoPeso: (Int) -> Unit,
    onPeriodo: (Int) -> Unit,
) {
    val haptico = LocalHapticFeedback.current
    val opcoesDeTipo = remember(indisponiveis) {
        TipoAvaliacao.entries.map { OpcaoDoSeletor(it.displayname, habilitada = it !in indisponiveis) }
    }
    val focoOutra = remember { FocusRequester() }
    // Tocar em "Outro" leva o cursor para o campo, que só existe depois de aparecer
    var pedidosDeFoco by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.padding(start = Espacos.l, end = Espacos.l, top = Espacos.xs, bottom = Espacos.l),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Espacos.s)) {
            Rotulo("Tipo")
            SeletorEmPilula(
                opcoes = opcoesDeTipo,
                selecionada = tipo.ordinal,
                onSelecionar = { onTipo(TipoAvaliacao.entries[it]) },
                papel = Role.RadioButton,
                onTocarIndisponivel = { onTipoIndisponivel(TipoAvaliacao.entries[it]) },
            )
            alertaDoTipo?.let { texto ->
                Text(
                    text = texto,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    // O leitor de tela fala o motivo assim que ele aparece
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Espacos.s)) {
            Rotulo("Vale quanto")
            Row(horizontalArrangement = Arrangement.spacedBy(Espacos.s)) {
                NOTAS_MAXIMAS_COMUNS.forEach { valor ->
                    ChipDeValor(
                        texto = formatarNumero(valor),
                        escolhido = !outraMaxima && notaMaximaValor == valor,
                        onClick = {
                            haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onMaximaPronta(valor)
                        },
                    )
                }
                ChipDeValor(
                    texto = "Outro",
                    escolhido = outraMaxima,
                    onClick = {
                        haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onOutraMaxima()
                        pedidosDeFoco++
                    },
                )
            }
            AnimatedVisibility(visible = outraMaxima) {
                LaunchedEffect(pedidosDeFoco) {
                    if (pedidosDeFoco > 0) focoOutra.requestFocus()
                }
                // O valor que estava já vem selecionado: digitar troca ele de uma vez
                var campo by remember { mutableStateOf(TextFieldValue(notaMaxima, TextRange(0, notaMaxima.length))) }
                OutlinedTextField(
                    value = campo,
                    onValueChange = { novo ->
                        if (FormularioAvaliacao.aceitaComoNota(novo.text)) {
                            campo = novo
                            onNotaMaxima(novo.text)
                        }
                    },
                    label = { Text("Nota máxima") },
                    isError = notaMaximaValor == null,
                    supportingText = if (notaMaximaValor == null) {
                        { Text("Use um número maior que zero") }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Espacos.xs)
                        .focusRequester(focoOutra),
                )
            }
        }

        if (peso != null) {
            SeletorDePeso(peso = peso, onPasso = onPassoNoPeso)
        }

        if (opcoesDePeriodo.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Espacos.s)) {
                Rotulo("Período")
                SeletorEmPilula(
                    opcoes = opcoesDePeriodo,
                    selecionada = periodoSelecionado,
                    onSelecionar = onPeriodo,
                    papel = Role.RadioButton,
                )
            }
        }
    }
}

@Composable
private fun ChipDeValor(texto: String, escolhido: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = escolhido,
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = if (escolhido) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else null,
    )
}

/** "Peso" com − e + dos lados do número, como nas faltas, em passos de meio. */
@Composable
private fun SeletorDePeso(peso: Double, onPasso: (Int) -> Unit) {
    val haptico = LocalHapticFeedback.current
    fun passo(sentido: Int) {
        haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onPasso(sentido)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text = "Peso", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "Conta na média ponderada",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalIconButton(onClick = { passo(-1) }, enabled = peso > FAIXA_DO_PESO.start) {
            Icon(Icons.Filled.Remove, contentDescription = "Menos peso")
        }
        Text(
            text = formatarNumero(peso),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            // O leitor de tela anuncia o peso novo a cada toque
            modifier = Modifier
                .width(56.dp)
                .semantics { contentDescription = "Peso ${formatarNumero(peso)}" },
        )
        FilledTonalIconButton(onClick = { passo(1) }, enabled = peso < FAIXA_DO_PESO.endInclusive) {
            Icon(Icons.Filled.Add, contentDescription = "Mais peso")
        }
    }
}

internal val FORMATO_DATA_COMPLETA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
