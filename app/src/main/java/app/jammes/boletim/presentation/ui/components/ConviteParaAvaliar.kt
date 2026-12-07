package app.jammes.boletim.presentation.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import app.jammes.boletim.R
import app.jammes.boletim.presentation.ui.theme.BoletimColors
import app.jammes.boletim.presentation.ui.theme.BoletimTheme
import app.jammes.boletim.presentation.ui.theme.Espacos
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos

/**
 * O convite para avaliar o app na loja, logo depois de uma nota lançada. O topo é o azul do ícone,
 * com a folha do Boletim, uma estrela dourada e brilhos, para o convite parecer parte da conquista e
 * não uma cobrança.
 *
 * Ele não pergunta nada, nem "Está gostando?" nem a nota: [onAvaliar] leva à página do app na loja,
 * onde a pessoa dá as estrelas. [onAgoraNao] vale também para o toque fora do cartão e o voltar.
 */
@Composable
fun ConviteParaAvaliarDialog(onAvaliar: () -> Unit, onAgoraNao: () -> Unit) {
    Dialog(
        onDismissRequest = onAgoraNao,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // O cartão entra crescendo de leve, em vez de só aparecer
        val entrada = remember { MutableTransitionState(false).apply { targetState = true } }
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnimatedVisibility(
                visibleState = entrada,
                enter = fadeIn(tween(durationMillis = 180)) + scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                ),
            ) {
                CartaoDoConvite(
                    onAvaliar = onAvaliar,
                    onAgoraNao = onAgoraNao,
                    // Celular deitado: pouca altura, então a arte encolhe e os botões ficam lado a lado
                    compacto = maxHeight < ALTURA_DA_JANELA_COMPACTA,
                    rolavel = constraints.hasBoundedHeight,
                    modifier = Modifier
                        .padding(horizontal = 28.dp, vertical = Espacos.l)
                        .widthIn(max = 400.dp),
                )
            }
        }
    }
}

/**
 * Abre a página do Boletim na loja, onde a pessoa avalia: no app da Play Store e, sem ele, no
 * navegador. Sem nenhum dos dois, fica só no log.
 */
fun abrirPaginaNaLoja(context: Context) {
    val activity = context.findActivity()
    val pagina = Intent(Intent.ACTION_VIEW, URL_DA_LOJA.toUri())
    // Fora de uma Activity, o Android só abre outra tela numa tarefa nova
    if (activity == null) pagina.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val origem = activity ?: context
    runCatching { origem.startActivity(Intent(pagina).setPackage(PACOTE_DA_PLAY_STORE)) }
        .recoverCatching { origem.startActivity(pagina) }
        .onFailure { Log.w(TAG, "Nenhum app abriu a página do Boletim na loja", it) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun CartaoDoConvite(
    onAvaliar: () -> Unit,
    onAgoraNao: () -> Unit,
    compacto: Boolean,
    rolavel: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
    ) {
        Column(
            // Com a fonte grande, o cartão rola em vez de cortar os botões
            modifier = if (rolavel) Modifier.verticalScroll(rememberScrollState()) else Modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ArteDoConvite(altura = if (compacto) ALTURA_DA_ARTE_COMPACTA else ALTURA_DA_ARTE)
            // Metade do selo fica sobre a arte, costurando as duas partes do cartão
            SeloNotaLancada(Modifier.sobreOAnteriorPelaMetade())
            Column(
                modifier = Modifier.padding(start = Espacos.xl, end = Espacos.xl, top = 14.dp, bottom = Espacos.l),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Boletim em dia!",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Espacos.s))
                Text(
                    text = "Se o Boletim tem ajudado a acompanhar as notas, deixe sua avaliação na Play Store. " +
                        "Leva só alguns segundos e ajuda outros estudantes e famílias a encontrarem o app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (compacto) {
                    // O "Agora não" fica do tamanho do texto, para o Avaliar caber numa linha
                    Spacer(Modifier.height(Espacos.l))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Espacos.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BotaoAgoraNao(onClick = onAgoraNao)
                        BotaoAvaliar(onClick = onAvaliar, modifier = Modifier.weight(1f))
                    }
                } else {
                    Spacer(Modifier.height(Espacos.xl))
                    BotaoAvaliar(onClick = onAvaliar, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(Espacos.xs))
                    BotaoAgoraNao(onClick = onAgoraNao, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun BotaoAvaliar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 52.dp)) {
        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            text = "Avaliar na Play Store",
            modifier = Modifier.padding(start = Espacos.s),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BotaoAgoraNao(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
    ) {
        Text("Agora não", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** Lembra o que acabou de acontecer: o convite vem por causa da nota lançada. */
@Composable
private fun SeloNotaLancada(modifier: Modifier = Modifier) {
    val cores = BoletimTheme.coresExtras
    Row(
        modifier = modifier
            // Um aro da cor do cartão separa o selo do azul da arte
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
            .padding(3.dp)
            .background(cores.sucessoContainer, CircleShape)
            .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = cores.onSucessoContainer,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = "Nota lançada",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.25.sp,
            color = cores.onSucessoContainer,
        )
    }
}

/**
 * Sobe o elemento metade da própria altura e ocupa só a outra metade no layout: ele fica centrado na
 * borda de baixo do que vem antes, seja qual for o tamanho da fonte.
 */
private fun Modifier.sobreOAnteriorPelaMetade(): Modifier = layout { medivel, restricoes ->
    val medido = medivel.measure(restricoes)
    val metade = medido.height / 2
    layout(medido.width, medido.height - metade) {
        medido.place(0, -metade)
    }
}

// Arte -----------------------------------------------------------------------------------------

/**
 * O topo: a folha do ícone com a estrela, sobre o azul, com um brilho que respira atrás dela e
 * faíscas que piscam cada uma no seu tempo. É ilustração: fica fora do TalkBack.
 */
@Composable
private fun ArteDoConvite(altura: Dp) {
    // Tudo acompanha a altura, para a versão compacta manter o desenho
    val escala = altura / ALTURA_DA_ARTE
    val gradiente = if (BoletimTheme.escuro) BoletimColors.GradienteEscuro else BoletimColors.GradienteClaro

    val tempo by rememberInfiniteTransition(label = "brilhos").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PERIODO_DOS_BRILHOS_MS, easing = LinearEasing)),
        label = "tempo",
    )
    // A estrela chega logo depois do cartão, com um pulinho
    val escalaDaEstrela = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(ATRASO_DA_ESTRELA_MS)
        escalaDaEstrela.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(altura)
            .clip(FormaDaArte)
            .background(Brush.verticalGradient(gradiente))
            .drawWithCache {
                val faisca = Path()
                onDrawBehind {
                    // O tempo é lido só aqui: a animação redesenha, sem recompor nada
                    val centro = Offset(size.width / 2, (TOPO_DA_FOLHA + ALTURA_DA_FOLHA / 2).toPx() * escala)
                    brilhoQueRespira(centro, tempo, escala)
                    ceu(faisca, centro, tempo, escala)
                }
            }
            .clearAndSetSemantics {},
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .padding(top = TOPO_DA_FOLHA * escala)
                .size(width = LARGURA_DA_FOLHA * escala, height = ALTURA_DA_FOLHA * escala),
            contentAlignment = Alignment.Center,
        ) {
            // O desenho do ícone tem 108 e o símbolo, 44 de largura: assim ele fica com uns 100dp
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.requiredSize(TAMANHO_DO_ICONE * escala),
            )
            EstrelaDoConvite(
                modifier = Modifier
                    .offset(x = DESLOCAMENTO_DA_ESTRELA_X * escala, y = DESLOCAMENTO_DA_ESTRELA_Y * escala)
                    .requiredSize(TAMANHO_DA_ESTRELA * escala)
                    .graphicsLayer {
                        scaleX = escalaDaEstrela.value
                        scaleY = escalaDaEstrela.value
                    },
            )
        }
    }
}

/** A estrela dourada no canto de baixo da folha; o aro azul a separa da folha branca. */
@Composable
private fun EstrelaDoConvite(modifier: Modifier = Modifier) {
    val aro = (if (BoletimTheme.escuro) BoletimColors.GradienteEscuro else BoletimColors.GradienteClaro).last()
    Box(
        modifier = modifier
            .background(aro, CircleShape)
            .padding(3.dp)
            .background(BoletimColors.Brand, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = AZUL_DA_ESTRELA,
            modifier = Modifier.fillMaxSize(0.65f),
        )
    }
}

/** Uma luz clara atrás da folha, que cresce e encolhe devagar. */
private fun DrawScope.brilhoQueRespira(centro: Offset, tempo: Float, escala: Float) {
    val respiro = 0.5f - 0.5f * cos(2 * PI * tempo).toFloat()
    val raio = RAIO_DO_BRILHO.toPx() * escala * (1f + 0.06f * respiro)
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.2f),
            0.78f to Color.White.copy(alpha = 0.07f),
            1f to Color.Transparent,
            center = centro,
            radius = raio,
        ),
        radius = raio,
        center = centro,
    )
}

/** Pontinhos fixos ao fundo e faíscas de quatro pontas que piscam, cada uma no seu tempo. */
private fun DrawScope.ceu(caminho: Path, centro: Offset, tempo: Float, escala: Float) {
    Pontinhos.forEach { ponto ->
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = ponto.raio.toPx() * escala,
            center = centro + Offset(ponto.x.toPx() * escala, ponto.y.toPx() * escala),
        )
    }
    Faiscas.forEach { f ->
        val pulso = 0.5f - 0.5f * cos(2 * PI * (tempo + f.fase)).toFloat()
        faisca(
            caminho = caminho,
            em = centro + Offset(f.x.toPx() * escala, f.y.toPx() * escala),
            raio = f.raio.toPx() * escala * (0.55f + 0.45f * pulso),
            cor = f.cor.copy(alpha = 0.6f + 0.4f * pulso),
        )
    }
}

/** Faísca de quatro pontas (✦): entre uma ponta e outra, a curva é puxada para o centro. */
private fun DrawScope.faisca(caminho: Path, em: Offset, raio: Float, cor: Color) {
    val aperto = raio * 0.18f
    caminho.reset()
    caminho.moveTo(em.x, em.y - raio)
    caminho.quadraticTo(em.x + aperto, em.y - aperto, em.x + raio, em.y)
    caminho.quadraticTo(em.x + aperto, em.y + aperto, em.x, em.y + raio)
    caminho.quadraticTo(em.x - aperto, em.y + aperto, em.x - raio, em.y)
    caminho.quadraticTo(em.x - aperto, em.y - aperto, em.x, em.y - raio)
    caminho.close()
    drawPath(caminho, cor)
}

/** A arte termina numa curva, meia elipse, em vez de uma linha reta. */
private val FormaDaArte = GenericShape { tamanho, _ ->
    val curva = tamanho.height * CURVA_DA_ARTE
    moveTo(0f, 0f)
    lineTo(tamanho.width, 0f)
    lineTo(tamanho.width, tamanho.height - curva)
    arcTo(
        rect = Rect(0f, tamanho.height - 2 * curva, tamanho.width, tamanho.height),
        startAngleDegrees = 0f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false,
    )
    close()
}

/** Posições a partir do centro da folha, na arte de altura cheia; [fase] desencontra as piscadas. */
private class Faisca(val x: Dp, val y: Dp, val raio: Dp, val fase: Float, val cor: Color)

private class Pontinho(val x: Dp, val y: Dp, val raio: Dp)

private val Faiscas = listOf(
    Faisca(x = (-99).dp, y = (-30.5).dp, raio = 8.dp, fase = 0f, cor = BoletimColors.Brand),
    Faisca(x = (-69).dp, y = 51.5.dp, raio = 6.dp, fase = 0.4f, cor = Color.White),
    Faisca(x = 91.dp, y = (-27.5).dp, raio = 6.dp, fase = 0.65f, cor = Color.White),
    Faisca(x = 104.dp, y = 36.5.dp, raio = 9.dp, fase = 0.2f, cor = BoletimColors.Brand),
    Faisca(x = 62.dp, y = (-52.5).dp, raio = 5.dp, fase = 0.85f, cor = BoletimColors.Brand),
    Faisca(x = (-119).dp, y = 18.5.dp, raio = 5.dp, fase = 0.55f, cor = BoletimColors.Brand),
)

private val Pontinhos = listOf(
    Pontinho(x = (-125.5).dp, y = (-47).dp, raio = 1.5.dp),
    Pontinho(x = (-37).dp, y = (-60.5).dp, raio = 1.dp),
    Pontinho(x = (-27.5).dp, y = 76.dp, raio = 1.5.dp),
    Pontinho(x = 140.dp, y = 3.5.dp, raio = 1.dp),
    Pontinho(x = (-108).dp, y = 60.5.dp, raio = 1.dp),
    Pontinho(x = 86.5.dp, y = (-58).dp, raio = 1.5.dp),
)

private val ALTURA_DA_ARTE = 168.dp
private val ALTURA_DA_ARTE_COMPACTA = 96.dp
private val ALTURA_DA_JANELA_COMPACTA = 560.dp
private const val CURVA_DA_ARTE = 22f / 168f

// A folha do ícone: o símbolo ocupa 44 × 46 do desenho de 108, aqui com 100 × 105
private val TOPO_DA_FOLHA = 22.dp
private val LARGURA_DA_FOLHA = 100.dp
private val ALTURA_DA_FOLHA = 105.dp
private val TAMANHO_DO_ICONE = 245.dp
private val RAIO_DO_BRILHO = 100.dp

// A estrela, com o aro, sobre o canto de baixo da folha
private val TAMANHO_DA_ESTRELA = 40.dp
private val DESLOCAMENTO_DA_ESTRELA_X = 29.dp
private val DESLOCAMENTO_DA_ESTRELA_Y = 54.5.dp
private val AZUL_DA_ESTRELA = Color(0xFF0A2F92)
private const val ATRASO_DA_ESTRELA_MS = 280L
private const val PERIODO_DOS_BRILHOS_MS = 2_600

private const val PACOTE_DA_PLAY_STORE = "com.android.vending"

// O id escrito aqui, e não o packageName: na variante "minificado" ele termina em .min
private const val URL_DA_LOJA = "https://play.google.com/store/apps/details?id=app.jammes.boletim"

private const val TAG = "AvaliacaoNaLoja"

@Preview(name = "Claro", showBackground = true, backgroundColor = 0xFF8A8F99)
@Composable
private fun ConviteClaroPreview() {
    BoletimTheme(darkTheme = false) {
        CartaoDoConvite(onAvaliar = {}, onAgoraNao = {}, compacto = false, rolavel = false, modifier = Modifier.padding(28.dp))
    }
}

@Preview(name = "Escuro", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ConviteEscuroPreview() {
    BoletimTheme(darkTheme = true) {
        CartaoDoConvite(onAvaliar = {}, onAgoraNao = {}, compacto = false, rolavel = false, modifier = Modifier.padding(28.dp))
    }
}

@Preview(name = "Deitado", showBackground = true, backgroundColor = 0xFF8A8F99, widthDp = 456)
@Composable
private fun ConviteDeitadoPreview() {
    BoletimTheme(darkTheme = false) {
        CartaoDoConvite(onAvaliar = {}, onAgoraNao = {}, compacto = true, rolavel = false, modifier = Modifier.padding(28.dp))
    }
}
