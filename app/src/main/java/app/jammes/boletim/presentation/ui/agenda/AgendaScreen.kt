package app.jammes.boletim.presentation.ui.agenda

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.jammes.boletim.domain.model.Agenda
import app.jammes.boletim.domain.model.Configuracoes
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.VisaoDaAgenda
import app.jammes.boletim.domain.model.daDisciplina
import app.jammes.boletim.presentation.ui.components.CarregandoDiscreto
import app.jammes.boletim.presentation.ui.components.ConviteParaAvaliarDialog
import app.jammes.boletim.presentation.ui.components.EstadoVazio
import app.jammes.boletim.presentation.ui.components.LocalEspacoDaBarraDeNavegacao
import app.jammes.boletim.presentation.ui.components.abrirPaginaNaLoja
import app.jammes.boletim.presentation.ui.configuracoes.ConfiguracoesViewModel
import app.jammes.boletim.presentation.ui.disciplina.AvaliacaoBottomSheet
import java.io.Serializable
import java.time.LocalDate

/**
 * A agenda: as avaliações e as atividades do ano por dia, por semana ou por mês, a [VisaoDaAgenda]
 * escolhida no seletor do topo do app. As abas da lateral filtram a matéria ([filtro]; null, todas),
 * e o "Ver todas" do filtro volta para todas ([onFiltrar]).
 *
 * O dia escolhido é o mesmo nas três visões: o dia, a semana em que ele cai e o mês dele. Tocar num item
 * abre ele para editar; "Agendar" cria uma avaliação ou uma atividade no dia escolhido.
 */
@Composable
fun AgendaScreen(
    filtro: Long?,
    onFiltrar: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AgendaViewModel = hiltViewModel(),
    // O da Activity: a visão é a do seletor do topo, gravada nas configurações
    configuracoesViewModel: ConfiguracoesViewModel = hiltViewModel(LocalActivity.current as ViewModelStoreOwner),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val conviteAberto by viewModel.conviteAberto.collectAsStateWithLifecycle()
    val configuracoes by configuracoesViewModel.configuracoes.collectAsStateWithLifecycle()
    val visao = (configuracoes ?: Configuracoes()).visaoDaAgenda
    val hoje = remember { LocalDate.now() }
    // O dia escolhido, que sobrevive a girar a tela; a agenda abre em hoje
    var dia by rememberSaveable { mutableStateOf(hoje) }
    var folha by rememberSaveable { mutableStateOf<FolhaDaAgenda?>(null) }
    val haptico = LocalHapticFeedback.current
    val contexto = LocalContext.current

    val pronta = (state as? AgendaUiState.Pronta)?.agenda
    // Só dá para agendar numa matéria que ainda aceita lançamentos
    val podeAgendar = pronta?.disciplinasAbertas?.isNotEmpty() == true

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (podeAgendar) {
                ExtendedFloatingActionButton(
                    onClick = { folha = FolhaDaAgenda.Agendar },
                    // Acima da barra de baixo, que fica por cima da tela
                    modifier = Modifier.padding(bottom = LocalEspacoDaBarraDeNavegacao.current),
                    // O FAB do Material esconde o texto do leitor de tela: quem diz o que ele faz é o ícone
                    icon = { Icon(Icons.Filled.Add, contentDescription = "Agendar") },
                    text = { Text("Agendar") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { paddingValues ->
        when (val s = state) {
            AgendaUiState.Carregando -> CarregandoDiscreto(Modifier.fillMaxSize().padding(paddingValues))

            AgendaUiState.SemDisciplinas -> Box(
                // No meio do que a barra de baixo deixa à vista
                Modifier.fillMaxSize().padding(paddingValues).padding(bottom = LocalEspacoDaBarraDeNavegacao.current),
                contentAlignment = Alignment.Center,
            ) {
                EstadoVazio(
                    icone = Icons.Outlined.EventBusy,
                    titulo = "Nenhuma matéria neste ano",
                    mensagem = "Adicione as matérias nos ajustes do ano para agendar provas e atividades.",
                )
            }

            is AgendaUiState.Pronta -> {
                val agenda = s.agenda
                val acoes = remember(agenda, podeAgendar) {
                    AcoesDosItens(
                        abrir = { item ->
                            folha = when (item) {
                                is ItemDaAgenda.Avaliacao -> FolhaDaAgenda.Avaliacao(item.avaliacao.id)
                                is ItemDaAgenda.Atividade -> FolhaDaAgenda.Atividade(item.atividade.id)
                            }
                        },
                        marcarFeita = viewModel::marcarFeita,
                        agendar = if (podeAgendar) ({ diaDoAgendamento ->
                            dia = diaDoAgendamento
                            folha = FolhaDaAgenda.Agendar
                        }) else null,
                    )
                }
                VisoesDaAgenda(
                    agenda = agenda,
                    visao = visao,
                    filtro = filtro,
                    dia = dia,
                    hoje = hoje,
                    onDia = { dia = it },
                    onVerDia = {
                        dia = it
                        configuracoesViewModel.escolherVisaoDaAgenda(VisaoDaAgenda.DIA)
                    },
                    onVerTodas = { onFiltrar(null) },
                    acoes = acoes,
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                )

                FolhaAberta(
                    folha = folha,
                    agenda = agenda,
                    grade = s.grade,
                    dia = dia,
                    filtro = filtro,
                    onFechar = { folha = null },
                    viewModel = viewModel,
                    onGravou = { haptico.performHapticFeedback(HapticFeedbackType.Confirm) },
                )

                // O convite para avaliar o app espera a folha descer: abre com a nota nova já na agenda
                if (conviteAberto && folha == null) {
                    ConviteParaAvaliarDialog(
                        onAvaliar = {
                            viewModel.avaliarNaLoja()
                            abrirPaginaNaLoja(contexto)
                        },
                        onAgoraNao = viewModel::conviteRecusado,
                    )
                }
            }
        }
    }
}

/** A visão escolhida, com só os itens do filtro; trocar de visão é um fade, como trocar de tela. */
@Composable
private fun VisoesDaAgenda(
    agenda: Agenda,
    visao: VisaoDaAgenda,
    filtro: Long?,
    dia: LocalDate,
    hoje: LocalDate,
    onDia: (LocalDate) -> Unit,
    onVerDia: (LocalDate) -> Unit,
    onVerTodas: () -> Unit,
    acoes: AcoesDosItens,
    modifier: Modifier = Modifier,
) {
    val itens = remember(agenda, filtro) { agenda.itens.daDisciplina(filtro) }
    // A aba de uma matéria que saiu do ano não filtra nada: a agenda mostra todas
    val disciplinaDoFiltro = agenda.disciplinas.find { it.id == filtro }

    AnimatedContent(
        targetState = visao,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "visao",
        modifier = modifier,
    ) { aberta ->
        val tudo = Modifier.fillMaxSize()
        when (aberta) {
            VisaoDaAgenda.DIA -> AgendaDoDia(
                agenda, itens, disciplinaDoFiltro, dia, hoje, onDia, onVerTodas, acoes, tudo,
            )
            VisaoDaAgenda.SEMANA -> AgendaDaSemana(
                agenda, itens, disciplinaDoFiltro, dia, hoje, onDia, onVerDia, onVerTodas, acoes, tudo,
            )
            VisaoDaAgenda.MES -> AgendaDoMes(
                agenda, itens, disciplinaDoFiltro, dia, hoje, onDia, onVerDia, onVerTodas, acoes, tudo,
            )
        }
    }
}

/**
 * O que está aberto numa folha: agendar algo novo no dia escolhido, ou editar uma avaliação ou uma
 * atividade. Guarda só o id, que sobrevive a girar a tela; o item em si vem da agenda.
 */
private sealed interface FolhaDaAgenda : Serializable {
    data object Agendar : FolhaDaAgenda {
        private fun readResolve(): Any = Agendar
    }

    data class Avaliacao(val id: Long) : FolhaDaAgenda
    data class Atividade(val id: Long) : FolhaDaAgenda
}

/** A folha aberta, com o que ela grava. A avaliação abre no mesmo formulário do detalhe da disciplina. */
@Composable
private fun FolhaAberta(
    folha: FolhaDaAgenda?,
    agenda: Agenda,
    grade: GradeHoraria,
    dia: LocalDate,
    filtro: Long?,
    onFechar: () -> Unit,
    viewModel: AgendaViewModel,
    onGravou: () -> Unit,
) {
    when (folha) {
        null -> Unit

        FolhaDaAgenda.Agendar -> if (agenda.disciplinasAbertas.isNotEmpty()) {
            AgendarBottomSheet(
                agenda = agenda,
                dia = dia,
                disciplinaDoFiltro = filtro,
                onDismiss = {
                    onFechar()
                    viewModel.formularioDeAvaliacaoFechou()
                },
                onSalvarAvaliacao = { avaliacao, regra ->
                    onGravou()
                    viewModel.salvar(avaliacao, regra)
                },
                onSalvarAtividade = { atividade ->
                    onGravou()
                    viewModel.salvar(atividade)
                },
                grade = grade,
            )
        }

        is FolhaDaAgenda.Avaliacao -> {
            val item = agenda.itens.firstNotNullOfOrNull { item ->
                (item as? ItemDaAgenda.Avaliacao)?.takeIf { it.avaliacao.id == folha.id }
            }
            // Apagada (ou de uma disciplina que foi finalizada no meio), não abre
            if (item != null && item.disciplina.ativa) {
                AvaliacaoBottomSheet(
                    avaliacao = item.avaliacao,
                    disciplina = item.disciplina,
                    regra = item.regra,
                    periodos = agenda.periodos,
                    lancadas = agenda.avaliacoes.filter { it.disciplinaId == item.disciplina.id },
                    // Na agenda, o período vem da data, como no ano letivo inteiro
                    escolherPeriodo = true,
                    tipoPeriodo = agenda.tipoPeriodo,
                    onDismiss = {
                        onFechar()
                        viewModel.formularioDeAvaliacaoFechou()
                    },
                    onSalvar = { avaliacao ->
                        onGravou()
                        viewModel.salvar(avaliacao, item.regra)
                    },
                    onExcluir = {
                        onGravou()
                        viewModel.excluir(item.avaliacao)
                    },
                )
            }
        }

        is FolhaDaAgenda.Atividade -> {
            val item = agenda.itens.firstNotNullOfOrNull { item ->
                (item as? ItemDaAgenda.Atividade)?.takeIf { it.atividade.id == folha.id }
            }
            if (item != null && item.disciplina.ativa) {
                AtividadeBottomSheet(
                    atividade = item.atividade,
                    disciplina = item.disciplina,
                    periodos = agenda.periodos,
                    onDismiss = onFechar,
                    onSalvar = { atividade ->
                        onGravou()
                        viewModel.salvar(atividade)
                    },
                    onExcluir = {
                        onGravou()
                        viewModel.excluir(item.atividade)
                    },
                )
            }
        }
    }
}
