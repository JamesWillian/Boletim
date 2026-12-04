package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.presentation.ui.components.LocalEspacoDaBarraDeNavegacao
import app.jammes.boletim.presentation.ui.theme.Espacos
import java.time.LocalDate

// O que as três visões da agenda têm em comum: as ações dos itens, o número do dia, as listras dos
// dias sem aula e o título das seções.

/**
 * O respiro das listas das visões: embaixo, o último item não fica atrás do botão de agendar nem da
 * barra de baixo, que fica por cima da lista.
 */
@Composable
internal fun espacoDasVisoes() = PaddingValues(
    start = Espacos.l,
    end = Espacos.l,
    top = Espacos.s,
    bottom = 96.dp + LocalEspacoDaBarraDeNavegacao.current,
)

/**
 * O que se faz com os itens, igual nas três visões. Os de uma disciplina finalizada são só para ler:
 * não abrem nem marcam. Sem [agendar], nenhuma matéria aceita lançamentos, e os botões de agendar somem.
 */
internal class AcoesDosItens(
    private val abrir: (ItemDaAgenda) -> Unit,
    private val marcarFeita: (AtividadeDomain, Boolean) -> Unit,
    private val agendar: ((LocalDate) -> Unit)?,
) {
    fun aoTocar(item: ItemDaAgenda): (() -> Unit)? =
        if (item.disciplina.ativa) ({ abrir(item) }) else null

    fun aoMarcar(item: ItemDaAgenda): ((Boolean) -> Unit)? =
        (item as? ItemDaAgenda.Atividade)
            ?.takeIf { it.disciplina.ativa }
            ?.let { atividade -> { feita: Boolean -> marcarFeita(atividade.atividade, feita) } }

    fun agendarEm(dia: LocalDate): (() -> Unit)? = agendar?.let { { it(dia) } }
}

/**
 * O número de um dia num círculo: [cheio] de azul (o dia escolhido), com um [anel] (hoje) ou [apagado]
 * (de outro mês). O leitor de tela fala o dia inteiro, pela célula: o número sozinho fica calado.
 */
@Composable
internal fun NumeroDoDia(
    numero: Int,
    cheio: Boolean,
    anel: Boolean,
    apagado: Boolean,
    tamanho: Dp = 34.dp,
) {
    val cores = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(if (cheio) cores.primary else Color.Transparent)
            .then(if (anel && !cheio) Modifier.border(1.5.dp, cores.primary, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = numero.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (cheio || anel) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                cheio -> cores.onPrimary
                anel -> cores.primary
                apagado -> cores.onSurfaceVariant.copy(alpha = 0.5f)
                else -> cores.onSurface
            },
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** Listras na diagonal atrás do conteúdo: o dia sem aula (férias, recesso) na grade e na faixa. */
internal fun Modifier.listrado(cor: Color): Modifier = drawBehind {
    val passo = 7.dp.toPx()
    val traco = 1.dp.toPx()
    var x = -size.height
    while (x < size.width) {
        drawLine(cor, start = Offset(x, size.height), end = Offset(x + size.height, 0f), strokeWidth = traco)
        x += passo
    }
}

/** O título de uma seção da lista, como o dos grupos do detalhe, com uma [acao] opcional no fim. */
@Composable
internal fun TituloDaSecao(
    texto: String,
    modifier: Modifier = Modifier,
    acao: String? = null,
    onAcao: () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(start = Espacos.xs), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = Espacos.s),
        )
        if (acao != null) {
            TextButton(onClick = onAcao) { Text(acao) }
        }
    }
}

/** A chave de um item nas listas: a avaliação e a atividade podem ter o mesmo id. */
internal fun chaveDoItem(item: ItemDaAgenda): String = when (item) {
    is ItemDaAgenda.Avaliacao -> "avaliacao-${item.avaliacao.id}"
    is ItemDaAgenda.Atividade -> "atividade-${item.atividade.id}"
}
