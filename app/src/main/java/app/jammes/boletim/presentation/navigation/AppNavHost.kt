package app.jammes.boletim.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import app.jammes.boletim.presentation.ui.agenda.AgendaScreen
import app.jammes.boletim.presentation.ui.aluno.AlunoScreen
import app.jammes.boletim.presentation.ui.anoletivo.AnoLetivoScreen
import app.jammes.boletim.presentation.ui.backup.BackupScreen
import app.jammes.boletim.presentation.ui.boletim.BoletimScreen
import app.jammes.boletim.presentation.ui.configuracoes.ConfiguracoesScreen
import app.jammes.boletim.presentation.ui.components.DURACAO_SAIDA
import app.jammes.boletim.presentation.ui.components.DURACAO_TRANSICAO
import app.jammes.boletim.presentation.ui.components.LocalEscopoCompartilhado
import app.jammes.boletim.presentation.ui.components.LocalEscopoDaTela
import app.jammes.boletim.presentation.ui.disciplina.DisciplinaDetailScreen
import app.jammes.boletim.presentation.ui.disciplina.EditarDisciplinaScreen
import app.jammes.boletim.presentation.ui.horarios.EditarHorarioScreen
import app.jammes.boletim.presentation.ui.horarios.HorariosScreen
import app.jammes.boletim.presentation.ui.materia.MateriaScreen
import app.jammes.boletim.presentation.ui.notificacoes.ConfiguracoesDasNotificacoesScreen
import app.jammes.boletim.presentation.ui.notificacoes.NotificacoesScreen
import app.jammes.boletim.presentation.ui.onboarding.NovoAnoLetivoScreen
import app.jammes.boletim.presentation.ui.onboarding.OnboardingScreen
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/**
 * Grafo de navegação: decide qual tela ocupa o centro do [AppScaffold].
 *
 * Segue a árvore de [Routes]. As telas das seções da barra de baixo ([Secao]) vêm primeiro: as do
 * Boletim, dentro de `navigation<Routes.Boletim>`, a agenda e os horários. As outras abrem por cima
 * delas, sem a barra e sem as abas ([mostraAbasDisciplinas]). Um `dialog` abre por cima da tela
 * atual, e a moldura continua a dela.
 *
 * O [SharedTransitionLayout] em volta é o que deixa o card do Boletim se transformar no resumo do
 * detalhe: as telas que participam recebem a própria animação por [LocalEscopoDaTela].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalEscopoCompartilhado provides this) {
            NavHost(
                navController = navController,
                startDestination = Routes.Boletim,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { entrada },
                exitTransition = { saida },
                popEnterTransition = { entrada },
                popExitTransition = { saida },
            ) {
                // Com as abas de disciplinas
                navigation<Routes.Boletim>(startDestination = Routes.Boletim.Geral) {
                    composable<Routes.Boletim.Geral> {
                        CompositionLocalProvider(LocalEscopoDaTela provides this) {
                            BoletimScreen(onAbrirDisciplina = { id -> navController.abrirDisciplina(id) })
                        }
                    }
                    composable<Routes.Boletim.Disciplina> {
                        CompositionLocalProvider(LocalEscopoDaTela provides this) {
                            DisciplinaDetailScreen( // o id chega no ViewModel pelo SavedStateHandle
                                onEditar = { id -> navController.abrirEdicaoDaDisciplina(id) },
                            )
                        }
                    }
                }
                // Também com as abas, que aqui filtram a matéria. O filtro fica na própria entrada, onde
                // a moldura também mexe, quando uma aba é tocada
                composable<Routes.Agenda> { entrada ->
                    val filtro by entrada.filtroDaAgenda.collectAsStateWithLifecycle()
                    AgendaScreen(filtro = filtro, onFiltrar = entrada::filtrarAgenda)
                }
                composable<Routes.Horarios> { entrada ->
                    val filtro by entrada.filtroDosHorarios.collectAsStateWithLifecycle()
                    val diaPedido by entrada.diaPedidoNosHorarios.collectAsStateWithLifecycle()
                    HorariosScreen(
                        filtro = filtro,
                        diaPedido = diaPedido?.let(LocalDate::ofEpochDay),
                        onDiaPedidoAtendido = entrada::esquecerDiaPedido,
                        onEditar = { pincel, montar -> navController.abrirEdicaoDosHorarios(pincel, montar) },
                        onAbrirDisciplina = { id ->
                            navController.abrirSecao(Secao.BOLETIM)
                            navController.abrirDisciplina(id)
                        },
                    )
                }
                // A edição da grade sobe por cima, como os ajustes; as abas dela são as da própria tela
                composable<Routes.EditarHorario>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    EditarHorarioScreen(onVoltar = { navController.fecharEdicaoDosHorarios() })
                }

                // Sem as abas
                // Os ajustes sobem de leve por cima, como uma folha que se abre, e descem ao fechar
                composable<Routes.AnoLetivo>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    AnoLetivoScreen(onVoltar = { navController.fecharAjustesAnoLetivo() })
                }
                // A edição da disciplina sobe por cima do detalhe, como os ajustes
                composable<Routes.EditarDisciplina>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    EditarDisciplinaScreen( // o id chega no ViewModel pelo SavedStateHandle
                        onVoltar = { navController.fecharEdicaoDaDisciplina() },
                    )
                }
                // O cadastro de outro aluno é o onboarding a partir do passo do aluno; sobe como os ajustes
                composable<Routes.NovoAluno>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    OnboardingScreen(
                        novoAluno = true,
                        onFechar = { navController.fecharNovoAluno() },
                        // O aluno novo já está aberto: o boletim dele toma o lugar de tudo
                        onConcluido = { navController.abrirBoletimGeral() },
                    )
                }
                // Um ano novo para o aluno aberto, nos passos do onboarding que fazem o ano; sobe como os ajustes
                composable<Routes.NovoAnoLetivo>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    NovoAnoLetivoScreen(
                        onFechar = { navController.fecharNovoAnoLetivo() },
                        // O ano novo já está aberto: as telas eram do anterior, e falta conferir os ajustes dele
                        onCriado = {
                            navController.abrirBoletimGeral()
                            navController.abrirAjustesAnoLetivo()
                        },
                    )
                }
                // As matérias sobem como os ajustes
                composable<Routes.Materia>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    MateriaScreen(onVoltar = { navController.fecharMaterias() })
                }
                // As configurações sobem como os ajustes
                composable<Routes.Configuracoes>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    ConfiguracoesScreen(onVoltar = { navController.fecharConfiguracoes() })
                }
                // O backup e a restauração também
                composable<Routes.Backup>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    BackupScreen(
                        onVoltar = { navController.fecharBackup() },
                        // As telas abertas eram dos dados de antes: o boletim importado toma o lugar de tudo
                        onImportado = { navController.abrirBoletimGeral() },
                    )
                }
                // As notificações sobem como os ajustes, e as configurações delas sobem por cima da lista
                composable<Routes.Notificacoes>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    NotificacoesScreen(
                        onVoltar = { navController.fecharNotificacoes() },
                        onConfigurar = { navController.abrirConfiguracoesDasNotificacoes() },
                        onAbrirDisciplina = { id, avaliacaoId, abaDeFaltas ->
                            navController.abrirDisciplinaDaNotificacao(id, avaliacaoId, abaDeFaltas)
                        },
                        onAbrirBoletimGeral = { navController.abrirBoletimGeral() },
                    )
                }
                composable<Routes.ConfiguracoesDasNotificacoes>(
                    enterTransition = { subindo },
                    popExitTransition = { descendo },
                ) {
                    ConfiguracoesDasNotificacoesScreen(
                        onVoltar = { navController.fecharConfiguracoesDasNotificacoes() },
                    )
                }
                // O perfil abre como dialog, por cima da tela atual. A janela dele ocupa a tela toda,
                // e o AlunoScreen põe o card no alto
                dialog<Routes.Aluno>(
                    dialogProperties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                    ),
                ) {
                    AlunoScreen(
                        onFechar = { navController.fecharPerfilDoAluno() },
                        // As telas abertas eram do aluno ou do ano anterior: volta ao Boletim Geral
                        onContextoTrocado = { navController.abrirBoletimGeral() },
                        onNovoAnoLetivo = { navController.abrirNovoAnoLetivo() },
                        onNovoAluno = { navController.abrirNovoAluno() },
                        onMaterias = { navController.abrirMaterias() },
                        onBackup = { navController.abrirBackup() },
                        onConfiguracoes = { navController.abrirConfiguracoes() },
                    )
                }
            }
        }
    }
}

// Transições ---------------------------------------------------------------------------------

// "Fade through" do Material: a tela que sai some rápido e só então a nova aparece, sem as duas
// se misturarem no meio. A troca inteira dura DURACAO_TRANSICAO, o mesmo tempo do card que se
// transforma em resumo, para os dois terminarem juntos.
private val entrada: EnterTransition =
    fadeIn(tween(durationMillis = DURACAO_TRANSICAO - DURACAO_SAIDA, delayMillis = DURACAO_SAIDA))

private val saida: ExitTransition = fadeOut(tween(durationMillis = DURACAO_SAIDA))

private val subindo: EnterTransition =
    slideInVertically(tween(DURACAO_TRANSICAO)) { altura -> altura / 10 } + fadeIn(tween(DURACAO_TRANSICAO))

private val descendo: ExitTransition =
    slideOutVertically(tween(DURACAO_TRANSICAO)) { altura -> altura / 10 } + fadeOut(tween(DURACAO_TRANSICAO))

// Ações de navegação ------------------------------------------------------------------------

/** Abre os ajustes do ano letivo por cima da tela atual; tocar de novo no botão não empilha outra. */
fun NavController.abrirAjustesAnoLetivo() {
    navigate(Routes.AnoLetivo) {
        launchSingleTop = true
    }
}

/**
 * Fecha os ajustes do ano letivo. Só tira essa tela da pilha: se for chamado duas vezes
 * (salvou e tocou em voltar ao mesmo tempo), a segunda não leva junto a tela de baixo.
 */
fun NavController.fecharAjustesAnoLetivo() {
    popBackStack<Routes.AnoLetivo>(inclusive = true)
}

/** Abre a edição da disciplina por cima do detalhe; tocar de novo no Editar não empilha outra. */
fun NavController.abrirEdicaoDaDisciplina(disciplinaId: Long) {
    navigate(Routes.EditarDisciplina(disciplinaId)) {
        launchSingleTop = true
    }
}

/** Fecha a edição. Como nos ajustes do ano, só tira ela da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharEdicaoDaDisciplina() {
    popBackStack<Routes.EditarDisciplina>(inclusive = true)
}

/**
 * Abre a edição da grade de horários por cima deles, com a matéria do [pincel] já escolhida; com
 * [montar], já na folha dos horários do turno. Tocar de novo no Editar não empilha outra.
 */
fun NavController.abrirEdicaoDosHorarios(pincel: Long?, montar: Boolean) {
    navigate(Routes.EditarHorario(pincel, montar)) {
        launchSingleTop = true
    }
}

/** Fecha a edição da grade. Como nos ajustes do ano, só tira ela da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharEdicaoDosHorarios() {
    popBackStack<Routes.EditarHorario>(inclusive = true)
}

/** Abre o perfil do aluno por cima da tela atual; tocar de novo na identificação não empilha outro. */
fun NavController.abrirPerfilDoAluno() {
    navigate(Routes.Aluno) {
        launchSingleTop = true
    }
}

/** Fecha o perfil. Como nos ajustes do ano, só tira ele da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharPerfilDoAluno() {
    popBackStack<Routes.Aluno>(inclusive = true)
}

/**
 * Volta ao Boletim Geral, tirando da pilha o que estiver por cima dele: a disciplina aberta, o perfil
 * ou o cadastro de aluno.
 */
fun NavController.abrirBoletimGeral() {
    navigate(Routes.Boletim.Geral) {
        popUpTo<Routes.Boletim.Geral>()
        launchSingleTop = true
    }
}

/** Fecha o perfil e abre no lugar dele o cadastro de outro aluno. */
fun NavController.abrirNovoAluno() {
    navigate(Routes.NovoAluno) {
        popUpTo<Routes.Aluno> { inclusive = true }
        launchSingleTop = true
    }
}

/** Desiste do cadastro. Como nos ajustes, só tira ele da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharNovoAluno() {
    popBackStack<Routes.NovoAluno>(inclusive = true)
}

/** Fecha o perfil e abre no lugar dele a criação de um ano letivo, como o cadastro de outro aluno. */
fun NavController.abrirNovoAnoLetivo() {
    navigate(Routes.NovoAnoLetivo) {
        popUpTo<Routes.Aluno> { inclusive = true }
        launchSingleTop = true
    }
}

/** Desiste do ano novo. Como nos ajustes, só tira ele da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharNovoAnoLetivo() {
    popBackStack<Routes.NovoAnoLetivo>(inclusive = true)
}

/** Fecha o perfil e abre no lugar dele o cadastro de matérias, como o cadastro de outro aluno. */
fun NavController.abrirMaterias() {
    navigate(Routes.Materia) {
        popUpTo<Routes.Aluno> { inclusive = true }
        launchSingleTop = true
    }
}

/** Fecha as matérias. Como nos ajustes, só tira elas da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharMaterias() {
    popBackStack<Routes.Materia>(inclusive = true)
}

/** Fecha o perfil e abre no lugar dele as configurações, como o cadastro de outro aluno. */
fun NavController.abrirConfiguracoes() {
    navigate(Routes.Configuracoes) {
        popUpTo<Routes.Aluno> { inclusive = true }
        launchSingleTop = true
    }
}

/** Fecha as configurações. Como nos ajustes, só tira elas da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharConfiguracoes() {
    popBackStack<Routes.Configuracoes>(inclusive = true)
}

/** Fecha o perfil e abre no lugar dele o backup e a restauração, como as configurações. */
fun NavController.abrirBackup() {
    navigate(Routes.Backup) {
        popUpTo<Routes.Aluno> { inclusive = true }
        launchSingleTop = true
    }
}

/** Fecha o backup. Como nos ajustes, só tira ele da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharBackup() {
    popBackStack<Routes.Backup>(inclusive = true)
}

/** Abre as notificações por cima da tela atual; tocar de novo no sino não empilha outra. */
fun NavController.abrirNotificacoes() {
    navigate(Routes.Notificacoes) {
        launchSingleTop = true
    }
}

/** Fecha as notificações. Como nos ajustes, só tira elas da pilha, mesmo se for chamado duas vezes. */
fun NavController.fecharNotificacoes() {
    popBackStack<Routes.Notificacoes>(inclusive = true)
}

/**
 * Abre a disciplina de uma notificação, por cima da lista: o voltar leva de novo a ela. Com
 * [avaliacaoId], a avaliação já abre no formulário; com [abaDeFaltas], a aba das faltas.
 */
fun NavController.abrirDisciplinaDaNotificacao(disciplinaId: Long, avaliacaoId: Long?, abaDeFaltas: Boolean) {
    navigate(Routes.Boletim.Disciplina(disciplinaId, avaliacaoId, abaDeFaltas)) {
        launchSingleTop = true
    }
}

/** Abre as configurações das notificações por cima da lista; o voltar leva de novo a ela. */
fun NavController.abrirConfiguracoesDasNotificacoes() {
    navigate(Routes.ConfiguracoesDasNotificacoes) {
        launchSingleTop = true
    }
}

/** Fecha as configurações das notificações, só elas, mesmo se for chamado duas vezes. */
fun NavController.fecharConfiguracoesDasNotificacoes() {
    popBackStack<Routes.ConfiguracoesDasNotificacoes>(inclusive = true)
}

/**
 * Abre a disciplina no lugar da que estiver aberta: trocar de aba não empilha telas,
 * então o voltar de qualquer disciplina leva ao Boletim Geral.
 */
fun NavController.abrirDisciplina(disciplinaId: Long) {
    if (currentBackStackEntry?.disciplinaAbertaId == disciplinaId) return

    navigate(Routes.Boletim.Disciplina(disciplinaId)) {
        popUpTo<Routes.Boletim.Geral>()
    }
}

// O que a moldura (AppScaffold) precisa saber da tela atual ---------------------------------

/**
 * O card de identificação some nos ajustes do ano letivo e na edição da disciplina, que têm barra
 * própria (e o card mostraria o ano como está gravado enquanto ele é editado), no cadastro de outro
 * aluno, que ainda não existe, e no de um ano novo, que já tem a prévia de como o card vai ficar, e
 * nas matérias, nas configurações, no backup e nas notificações, que não são de nenhum aluno.
 */
val NavBackStackEntry.mostraIdentificacao: Boolean
    get() = !destination.hasRoute<Routes.AnoLetivo>() &&
        !destination.hasRoute<Routes.EditarDisciplina>() &&
        !destination.hasRoute<Routes.EditarHorario>() &&
        !destination.hasRoute<Routes.NovoAluno>() &&
        !destination.hasRoute<Routes.NovoAnoLetivo>() &&
        !destination.hasRoute<Routes.Materia>() &&
        !destination.hasRoute<Routes.Configuracoes>() &&
        !destination.hasRoute<Routes.Backup>() &&
        !destination.hasRoute<Routes.Notificacoes>() &&
        !destination.hasRoute<Routes.ConfiguracoesDasNotificacoes>()

/**
 * As abas aparecem nas telas do Boletim, onde abrem as disciplinas, e na agenda e nos horários, onde
 * filtram. A edição da grade tem as próprias, de paleta do pincel.
 */
val NavBackStackEntry.mostraAbasDisciplinas: Boolean
    get() = secao != null

/**
 * A disciplina que a agenda mostra: a da aba aberta; null, todas. Fica guardada na própria entrada da
 * agenda, que a moldura muda pelas abas ([filtrarAgenda]) e a tela lê.
 */
val NavBackStackEntry.filtroDaAgenda: StateFlow<Long?>
    get() = savedStateHandle.getStateFlow(FILTRO_DA_AGENDA, null)

fun NavBackStackEntry.filtrarAgenda(disciplinaId: Long?) {
    savedStateHandle[FILTRO_DA_AGENDA] = disciplinaId
}

private const val FILTRO_DA_AGENDA = "filtroDaAgenda"

/** A disciplina que os horários mostram: a da aba aberta; null, todas. Fica na entrada, como o da agenda. */
val NavBackStackEntry.filtroDosHorarios: StateFlow<Long?>
    get() = savedStateHandle.getStateFlow(FILTRO_DOS_HORARIOS, null)

fun NavBackStackEntry.filtrarHorarios(disciplinaId: Long?) {
    savedStateHandle[FILTRO_DOS_HORARIOS] = disciplinaId
}

private const val FILTRO_DOS_HORARIOS = "filtroDosHorarios"

/**
 * O dia que o toque no lembrete das aulas pediu para os horários mostrarem, em dias desde 1970. Fica na
 * entrada até a tela atender; depois, null.
 */
val NavBackStackEntry.diaPedidoNosHorarios: StateFlow<Long?>
    get() = savedStateHandle.getStateFlow(DIA_PEDIDO_NOS_HORARIOS, null)

fun NavBackStackEntry.pedirDiaNosHorarios(dia: LocalDate) {
    savedStateHandle[DIA_PEDIDO_NOS_HORARIOS] = dia.toEpochDay()
}

fun NavBackStackEntry.esquecerDiaPedido() {
    savedStateHandle[DIA_PEDIDO_NOS_HORARIOS] = null
}

private const val DIA_PEDIDO_NOS_HORARIOS = "diaPedidoNosHorarios"

/** Disciplina aberta no centro; null em qualquer outra tela, inclusive no Boletim Geral. */
val NavBackStackEntry.disciplinaAbertaId: Long?
    get() = if (destination.hasRoute<Routes.Boletim.Disciplina>()) {
        toRoute<Routes.Boletim.Disciplina>().disciplinaId
    } else {
        null
    }
