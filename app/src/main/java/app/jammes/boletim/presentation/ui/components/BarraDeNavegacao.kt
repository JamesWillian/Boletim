package app.jammes.boletim.presentation.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.jammes.boletim.presentation.ui.theme.BoletimTheme
import app.jammes.boletim.presentation.ui.theme.Espacos

/** Um destino da [BarraDeNavegacao]: o nome, que o aberto mostra ao lado do ícone, o ícone vazado e o cheio, do aberto. */
data class ItemDaBarra(val rotulo: String, val icone: ImageVector, val iconeAberto: ImageVector)

/**
 * A tela que fica atrás da barra de baixo, gravada a cada quadro para a [BarraDeNavegacao] desenhar,
 * desfocado, o pedaço que a pílula cobre. Quem monta a moldura cria um com [rememberFundoDaBarra],
 * marca a tela com [fundoDaBarra] e passa o mesmo para a barra.
 */
@Stable
class FundoDaBarra internal constructor(internal val camada: GraphicsLayer) {
    /** Onde a tela gravada começa, na raiz: a barra desenha só a parte que fica atrás dela. */
    internal var origem by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberFundoDaBarra(): FundoDaBarra {
    val camada = rememberGraphicsLayer()
    return remember(camada) { FundoDaBarra(camada) }
}

/** Grava no [fundo] o que este elemento desenha, sem mudar nada na tela, para a barra desfocar. */
fun Modifier.fundoDaBarra(fundo: FundoDaBarra): Modifier = this
    .onGloballyPositioned { fundo.origem = it.positionInRoot() }
    .drawWithContent {
        fundo.camada.record { this@drawWithContent.drawContent() }
        drawLayer(fundo.camada)
    }

/**
 * Quanto a barra de baixo cobre da tela, de baixo para cima: a barra do sistema, a pílula com as
 * margens e o esmaecido da faixa desfocada em cima dela. As telas da seção rolam por trás da barra:
 * somam isso ao fim das listas, para o último item ainda sair de trás dela, e sobem o FAB. Zero fora
 * da moldura.
 */
val LocalEspacoDaBarraDeNavegacao = compositionLocalOf { 0.dp }

/** O espaço da barra, para quem monta a moldura passar no [LocalEspacoDaBarraDeNavegacao]. */
@Composable
fun espacoDaBarraDeNavegacao(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + ALTURA_DA_BARRA + MARGEM_DA_BARRA * 2 +
        ESMAECIDO_DA_FAIXA

/**
 * A barra de baixo: uma pílula na cor da marca, solta das bordas e por cima da tela, com o ícone de
 * cada seção, sobre uma faixa que vai de ponta a ponta até o fim da tela. Atrás da faixa, a tela
 * aparece desfocada (do Android 12 em diante; antes, ela some na cor do fundo). O item aberto fica
 * com o ícone cheio, o nome à direita e um ponto embaixo; os outros, só o ícone, vazado e mais
 * apagado.
 *
 * Não sabe nada de navegação, como as abas da lateral: só avisa qual item foi tocado, até o aberto,
 * e quem usa decide o que o toque faz.
 */
@Composable
fun BarraDeNavegacao(
    itens: List<ItemDaBarra>,
    aberto: Int,
    onTocar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fundo: FundoDaBarra? = null, // sem ele, a faixa não desfoca: a tela some na cor do fundo
) {
    // O azul da marca nos dois temas: no escuro ele é o container, e o primary fica claro demais
    val escuro = BoletimTheme.escuro
    val corDaPilula = if (escuro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
    val conteudo = if (escuro) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
    val corDaTela = MaterialTheme.colorScheme.background
    val haptico = LocalHapticFeedback.current
    // Cada item tem a área de toque e o desenho separados: o toque passa para a onda por aqui
    val fontes = remember(itens.size) { List(itens.size) { MutableInteractionSource() } }

    val desfoque = with(LocalDensity.current) { RAIO_DO_DESFOQUE.toPx() }

    // A faixa atrás da barra, de ponta a ponta e até o fim da tela, atrás dos botões do sistema também:
    // a tela passa por trás dela só desfocada, igual nos dois temas, e o desfoque entra aos poucos em
    // cima, sem uma linha cortando a tela
    val faixa = rememberGraphicsLayer()
    var posicaoDaFaixa by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(faixa, desfoque) {
        faixa.renderEffect = BlurEffect(desfoque, desfoque, TileMode.Clamp)
        // O esmaecido de cima recorta só o que foi desenhado na camada, e não a tela embaixo dela
        faixa.compositingStrategy = CompositingStrategy.Offscreen
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { posicaoDaFaixa = it.positionInRoot() }
            .drawBehind {
                val fimDoEsmaecido = ESMAECIDO_DA_FAIXA.toPx() / size.height
                if (fundo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    faixa.record {
                        // A cor da tela por baixo: onde a tela gravada é transparente (em volta das
                        // abas, que não têm fundo próprio), a faixa continua opaca, e a tela nítida de
                        // baixo não aparece pelas beiradas
                        drawRect(corDaTela)
                        val deslocamento = fundo.origem - posicaoDaFaixa
                        translate(deslocamento.x, deslocamento.y) { drawLayer(fundo.camada) }
                        // Só em cima a faixa entra aos poucos
                        drawRect(
                            Brush.verticalGradient(0f to Color.Transparent, fimDoEsmaecido to Color.Black),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    drawLayer(faixa)
                } else {
                    // Sem desfoque (antes do Android 12), a tela some embaixo na cor do fundo
                    drawRect(
                        Brush.verticalGradient(
                            0f to corDaTela.copy(alpha = 0f),
                            fimDoEsmaecido to corDaTela.copy(alpha = ALFA_SEM_DESFOQUE),
                        )
                    )
                }
            }
            .padding(top = ESMAECIDO_DA_FAIXA)
            .navigationBarsPadding()
            .padding(horizontal = Espacos.xl, vertical = MARGEM_DA_BARRA),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(ALTURA_DA_BARRA),
            shape = CircleShape,
            color = corDaPilula,
            contentColor = conteudo,
            shadowElevation = 6.dp,
        ) {
            Layout(
                modifier = Modifier.fillMaxSize().selectableGroup(),
                content = {
                    // Primeiro, embaixo, a área de toque de cada item; depois, por cima, o desenho dele
                    itens.forEachIndexed { i, item ->
                        val escolhido = i == aberto
                        Spacer(
                            Modifier
                                .selectable(
                                    selected = escolhido,
                                    interactionSource = fontes[i],
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        // O mesmo "tique" das abas da lateral: trocar de seção é trocar de folha
                                        if (!escolhido) haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        onTocar(i)
                                    },
                                )
                                .semantics { contentDescription = item.rotulo }
                        )
                    }
                    itens.forEachIndexed { i, item ->
                        ItemDaBarraDeNavegacao(
                            item = item,
                            escolhido = i == aberto,
                            cor = conteudo,
                            modifier = Modifier
                                // A onda é redonda em volta do desenho, sem marcar a pílula toda
                                .indication(fontes[i], ripple(bounded = false, radius = 28.dp))
                                // Quem diz o nome ao leitor de tela é a área de toque
                                .clearAndSetSemantics {},
                        )
                    }
                },
            ) { medidas, restricoes ->
                val n = itens.size
                val largura = restricoes.maxWidth
                val altura = restricoes.maxHeight
                // As pontas da pílula são meio círculo da altura: os desenhos ficam na parte reta entre elas
                val inicioDaReta = altura / 2
                val fimDaReta = largura - altura / 2
                val vao = Espacos.s.roundToPx()
                // O nome do aberto corta com "…" antes de tirar os outros ícones da parte reta
                val maximo = (fimDaReta - inicioDaReta - (n - 1) * (TAMANHO_DO_ICONE.roundToPx() + vao)).coerceAtLeast(0)
                val desenhos = medidas.subList(n, 2 * n).map { it.measure(Constraints(maxWidth = maximo, maxHeight = altura)) }
                val xs = posicoesNaPilula(desenhos.map { it.width }, largura, inicioDaReta, fimDaReta, vao)
                // O toque de cada item vai até o meio do vão para o vizinho, e os das pontas até a borda
                val limites = IntArray(n + 1) { k ->
                    when (k) {
                        0 -> 0
                        n -> largura
                        else -> (xs[k - 1] + desenhos[k - 1].width + xs[k]) / 2
                    }
                }
                val toques = medidas.subList(0, n).mapIndexed { i, medida ->
                    medida.measure(Constraints.fixed((limites[i + 1] - limites[i]).coerceAtLeast(0), altura))
                }
                layout(largura, altura) {
                    toques.forEachIndexed { i, toque -> toque.place(limites[i], 0) }
                    desenhos.forEachIndexed { i, desenho -> desenho.place(xs[i], (altura - desenho.height) / 2) }
                }
            }
        }
    }
}

/**
 * Onde começa o desenho de cada item, das [larguras] dadas: no meio da sua fatia da pílula, que tem a
 * mesma [largura] para todos, mas entre [inicio] e [fim], a parte reta, e a pelo menos [vao] do vizinho.
 * Quando o da ponta abre o nome e não cabe na fatia, ele anda para dentro e o vão até o vizinho encolhe;
 * se nem assim couber, empurra o vizinho.
 */
internal fun posicoesNaPilula(larguras: List<Int>, largura: Int, inicio: Int, fim: Int, vao: Int): IntArray {
    val n = larguras.size
    val xs = IntArray(n) { i -> (2 * i + 1) * largura / (2 * n) - larguras[i] / 2 }
    // Da esquerda para a direita: ninguém antes da parte reta nem em cima do vizinho da esquerda
    for (i in 0 until n) {
        val minimo = if (i == 0) inicio else xs[i - 1] + larguras[i - 1] + vao
        xs[i] = maxOf(xs[i], minimo)
    }
    // Da direita para a esquerda: ninguém depois da parte reta nem em cima do vizinho da direita
    for (i in n - 1 downTo 0) {
        val maximo = if (i == n - 1) fim - larguras[i] else xs[i + 1] - vao - larguras[i]
        xs[i] = minOf(xs[i], maximo)
    }
    return xs
}

/** O ícone do item e, quando [escolhido], o ícone cheio, o nome à direita e o ponto que cresce embaixo dos dois. */
@Composable
private fun ItemDaBarraDeNavegacao(item: ItemDaBarra, escolhido: Boolean, cor: Color, modifier: Modifier = Modifier) {
    val alfa by animateFloatAsState(if (escolhido) 1f else ALFA_DO_APAGADO, label = "alfaDoItem")
    val ponto by animateFloatAsState(if (escolhido) 1f else 0f, label = "pontoDoItem")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // Só um espaço do tamanho do ponto em cima, para o ícone ficar no meio da pílula
        Spacer(Modifier.height(TAMANHO_DO_PONTO + Espacos.xs))
        Row(
            modifier = Modifier.graphicsLayer { alpha = alfa },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Crossfade(targetState = escolhido, label = "iconeDoItem") { cheio ->
                Icon(
                    imageVector = if (cheio) item.iconeAberto else item.icone,
                    contentDescription = null,
                    modifier = Modifier.size(TAMANHO_DO_ICONE),
                )
            }
            // Só o item aberto mostra o nome, que entra abrindo para o lado
            AnimatedVisibility(visible = escolhido, label = "nomeDoItem") {
                Row {
                    Spacer(Modifier.width(Espacos.s))
                    Text(
                        text = item.rotulo,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(Espacos.xs))
        Box(
            Modifier
                .size(TAMANHO_DO_PONTO)
                .graphicsLayer {
                    scaleX = ponto
                    scaleY = ponto
                }
                .background(cor, CircleShape)
        )
    }
}

private val ALTURA_DA_BARRA = 64.dp
private val MARGEM_DA_BARRA = Espacos.s // em cima e embaixo da pílula
private val RAIO_DO_DESFOQUE = 24.dp
private val ESMAECIDO_DA_FAIXA = 24.dp // em cima da faixa, onde o desfoque entra aos poucos
private const val ALFA_SEM_DESFOQUE = 0.9f // a cor do fundo na faixa, quando não dá para desfocar
private val TAMANHO_DO_ICONE = 24.dp
private val TAMANHO_DO_PONTO = 4.dp
private const val ALFA_DO_APAGADO = 0.62f
