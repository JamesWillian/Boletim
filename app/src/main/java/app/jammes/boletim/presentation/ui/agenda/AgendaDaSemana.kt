package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.SituacaoNaAgenda
import app.jammes.boletim.domain.model.semAula
import app.jammes.boletim.domain.model.semanaDe
import app.jammes.boletim.presentation.ui.components.Pilula
import app.jammes.boletim.presentation.ui.theme.BoletimTheme
import app.jammes.boletim.presentation.ui.theme.Espacos
import java.time.LocalDate

/**
 * A semana do dia escolhido, de domingo a sábado, um dia por linha: o que tem em cada um, ou "Nada
 * marcado". Em cima, o resumo da semana: quantas avaliações estão agendadas, quantas ficaram sem nota
 * e quantas atividades já foram feitas. Tocar na data de um dia abre ele na visão do dia; arrastar o
 * card para o lado troca de semana.
 */
@Composable
internal fun AgendaDaSemana(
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
    val semana = semanaDe(dia)
    val porDia = remember(itens) { itens.groupBy { it.data } }

    LazyColumn(
        modifier = modifier,
        contentPadding = ESPACO_DAS_VISOES,
        verticalArrangement = Arrangement.spacedBy(Espacos.m),
    ) {
        item(key = "topo") {
            TopoDaVisao(filtro, onVerTodas) {
                NavegacaoDoIntervalo(
                    titulo = tituloDaSemana(semana),
                    subtitulo = periodoDoIntervalo(dia, semana, agenda.periodos, agenda.tipoPeriodo),
                    mostrarHoje = hoje !in semana,
                    onHoje = { onDia(hoje) },
                    setas = SetasDoIntervalo(
                        rotuloDoAnterior = "Semana anterior",
                        rotuloDoProximo = "Próxima semana",
                        onAnterior = { onDia(dia.minusWeeks(1)) },
                        onProximo = { onDia(dia.plusWeeks(1)) },
                    ),
                )
            }
        }
        item(key = "semana") {
            // A semana nova desliza pelo lado do tempo, com o resumo dela junto
            AnimatedContent(
                targetState = semana.first(),
                transitionSpec = { deslizarPeloTempo() },
                label = "semana",
                modifier = Modifier.deslizarEntre(
                    onAnterior = { onDia(dia.minusWeeks(1)) },
                    onProximo = { onDia(dia.plusWeeks(1)) },
                ),
            ) { domingo ->
                val dias = semanaDe(domingo)
                Column(verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
                    ResumoDaSemana(dias.flatMap { porDia[it].orEmpty() }, hoje)
                    CartaoDaSemana(
                        dias = dias,
                        porDia = porDia,
                        semAula = { agenda.periodos.semAula(it) },
                        hoje = hoje,
                        onVerDia = onVerDia,
                        acoes = acoes,
                    )
                }
            }
        }
    }
}

/** As pílulas do resumo da semana; sem nada marcado, nenhuma. */
@Composable
private fun ResumoDaSemana(itens: List<ItemDaAgenda>, hoje: LocalDate) {
    val resumo = resumoDaSemana(itens, hoje)
    if (resumo.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacos.s), verticalArrangement = Arrangement.spacedBy(Espacos.xs)) {
        resumo.forEach { (situacao, texto) ->
            when (situacao) {
                SituacaoNaAgenda.AGENDADA -> Pilula(texto, cor = MaterialTheme.colorScheme.primary, icone = Icons.Outlined.Schedule)
                SituacaoNaAgenda.SEM_NOTA -> Pilula(texto, cor = BoletimTheme.coresExtras.atencao)
                else -> Pilula(texto, cor = BoletimTheme.coresExtras.sucesso, icone = Icons.Filled.CheckCircle)
            }
        }
    }
}

/** Os sete dias num card, um por linha, separados por linhas finas. */
@Composable
private fun CartaoDaSemana(
    dias: List<LocalDate>,
    porDia: Map<LocalDate, List<ItemDaAgenda>>,
    semAula: (LocalDate) -> Boolean,
    hoje: LocalDate,
    onVerDia: (LocalDate) -> Unit,
    acoes: AcoesDosItens,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        dias.forEachIndexed { i, dia ->
            if (i > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = LARGURA_DA_DATA),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            DiaDaSemana(
                dia = dia,
                itens = porDia[dia].orEmpty(),
                semAula = semAula(dia),
                hoje = hoje,
                onVerDia = { onVerDia(dia) },
                acoes = acoes,
            )
        }
    }
}

/** Uma linha da semana: a data na coluna da esquerda e, ao lado, o que tem no dia. */
@Composable
private fun DiaDaSemana(
    dia: LocalDate,
    itens: List<ItemDaAgenda>,
    semAula: Boolean,
    hoje: LocalDate,
    onVerDia: () -> Unit,
    acoes: AcoesDosItens,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier
                .width(LARGURA_DA_DATA)
                .padding(Espacos.xs)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClickLabel = "Ver o dia", onClick = onVerDia)
                .padding(vertical = Espacos.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = diaDaSemanaCurto(dia),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Hoje vem cheio de azul: na semana, é o dia que a gente procura primeiro
            NumeroDoDia(numero = dia.dayOfMonth, cheio = dia == hoje, anel = false, apagado = false, tamanho = 32.dp)
        }
        Column(Modifier.weight(1f).padding(vertical = Espacos.xs)) {
            if (itens.isEmpty()) {
                Text(
                    text = if (semAula) "Sem aula" else "Nada marcado",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = Espacos.m, vertical = Espacos.m),
                )
            } else {
                itens.forEach { item ->
                    LinhaDoItem(item, hoje, onClick = acoes.aoTocar(item), onMarcarFeita = acoes.aoMarcar(item))
                }
            }
        }
    }
}

private val LARGURA_DA_DATA = 56.dp
