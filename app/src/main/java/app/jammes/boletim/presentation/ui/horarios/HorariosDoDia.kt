package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.BlocoDeAulas
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.Horario
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.TipoDoHorario
import app.jammes.boletim.domain.model.blocosDoDia
import app.jammes.boletim.domain.model.dias
import app.jammes.boletim.domain.model.nomeDaPausa
import app.jammes.boletim.domain.model.semAula
import app.jammes.boletim.domain.model.temAulaEm
import app.jammes.boletim.domain.usecase.Horarios
import app.jammes.boletim.presentation.ui.agenda.periodoDoIntervalo
import app.jammes.boletim.presentation.ui.agenda.tituloDaSemana
import app.jammes.boletim.presentation.ui.components.Pilula
import app.jammes.boletim.presentation.ui.components.SeloDisciplina
import app.jammes.boletim.presentation.ui.theme.BoletimTheme
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * O dia: as aulas, de cima para baixo, com a hora, o professor e o que a agenda tem para aquela matéria
 * naquele dia; as pausas entre elas. As setas trocam para o dia de aula anterior e o próximo. Num dia
 * que já chegou, o Registrar falta lança as faltas do dia de uma vez.
 *
 * A aula do momento fica só levemente marcada, e as de hoje que já passaram, apagadas: sem contador,
 * para os horários não chamarem o celular no meio da aula.
 */
@Composable
internal fun HorariosDoDia(
    horarios: Horarios,
    dia: LocalDate,
    agora: LocalDateTime,
    onDia: (LocalDate) -> Unit,
    onHoje: () -> Unit,
    onFaltaNoDia: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grade = horarios.grade
    val hoje = agora.toLocalDate()
    val dias = remember(grade) { grade.dias() }
    val blocos = remember(grade, dia) { grade.blocosDoDia(dia.dayOfWeek) }
    val semAula = horarios.periodos.semAula(dia)
    val disciplinas = remember(horarios.disciplinas) { horarios.disciplinas.associateBy { it.id } }
    val itens = remember(horarios.agenda, dia) { horarios.agenda.itens.filter { it.data == dia } }

    LazyColumn(modifier = modifier, contentPadding = espacoDosHorarios(), verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
        item(key = "topo") {
            CabecalhoDosHorarios(
                titulo = diaComData(dia),
                subtitulo = listOfNotNull(
                    quandoE(dia, hoje).takeIf { it == "Hoje" || it == "Amanhã" },
                    contagemDeAulas(blocos.sumOf { it.quantas }).takeIf { !semAula && blocos.isNotEmpty() },
                    periodoDoIntervalo(dia, listOf(dia), horarios.periodos, horarios.agenda.tipoPeriodo),
                ).joinToString(" · "),
                mostrarHoje = dia != hoje && dia != diaParaAbrir(hoje, dias),
                onHoje = onHoje,
            ) {
                Setas(
                    rotuloDoAnterior = "Dia anterior",
                    rotuloDoProximo = "Próximo dia",
                    onAnterior = { onDia(outroDiaDeAula(dia, dias, -1)) },
                    onProximo = { onDia(outroDiaDeAula(dia, dias, 1)) },
                )
            }
        }
        item(key = "aulas") {
            when {
                semAula -> AvisoDoDia("Sem aula neste dia: ele fica fora dos períodos do ano letivo.")
                blocos.isEmpty() -> AvisoDoDia("Nenhuma aula neste dia.")
                else -> CartaoDaGrade {
                    LinhasDoDia(
                        grade = grade.horarios,
                        blocos = blocos,
                        disciplinas = disciplinas,
                        itens = itens,
                        horarios = horarios,
                        hoje = dia == hoje,
                        agora = agora,
                    )
                }
            }
        }
        // Falta só num dia que já chegou, com aula e dentro de um período (a falta é lançada nele)
        if (!semAula && blocos.isNotEmpty() && dia <= hoje && horarios.periodos.isNotEmpty()) {
            item(key = "falta") {
                OutlinedButton(onClick = { onFaltaNoDia(dia) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.EventBusy, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Registrar falta neste dia")
                }
            }
        }
    }
}

/**
 * Com a aba de uma matéria, a visão Dia lista as aulas dela na semana do [dia], no mesmo jeito da lista
 * do dia, com o dia no lugar do nome da matéria. As setas trocam de semana.
 */
@Composable
internal fun AulasDaMateriaNaSemana(
    horarios: Horarios,
    disciplina: DisciplinaDomain,
    dia: LocalDate,
    agora: LocalDateTime,
    onDia: (LocalDate) -> Unit,
    onHoje: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grade = horarios.grade
    val hoje = agora.toLocalDate()
    val dias = remember(grade) { grade.dias() }
    val datas = remember(dia, dias) { datasDaSemana(dia, dias) }
    // Os blocos da matéria em cada dia da semana, na ordem: o dia, a data e o bloco
    val aulas = remember(grade, datas, disciplina.id) {
        datas.flatMap { (diaDaSemana, data) ->
            grade.blocosDoDia(diaDaSemana).filter { it.disciplinaId == disciplina.id }.map { data to it }
        }
    }
    val itens = remember(horarios.agenda, disciplina.id) { horarios.agenda.itens.filter { it.disciplina.id == disciplina.id } }
    val ehEstaSemana = datas.values.first() == datasDaSemana(hoje, dias).values.first()

    LazyColumn(modifier = modifier, contentPadding = espacoDosHorarios(), verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
        item(key = "topo") {
            CabecalhoDosHorarios(
                titulo = tituloDaSemana(datas.values.toList()),
                subtitulo = "${disciplina.nome} · ${contagemDeAulas(aulas.sumOf { it.second.quantas })}",
                mostrarHoje = !ehEstaSemana,
                onHoje = onHoje,
            ) {
                Setas(
                    rotuloDoAnterior = "Semana anterior",
                    rotuloDoProximo = "Próxima semana",
                    onAnterior = { onDia(dia.minusWeeks(1)) },
                    onProximo = { onDia(dia.plusWeeks(1)) },
                )
            }
        }
        item(key = "aulas") {
            if (aulas.isEmpty()) {
                AvisoDoDia("${disciplina.nome} não tem aula na grade. Toque em Editar, na semana, para pôr.")
            } else {
                CartaoDaGrade {
                    aulas.forEachIndexed { i, (data, bloco) ->
                        if (i > 0) DivisoriaDaLista()
                        val ehHoje = data == hoje
                        LinhaDaAula(
                            bloco = bloco,
                            disciplina = disciplina,
                            titulo = buildAnnotatedString {
                                append(diaComData(data))
                                if (ehHoje) withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append(" · hoje") }
                            },
                            subtitulo = listOfNotNull(numerosDasAulas(bloco.numeros), disciplina.professor?.takeIf { it.isNotBlank() }).joinToString(" · "),
                            itens = itens.filter { it.data == data },
                            passou = data < hoje || (ehHoje && bloco.fim <= agora.toLocalTime()),
                            emAndamento = ehHoje && agora.toLocalTime() >= bloco.inicio && agora.toLocalTime() < bloco.fim,
                            semAula = !disciplina.temAulaEm(data, horarios.periodos),
                        )
                    }
                }
            }
        }
    }
}

/** As aulas do dia e as pausas entre elas; uma pausa antes da primeira ou depois da última fica de fora. */
@Composable
private fun LinhasDoDia(
    grade: List<Horario>,
    blocos: List<BlocoDeAulas>,
    disciplinas: Map<Long, DisciplinaDomain>,
    itens: List<ItemDaAgenda>,
    horarios: Horarios,
    hoje: Boolean,
    agora: LocalDateTime,
) {
    val primeira = blocos.first().linhas.first
    val ultima = blocos.last().linhas.last
    val porLinha = blocos.associateBy { it.linhas.first }
    var anterior = false
    grade.forEachIndexed { i, horario ->
        val bloco = porLinha[i]
        val pausa = horario.tipo != TipoDoHorario.AULA && i in primeira..ultima
        if (bloco == null && !pausa) return@forEachIndexed
        if (anterior) DivisoriaDaLista()
        anterior = true
        if (bloco != null) {
            val disciplina = disciplinas[bloco.disciplinaId] ?: return@forEachIndexed
            LinhaDaAula(
                bloco = bloco,
                disciplina = disciplina,
                titulo = buildAnnotatedString { append(disciplina.nome) },
                subtitulo = listOfNotNull(numerosDasAulas(bloco.numeros), disciplina.professor?.takeIf { it.isNotBlank() }).joinToString(" · "),
                itens = itens.filter { it.disciplina.id == bloco.disciplinaId },
                passou = hoje && bloco.fim <= agora.toLocalTime(),
                emAndamento = hoje && agora.toLocalTime() >= bloco.inicio && agora.toLocalTime() < bloco.fim,
                semAula = false,
            )
        } else {
            LinhaDaPausa(horario, horario.tipo.nomeDaPausa(horarios.etapa).orEmpty())
        }
    }
}

/**
 * Uma aula na lista: a hora de começar e a de terminar à esquerda, o selo, a matéria (ou o dia) e as
 * aulas com o professor; embaixo, as provas e as atividades da agenda para ela.
 */
@Composable
private fun LinhaDaAula(
    bloco: BlocoDeAulas,
    disciplina: DisciplinaDomain,
    titulo: androidx.compose.ui.text.AnnotatedString,
    subtitulo: String,
    itens: List<ItemDaAgenda>,
    passou: Boolean,
    emAndamento: Boolean,
    semAula: Boolean,
) {
    val cores = MaterialTheme.colorScheme
    val cor = CoresDisciplina.de(disciplina.cor)
    val apagado = if (passou || semAula) 0.5f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (emAndamento) Modifier.background(cores.primary.copy(alpha = 0.07f)) else Modifier)
            .heightIn(min = 64.dp)
            .padding(start = Espacos.s, end = Espacos.l, top = Espacos.m, bottom = Espacos.m)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Espacos.m),
    ) {
        Column(Modifier.width(44.dp).padding(top = 2.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = hora(bloco.inicio),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = (if (emAndamento) cores.primary else cores.onSurface).copy(alpha = apagado),
            )
            Text(
                text = hora(bloco.fim),
                style = MaterialTheme.typography.labelMedium,
                color = cores.onSurfaceVariant.copy(alpha = apagado),
            )
        }
        SeloDisciplina(
            cor = cor.copy(alpha = apagado),
            icone = IconesDisciplina.de(disciplina.icone),
            modifier = Modifier.padding(top = 2.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = cores.onSurface.copy(alpha = apagado),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (semAula) "Sem aula neste dia" else subtitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = cores.onSurfaceVariant.copy(alpha = apagado),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (itens.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = Espacos.s),
                    horizontalArrangement = Arrangement.spacedBy(Espacos.xs),
                    verticalArrangement = Arrangement.spacedBy(Espacos.xs),
                ) {
                    itens.forEach { item -> PilulaDoItem(item) }
                }
            }
        }
    }
}

/** Uma prova ou atividade da agenda na aula: a avaliação em destaque; a atividade, feita ou por fazer. */
@Composable
private fun PilulaDoItem(item: ItemDaAgenda) {
    when (item) {
        is ItemDaAgenda.Avaliacao -> Pilula(
            texto = "${item.nome} · avaliação",
            cor = BoletimTheme.coresExtras.atencao,
            icone = Icons.AutoMirrored.Filled.Assignment,
        )
        is ItemDaAgenda.Atividade -> if (item.atividade.concluida) {
            Pilula(texto = "${item.nome} · feita", cor = BoletimTheme.coresExtras.sucesso, icone = Icons.Filled.CheckCircle)
        } else {
            Pilula(texto = "${item.nome} · atividade", cor = MaterialTheme.colorScheme.primary, icone = Icons.Outlined.RadioButtonUnchecked)
        }
    }
}

/** A pausa entre as aulas, mais baixa e em cinza: a hora em que começa e até quando vai. */
@Composable
private fun LinhaDaPausa(horario: Horario, nome: String) {
    val cores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(cores.surfaceContainerLow)
            .padding(start = Espacos.s, end = Espacos.l, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(Espacos.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = hora(horario.inicio),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = cores.onSurfaceVariant,
            modifier = Modifier.width(44.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
        Icon(iconeDaPausa(horario.tipo), contentDescription = null, tint = cores.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(
            text = "$nome até ${hora(horario.fim)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = cores.onSurfaceVariant,
        )
    }
}

@Composable
private fun DivisoriaDaLista() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Um aviso no lugar da lista: um dia sem aula, uma matéria fora da grade. */
@Composable
private fun AvisoDoDia(texto: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
            .padding(Espacos.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** As setas para o dia (ou a semana) anterior e o próximo. */
@Composable
private fun Setas(rotuloDoAnterior: String, rotuloDoProximo: String, onAnterior: () -> Unit, onProximo: () -> Unit) {
    IconButton(onClick = onAnterior) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = rotuloDoAnterior)
    }
    IconButton(onClick = onProximo) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = rotuloDoProximo)
    }
}

