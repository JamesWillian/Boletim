package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.BlocoDeAulas
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.blocosDoDia
import app.jammes.boletim.domain.model.periodoComAulaEm
import app.jammes.boletim.domain.usecase.Horarios
import app.jammes.boletim.presentation.ui.agenda.contagem
import app.jammes.boletim.presentation.ui.agenda.tituloDoDia
import app.jammes.boletim.presentation.ui.anoletivo.nomeDoPeriodo
import app.jammes.boletim.presentation.ui.components.FORMA_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.MARGEM_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.Pilula
import app.jammes.boletim.presentation.ui.components.SeloDisciplina
import app.jammes.boletim.presentation.ui.components.rememberFecharFolha
import app.jammes.boletim.presentation.ui.theme.BoletimTheme
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.time.LocalDate

/** Uma matéria do dia na folha de falta: as aulas dela no dia e a falta que já tinha, se tinha. */
private data class MateriaDoDia(
    val disciplina: DisciplinaDomain,
    val numeros: List<IntRange>, // os blocos dela no dia: "1ª e 2ª", "5ª"
    val aulas: Int,
    val jaLancada: Int?, // as aulas da falta que já está lançada nesse dia
    val avaliacoes: List<ItemDaAgenda.Avaliacao>,
)

/**
 * A falta de um dia inteiro, de uma vez: a grade sabe quantas aulas de cada matéria o dia tem, então
 * cada uma já vem marcada com o número certo. Desmarca o que não faltou; numa aula dupla, dá para
 * baixar o número. Avisa quando havia avaliação. A matéria que já tem falta nesse dia fica com o
 * número novo, sem ganhar outra.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FaltaNoDiaBottomSheet(
    horarios: Horarios,
    dia: LocalDate,
    hoje: LocalDate,
    onDismiss: () -> Unit,
    onLancar: (periodoId: Long, faltas: Map<Long, Int>) -> Unit,
) {
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fechar = rememberFecharFolha(estado, onDismiss)
    val haptico = LocalHapticFeedback.current
    val periodo = horarios.periodos.periodoComAulaEm(dia)

    val materias = remember(horarios, dia) { materiasDoDia(horarios, dia) }
    // Disciplina → aulas de falta; a que não está aqui ficou desmarcada. Sobrevive a girar a tela
    var escolhas by rememberSaveable {
        mutableStateOf(HashMap(materias.associate { it.disciplina.id to (it.jaLancada ?: it.aulas) }))
    }
    val total = escolhas.values.sum()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = estado, shape = FORMA_DA_FOLHA) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = MARGEM_DA_FOLHA, end = Espacos.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Falta no dia", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Text(
                        text = tituloDoDia(dia) + if (dia == hoje) " · hoje" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { fechar {} }) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = MARGEM_DA_FOLHA, end = Espacos.s, top = Espacos.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Marque as aulas em que faltou.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                val todasMarcadas = escolhas.size == materias.size
                TextButton(onClick = {
                    escolhas = if (todasMarcadas) HashMap() else HashMap(materias.associate { it.disciplina.id to (it.jaLancada ?: it.aulas) })
                }) {
                    Text(if (todasMarcadas) "Desmarcar todas" else "Marcar todas")
                }
            }

            CartaoDaGrade(Modifier.padding(horizontal = Espacos.l)) {
                materias.forEachIndexed { i, materia ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val aulas = escolhas[materia.disciplina.id]
                    LinhaDaFalta(
                        materia = materia,
                        aulas = aulas,
                        onMarcar = { marcada ->
                            escolhas = HashMap(escolhas).apply {
                                if (marcada) put(materia.disciplina.id, materia.jaLancada ?: materia.aulas) else remove(materia.disciplina.id)
                            }
                        },
                        onAulas = { novas -> escolhas = HashMap(escolhas).apply { put(materia.disciplina.id, novas) } },
                    )
                }
            }

            Row(
                modifier = Modifier.padding(start = MARGEM_DA_FOLHA, end = MARGEM_DA_FOLHA, top = Espacos.l),
                horizontalArrangement = Arrangement.spacedBy(Espacos.s),
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Text(
                    text = listOfNotNull(
                        periodo?.let { "Cada falta vai para o ${nomeDoPeriodo(it.periodo, horarios.agenda.tipoPeriodo)} da sua matéria." },
                        "Se uma matéria já tem falta neste dia, ela é atualizada, sem lançar outra.",
                    ).joinToString(" "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = {
                    val periodoId = periodo?.id ?: return@Button
                    haptico.performHapticFeedback(HapticFeedbackType.Confirm)
                    val faltas = escolhas.toMap()
                    fechar { onLancar(periodoId, faltas) }
                },
                enabled = total > 0 && periodo != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MARGEM_DA_FOLHA, vertical = Espacos.l)
                    .height(56.dp),
            ) {
                Text(
                    text = if (total == 0) "Nenhuma falta marcada" else "Lançar ${contagem(total, "falta", "faltas")}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/** Uma matéria na folha: marcar, o selo, as aulas e, numa aula dupla, o − e o + do número de faltas. */
@Composable
private fun LinhaDaFalta(
    materia: MateriaDoDia,
    aulas: Int?, // null: desmarcada
    onMarcar: (Boolean) -> Unit,
    onAulas: (Int) -> Unit,
) {
    val disciplina = materia.disciplina
    val cor = CoresDisciplina.de(disciplina.cor)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = if (aulas == null) "Marcar a falta" else "Desmarcar a falta") { onMarcar(aulas == null) }
            .padding(start = Espacos.xs, end = Espacos.m, top = Espacos.s, bottom = Espacos.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = aulas != null, onCheckedChange = onMarcar)
        SeloDisciplina(cor = cor, icone = IconesDisciplina.de(disciplina.icone))
        Spacer(Modifier.width(Espacos.m))
        Column(Modifier.weight(1f)) {
            Text(
                text = disciplina.nome,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    materia.numeros.joinToString(" e ") { numerosCurtos(it) } + if (materia.aulas == 1) " aula" else " aulas",
                    materia.jaLancada?.let { "já tinha ${contagem(it, "falta", "faltas")}" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            materia.avaliacoes.forEach { avaliacao ->
                Pilula(
                    texto = "${avaliacao.nome} neste dia",
                    cor = BoletimTheme.coresExtras.atencao,
                    icone = Icons.AutoMirrored.Filled.Assignment,
                    modifier = Modifier.padding(top = Espacos.xs),
                )
            }
        }
        if (materia.aulas > 1 && aulas != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { onAulas(aulas - 1) }, enabled = aulas > 1) {
                    Icon(Icons.Filled.Remove, contentDescription = "Uma falta a menos em ${disciplina.nome}")
                }
                Text(
                    text = aulas.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(horizontal = Espacos.xs)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
                FilledTonalIconButton(onClick = { onAulas(aulas + 1) }, enabled = aulas < materia.aulas) {
                    Icon(Icons.Filled.Add, contentDescription = "Uma falta a mais em ${disciplina.nome}")
                }
            }
        } else {
            Text(
                text = if (aulas == null) "" else contagem(aulas, "falta", "faltas"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * As matérias do [dia] na ordem em que a primeira aula de cada uma acontece. Uma disciplina finalizada
 * fica de fora: ela não aceita mais lançamentos, como no detalhe.
 */
private fun materiasDoDia(horarios: Horarios, dia: LocalDate): List<MateriaDoDia> {
    val disciplinas = horarios.disciplinas.associateBy { it.id }
    return horarios.grade.blocosDoDia(dia.dayOfWeek)
        .groupBy { it.disciplinaId }
        .mapNotNull { (disciplinaId, blocos: List<BlocoDeAulas>) ->
            val disciplina = disciplinas[disciplinaId]?.takeIf { it.ativa } ?: return@mapNotNull null
            MateriaDoDia(
                disciplina = disciplina,
                numeros = blocos.map { it.numeros },
                aulas = blocos.sumOf { it.quantas },
                jaLancada = horarios.faltas.firstOrNull { it.disciplinaId == disciplinaId && it.data == dia }?.qtdAulas,
                avaliacoes = horarios.agenda.itens.filterIsInstance<ItemDaAgenda.Avaliacao>()
                    .filter { it.data == dia && it.disciplina.id == disciplinaId },
            )
        }
}
