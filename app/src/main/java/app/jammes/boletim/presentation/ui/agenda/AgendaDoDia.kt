package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.dosProximosDias
import app.jammes.boletim.domain.model.semAula
import app.jammes.boletim.domain.model.semanaDe
import app.jammes.boletim.presentation.ui.theme.Espacos
import java.time.LocalDate
import java.time.YearMonth

/**
 * Um dia: o mês e o período em cima, a faixa com a semana do dia (tocar num dia troca; arrastar troca
 * de semana), e o que está marcado nele, cada coisa num card. A avaliação mostra a média da matéria no
 * período e quanto falta para a mínima. Embaixo, o que vem em seguida, com a data à esquerda.
 */
@Composable
internal fun AgendaDoDia(
    agenda: Agenda,
    itens: List<ItemDaAgenda>, // os do filtro
    filtro: DisciplinaDomain?,
    dia: LocalDate,
    hoje: LocalDate,
    onDia: (LocalDate) -> Unit,
    onVerTodas: () -> Unit,
    acoes: AcoesDosItens,
    modifier: Modifier = Modifier,
) {
    val porDia = remember(itens) { itens.groupBy { it.data } }
    val doDia = porDia[dia].orEmpty()
    val emSeguida = remember(itens, dia) { itens.dosProximosDias(dia, DIAS_EM_SEGUIDA) }

    LazyColumn(
        modifier = modifier,
        contentPadding = ESPACO_DAS_VISOES,
        verticalArrangement = Arrangement.spacedBy(Espacos.m),
    ) {
        item(key = "topo") {
            TopoDaVisao(filtro, onVerTodas) {
                // O dia escolhido está na faixa logo embaixo: em cima, só o mês e o período dele
                NavegacaoDoIntervalo(
                    titulo = tituloDoMes(YearMonth.from(dia)),
                    subtitulo = periodoDoIntervalo(dia, listOf(dia), agenda.periodos, agenda.tipoPeriodo),
                    mostrarHoje = dia != hoje,
                    onHoje = { onDia(hoje) },
                )
            }
        }
        item(key = "faixa") {
            FaixaDaSemana(dia = dia, hoje = hoje, porDia = porDia, periodos = agenda.periodos, onDia = onDia)
        }
        if (doDia.isEmpty()) {
            item(key = "vazio") {
                NadaMarcado("Nada marcado para este dia", onAgendar = acoes.agendarEm(dia), modifier = Modifier.animateItem())
            }
        } else {
            items(doDia, key = ::chaveDoItem) { item ->
                CartaoDoItem(
                    item = item,
                    tipoPeriodo = agenda.tipoPeriodo,
                    hoje = hoje,
                    onClick = acoes.aoTocar(item),
                    onMarcarFeita = acoes.aoMarcar(item),
                    modifier = Modifier.animateItem(),
                )
            }
        }
        if (emSeguida.isNotEmpty()) {
            item(key = "em-seguida") {
                Column(Modifier.animateItem()) {
                    TituloDaSecao("Em seguida")
                    ListaPorData(emSeguida, hoje, YearMonth.from(dia), acoes)
                }
            }
        }
    }
}

// Quantos dias com alguma coisa a visão do dia mostra embaixo, depois do escolhido
private const val DIAS_EM_SEGUIDA = 3

/** Os sete dias da semana do [dia], lado a lado; a semana nova desliza pelo lado do tempo. */
@Composable
private fun FaixaDaSemana(
    dia: LocalDate,
    hoje: LocalDate,
    porDia: Map<LocalDate, List<ItemDaAgenda>>,
    periodos: List<PeriodoDomain>,
    onDia: (LocalDate) -> Unit,
) {
    AnimatedContent(
        targetState = semanaDe(dia).first(),
        transitionSpec = { deslizarPeloTempo() },
        label = "faixa",
        modifier = Modifier.deslizarEntre(
            onAnterior = { onDia(dia.minusWeeks(1)) },
            onProximo = { onDia(dia.plusWeeks(1)) },
        ),
    ) { domingo ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacos.xs)) {
            semanaDe(domingo).forEach { diaDaFaixa ->
                DiaNaFaixa(
                    dia = diaDaFaixa,
                    itens = porDia[diaDaFaixa].orEmpty(),
                    escolhido = diaDaFaixa == dia,
                    hoje = hoje,
                    semAula = periodos.semAula(diaDaFaixa),
                    onClick = { onDia(diaDaFaixa) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Um dia da faixa: o dia da semana, o número e as marcas. O escolhido fica cheio de azul (as marcas
 * dele, brancas); hoje ganha a borda azul; um dia sem aula fica listrado.
 */
@Composable
private fun DiaNaFaixa(
    dia: LocalDate,
    itens: List<ItemDaAgenda>,
    escolhido: Boolean,
    hoje: LocalDate,
    semAula: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cores = MaterialTheme.colorScheme
    val forma = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .clip(forma)
            .background(if (escolhido) cores.primary else cores.surfaceContainerLow)
            .then(if (semAula && !escolhido) Modifier.listrado(cores.outlineVariant) else Modifier)
            .then(if (dia == hoje && !escolhido) Modifier.border(1.5.dp, cores.primary, forma) else Modifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = descricaoDoDia(dia, hoje, itens, semAula)
                selected = escolhido
            }
            .padding(vertical = Espacos.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = diaDaSemanaCurto(dia),
            style = MaterialTheme.typography.labelSmall,
            color = if (escolhido) cores.onPrimary.copy(alpha = 0.85f) else cores.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            text = dia.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (escolhido || dia == hoje) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                escolhido -> cores.onPrimary
                dia == hoje -> cores.primary
                else -> cores.onSurface
            },
            modifier = Modifier.clearAndSetSemantics {},
        )
        MarcasDoDia(itens, Modifier.height(TAMANHO_DA_MARCA), cor = if (escolhido) cores.onPrimary else null)
    }
}
