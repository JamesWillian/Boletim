package app.jammes.boletim.presentation.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.jammes.boletim.presentation.ui.theme.BoletimTheme
import app.jammes.boletim.presentation.ui.theme.Espacos

/** Um destino da [BarraDeNavegacao]: o nome, que o leitor de tela diz, o ícone vazado e o cheio, do aberto. */
data class ItemDaBarra(val rotulo: String, val icone: ImageVector, val iconeAberto: ImageVector)

/**
 * A barra de baixo: uma pílula na cor da marca, solta das bordas, só com os ícones. O item aberto fica
 * com o ícone cheio e um ponto embaixo; os outros, vazados e mais apagados.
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
) {
    // O azul da marca nos dois temas: no escuro ele é o container, e o primary fica claro demais
    val escuro = BoletimTheme.escuro
    val fundo = if (escuro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
    val conteudo = if (escuro) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
    val haptico = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = Espacos.xl, vertical = Espacos.s)
            .fillMaxWidth()
            .height(ALTURA_DA_BARRA),
        shape = CircleShape,
        color = fundo,
        contentColor = conteudo,
        shadowElevation = 6.dp,
    ) {
        Row(Modifier.fillMaxSize().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            itens.forEachIndexed { i, item ->
                val escolhido = i == aberto
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = escolhido,
                            interactionSource = null,
                            // A onda é redonda em volta do ícone, sem marcar a pílula toda
                            indication = ripple(bounded = false, radius = 28.dp),
                            role = Role.Tab,
                            onClick = {
                                // O mesmo "tique" das abas da lateral: trocar de seção é trocar de folha
                                if (!escolhido) haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onTocar(i)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    ItemDaBarraDeNavegacao(item = item, escolhido = escolhido, cor = conteudo)
                }
            }
        }
    }
}

/** O ícone do item, cheio quando [escolhido], e o ponto que cresce embaixo dele. */
@Composable
private fun ItemDaBarraDeNavegacao(item: ItemDaBarra, escolhido: Boolean, cor: Color) {
    val alfa by animateFloatAsState(if (escolhido) 1f else ALFA_DO_APAGADO, label = "alfaDoItem")
    val ponto by animateFloatAsState(if (escolhido) 1f else 0f, label = "pontoDoItem")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Só um espaço do tamanho do ponto em cima, para o ícone ficar no meio da pílula
        Spacer(Modifier.height(TAMANHO_DO_PONTO + Espacos.xs))
        Crossfade(targetState = escolhido, label = "iconeDoItem") { cheio ->
            Icon(
                imageVector = if (cheio) item.iconeAberto else item.icone,
                contentDescription = item.rotulo,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { alpha = alfa },
            )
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
private val TAMANHO_DO_PONTO = 4.dp
private const val ALFA_DO_APAGADO = 0.62f
