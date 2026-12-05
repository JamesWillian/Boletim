package app.jammes.boletim.presentation.ui.horarios

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.EstiloDasAbas
import app.jammes.boletim.domain.model.Etapa
import app.jammes.boletim.domain.model.TipoDeTurno
import app.jammes.boletim.domain.model.TipoDoHorario
import app.jammes.boletim.domain.model.nomeDaPausa
import app.jammes.boletim.domain.model.numeros
import app.jammes.boletim.domain.model.turno
import app.jammes.boletim.domain.model.turnoPadrao
import app.jammes.boletim.presentation.ui.anoletivo.BarraDeSalvar
import app.jammes.boletim.presentation.ui.anoletivo.ConfirmarDescarte
import app.jammes.boletim.presentation.ui.anoletivo.MolduraAjustes
import app.jammes.boletim.presentation.ui.components.AbasDisciplinas
import app.jammes.boletim.presentation.ui.components.CarregandoDiscreto
import app.jammes.boletim.presentation.ui.components.LocalEspacoDaBarraDeNavegacao
import app.jammes.boletim.presentation.ui.components.SeloDisciplina
import app.jammes.boletim.presentation.ui.components.siglasDasDisciplinas
import app.jammes.boletim.presentation.ui.theme.CoresDisciplina
import app.jammes.boletim.presentation.ui.theme.Espacos
import app.jammes.boletim.presentation.ui.theme.IconesDisciplina
import java.io.Serializable

/** A folha aberta por cima da edição. Serializable para voltar aberta depois de girar a tela. */
private sealed interface FolhaDaEdicao : Serializable {
    data object Turno : FolhaDaEdicao {
        private fun readResolve(): Any = Turno
    }

    data class Linha(val indice: Int) : FolhaDaEdicao

    data object CopiarDia : FolhaDaEdicao {
        private fun readResolve(): Any = CopiarDia
    }
}

// O pincel ainda não escolhido: vale o da rota, ou a primeira matéria
private const val PINCEL_DA_ROTA = -1L

/**
 * A edição da grade de horários, que abre por cima como os ajustes do ano: sem a barra de baixo e com a
 * mesma barra de salvar. As abas ficam, como a paleta de um pincel: escolhida a matéria, cada toque
 * numa casa põe ela ali, e tocar de novo tira. A primeira aba deixa a aula vaga. Aqui elas mostram a sigla,
 * para caberem todas, e a aula dupla vira duas casas.
 *
 * Tocar no horário de uma linha (1ª, 7h00) ou numa pausa muda a hora; os horários do turno montam as
 * linhas todas de uma vez. Nada é gravado antes do Salvar.
 */
@Composable
fun EditarHorarioScreen(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditarHorarioViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val salvamento by viewModel.salvamento.collectAsStateWithLifecycle()

    LaunchedEffect(salvamento) {
        if (salvamento == SalvamentoDoHorario.SALVO) onVoltar()
    }

    when (val s = state) {
        EdicaoUiState.Carregando -> MolduraAjustes(onVoltar = onVoltar, titulo = "Editar horário", modifier = modifier) { padding ->
            CarregandoDiscreto(Modifier.fillMaxSize().padding(padding))
        }
        is EdicaoUiState.Pronta -> EditorDaGrade(
            edicao = s.edicao,
            salvando = salvamento != SalvamentoDoHorario.PARADO,
            viewModel = viewModel,
            onVoltar = onVoltar,
            modifier = modifier,
        )
    }
}

@Composable
private fun EditorDaGrade(
    edicao: EdicaoDoHorario,
    salvando: Boolean,
    viewModel: EditarHorarioViewModel,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptico = LocalHapticFeedback.current
    val disciplinas = edicao.disciplinas
    val porId = remember(disciplinas) { disciplinas.associateBy { it.id } }
    val siglas = remember(disciplinas) { siglasDasDisciplinas(disciplinas) }

    var pincelEscolhido by rememberSaveable { mutableStateOf<Long?>(PINCEL_DA_ROTA) }
    // null deixa a aula vaga
    val pincel = if (pincelEscolhido == PINCEL_DA_ROTA) {
        viewModel.pincelInicial?.takeIf { it in porId } ?: disciplinas.firstOrNull()?.id
    } else {
        pincelEscolhido
    }
    // Para montar do zero, a edição já abre com a folha dos horários do turno
    var folha by rememberSaveable {
        mutableStateOf<FolhaDaEdicao?>(if (viewModel.montar && edicao.original.vazia) FolhaDaEdicao.Turno else null)
    }
    var confirmandoDescarte by rememberSaveable { mutableStateOf(false) }
    var menuAberto by remember { mutableStateOf(false) }

    val sair = { if (edicao.alteracoes > 0) confirmandoDescarte = true else onVoltar() }
    BackHandler(enabled = edicao.alteracoes > 0) { confirmandoDescarte = true }

    Row(modifier.fillMaxSize()) {
        MolduraAjustes(
            onVoltar = sair,
            titulo = "Editar horário",
            modifier = Modifier.weight(1f),
            acoes = {
                Box {
                    IconButton(onClick = { menuAberto = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                    }
                    DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                        DropdownMenuItem(
                            text = { Text("Tirar todas as matérias") },
                            onClick = {
                                menuAberto = false
                                viewModel.limparMaterias()
                            },
                        )
                    }
                }
            },
            barraDeBaixo = {
                BarraDeSalvar(
                    alteracoes = edicao.alteracoes,
                    problema = edicao.problema,
                    salvando = salvando,
                    onDescartar = viewModel::descartar,
                    onSalvar = {
                        haptico.performHapticFeedback(HapticFeedbackType.Confirm)
                        viewModel.salvar()
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Espacos.l,
                    end = Espacos.l,
                    top = padding.calculateTopPadding() + Espacos.s,
                    bottom = padding.calculateBottomPadding() + Espacos.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(Espacos.m),
            ) {
                item(key = "pincel") { DicaDoPincel(pincel?.let { porId[it] }) }
                item(key = "acoes") {
                    Row(horizontalArrangement = Arrangement.spacedBy(Espacos.s)) {
                        AssistChip(
                            onClick = { folha = FolhaDaEdicao.Turno },
                            label = { Text("Horários do turno") },
                            leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                        if (!edicao.rascunho.vazia) {
                            AssistChip(
                                onClick = { folha = FolhaDaEdicao.CopiarDia },
                                label = { Text("Copiar um dia") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            )
                        }
                    }
                }
                item(key = "grade") {
                    if (edicao.rascunho.vazia) {
                        AvisoDaEdicao("Ainda sem horários. Comece pelos horários do turno.")
                    } else {
                        CartaoDaGrade {
                            GradeDaSemana(
                                grade = edicao.rascunho,
                                dias = edicao.dias,
                                disciplinas = porId,
                                siglas = siglas,
                                etapa = edicao.etapa,
                                edicao = true,
                                pincel = pincel,
                                onCasa = { linha, dia ->
                                    haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    viewModel.pintar(linha, dia, pincel)
                                },
                                onHorario = { linha -> folha = FolhaDaEdicao.Linha(linha) },
                            )
                        }
                    }
                }
                if (!edicao.rascunho.vazia) {
                    item(key = "mais") {
                        val proxima = edicao.rascunho.numeros().filterNotNull().size + 1
                        val ultima = edicao.rascunho.horarios.last()
                        OutlinedButton(onClick = viewModel::adicionarAula, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                            Text("Adicionar a ${proxima}ª aula, às ${hora(ultima.fim)}")
                        }
                    }
                }
            }
        }
        // A paleta: sem a barra de baixo aqui, as abas não precisam deixar espaço para ela
        CompositionLocalProvider(LocalEspacoDaBarraDeNavegacao provides 0.dp) {
            AbasDisciplinas(
                disciplinas = disciplinas,
                disciplinaAbertaId = pincel,
                onAbrirBoletimGeral = { pincelEscolhido = null },
                onAbrirDisciplina = { id -> pincelEscolhido = id },
                estilo = EstiloDasAbas.ICONES_E_SIGLA,
                siglas = siglas,
                nomeDoGeral = "Deixar vaga",
                siglaDoGeral = "Vaga",
                iconeDoGeral = Icons.Filled.FormatColorReset,
                corDoGeral = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxHeight(),
            )
        }
    }

    when (val aberta = folha) {
        null -> Unit
        FolhaDaEdicao.Turno -> TurnoBottomSheet(
            turnoInicial = edicao.rascunho.turno() ?: turnoPadrao(TipoDeTurno.MANHA),
            comSabado = edicao.comSabado,
            etapa = edicao.etapa,
            primeiraVez = edicao.rascunho.vazia,
            onAplicar = { turno, comSabado -> viewModel.aplicarTurno(turno, comSabado) },
            onDismiss = { folha = null },
        )
        is FolhaDaEdicao.Linha -> edicao.rascunho.horarios.getOrNull(aberta.indice)?.let { horario ->
            HorarioDaLinhaBottomSheet(
                horario = horario,
                nome = edicao.rascunho.numeros()[aberta.indice]?.let { "${it}ª aula" }
                    ?: nomeDaPausaOuAula(horario.tipo, edicao.etapa),
                onSalvar = { inicio, fim -> viewModel.mudarHorario(aberta.indice, inicio, fim) },
                onTirar = { viewModel.tirarLinha(aberta.indice) },
                onDismiss = { folha = null },
            )
        }
        FolhaDaEdicao.CopiarDia -> CopiarDiaBottomSheet(
            dias = edicao.dias,
            onCopiar = { de, para -> viewModel.copiarDia(de, para) },
            onDismiss = { folha = null },
        )
    }

    if (confirmandoDescarte) {
        ConfirmarDescarte(
            onDescartar = {
                confirmandoDescarte = false
                onVoltar()
            },
            onContinuar = { confirmandoDescarte = false },
        )
    }
}

/** O pincel escolhido em cima da grade: a matéria que cada toque põe, ou o de deixar vaga. */
@Composable
private fun DicaDoPincel(disciplina: DisciplinaDomain?) {
    val cor = disciplina?.let { CoresDisciplina.de(it.cor) } ?: MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        colors = CardDefaults.cardColors(
            containerColor = cor.copy(alpha = 0.10f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest),
        ),
        // A mesma borda marca, na grade, as aulas que já são da matéria do pincel
        border = BorderStroke(LARGURA_DA_BORDA_DO_PINCEL, corDaBordaDoPincel(cor)),
    ) {
        Row(Modifier.fillMaxWidth().padding(Espacos.m), verticalAlignment = Alignment.CenterVertically) {
            SeloDisciplina(
                cor = cor,
                icone = if (disciplina != null) Icons.Outlined.Brush else Icons.Filled.FormatColorReset,
            )
            Spacer(Modifier.width(Espacos.m))
            Column(Modifier.weight(1f)) {
                Text(
                    text = disciplina?.let { "Pincel: ${it.nome}" } ?: "Deixar vaga",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (disciplina != null) {
                        "Toque nos horários para pôr ${disciplina.nome}. Tocar de novo apaga."
                    } else {
                        "Toque numa aula para deixar o horário vago."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (disciplina != null) {
                // Ícone da matéria, pequeno, como no selo das abas
                Icon(
                    imageVector = IconesDisciplina.de(disciplina.icone),
                    contentDescription = null,
                    tint = cor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AvisoDaEdicao(texto: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(Espacos.l), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.EventBusy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Espacos.s))
            Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** O nome de uma linha de pausa na folha do horário: "Recreio", "Almoço". */
private fun nomeDaPausaOuAula(tipo: TipoDoHorario, etapa: Etapa?): String = tipo.nomeDaPausa(etapa) ?: "Aula"
