package app.jammes.boletim.presentation.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.jammes.boletim.presentation.ui.theme.Espacos

/**
 * Um grupo de uma lista: o [titulo] em cima e os itens juntos num card, separados por linhas finas. As
 * avaliações e as faltas do detalhe se agrupam assim por período, e a agenda, os itens de um dia.
 *
 * Quem chama passa o animateItem: com as chaves de cada grupo, ao trocar o filtro os grupos entram e
 * saem no lugar, e os de baixo deslizam em vez de pular. [recuoDaDivisoria] diz onde começa, na
 * esquerda, a linha que vem antes de cada item: na agenda, entre dois itens do mesmo dia ela começa
 * depois da coluna da data, e entre dias diferentes, no lugar de sempre.
 */
@Composable
internal fun <T> GrupoEmCartao(
    titulo: String?,
    itens: List<T>,
    modifier: Modifier = Modifier,
    recuoDaDivisoria: (T) -> Dp = { Espacos.l },
    linha: @Composable (T) -> Unit,
) {
    Column(modifier.padding(bottom = Espacos.m)) {
        if (titulo != null) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Espacos.xs, top = Espacos.xs, bottom = Espacos.s),
            )
        }
        Card(
            // Item novo ou apagado: o card cresce ou encolhe suave
            modifier = Modifier.animateContentSize(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            itens.forEachIndexed { i, item ->
                if (i > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = recuoDaDivisoria(item), end = Espacos.l),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                linha(item)
            }
        }
    }
}
