package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.SituacaoNaAgenda
import app.jammes.boletim.domain.model.TipoPeriodo
import app.jammes.boletim.domain.model.situacao
import app.jammes.boletim.domain.usecase.statusDaMedia
import app.jammes.boletim.presentation.ui.anoletivo.MESES
import app.jammes.boletim.presentation.ui.boletim.corDoStatus
import app.jammes.boletim.presentation.ui.boletim.formatarMedia
import app.jammes.boletim.presentation.ui.components.BarraDaMedia
import app.jammes.boletim.presentation.ui.components.GrupoEmCartao
import app.jammes.boletim.presentation.ui.components.Pilula
import app.jammes.boletim.presentation.ui.components.SeloDisciplina
import app.jammes.boletim.presentation.ui.disciplina.NotaLancada
import app.jammes.boletim.presentation.ui.disciplina.doPeriodo
import app.jammes.boletim.presentation.ui.disciplina.quantoFalta
import app.jammes.boletim.presentation.ui.theme.BoletimTheme
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.time.LocalDate
import java.time.YearMonth

// As peças das três visões da agenda: os itens (numa linha ou num card), as marcas dos dias, o filtro
// da matéria e a navegação entre os dias, as semanas e os meses.

private val ItemDaAgenda.cor: Color
    get() = CoresDisciplina.de(disciplina.cor)

/**
 * Um item numa linha: o selo e a matéria em cima, lado a lado, e o nome embaixo, em até duas linhas, com
 * a largura toda; no fim, a nota, "Sem nota" ou o botão de feita da atividade. A agendada não leva marca: na agenda, quase tudo está agendado, e o
 * espaço fica para o nome. [inicio] vem antes do selo (a data, nas listas de vários dias). Sem
 * [onClick] (a disciplina foi finalizada), a linha é só para ler.
 */
@Composable
internal fun LinhaDoItem(
    item: ItemDaAgenda,
    hoje: LocalDate,
    onClick: (() -> Unit)?,
    onMarcarFeita: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    inicio: (@Composable () -> Unit)? = null,
) {
    val situacao = item.situacao(hoje)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClickLabel = rotuloDeAbrir(item), onClick = onClick) else Modifier)
            // A altura do botão de feita: as linhas com e sem ele ficam iguais
            .heightIn(min = ALTURA_DA_LINHA)
            .padding(start = Espacos.m, end = Espacos.xs, top = Espacos.s, bottom = Espacos.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (inicio != null) {
            // A data no alto, na altura da matéria: o dia da semana ao lado dela, o número ao lado do nome
            Box(Modifier.align(Alignment.Top)) { inicio() }
            Spacer(Modifier.width(Espacos.s))
        }
        MateriaENome(
            materia = detalheDoItem(item),
            item = item,
            situacao = situacao,
            tamanhoDoSelo = 24.dp,
            estiloDaMateria = MaterialTheme.typography.labelMedium,
            estiloDoNome = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f),
        )
        if (temMarca(item, situacao)) {
            Spacer(Modifier.width(Espacos.s))
            Box(Modifier.padding(end = Espacos.s), contentAlignment = Alignment.Center) {
                SituacaoNaLinha(item, situacao, onMarcarFeita)
            }
        }
    }
}

private val ALTURA_DA_LINHA = 64.dp

/** Se o item leva marca no fim: tudo, menos a avaliação agendada. */
private fun temMarca(item: ItemDaAgenda, situacao: SituacaoNaAgenda): Boolean =
    item is ItemDaAgenda.Atividade || situacao != SituacaoNaAgenda.AGENDADA

/** A marca no fim da linha, curta: a nota, "Sem nota" ou o botão de feita. */
@Composable
private fun SituacaoNaLinha(item: ItemDaAgenda, situacao: SituacaoNaAgenda, onMarcarFeita: ((Boolean) -> Unit)?) {
    when (item) {
        is ItemDaAgenda.Avaliacao -> when (situacao) {
            SituacaoNaAgenda.COM_NOTA -> NotaLancada(nota = item.avaliacao.nota ?: 0.0, avaliacao = item.avaliacao, regra = item.regra)
            SituacaoNaAgenda.SEM_NOTA -> Text(
                text = "Sem nota",
                style = MaterialTheme.typography.labelMedium,
                color = BoletimTheme.coresExtras.atencao,
            )
            else -> Unit
        }
        is ItemDaAgenda.Atividade -> BotaoDeFeita(situacao, onMarcarFeita)
    }
}

/**
 * Itens de vários dias num card só, com a data na coluna da esquerda, como no rascunho: ela aparece no
 * primeiro item de cada dia, e os outros do mesmo dia ficam embaixo dela. A data que não é do [mes] da
 * tela leva o mês junto.
 */
@Composable
internal fun ListaPorData(
    itens: List<ItemDaAgenda>,
    hoje: LocalDate,
    mes: YearMonth,
    acoes: AcoesDosItens,
    modifier: Modifier = Modifier,
) {
    val linhas = itens.mapIndexed { i, item -> item to (i == 0 || itens[i - 1].data != item.data) }
    GrupoEmCartao(
        titulo = null,
        itens = linhas,
        modifier = modifier,
        // Entre itens do mesmo dia, a coluna da data fica livre da linha, que começa no selo da matéria;
        // um dia novo é separado por uma linha inteira, como nos outros grupos
        recuoDaDivisoria = { (_, abreODia) -> if (abreODia) Espacos.l else Espacos.m + LARGURA_DA_DATA + Espacos.s },
    ) { (item, abreODia) ->
        LinhaDoItem(
            item = item,
            hoje = hoje,
            onClick = acoes.aoTocar(item),
            onMarcarFeita = acoes.aoMarcar(item),
            inicio = {
                DataNaColuna(
                    dia = item.data.takeIf { abreODia },
                    hoje = hoje,
                    comMes = YearMonth.from(item.data) != mes,
                )
            },
        )
    }
}

/**
 * A data na coluna da esquerda: o dia da semana pequeno em cima e o número embaixo, em azul quando é
 * hoje. Sem [dia], a coluna fica vazia, e o item se alinha com os de cima, que são do mesmo dia.
 */
@Composable
private fun DataNaColuna(dia: LocalDate?, hoje: LocalDate, comMes: Boolean) {
    Column(Modifier.width(LARGURA_DA_DATA), horizontalAlignment = Alignment.CenterHorizontally) {
        if (dia == null) return@Column
        val cores = MaterialTheme.colorScheme
        Text(
            text = diaDaSemanaCurto(dia).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (dia == hoje) cores.primary else cores.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = dia.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (dia == hoje) cores.primary else cores.onSurface,
            maxLines = 1,
        )
        if (comMes) {
            Text(
                text = MESES[dia.monthValue - 1],
                style = MaterialTheme.typography.labelSmall,
                color = cores.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

private val LARGURA_DA_DATA = 36.dp

/**
 * Um item num card: o que a visão do dia mostra. Os dois trazem a descrição (os assuntos da prova, as
 * páginas da atividade); a avaliação, também a média da disciplina no período dela contra a mínima,
 * para ver antes da prova quanto ela precisa, e a atividade, o botão de feita.
 */
@Composable
internal fun CartaoDoItem(
    item: ItemDaAgenda,
    tipoPeriodo: TipoPeriodo,
    hoje: LocalDate,
    onClick: (() -> Unit)?,
    onMarcarFeita: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val situacao = item.situacao(hoje)
    val cor = item.cor
    val conteudo: @Composable () -> Unit = {
        Column(Modifier.padding(Espacos.l), verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MateriaENome(
                    materia = listOfNotNull(
                        item.disciplina.nome,
                        if (item is ItemDaAgenda.Atividade) "Atividade" else item.disciplina.professor?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    item = item,
                    situacao = situacao,
                    tamanhoDoSelo = 28.dp,
                    estiloDaMateria = MaterialTheme.typography.labelLarge,
                    estiloDoNome = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                if (temMarca(item, situacao)) {
                    Spacer(Modifier.width(Espacos.s))
                    SituacaoNoCartao(item, situacao, onMarcarFeita)
                }
            }
            // Os assuntos, as páginas: em cinza, como a matéria, para o nome continuar sendo o que se lê primeiro
            item.descricao?.let { descricao ->
                Text(
                    text = descricao,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item is ItemDaAgenda.Avaliacao) MediaDoPeriodo(item, tipoPeriodo)
        }
    }
    val cores = CardDefaults.cardColors(
        // Levemente tingido com a cor da matéria, como a capa da disciplina no detalhe
        containerColor = cor.copy(alpha = 0.06f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest),
    )
    val borda = BorderStroke(1.dp, cor.copy(alpha = 0.3f))
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), colors = cores, border = borda) { conteudo() }
    } else {
        Card(modifier = modifier.fillMaxWidth(), colors = cores, border = borda) { conteudo() }
    }
}

/** A marca no canto do card: a nota com "de 10", a pílula da sem nota ou o botão de feita. */
@Composable
private fun SituacaoNoCartao(item: ItemDaAgenda, situacao: SituacaoNaAgenda, onMarcarFeita: ((Boolean) -> Unit)?) {
    when (item) {
        is ItemDaAgenda.Avaliacao -> when (situacao) {
            SituacaoNaAgenda.COM_NOTA -> NotaLancada(nota = item.avaliacao.nota ?: 0.0, avaliacao = item.avaliacao, regra = item.regra)
            SituacaoNaAgenda.SEM_NOTA -> Pilula(texto = "Sem nota", cor = BoletimTheme.coresExtras.atencao)
            else -> Unit
        }
        is ItemDaAgenda.Atividade -> BotaoDeFeita(situacao, onMarcarFeita)
    }
}

/**
 * A média da disciplina no período da avaliação (na final, a do ano), a barra até 10 com a mínima
 * marcada e quanto falta para chegar nela. Sem nota no período ainda, não aparece.
 */
@Composable
private fun MediaDoPeriodo(item: ItemDaAgenda.Avaliacao, tipoPeriodo: TipoPeriodo) {
    val media = item.media ?: return
    val minima = item.regra.mediaMinima
    val cor = corDoStatus(statusDaMedia(media, item.regra))
    Column(verticalArrangement = Arrangement.spacedBy(Espacos.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Média ${item.periodo?.let { doPeriodo(it, tipoPeriodo) } ?: "do ano letivo"}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatarMedia(media),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = cor,
            )
        }
        BarraDaMedia(media = media, mediaMinima = minima, cor = cor)
        quantoFalta(media, minima)?.let { falta ->
            Text(
                text = "$falta para ${formatarMedia(minima)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * O selo e a [materia] lado a lado, em cima ("Matemática", "Português · Atividade"), e o nome do item
 * embaixo, com a largura toda, também a de baixo do selo, em até duas linhas. O nome da atividade feita
 * sai riscado e apagado, como numa lista de tarefas.
 */
@Composable
private fun MateriaENome(
    materia: String,
    item: ItemDaAgenda,
    situacao: SituacaoNaAgenda,
    tamanhoDoSelo: Dp,
    estiloDaMateria: TextStyle,
    estiloDoNome: TextStyle,
    modifier: Modifier = Modifier,
) {
    val feita = situacao == SituacaoNaAgenda.FEITA
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Espacos.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SeloDisciplina(cor = item.cor, icone = IconesDisciplina.de(item.disciplina.icone), tamanho = tamanhoDoSelo)
            Spacer(Modifier.width(Espacos.s))
            Text(
                text = materia,
                style = estiloDaMateria,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = item.nome,
            style = estiloDoNome,
            color = if (feita) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (feita) TextDecoration.LineThrough else null,
            maxLines = LINHAS_DO_NOME,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val LINHAS_DO_NOME = 2

/**
 * O círculo de marcar a atividade como feita: cheio e verde quando feita, vermelho quando o dia passou
 * sem ela. Sem [onMarcar] (a disciplina foi finalizada), só mostra.
 */
@Composable
private fun BotaoDeFeita(situacao: SituacaoNaAgenda, onMarcar: ((Boolean) -> Unit)?) {
    val haptico = LocalHapticFeedback.current
    val feita = situacao == SituacaoNaAgenda.FEITA
    IconToggleButton(
        checked = feita,
        onCheckedChange = { marcada ->
            haptico.performHapticFeedback(if (marcada) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick)
            onMarcar?.invoke(marcada)
        },
        enabled = onMarcar != null,
    ) {
        Icon(
            imageVector = if (feita) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
            contentDescription = "Feita",
            tint = when (situacao) {
                SituacaoNaAgenda.FEITA -> BoletimTheme.coresExtras.sucesso
                SituacaoNaAgenda.ATRASADA -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** O que o leitor de tela diz que o toque no item faz. */
private fun rotuloDeAbrir(item: ItemDaAgenda): String =
    if (item is ItemDaAgenda.Avaliacao) "Abrir a avaliação" else "Abrir a atividade"

/**
 * As marcas de um dia na grade: um ponto cheio por avaliação e um anel por atividade, na cor da
 * matéria, até [MAXIMO_DE_MARCAS]. Com [cor], todas nela (no dia escolhido, em cima do azul).
 */
@Composable
internal fun MarcasDoDia(itens: List<ItemDaAgenda>, modifier: Modifier = Modifier, cor: Color? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        itens.take(MAXIMO_DE_MARCAS).forEach { item ->
            val corDaMarca = cor ?: item.cor
            val marca = Modifier
                .size(TAMANHO_DA_MARCA)
                .clip(CircleShape)
            if (item is ItemDaAgenda.Avaliacao) {
                Box(marca.background(corDaMarca))
            } else {
                Box(marca.border(1.5.dp, corDaMarca, CircleShape))
            }
        }
    }
}

internal val TAMANHO_DA_MARCA = 6.dp
private const val MAXIMO_DE_MARCAS = 3

/** "Só Matemática", em cima da visão filtrada pela aba, com o caminho de volta para todas. */
@Composable
internal fun FiltroDaMateria(disciplina: DisciplinaDomain, onVerTodas: () -> Unit, modifier: Modifier = Modifier) {
    val cor = CoresDisciplina.de(disciplina.cor)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(cor.copy(alpha = 0.10f))
            .padding(start = Espacos.m, end = Espacos.xs, top = Espacos.xs, bottom = Espacos.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeloDisciplina(cor = cor, icone = IconesDisciplina.de(disciplina.icone), tamanho = 28.dp)
        Spacer(Modifier.width(Espacos.s))
        Text(
            text = "Só ${disciplina.nome}",
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onVerTodas) { Text("Ver todas") }
    }
}

/**
 * O alto de cada visão: o filtro da aba, quando há, em cima da [navegacao]. Os dois são um item só da
 * lista: o filtro que aparece cresce no lugar, em vez de entrar acima do topo e ficar cortado.
 */
@Composable
internal fun TopoDaVisao(
    filtro: DisciplinaDomain?,
    onVerTodas: () -> Unit,
    modifier: Modifier = Modifier,
    navegacao: @Composable () -> Unit,
) {
    Column(modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
        if (filtro != null) FiltroDaMateria(filtro, onVerTodas)
        navegacao()
    }
}

/** As setas da navegação para o intervalo anterior e o próximo, com o que o leitor de tela diz de cada uma. */
internal class SetasDoIntervalo(
    val rotuloDoAnterior: String,
    val rotuloDoProximo: String,
    val onAnterior: () -> Unit,
    val onProximo: () -> Unit,
)

/**
 * O alto de cada visão: o [titulo] (o mês ou a semana) e o período embaixo, no [subtitulo], com as
 * [setas] para o intervalo anterior e o próximo, quando há. Fora do intervalo de hoje, aparece o
 * "Hoje", que volta para ele.
 */
@Composable
internal fun NavegacaoDoIntervalo(
    titulo: String,
    subtitulo: String?,
    mostrarHoje: Boolean,
    onHoje: () -> Unit,
    modifier: Modifier = Modifier,
    setas: SetasDoIntervalo? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            // Numa linha só: um título comprido ("28 dez 2026 – 3 jan 2027") encolhe para caber ao lado das setas
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 16.sp,
                    maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                    stepSize = 1.sp,
                ),
            )
            if (subtitulo != null) {
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AnimatedVisibility(visible = mostrarHoje) {
            TextButton(onClick = onHoje) { Text("Hoje") }
        }
        if (setas != null) {
            IconButton(onClick = setas.onAnterior) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = setas.rotuloDoAnterior)
            }
            IconButton(onClick = setas.onProximo) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = setas.rotuloDoProximo)
            }
        }
    }
}

/** Um dia sem nada marcado: o aviso e, quando dá para agendar, o botão. */
@Composable
internal fun NadaMarcado(texto: String, onAgendar: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(Espacos.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacos.s),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (onAgendar != null) {
            FilledTonalButton(onClick = onAgendar) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Agendar")
            }
        }
    }
}

/**
 * Arrastar para o lado troca o intervalo, como virar a página: para a direita, o anterior; para a
 * esquerda, o próximo. O arrasto na vertical continua rolando a lista.
 */
@Composable
internal fun Modifier.deslizarEntre(onAnterior: () -> Unit, onProximo: () -> Unit): Modifier {
    val anterior by rememberUpdatedState(onAnterior)
    val proximo by rememberUpdatedState(onProximo)
    val limite = with(LocalDensity.current) { ARRASTO_PARA_TROCAR.toPx() }
    return pointerInput(Unit) {
        var arrasto = 0f
        detectHorizontalDragGestures(
            onDragStart = { arrasto = 0f },
            onDragEnd = {
                when {
                    arrasto > limite -> anterior()
                    arrasto < -limite -> proximo()
                }
            },
            onHorizontalDrag = { mudanca, dx ->
                mudanca.consume()
                arrasto += dx
            },
        )
    }
}

private val ARRASTO_PARA_TROCAR = 56.dp

/** O intervalo novo entra pelo lado do tempo: o que vem depois, pela direita; o que vem antes, pela esquerda. */
internal fun <T : Comparable<T>> AnimatedContentTransitionScope<T>.deslizarPeloTempo(): ContentTransform {
    val sentido = if (targetState > initialState) 1 else -1
    return (slideInHorizontally { largura -> sentido * largura / 4 } + fadeIn()) togetherWith
        (slideOutHorizontally { largura -> -sentido * largura / 4 } + fadeOut()) using
        SizeTransform(clip = false)
}
