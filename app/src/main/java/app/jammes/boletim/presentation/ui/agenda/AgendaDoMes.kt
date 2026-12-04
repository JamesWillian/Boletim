package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.diasDoMes
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.gradeDoMes
import app.jammes.boletim.domain.model.semAula
import app.jammes.boletim.presentation.ui.components.GrupoEmCartao
import app.jammes.boletim.presentation.ui.disciplina.diaCurto
import app.jammes.boletim.presentation.ui.theme.Espacos
import java.time.LocalDate
import java.time.YearMonth

/**
 * O mês numa grade, de domingo a sábado: cada dia com as marcas do que tem nele, e listrado quando não
 * tem aula. Tocar num dia escolhe ele, e embaixo aparece o que está marcado nele; depois, as próximas
 * avaliações. Arrastar a grade para o lado troca de mês.
 */
@Composable
internal fun AgendaDoMes(
    agenda: Agenda,
    itens: List<ItemDaAgenda>, // os do filtro
    filtro: DisciplinaDomain?,
    dia: LocalDate,
    hoje: LocalDate,
    onDia: (LocalDate) -> Unit,
    onVerDia: (LocalDate) -> Unit,
    onVerTodas: () -> Unit,
    acoes: AcoesDosItens,
    modifier: Modifier = Modifier,
) {
    val mes = YearMonth.from(dia)
    val porDia = remember(itens) { itens.groupBy { it.data } }
    val doDia = porDia[dia].orEmpty()
    // As que ainda vão acontecer: as que já passaram sem nota estão nos dias delas
    val proximas = remember(itens, dia) {
        itens.filter { it is ItemDaAgenda.Avaliacao && it.data > dia && it.avaliacao.nota == null }.take(3)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = ESPACO_DAS_VISOES,
        verticalArrangement = Arrangement.spacedBy(Espacos.m),
    ) {
        item(key = "topo") {
            TopoDaVisao(filtro, onVerTodas) {
                NavegacaoDoIntervalo(
                    titulo = tituloDoMes(mes),
                    subtitulo = periodoDoIntervalo(dia, diasDoMes(mes), agenda.periodos, agenda.tipoPeriodo),
                    mostrarHoje = YearMonth.from(hoje) != mes,
                    onHoje = { onDia(hoje) },
                    setas = SetasDoIntervalo(
                        rotuloDoAnterior = "Mês anterior",
                        rotuloDoProximo = "Próximo mês",
                        onAnterior = { onDia(dia.minusMonths(1)) },
                        onProximo = { onDia(dia.plusMonths(1)) },
                    ),
                )
            }
        }
        item(key = "grade") {
            GradeDoMes(
                mes = mes,
                porDia = porDia,
                periodos = agenda.periodos,
                escolhido = dia,
                hoje = hoje,
                onEscolher = onDia,
                onAnterior = { onDia(dia.minusMonths(1)) },
                onProximo = { onDia(dia.plusMonths(1)) },
            )
        }
        item(key = "legenda") { LegendaDoMes() }
        item(key = "dia-titulo") {
            TituloDaSecao(
                texto = diaCurto(dia, hoje).replaceFirstChar { it.uppercase() },
                acao = "Ver o dia",
                onAcao = { onVerDia(dia) },
            )
        }
        if (doDia.isEmpty()) {
            item(key = "dia-vazio") {
                NadaMarcado("Nada marcado neste dia", onAgendar = acoes.agendarEm(dia), modifier = Modifier.animateItem())
            }
        } else {
            item(key = "dia-itens") {
                GrupoEmCartao(titulo = null, itens = doDia, modifier = Modifier.animateItem()) { item ->
                    LinhaDoItem(item, hoje, onClick = acoes.aoTocar(item), onMarcarFeita = acoes.aoMarcar(item))
                }
            }
        }
        if (proximas.isNotEmpty()) {
            item(key = "proximas") {
                Column(Modifier.animateItem()) {
                    TituloDaSecao("Próximas avaliações")
                    ListaPorData(proximas, hoje, mes, acoes)
                }
            }
        }
    }
}

/** As letras dos dias em cima e as semanas do mês embaixo; o mês novo desliza pelo lado do tempo. */
@Composable
private fun GradeDoMes(
    mes: YearMonth,
    porDia: Map<LocalDate, List<ItemDaAgenda>>,
    periodos: List<PeriodoDomain>,
    escolhido: LocalDate,
    hoje: LocalDate,
    onEscolher: (LocalDate) -> Unit,
    onAnterior: () -> Unit,
    onProximo: () -> Unit,
) {
    Column(Modifier.deslizarEntre(onAnterior, onProximo)) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            LETRAS_DOS_DIAS.forEach { letra ->
                Text(
                    text = letra,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(Espacos.xs))
        AnimatedContent(targetState = mes, transitionSpec = { deslizarPeloTempo() }, label = "mes") { mostrado ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                gradeDoMes(mostrado).chunked(7).forEach { semana ->
                    Row(Modifier.fillMaxWidth()) {
                        semana.forEach { dia ->
                            DiaDoMes(
                                dia = dia,
                                doMes = dia.month == mostrado.month,
                                itens = porDia[dia].orEmpty(),
                                semAula = periodos.semAula(dia),
                                escolhido = dia == escolhido,
                                hoje = hoje,
                                onClick = { onEscolher(dia) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Um dia da grade: o número (cheio de azul quando escolhido, com um anel quando é hoje) e as marcas
 * embaixo. Os dias do mês de antes e do de depois ficam apagados; os sem aula, listrados.
 */
@Composable
private fun DiaDoMes(
    dia: LocalDate,
    doMes: Boolean,
    itens: List<ItemDaAgenda>,
    semAula: Boolean,
    escolhido: Boolean,
    hoje: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .then(if (semAula && doMes) Modifier.listrado(MaterialTheme.colorScheme.outlineVariant) else Modifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = descricaoDoDia(dia, hoje, itens, semAula)
                selected = escolhido
            }
            .padding(vertical = Espacos.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NumeroDoDia(
            numero = dia.dayOfMonth,
            cheio = escolhido,
            anel = dia == hoje,
            apagado = !doMes,
        )
        Spacer(Modifier.height(3.dp))
        MarcasDoDia(itens, Modifier.height(TAMANHO_DA_MARCA))
    }
}

/** A chave do que as marcas e as listras querem dizer. */
@Composable
private fun LegendaDoMes() {
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRow(
        modifier = Modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Espacos.l),
        verticalArrangement = Arrangement.spacedBy(Espacos.xs),
    ) {
        ChaveDaLegenda("Avaliação") { Box(Modifier.size(8.dp).clip(CircleShape).background(cor)) }
        ChaveDaLegenda("Atividade") { Box(Modifier.size(8.dp).border(1.5.dp, cor, CircleShape)) }
        ChaveDaLegenda("Sem aula") {
            Box(
                Modifier
                    .size(width = 16.dp, height = 12.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .listrado(MaterialTheme.colorScheme.outline)
            )
        }
    }
}

@Composable
private fun ChaveDaLegenda(texto: String, marca: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        marca()
        Spacer(Modifier.width(6.dp))
        Text(text = texto, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
