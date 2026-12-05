package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.aulasNoAno
import app.jammes.boletim.domain.model.aulasNoPeriodo
import app.jammes.boletim.domain.model.aulasPorSemana
import app.jammes.boletim.domain.model.diasComAula
import app.jammes.boletim.domain.model.periodoComAulaEm
import app.jammes.boletim.domain.model.periodoDe
import app.jammes.boletim.domain.model.proximaAula
import app.jammes.boletim.domain.usecase.Horarios
import app.jammes.boletim.domain.usecase.paraDisciplina
import app.jammes.boletim.presentation.ui.agenda.contagem
import app.jammes.boletim.presentation.ui.anoletivo.nomeDoPeriodo
import app.jammes.boletim.presentation.ui.components.SeloDisciplina
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.time.LocalDateTime

/**
 * O card da matéria da aba aberta, em cima da grade da semana: quantas aulas ela tem por semana e
 * quando é a próxima, e, no período em que estamos, quantas aulas já foram das que o período tem, as
 * faltas e a presença. A previsão de aulas do ano pode virar o total de aulas da disciplina, que é o
 * que define quantas faltas ela permite.
 */
@Composable
internal fun CartaoDaMateria(
    horarios: Horarios,
    disciplina: DisciplinaDomain,
    agora: LocalDateTime,
    onEditar: () -> Unit,
    onAbrirNoBoletim: () -> Unit,
    onUsarComoTotal: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grade = horarios.grade
    val periodos = horarios.periodos
    val hoje = agora.toLocalDate()
    val cor = CoresDisciplina.de(disciplina.cor)
    val porSemana = remember(grade, disciplina.id) { grade.aulasPorSemana(disciplina.id) }
    val dias = remember(grade, disciplina.id) { grade.diasComAula(disciplina.id) }
    val proxima = remember(grade, disciplina, agora, periodos) { grade.proximaAula(disciplina, agora, periodos) }
    val periodo = remember(periodos, hoje) { periodos.periodoComAulaEm(hoje) ?: periodos.periodoDe(hoje) }
    val noPeriodo = remember(grade, disciplina, periodo, agora) {
        periodo?.let { grade.aulasNoPeriodo(disciplina, it, agora, periodos) }
    }
    val faltas = remember(horarios.faltas, disciplina.id, periodo) {
        horarios.faltas.filter { it.disciplinaId == disciplina.id && it.periodoId == periodo?.id }.sumOf { it.qtdAulas }
    }
    val previsaoDoAno = remember(grade, disciplina, periodos) { grade.aulasNoAno(disciplina, periodos) }
    val frequenciaMinima = horarios.agenda.regras.paraDisciplina(disciplina.id).frequenciaMinima

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = cor.copy(alpha = 0.09f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest),
        ),
        border = BorderStroke(1.dp, cor.copy(alpha = 0.4f)),
    ) {
        Column(Modifier.padding(Espacos.l), verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SeloDisciplina(cor = cor, icone = IconesDisciplina.de(disciplina.icone), tamanho = 44.dp)
                Spacer(Modifier.width(Espacos.m))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = disciplina.nome,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    disciplina.professor?.takeIf { it.isNotBlank() }?.let { professor ->
                        Text(
                            text = professor,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onEditar) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Editar o horário com ${disciplina.nome} no pincel")
                }
                IconButton(onClick = onAbrirNoBoletim) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Abrir ${disciplina.nome} no Boletim")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Espacos.m)) {
                Numero(
                    valor = contagemDeAulas(porSemana),
                    legenda = if (dias > 0) "por semana, em ${contagem(dias, "dia", "dias")}" else "por semana",
                    modifier = Modifier.weight(1f),
                )
                Numero(
                    valor = proxima?.let { (data, bloco) -> "${quandoE(data, hoje)}, ${hora(bloco.inicio)}" } ?: "—",
                    legenda = proxima?.let { (_, bloco) -> "próxima aula · ${numerosCurtos(bloco.numeros)}" } ?: "nenhuma aula marcada",
                    modifier = Modifier.weight(1.4f),
                )
            }

            if (periodo != null && noPeriodo != null) {
                HorizontalDivider(color = cor.copy(alpha = 0.3f))
                Column(verticalArrangement = Arrangement.spacedBy(Espacos.s)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "No ${nomeDoPeriodo(periodo.periodo, horarios.agenda.tipoPeriodo)}".uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${noPeriodo.dadas} de ${contagemDeAulas(noPeriodo.previstas)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    BarraDasAulas(
                        fracao = if (noPeriodo.previstas > 0) noPeriodo.dadas.toFloat() / noPeriodo.previstas else 0f,
                        cor = cor,
                        descricao = "${noPeriodo.dadas} de ${contagemDeAulas(noPeriodo.previstas)} já foram",
                    )
                    Row {
                        Text(
                            text = resumoDaPresenca(noPeriodo.dadas, faltas),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "mínimo ${formatarPorcentagem(frequenciaMinima)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // A previsão do ano só aparece quando muda alguma coisa: o total ainda não foi dado, ou é outro
            if (previsaoDoAno > 0 && disciplina.totalAulas != previsaoDoAno) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Pela grade, são ${contagemDeAulas(previsaoDoAno)} no ano.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onUsarComoTotal(previsaoDoAno) }) { Text("Usar como total") }
                }
            }
        }
    }
}

/** Um número em destaque e o que ele quer dizer embaixo. */
@Composable
private fun Numero(valor: String, legenda: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = legenda,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )
    }
}

/** A barra das aulas que já foram, na cor da matéria. */
@Composable
private fun BarraDasAulas(fracao: Float, cor: androidx.compose.ui.graphics.Color, descricao: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .semantics { contentDescription = descricao }
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fracao.coerceIn(0f, 1f))
                .clip(CircleShape)
                .background(cor)
        )
    }
}

/** "5ª", "1ª e 2ª": os números das aulas sem a palavra "aula". */
internal fun numerosCurtos(numeros: IntRange): String = when (numeros.last - numeros.first) {
    0 -> "${numeros.first}ª"
    1 -> "${numeros.first}ª e ${numeros.last}ª"
    else -> "${numeros.first}ª a ${numeros.last}ª"
}

/** "75%", "77,5%". */
internal fun formatarPorcentagem(valor: Double): String =
    if (valor % 1.0 == 0.0) "${valor.toInt()}%" else "${"%.1f".format(valor).replace('.', ',')}%"
