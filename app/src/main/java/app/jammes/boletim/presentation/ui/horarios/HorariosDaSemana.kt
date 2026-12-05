package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.TipoDoHorario
import app.jammes.boletim.domain.model.dias
import app.jammes.boletim.domain.usecase.Horarios
import app.jammes.boletim.presentation.ui.agenda.periodoDoIntervalo
import app.jammes.boletim.presentation.ui.agenda.tituloDaSemana
import app.jammes.boletim.presentation.ui.components.LocalEspacoDaBarraDeNavegacao
import app.jammes.boletim.presentation.ui.components.siglasDasDisciplinas
import app.jammes.boletim.presentation.ui.theme.Espacos
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * A semana: a grade de segunda a sexta (o sábado, se tiver aula), com as datas da semana do [dia]. Em
 * cima, a semana, o período e o Editar; com a aba de uma matéria ([filtro]), o card dela no lugar, e
 * a grade só com ela na cor. Tocar num dia ou numa aula abre aquele dia na visão Dia.
 */
@Composable
internal fun HorariosDaSemana(
    horarios: Horarios,
    filtro: DisciplinaDomain?,
    dia: LocalDate,
    agora: LocalDateTime,
    onAbrirDia: (LocalDate) -> Unit,
    onHoje: () -> Unit,
    onEditar: () -> Unit,
    onAbrirNoBoletim: (Long) -> Unit,
    onUsarComoTotal: (DisciplinaDomain, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grade = horarios.grade
    val hoje = agora.toLocalDate()
    val dias = remember(grade) { grade.dias() }
    val datas = remember(dia, dias) { datasDaSemana(dia, dias) }
    val disciplinas = remember(horarios.disciplinas) { horarios.disciplinas.associateBy { it.id } }
    val siglas = remember(horarios.disciplinas) { siglasDasDisciplinas(horarios.disciplinas) }
    val marcas = remember(horarios.agenda, datas, filtro) { marcasDaSemana(horarios.agenda.itens, datas, filtro?.id) }
    val ehEstaSemana = datas.values.first() == datasDaSemana(hoje, dias).values.first()

    LazyColumn(modifier = modifier, contentPadding = espacoDosHorarios(), verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
        item(key = "topo") {
            if (filtro != null) {
                CartaoDaMateria(
                    horarios = horarios,
                    disciplina = filtro,
                    agora = agora,
                    onEditar = onEditar,
                    onAbrirNoBoletim = { onAbrirNoBoletim(filtro.id) },
                    onUsarComoTotal = { total -> onUsarComoTotal(filtro, total) },
                )
            } else {
                val aulasNaSemana = grade.horarios.sumOf { if (it.tipo == TipoDoHorario.AULA) it.aulas.size else 0 }
                CabecalhoDosHorarios(
                    titulo = tituloDaSemana(datas.values.toList()),
                    subtitulo = listOf(
                        periodoDoIntervalo(dia, datas.values, horarios.periodos, horarios.agenda.tipoPeriodo),
                        contagemDeAulas(aulasNaSemana),
                    ).joinToString(" · "),
                    mostrarHoje = !ehEstaSemana,
                    onHoje = onHoje,
                ) {
                    FilledTonalButton(onClick = onEditar, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text("Editar")
                    }
                }
            }
        }
        item(key = "grade") {
            CartaoDaGrade {
                GradeDaSemana(
                    grade = grade,
                    dias = dias,
                    disciplinas = disciplinas,
                    siglas = siglas,
                    etapa = horarios.etapa,
                    datas = datas,
                    hoje = hoje,
                    agora = agora.toLocalTime(),
                    foco = filtro?.id,
                    marcas = marcas,
                    onDia = { diaDaSemana -> datas[diaDaSemana]?.let(onAbrirDia) },
                )
                if (filtro == null) LegendaDasMarcas()
            }
        }
    }
}

/**
 * O alto de cada visão: o [titulo] numa linha (encolhe para caber), o [subtitulo] embaixo e, à direita,
 * o "Hoje" (quando a visão saiu de hoje) e o que a visão põe no [fim]: o Editar, as setas.
 */
@Composable
internal fun CabecalhoDosHorarios(
    titulo: String,
    subtitulo: String,
    mostrarHoje: Boolean,
    onHoje: () -> Unit,
    modifier: Modifier = Modifier,
    fim: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(start = Espacos.xs), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 16.sp,
                    maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                    stepSize = 1.sp,
                ),
            )
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AnimatedVisibility(visible = mostrarHoje) {
            TextButton(onClick = onHoje) { Text("Hoje") }
        }
        fim()
    }
}

/** O card branco com borda em volta da grade e das listas, o mesmo dos grupos da agenda. */
@Composable
internal fun CartaoDaGrade(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        conteudo()
    }
}

/** O que as bolinhas das aulas querem dizer, embaixo da grade. */
@Composable
private fun LegendaDasMarcas() {
    val cores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.padding(start = Espacos.l, end = Espacos.m, bottom = Espacos.m),
        horizontalArrangement = Arrangement.spacedBy(Espacos.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(cores.onSurface))
            Spacer(Modifier.width(6.dp))
            Text("Avaliação no dia", style = MaterialTheme.typography.labelMedium, color = cores.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).border(1.5.dp, cores.onSurface, CircleShape).clearAndSetSemantics {})
            Spacer(Modifier.width(6.dp))
            Text("Atividade para entregar", style = MaterialTheme.typography.labelMedium, color = cores.onSurfaceVariant)
        }
    }
}

/**
 * As marcas da semana: para cada dia com data e cada matéria, se há avaliação (a bolinha cheia vale
 * mais) ou atividade marcada na agenda. Com [foco], só as da matéria da aba.
 */
internal fun marcasDaSemana(
    itens: List<ItemDaAgenda>,
    datas: Map<DayOfWeek, LocalDate>,
    foco: Long?,
): Map<Pair<DayOfWeek, Long>, MarcaDaAula> {
    val diaPorData = datas.entries.associate { (dia, data) -> data to dia }
    return itens
        .filter { (foco == null || it.disciplina.id == foco) && it.data in diaPorData }
        .groupBy { diaPorData.getValue(it.data) to it.disciplina.id }
        .mapValues { (_, doDia) ->
            if (doDia.any { it is ItemDaAgenda.Avaliacao }) MarcaDaAula.AVALIACAO else MarcaDaAula.ATIVIDADE
        }
}

/** O respiro das listas dos horários: embaixo, o fim não fica atrás da barra de baixo, que fica por cima. */
@Composable
internal fun espacoDosHorarios() = PaddingValues(
    start = Espacos.l,
    end = Espacos.l,
    top = Espacos.s,
    bottom = Espacos.xl + LocalEspacoDaBarraDeNavegacao.current,
)
