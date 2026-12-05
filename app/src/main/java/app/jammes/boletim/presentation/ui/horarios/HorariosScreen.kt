package app.jammes.boletim.presentation.ui.horarios

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.jammes.boletim.domain.model.Configuracoes
import app.jammes.boletim.domain.model.VisaoDosHorarios
import app.jammes.boletim.domain.model.dias
import app.jammes.boletim.presentation.ui.components.CarregandoDiscreto
import app.jammes.boletim.presentation.ui.components.EstadoVazio
import app.jammes.boletim.presentation.ui.components.LocalEspacoDaBarraDeNavegacao
import app.jammes.boletim.presentation.ui.configuracoes.ConfiguracoesViewModel
import java.time.LocalDate

/**
 * Os horários das aulas: a grade da semana ou as aulas de um dia, a [VisaoDosHorarios] escolhida no
 * seletor do topo. As abas da lateral filtram a matéria ([filtro]; null, todas). O dia escolhido é o
 * mesmo nas duas visões: tocar num dia da grade abre ele na visão Dia. O toque no lembrete das aulas
 * também, com o [diaPedido].
 *
 * Sem grade ainda, a seção mostra o caminho para montar; o Editar e o Montar chamam [onEditar], com a
 * matéria da aba como pincel.
 */
@Composable
fun HorariosScreen(
    filtro: Long?,
    onEditar: (pincel: Long?, montar: Boolean) -> Unit,
    onAbrirDisciplina: (Long) -> Unit,
    modifier: Modifier = Modifier,
    diaPedido: LocalDate? = null, // o dia do lembrete das aulas, até a tela atender
    onDiaPedidoAtendido: () -> Unit = {},
    viewModel: HorariosViewModel = hiltViewModel(),
    // O da Activity: a visão é a do seletor do topo, gravada nas configurações
    configuracoesViewModel: ConfiguracoesViewModel = hiltViewModel(LocalActivity.current as ViewModelStoreOwner),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val configuracoes by configuracoesViewModel.configuracoes.collectAsStateWithLifecycle()
    val visao = (configuracoes ?: Configuracoes()).visaoDosHorarios
    val agora = rememberAgora()
    val hoje = agora.toLocalDate()
    // O dia escolhido, que sobrevive a girar a tela; null, o dia de abrir (hoje, ou o próximo com aula)
    var diaEscolhido by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var faltaNoDia by rememberSaveable { mutableStateOf<LocalDate?>(null) }

    // O toque no lembrete das aulas abre o dia delas na visão Dia, como o toque num dia da grade
    LaunchedEffect(diaPedido) {
        if (diaPedido != null) {
            diaEscolhido = diaPedido
            configuracoesViewModel.escolherVisaoDosHorarios(VisaoDosHorarios.DIA)
            onDiaPedidoAtendido()
        }
    }

    // No meio do que a barra de baixo, por cima da tela, deixa à vista
    val noMeio = Modifier.fillMaxSize().padding(bottom = LocalEspacoDaBarraDeNavegacao.current)

    when (val s = state) {
        HorariosUiState.Carregando -> CarregandoDiscreto(modifier.fillMaxSize())

        HorariosUiState.SemDisciplinas -> Box(modifier.then(noMeio), contentAlignment = Alignment.Center) {
            EstadoVazio(
                icone = Icons.Outlined.EventBusy,
                titulo = "Nenhuma matéria neste ano",
                mensagem = "Adicione as matérias nos ajustes do ano para montar o horário.",
            )
        }

        is HorariosUiState.Prontos -> {
            val horarios = s.horarios
            if (horarios.grade.vazia) {
                Box(modifier.then(noMeio), contentAlignment = Alignment.Center) {
                    EstadoVazio(
                        icone = Icons.Outlined.Schedule,
                        titulo = "Monte o horário da semana",
                        mensagem = "Primeiro os horários do turno, depois a matéria de cada aula.",
                        acao = { Button(onClick = { onEditar(filtro, true) }) { Text("Montar horário") } },
                    )
                }
                return
            }

            val dias = remember(horarios.grade) { horarios.grade.dias() }
            val dia = diaEscolhido ?: diaParaAbrir(hoje, dias)
            // A aba de uma matéria que saiu do ano não filtra nada: os horários mostram todas
            val disciplinaDoFiltro = horarios.disciplinas.find { it.id == filtro }

            AnimatedContent(
                targetState = visao,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "visaoDosHorarios",
                modifier = modifier.fillMaxSize(),
            ) { aberta ->
                val tudo = Modifier.fillMaxSize()
                when (aberta) {
                    VisaoDosHorarios.SEMANA -> HorariosDaSemana(
                        horarios = horarios,
                        filtro = disciplinaDoFiltro,
                        dia = dia,
                        agora = agora,
                        onAbrirDia = { data ->
                            diaEscolhido = data
                            configuracoesViewModel.escolherVisaoDosHorarios(VisaoDosHorarios.DIA)
                        },
                        onHoje = { diaEscolhido = null },
                        onEditar = { onEditar(disciplinaDoFiltro?.id, false) },
                        onAbrirNoBoletim = onAbrirDisciplina,
                        onUsarComoTotal = viewModel::usarComoTotal,
                        modifier = tudo,
                    )
                    VisaoDosHorarios.DIA -> if (disciplinaDoFiltro != null) {
                        AulasDaMateriaNaSemana(
                            horarios = horarios,
                            disciplina = disciplinaDoFiltro,
                            dia = dia,
                            agora = agora,
                            onDia = { diaEscolhido = it },
                            onHoje = { diaEscolhido = null },
                            modifier = tudo,
                        )
                    } else {
                        HorariosDoDia(
                            horarios = horarios,
                            dia = dia,
                            agora = agora,
                            onDia = { diaEscolhido = it },
                            onHoje = { diaEscolhido = null },
                            onFaltaNoDia = { faltaNoDia = it },
                            modifier = tudo,
                        )
                    }
                }
            }

            faltaNoDia?.let { diaDaFalta ->
                FaltaNoDiaBottomSheet(
                    horarios = horarios,
                    dia = diaDaFalta,
                    hoje = hoje,
                    onDismiss = { faltaNoDia = null },
                    onLancar = { periodoId, faltas -> viewModel.lancarFaltas(diaDaFalta, periodoId, faltas, horarios.faltas) },
                )
            }
        }
    }
}
