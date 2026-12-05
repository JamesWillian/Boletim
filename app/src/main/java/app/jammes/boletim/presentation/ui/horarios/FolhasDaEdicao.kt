package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.jammes.boletim.domain.model.Etapa
import app.jammes.boletim.domain.model.Horario
import app.jammes.boletim.domain.model.TipoDeTurno
import app.jammes.boletim.domain.model.TipoDoHorario
import app.jammes.boletim.domain.model.Turno
import app.jammes.boletim.domain.model.horarios
import app.jammes.boletim.domain.model.nomeDaPausa
import app.jammes.boletim.domain.model.saida
import app.jammes.boletim.domain.model.turnoPadrao
import app.jammes.boletim.presentation.ui.components.FORMA_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.MARGEM_DA_FOLHA
import app.jammes.boletim.presentation.ui.components.OpcaoDoSeletor
import app.jammes.boletim.presentation.ui.components.SeletorEmPilula
import app.jammes.boletim.presentation.ui.components.rememberFecharFolha
import app.jammes.boletim.presentation.ui.theme.Espacos
import java.time.DayOfWeek
import java.time.LocalTime

// As folhas da edição da grade: os horários do turno, a hora de uma linha e copiar um dia.

/**
 * Os horários do turno: o turno dá o começo (a entrada e a forma do dia) e a pessoa ajusta a duração
 * da aula, quantas são, onde fica a pausa e se tem aula no sábado. "Fica assim" mostra as linhas que
 * saem, enquanto se mexe. Aplicar troca as linhas da grade e mantém as matérias de cada aula.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TurnoBottomSheet(
    turnoInicial: Turno,
    comSabado: Boolean,
    etapa: Etapa?,
    primeiraVez: Boolean,
    onAplicar: (Turno, comSabado: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fechar = rememberFecharFolha(estado, onDismiss)
    var turno by remember { mutableStateOf(turnoInicial) }
    var sabado by rememberSaveable { mutableStateOf(comSabado) }
    var escolhendoEntrada by rememberSaveable { mutableStateOf(false) }
    var pausaAberta by rememberSaveable { mutableStateOf(false) }
    var almocoAberto by rememberSaveable { mutableStateOf(false) }
    val nomeDaPausa = TipoDoHorario.INTERVALO.nomeDaPausa(etapa).orEmpty()
    val saida = turno.saida()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = estado, shape = FORMA_DA_FOLHA) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            CabecalhoSimples(
                titulo = "Horários das aulas",
                subtitulo = "O app monta a grade com isso. Depois, dá para ajustar cada horário.",
                onFechar = { fechar {} },
            )
            Column(
                Modifier.padding(horizontal = MARGEM_DA_FOLHA, vertical = Espacos.m),
                verticalArrangement = Arrangement.spacedBy(Espacos.l),
            ) {
                SeletorEmPilula(
                    opcoes = TipoDeTurno.entries.map { OpcaoDoSeletor(nomeDoTurno(it)) },
                    selecionada = turno.tipo.ordinal,
                    onSelecionar = { turno = turnoPadrao(TipoDeTurno.entries[it]) },
                )

                CartaoDaGrade {
                    LinhaDaFolha(Icons.AutoMirrored.Outlined.Login, "Entrada", onClick = { escolhendoEntrada = true }) {
                        Valor(hora(turno.entrada))
                    }
                    Divisoria()
                    LinhaDaFolha(Icons.Outlined.Timer, "Duração da aula") {
                        Contador(
                            texto = "${turno.duracaoDaAula} min",
                            oQue = "a duração da aula",
                            podeDiminuir = turno.duracaoDaAula > DURACAO_MINIMA,
                            podeAumentar = turno.duracaoDaAula < DURACAO_MAXIMA,
                            onMudar = { sentido -> turno = turno.copy(duracaoDaAula = turno.duracaoDaAula + sentido * PASSO_DE_MINUTOS) },
                        )
                    }
                    Divisoria()
                    LinhaDaFolha(Icons.Outlined.FormatListNumbered, "Aulas por dia") {
                        Contador(
                            texto = turno.aulas.toString(),
                            oQue = "as aulas por dia",
                            podeDiminuir = turno.aulas > 1,
                            podeAumentar = turno.aulas < MAXIMO_DE_AULAS,
                            onMudar = { sentido -> turno = turno.copy(aulas = turno.aulas + sentido) },
                        )
                    }
                    Divisoria()
                    LinhaDaFolha(
                        iconeDaPausa(TipoDoHorario.INTERVALO),
                        nomeDaPausa,
                        onClick = { pausaAberta = !pausaAberta },
                    ) {
                        Valor(resumoDaPausa(turno.pausaDepoisDa, turno.duracaoDaPausa, turno.aulas, "Sem ${nomeDaPausa.lowercase()}"))
                    }
                    AnimatedVisibility(visible = pausaAberta) {
                        AjusteDaPausa(
                            depoisDa = turno.pausaDepoisDa,
                            duracao = turno.duracaoDaPausa,
                            aulas = turno.aulas,
                            onDepoisDa = { turno = turno.copy(pausaDepoisDa = it) },
                            onDuracao = { turno = turno.copy(duracaoDaPausa = it) },
                        )
                    }
                    if (turno.tipo == TipoDeTurno.INTEGRAL) {
                        Divisoria()
                        LinhaDaFolha(iconeDaPausa(TipoDoHorario.ALMOCO), "Almoço", onClick = { almocoAberto = !almocoAberto }) {
                            Valor(resumoDaPausa(turno.almocoDepoisDa, turno.duracaoDoAlmoco, turno.aulas, "Sem almoço"))
                        }
                        AnimatedVisibility(visible = almocoAberto) {
                            AjusteDaPausa(
                                depoisDa = turno.almocoDepoisDa,
                                duracao = turno.duracaoDoAlmoco,
                                aulas = turno.aulas,
                                onDepoisDa = { turno = turno.copy(almocoDepoisDa = it) },
                                onDuracao = { turno = turno.copy(duracaoDoAlmoco = it) },
                            )
                        }
                    }
                    Divisoria()
                    LinhaDaFolha(Icons.Outlined.Weekend, "Aula no sábado", onClick = { sabado = !sabado }) {
                        Switch(checked = sabado, onCheckedChange = { sabado = it })
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(Espacos.s)) {
                    Text(
                        text = "FICA ASSIM",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Espacos.xs),
                    )
                    CartaoDaGrade { PreviaDoTurno(turno.horarios(), etapa, saida) }
                }
            }

            Button(
                onClick = {
                    val aplicado = turno
                    val comAula = sabado
                    fechar { onAplicar(aplicado, comAula) }
                },
                enabled = saida != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = MARGEM_DA_FOLHA, end = MARGEM_DA_FOLHA, bottom = Espacos.l)
                    .height(56.dp),
            ) {
                Text(
                    text = when {
                        saida == null -> "O dia passaria da meia-noite"
                        primeiraVez -> "Continuar"
                        else -> "Aplicar na grade"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }

    if (escolhendoEntrada) {
        EscolherHora(
            titulo = "Entrada",
            inicial = turno.entrada,
            onEscolher = { turno = turno.copy(entrada = it) },
            onDismiss = { escolhendoEntrada = false },
        )
    }
}

/** O ícone de uma pausa: a xícara no recreio (ou intervalo), o prato no almoço. */
internal fun iconeDaPausa(tipo: TipoDoHorario): ImageVector =
    if (tipo == TipoDoHorario.ALMOCO) Icons.Outlined.Restaurant else Icons.Outlined.LocalCafe

/** Uma linha do "Fica assim": a aula pelo número, a pausa pelo [icone] (o [nome] fica para o leitor de tela), a saída. */
private data class LinhaDaPrevia(val nome: String, val horas: String, val icone: ImageVector? = null, val aula: Boolean = false)

/**
 * As linhas que o turno monta, em duas colunas, e a saída no fim. A pausa aparece pelo ícone, como nas
 * linhas da folha: o nome dela fica para a grade, onde há espaço.
 */
@Composable
private fun PreviaDoTurno(linhas: List<Horario>, etapa: Etapa?, saida: LocalTime?) {
    var numero = 0
    val previa = linhas.map { linha ->
        val horas = intervaloDeHoras(linha.inicio, linha.fim)
        if (linha.tipo == TipoDoHorario.AULA) {
            LinhaDaPrevia("${++numero}ª", horas, aula = true)
        } else {
            LinhaDaPrevia(linha.tipo.nomeDaPausa(etapa).orEmpty(), horas, icone = iconeDaPausa(linha.tipo))
        }
    } + listOfNotNull(saida?.let { LinhaDaPrevia("Saída", hora(it)) })
    val metade = (previa.size + 1) / 2
    val cores = MaterialTheme.colorScheme
    Row(Modifier.padding(horizontal = Espacos.l, vertical = Espacos.m), horizontalArrangement = Arrangement.spacedBy(Espacos.xl)) {
        listOf(previa.take(metade), previa.drop(metade)).forEach { coluna ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Espacos.xs)) {
                coluna.forEach { linha ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (linha.icone != null) {
                                Icon(linha.icone, contentDescription = linha.nome, tint = cores.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            } else {
                                Text(
                                    text = linha.nome,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (linha.aula) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (linha.aula) cores.onSurface else cores.onSurfaceVariant,
                                )
                            }
                        }
                        Text(linha.horas, style = MaterialTheme.typography.bodyMedium, color = cores.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Depois de que aula vem a pausa (ou nenhuma) e quanto ela dura, cada um com o − e o +. */
@Composable
private fun AjusteDaPausa(
    depoisDa: Int,
    duracao: Int,
    aulas: Int,
    onDepoisDa: (Int) -> Unit,
    onDuracao: (Int) -> Unit,
) {
    Column(Modifier.padding(start = 52.dp, end = Espacos.m, bottom = Espacos.s)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Depois da", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Contador(
                texto = if (depoisDa in 1 until aulas) "${depoisDa}ª aula" else "nenhuma",
                oQue = "depois de que aula",
                podeDiminuir = depoisDa > 0,
                podeAumentar = depoisDa < aulas - 1,
                onMudar = { sentido -> onDepoisDa((depoisDa.coerceAtMost(aulas - 1) + sentido).coerceIn(0, aulas - 1)) },
            )
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Duração", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Contador(
                texto = "$duracao min",
                oQue = "a duração",
                podeDiminuir = duracao > PASSO_DE_MINUTOS,
                podeAumentar = duracao < DURACAO_MAXIMA_DA_PAUSA,
                onMudar = { sentido -> onDuracao(duracao + sentido * PASSO_DE_MINUTOS) },
            )
        }
    }
}

/**
 * A hora de uma linha da grade: quando começa e quando termina, cada uma no relógio. Tirar a linha leva
 * as aulas dela junto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HorarioDaLinhaBottomSheet(
    horario: Horario,
    nome: String, // "3ª aula", "Recreio"
    onSalvar: (inicio: LocalTime, fim: LocalTime) -> Unit,
    onTirar: () -> Unit,
    onDismiss: () -> Unit,
) {
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fechar = rememberFecharFolha(estado, onDismiss)
    var inicio by rememberSaveable { mutableStateOf(horario.inicio) }
    var fim by rememberSaveable { mutableStateOf(horario.fim) }
    var escolhendo by rememberSaveable { mutableStateOf<String?>(null) } // "inicio" ou "fim"
    val certo = fim > inicio

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = estado, shape = FORMA_DA_FOLHA) {
        CabecalhoSimples(titulo = nome, subtitulo = intervaloDeHoras(horario.inicio, horario.fim), onFechar = { fechar {} })
        Column(Modifier.padding(horizontal = MARGEM_DA_FOLHA, vertical = Espacos.m), verticalArrangement = Arrangement.spacedBy(Espacos.m)) {
            CartaoDaGrade {
                LinhaDaFolha(Icons.AutoMirrored.Outlined.Login, "Começa", onClick = { escolhendo = "inicio" }) { Valor(hora(inicio)) }
                Divisoria()
                LinhaDaFolha(Icons.Outlined.Timer, "Termina", onClick = { escolhendo = "fim" }) { Valor(hora(fim)) }
            }
            if (!certo) {
                Text(
                    text = "O fim tem que vir depois do começo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = "Os outros horários não mudam: confira os de baixo depois.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(start = MARGEM_DA_FOLHA, end = MARGEM_DA_FOLHA, bottom = Espacos.l),
            horizontalArrangement = Arrangement.spacedBy(Espacos.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { fechar(onTirar) }) {
                Text("Tirar ${if (horario.tipo == TipoDoHorario.AULA) "esta aula" else "esta pausa"}", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = { fechar { onSalvar(inicio, fim) } }, enabled = certo, modifier = Modifier.height(48.dp)) {
                Text("Pronto")
            }
        }
    }

    escolhendo?.let { qual ->
        EscolherHora(
            titulo = if (qual == "inicio") "Começa" else "Termina",
            inicial = if (qual == "inicio") inicio else fim,
            onEscolher = { if (qual == "inicio") inicio = it else fim = it },
            onDismiss = { escolhendo = null },
        )
    }
}

/** Copiar as aulas de um dia para outros: o de origem, um só, e os de destino, quantos quiser. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CopiarDiaBottomSheet(
    dias: List<DayOfWeek>,
    onCopiar: (de: DayOfWeek, para: Set<DayOfWeek>) -> Unit,
    onDismiss: () -> Unit,
) {
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fechar = rememberFecharFolha(estado, onDismiss)
    var de by rememberSaveable { mutableStateOf(dias.first()) }
    var para by rememberSaveable { mutableStateOf(emptySet<DayOfWeek>()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = estado, shape = FORMA_DA_FOLHA) {
        CabecalhoSimples(
            titulo = "Copiar um dia",
            subtitulo = "As aulas do dia escolhido vão para os outros, no lugar das que eles têm.",
            onFechar = { fechar {} },
        )
        Column(Modifier.padding(horizontal = MARGEM_DA_FOLHA, vertical = Espacos.m), verticalArrangement = Arrangement.spacedBy(Espacos.s)) {
            Text("Copiar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacos.s)) {
                dias.forEach { dia ->
                    FilterChip(
                        selected = dia == de,
                        onClick = {
                            de = dia
                            para = para - dia
                        },
                        label = { Text(nomeDoDia(dia)) },
                    )
                }
            }
            Spacer(Modifier.height(Espacos.xs))
            Text("Para", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacos.s)) {
                dias.filter { it != de }.forEach { dia ->
                    FilterChip(
                        selected = dia in para,
                        onClick = { para = if (dia in para) para - dia else para + dia },
                        label = { Text(nomeDoDia(dia)) },
                    )
                }
            }
        }
        Button(
            onClick = {
                val origem = de
                val destinos = para
                fechar { onCopiar(origem, destinos) }
            },
            enabled = para.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MARGEM_DA_FOLHA, end = MARGEM_DA_FOLHA, bottom = Espacos.l)
                .height(56.dp),
        ) {
            Text(if (para.isEmpty()) "Escolha para onde" else "Copiar ${nomeDoDia(de).lowercase()}", style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** O relógio de digitar, em 24 horas: escolher a hora exata de uma aula. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EscolherHora(titulo: String, inicial: LocalTime, onEscolher: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val relogio = rememberTimePickerState(initialHour = inicial.hour, initialMinute = inicial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = { TimeInput(state = relogio) },
        confirmButton = {
            TextButton(onClick = {
                onEscolher(LocalTime.of(relogio.hour, relogio.minute))
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** O título da folha, o que ela faz embaixo e o fechar. */
@Composable
private fun CabecalhoSimples(titulo: String, subtitulo: String, onFechar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = MARGEM_DA_FOLHA, end = Espacos.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onFechar) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Uma linha das folhas: o ícone, o nome e o controle à direita; com [onClick], a linha inteira é o toque. */
@Composable
private fun LinhaDaFolha(
    icone: ImageVector,
    nome: String,
    onClick: (() -> Unit)? = null,
    controle: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(start = Espacos.l, end = Espacos.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(Espacos.m))
        Text(nome, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        controle()
    }
}

/** O valor de uma linha que abre algo, em azul, com a seta. */
@Composable
private fun Valor(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** O − e o + de um número, com o valor no meio, que o leitor de tela anuncia a cada toque. */
@Composable
private fun Contador(
    texto: String,
    oQue: String,
    podeDiminuir: Boolean,
    podeAumentar: Boolean,
    onMudar: (sentido: Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = { onMudar(-1) }, enabled = podeDiminuir, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = "Diminuir $oQue")
        }
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .widthIn(min = 64.dp)
                .padding(horizontal = Espacos.xs)
                .semantics { liveRegion = LiveRegionMode.Polite },
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        FilledTonalIconButton(onClick = { onMudar(1) }, enabled = podeAumentar, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Add, contentDescription = "Aumentar $oQue")
        }
    }
}

@Composable
private fun Divisoria() {
    HorizontalDivider(Modifier.padding(horizontal = Espacos.l), color = MaterialTheme.colorScheme.outlineVariant)
}

/** "depois da 3ª · 20 min"; depois de nenhuma aula, [semPausa]. */
private fun resumoDaPausa(depoisDa: Int, duracao: Int, aulas: Int, semPausa: String): String =
    if (depoisDa in 1 until aulas) "depois da ${depoisDa}ª · $duracao min" else semPausa

private fun nomeDoTurno(tipo: TipoDeTurno): String = when (tipo) {
    TipoDeTurno.MANHA -> "Manhã"
    TipoDeTurno.TARDE -> "Tarde"
    TipoDeTurno.NOITE -> "Noite"
    TipoDeTurno.INTEGRAL -> "Integral"
}

private const val PASSO_DE_MINUTOS = 5
private const val DURACAO_MINIMA = 20
private const val DURACAO_MAXIMA = 120
private const val DURACAO_MAXIMA_DA_PAUSA = 120
private const val MAXIMO_DE_AULAS = 12
