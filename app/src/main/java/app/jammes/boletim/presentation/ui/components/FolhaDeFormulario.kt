package app.jammes.boletim.presentation.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.jammes.boletim.presentation.ui.anoletivo.LinhaQueAbre
import app.jammes.boletim.presentation.ui.anoletivo.SetaDeAbrir
import app.jammes.boletim.presentation.ui.theme.Espacos
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.roundToInt

/*
 * As peças dos formulários que abrem numa folha por baixo (ModalBottomSheet): o cabeçalho com o selo, o
 * campo do nome, a data com o calendário no lugar, a descrição e o botão de gravar, fixo embaixo. O
 * formulário da avaliação e o da atividade são feitos com elas, para os dois terem o mesmo jeito.
 */

/** Os cantos de cima da folha dos formulários. */
internal val FORMA_DA_FOLHA = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

/** A margem dos lados da folha, a mesma dos outros formulários do app. */
internal val MARGEM_DA_FOLHA = 20.dp

/**
 * Fecha a folha com a animação e só então avisa [onDismiss], que tira a folha da composição. O `depois`
 * roda antes do aviso: excluir, por exemplo, espera a folha descer, porque se o item sumisse da lista
 * antes, a folha sairia da tela sem a animação.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberFecharFolha(estado: SheetState, onDismiss: () -> Unit): (depois: () -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    val avisar by rememberUpdatedState(onDismiss)
    return remember(estado, scope) {
        { depois ->
            scope.launch { estado.hide() }.invokeOnCompletion {
                if (!estado.isVisible) {
                    depois()
                    avisar()
                }
            }
        }
    }
}

/**
 * O selo, o título e o [subtitulo] ("Português · 4º Bimestre"), com excluir (só com [onExcluir]) e
 * fechar. A [confirmacao], quando há, toma o lugar do subtítulo por um instante.
 */
@Composable
internal fun CabecalhoDaFolha(
    titulo: String,
    subtitulo: String,
    cor: Color,
    icone: ImageVector,
    onFechar: () -> Unit,
    confirmacao: String? = null,
    rotuloDeExcluir: String = "Excluir",
    onExcluir: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = MARGEM_DA_FOLHA, end = Espacos.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeloDisciplina(cor = cor, icone = icone, tamanho = 40.dp)
        Spacer(Modifier.width(Espacos.m))
        Column(Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            AnimatedContent(
                targetState = confirmacao,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "subtitulo",
            ) { mensagem ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (mensagem != null) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(Espacos.xs))
                    }
                    Text(
                        text = mensagem ?: subtitulo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (mensagem != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (onExcluir != null) {
            IconButton(onClick = onExcluir) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = rotuloDeExcluir,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
        IconButton(onClick = onFechar) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Fechar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * O nome, o primeiro campo dos formulários. [exemplos] aparecem vazio; [textoDoErro], embaixo, quando
 * ele fica vazio depois de tentar gravar. O Próximo do teclado chama [onProximo].
 */
@Composable
internal fun CampoDoNome(
    nome: String,
    erro: Boolean,
    foco: FocusRequester,
    exemplos: String,
    textoDoErro: String,
    onNome: (String) -> Unit,
    onProximo: () -> Unit,
) {
    OutlinedTextField(
        value = nome,
        onValueChange = onNome,
        label = { Text("Nome") },
        placeholder = { Text(exemplos) },
        isError = erro,
        supportingText = if (erro) {
            { Text(textoDoErro) }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { onProximo() }),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(foco),
    )
}

/**
 * A linha embaixo do cabeçalho fixo, que só aparece com os campos rolados por baixo dele. Só a camada
 * muda de transparência: rolar não recompõe nada.
 */
@Composable
internal fun DivisoriaDoCabecalho(rolagem: ScrollState) {
    HorizontalDivider(
        modifier = Modifier.graphicsLayer { alpha = if (rolagem.value > 0) 1f else 0f },
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/**
 * Uma seção que abre embaixo dos campos (a data, a descrição) cresce: a rolagem vai junto até o fim,
 * senão o que acabou de abrir ficaria escondido atrás do botão de gravar.
 */
@Composable
internal fun AcompanharAoAbrir(rolagem: ScrollState, secaoAberta: Any?) {
    LaunchedEffect(secaoAberta) {
        if (secaoAberta != null) {
            withTimeoutOrNull(DURACAO_PARA_ACOMPANHAR) {
                snapshotFlow { rolagem.maxValue }.collect { rolagem.scrollTo(it) }
            }
        }
    }
}

// Um pouco mais que a animação de abrir uma seção (expandVertically, com mola)
private const val DURACAO_PARA_ACOMPANHAR = 600L

/** O ícone de uma linha num quadrado tingido, como o selo das disciplinas. */
@Composable
internal fun SeloDoIcone(icone: ImageVector) {
    SeloDisciplina(cor = MaterialTheme.colorScheme.primary, icone = icone, tamanho = 36.dp)
}

/** O nome de um grupo de opções, em cima dele. */
@Composable
internal fun Rotulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Um dia que a linha da data oferece num toque, embaixo dela: no agendar, a próxima aula da matéria. */
@Immutable
data class AtalhoDaData(val rotulo: String, val data: LocalDate)

/**
 * A data numa linha que abre o calendário ali mesmo, embaixo dela: um toque no dia já escolhe. Só os
 * [dias] que cabem ficam ativos. [resumo] é como a data aparece na linha ("Amanhã · qui, 3 dez");
 * [aviso], o erro dela (sem data, depois de tentar gravar); [avisoDoCalendario], um limite que não é
 * óbvio, em cima do calendário. O [atalho], quando o dia dele cabe, fica num chip embaixo da linha,
 * marcado enquanto é a data escolhida.
 */
@Composable
internal fun ColumnScope.LinhaDaData(
    data: LocalDate?,
    resumo: String,
    dias: DiasDoCalendario,
    hoje: LocalDate,
    aberta: Boolean,
    onAbrir: (Boolean) -> Unit,
    onEscolher: (LocalDate) -> Unit,
    aviso: String? = null,
    avisoDoCalendario: String? = null,
    atalho: AtalhoDaData? = null,
) {
    LinhaQueAbre(
        titulo = "Data",
        rotuloDoClique = if (aberta) "Fechar o calendário" else "Escolher a data",
        onClick = { onAbrir(!aberta) },
        resumo = resumo,
        aviso = aviso,
        fim = { SetaDeAbrir(aberta = aberta) },
    ) { SeloDoIcone(Icons.Outlined.CalendarMonth) }
    if (atalho != null && atalho.data in dias) {
        val escolhido = data == atalho.data
        FilterChip(
            selected = escolhido,
            onClick = { onEscolher(atalho.data) },
            label = { Text(atalho.rotulo) },
            leadingIcon = {
                Icon(
                    imageVector = if (escolhido) Icons.Filled.Check else Icons.Outlined.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
            // Alinhado com o texto da linha, depois do selo; embaixo, o mesmo vão que fica em cima
            modifier = Modifier.padding(start = INICIO_DO_TEXTO_DA_LINHA, end = Espacos.l, bottom = Espacos.m),
        )
    }
    AnimatedVisibility(visible = aberta) {
        CalendarioNoLugar(data = data, dias = dias, hoje = hoje, aviso = avisoDoCalendario, onEscolher = onEscolher)
    }
}

// Onde começa o texto de uma linha dos formulários: a margem, o selo (SeloDoIcone) e o vão depois dele
private val INICIO_DO_TEXTO_DA_LINHA = Espacos.l + 36.dp + Espacos.m

/**
 * A descrição, opcional, numa linha que abre o campo ali mesmo, já com o cursor nele. Fechada, a linha
 * mostra o começo do texto, ou o [convite] enquanto ele está vazio; [exemplos] aparecem no campo vazio.
 */
@Composable
internal fun ColumnScope.LinhaDaDescricao(
    descricao: String,
    aberta: Boolean,
    onAbrir: (Boolean) -> Unit,
    onDescricao: (String) -> Unit,
    convite: String,
    exemplos: String,
) {
    LinhaQueAbre(
        titulo = "Descrição",
        rotuloDoClique = if (aberta) "Fechar a descrição" else "Escrever a descrição",
        onClick = { onAbrir(!aberta) },
        resumo = resumoDaDescricao(descricao) ?: convite,
        fim = { SetaDeAbrir(aberta = aberta) },
    ) { SeloDoIcone(Icons.AutoMirrored.Outlined.Notes) }
    AnimatedVisibility(visible = aberta) {
        val foco = remember { FocusRequester() }
        LaunchedEffect(Unit) { foco.requestFocus() }
        OutlinedTextField(
            value = descricao,
            onValueChange = { if (it.length <= LIMITE_DA_DESCRICAO) onDescricao(it) },
            placeholder = { Text(exemplos) },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            // Perto do limite, a contagem avisa antes de o texto parar de entrar
            supportingText = if (descricao.length > LIMITE_DA_DESCRICAO - 50) {
                { Text("${descricao.length}/$LIMITE_DA_DESCRICAO") }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Espacos.l, end = Espacos.l, bottom = Espacos.l)
                .focusRequester(foco),
        )
    }
}

/** Até onde a descrição vai: os assuntos de uma prova cabem com folga. */
internal const val LIMITE_DA_DESCRICAO = 500

/**
 * A descrição na linha fechada: a primeira linha do texto, cortada com reticências se for longa. null
 * quando não tem nada escrito.
 */
internal fun resumoDaDescricao(descricao: String): String? {
    val primeira = descricao.trim().lineSequence().firstOrNull()?.trim().orEmpty()
    if (primeira.isEmpty()) return null
    val cortada = primeira.length > TAMANHO_DO_RESUMO || descricao.trim().contains('\n')
    return if (cortada) primeira.take(TAMANHO_DO_RESUMO).trimEnd() + "…" else primeira
}

private const val TAMANHO_DO_RESUMO = 60

/** O que o botão de gravar diz, e o ícone que vai com o texto. */
internal data class AcaoDeGravar(val texto: String, val icone: ImageVector = Icons.Filled.Check)

/**
 * O botão de gravar, fixo embaixo, que diz o que vai acontecer ("Agendar avaliação", "Lançar nota"); a
 * troca de um para o outro desliza, para ser notada. Com [comOutra] (um item novo), "Outra" ao lado
 * grava e já recomeça o formulário para o próximo.
 */
@Composable
internal fun BarraDeGravar(
    acao: AcaoDeGravar,
    onGravar: () -> Unit,
    comOutra: Boolean = false,
    onGravarEOutra: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MARGEM_DA_FOLHA, vertical = Espacos.l),
        horizontalArrangement = Arrangement.spacedBy(Espacos.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onGravar,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
        ) {
            AnimatedContent(
                targetState = acao,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut()) using SizeTransform(clip = false)
                },
                label = "acaoDoBotao",
            ) { atual ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(atual.texto, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(Espacos.s))
                    Icon(imageVector = atual.icone, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
        }
        if (comOutra) {
            OutlinedButton(onClick = onGravarEOutra, modifier = Modifier.height(56.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Espacos.xs))
                Text(
                    text = "Outra",
                    style = MaterialTheme.typography.titleMedium,
                    // "Outra" sozinho não diz que também grava
                    modifier = Modifier.semantics { contentDescription = "Gravar e lançar outra" },
                )
            }
        }
    }
}

// O calendário no lugar --------------------------------------------------------------------------

/**
 * Os dias do [inicio] ao [fim], os dois inclusive; um lado null não tem limite. Pode não caber
 * nenhum (início depois do fim): um período que ainda não começou, com a nota já digitada.
 */
data class DiasDoCalendario(val inicio: LocalDate?, val fim: LocalDate?) {

    val vazio: Boolean
        get() = inicio != null && fim != null && inicio > fim

    operator fun contains(dia: LocalDate): Boolean =
        (inicio == null || dia >= inicio) && (fim == null || dia <= fim)

    /** O dia mais perto de [dia] entre os que cabem; sem nenhum, o próprio [dia]. */
    fun maisPerto(dia: LocalDate): LocalDate = when {
        vazio -> dia
        inicio != null && dia < inicio -> inicio
        fim != null && dia > fim -> fim
        else -> dia
    }

    companion object {
        /** Os dias do [intervalo]; sem ele, qualquer dia. */
        fun de(intervalo: ClosedRange<LocalDate>?) = DiasDoCalendario(intervalo?.start, intervalo?.endInclusive)
    }
}

/**
 * O calendário dentro do card, sem cabeçalho nem botões: um toque no dia já escolhe. Só os [dias]
 * que podem ser escolhidos ficam ativos. Abre no mês da data (sem ela, no de hoje), puxado para
 * dentro dos dias que podem. O [aviso], quando há, explica um limite que não é óbvio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarioNoLugar(
    data: LocalDate?,
    dias: DiasDoCalendario,
    hoje: LocalDate,
    aviso: String?,
    onEscolher: (LocalDate) -> Unit,
) {
    val escolher by rememberUpdatedState(onEscolher)
    val mostrado = dias.maisPerto(data ?: hoje)
    // O DatePicker exige que a data marcada e o mês mostrado caibam nos anos dele
    val anos = listOfNotNull(dias.inicio?.year, dias.fim?.year, mostrado.year, data?.year)
    val calendario = rememberDatePickerState(
        initialSelectedDateMillis = data?.paraMillisUtc(),
        initialDisplayedMonthMillis = mostrado.paraMillisUtc(),
        yearRange = anos.min()..anos.max(),
        selectableDates = DiasQuePodem(dias),
    )
    // O primeiro valor é o dia que já estava marcado; os seguintes são toques
    LaunchedEffect(calendario) {
        snapshotFlow { calendario.selectedDateMillis }
            .drop(1)
            .filterNotNull()
            .collect { escolher(millisUtcParaData(it)) }
    }

    Column(Modifier.fillMaxWidth()) {
        if (aviso != null) {
            Text(
                text = aviso,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Espacos.l),
            )
        }
        DatePicker(
            state = calendario,
            title = null,
            headline = null,
            showModeToggle = false,
            // O fundo é o do card
            colors = DatePickerDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.encolherParaCaber(LARGURA_DO_CALENDARIO),
        )
    }
}

// O DatePicker não fica mais estreito que isso (DatePickerModalTokens.ContainerWidth)
private val LARGURA_DO_CALENDARIO = 360.dp

/**
 * Mede o conteúdo com pelo menos [minimo] de largura e, se não houver tanto espaço (tela
 * estreita), encolhe tudo por igual para caber, em vez de cortar as pontas.
 */
private fun Modifier.encolherParaCaber(minimo: Dp): Modifier = layout { medivel, restricoes ->
    val largura = minimo.roundToPx()
    if (restricoes.maxWidth >= largura) {
        val conteudo = medivel.measure(restricoes)
        layout(conteudo.width, conteudo.height) { conteudo.place(0, 0) }
    } else {
        val escala = restricoes.maxWidth.toFloat() / largura
        val conteudo = medivel.measure(restricoes.copy(minWidth = largura, maxWidth = largura))
        layout(restricoes.maxWidth, (conteudo.height * escala).roundToInt()) {
            conteudo.placeWithLayer(0, 0) {
                scaleX = escala
                scaleY = escala
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

/** O calendário só deixa tocar nos dias que cabem em [dias]. */
@OptIn(ExperimentalMaterial3Api::class)
private class DiasQuePodem(private val dias: DiasDoCalendario) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean = millisUtcParaData(utcTimeMillis) in dias

    override fun isSelectableYear(year: Int): Boolean =
        (dias.inicio == null || year >= dias.inicio.year) && (dias.fim == null || year <= dias.fim.year)
}

// O DatePicker trabalha com a meia-noite UTC do dia escolhido, em milissegundos
internal fun LocalDate.paraMillisUtc(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun millisUtcParaData(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
