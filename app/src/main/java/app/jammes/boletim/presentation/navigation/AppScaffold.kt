package app.jammes.boletim.presentation.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.jammes.boletim.domain.model.AlunoDomain
import app.jammes.boletim.domain.model.AnoLetivoDomain
import app.jammes.boletim.domain.model.Contexto
import app.jammes.boletim.domain.model.DisciplinaDomain
import app.jammes.boletim.domain.model.EstiloDasAbas
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.VisaoDaAgenda
import app.jammes.boletim.domain.model.VisaoDosHorarios
import app.jammes.boletim.presentation.ui.agenda.SeletorDaVisao
import app.jammes.boletim.presentation.ui.components.AbasDisciplinas
import app.jammes.boletim.presentation.ui.components.BarraDeNavegacao
import app.jammes.boletim.presentation.ui.components.IdentificacaoCard
import app.jammes.boletim.presentation.ui.components.LocalEspacoDaBarraDeNavegacao
import app.jammes.boletim.presentation.ui.components.SeletorDePeriodo
import app.jammes.boletim.presentation.ui.components.espacoDaBarraDeNavegacao
import app.jammes.boletim.presentation.ui.components.esmaecerPontas
import app.jammes.boletim.presentation.ui.components.fundoDaBarra
import app.jammes.boletim.presentation.ui.horarios.SeletorDaVisaoDosHorarios
import app.jammes.boletim.presentation.ui.components.rememberFundoDaBarra
import app.jammes.boletim.presentation.ui.theme.Espacos
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Moldura do app quando já existe um contexto. Só monta o layout:
 *
 * ```
 * ┌─────────────────────────────────┐
 * │ IdentificacaoCard               │ ◄── some nos ajustes do ano, na edição da disciplina, nas configurações e nas notificações; o aluno abre o perfil, o sino as notificações
 * │ (seletor da seção)              │ ◄── os períodos no Boletim, dia/semana/mês na agenda, dia/semana nos horários
 * ├────────────────────────────┬────┤
 * │                            │    │
 * │ AppNavHost                 │ ◄──── AbasDisciplinas: no Boletim abrem as disciplinas,
 * │ (a tela aberta no momento) │    │   na agenda e nos horários filtram a matéria
 * │                            │    │
 * │ ╭─────────────────────────────╮ │
 * │ │ BarraDeNavegacao            │ │ ◄── Boletim · Agenda · Horários, por cima da tela e das abas,
 * │ ╰─────────────────────────────╯ │     que rolam por trás dela, desfocadas; sai nas telas que abrem por cima
 * └─────────────────────────────────┘
 * ```
 *
 * Os dados chegam prontos do [AppRoot], e quais telas existem é o [AppNavHost] que define.
 */
@Composable
fun AppScaffold(
    contexto: Contexto,
    aluno: AlunoDomain?,
    anosLetivos: List<AnoLetivoDomain>,
    disciplinas: List<DisciplinaDomain>,
    siglas: Map<Long, String>, // pelo id da disciplina, para as abas no estilo "Ícones + sigla"
    estiloDasAbas: EstiloDasAbas,
    visaoDaAgenda: VisaoDaAgenda, // dia, semana ou mês: o seletor do topo na agenda
    visaoDosHorarios: VisaoDosHorarios, // dia ou semana: o seletor do topo nos horários
    temNotificacoesNovas: Boolean, // o ponto azul no sino
    irParaNotificacoes: Flow<Unit>, // o toque num aviso do celular
    irParaHorarios: Flow<LocalDate>, // o toque no lembrete das aulas, com o dia delas
    onSelecionarPeriodo: (PeriodoDomain?) -> Unit, // null: o ano letivo inteiro
    onEscolherVisaoDaAgenda: (VisaoDaAgenda) -> Unit,
    onEscolherVisaoDosHorarios: (VisaoDosHorarios) -> Unit,
    onTelaAberta: (String) -> Unit, // o nome da tela, para o registro de uso
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    // O toque num aviso do celular: as telas abertas podiam ser de outro aluno, então a lista abre por
    // cima do Boletim Geral, e o voltar leva a ele
    LaunchedEffect(irParaNotificacoes) {
        irParaNotificacoes.collect {
            navController.abrirBoletimGeral()
            navController.abrirNotificacoes()
        }
    }
    // O toque no lembrete das aulas: pelo mesmo motivo, os horários abrem por cima do Boletim Geral, e
    // já no dia das aulas
    LaunchedEffect(irParaHorarios) {
        irParaHorarios.collect { dia ->
            navController.abrirBoletimGeral()
            navController.abrirSecao(Secao.HORARIOS)
            navController.currentBackStackEntry?.pedirDiaNosHorarios(dia)
        }
    }

    val topo by navController.currentBackStackEntryAsState()
    // Cada entrada na pilha é uma tela aberta, mesmo se for a volta para uma que já estava lá
    topo?.let { ContarTela(chave = it.id, nome = nomeDaTela(it.destination.route.orEmpty()), onContar = onTelaAberta) }

    // O perfil do aluno é um dialog, aberto por cima: a moldura segue a tela de baixo. Sem isso, as
    // abas sairiam enquanto ele está aberto
    val entradaAtual = if (topo?.destination is DialogNavigator.Destination) {
        navController.previousBackStackEntry
    } else {
        topo
    }
    // A tela da seção que a moldura mostra. Numa tela que abre por cima (os ajustes do ano, a edição da
    // disciplina), é a de baixo: enquanto a barra, as abas e o seletor saem, continuam os da seção, em
    // vez de pular para outra coisa no meio da saída
    val entradaDaSecao = if (entradaAtual?.secao != null) entradaAtual else navController.previousBackStackEntry
    val secao = entradaDaSecao?.secao
    val comBarra = entradaAtual?.secao != null
    // A tela e as abas, gravadas para a barra desfocar o pedaço que fica atrás dela
    val fundoDaBarra = rememberFundoDaBarra()
    val direcao = LocalLayoutDirection.current

    Box(modifier) {
        Scaffold(
            topBar = {
                // A barra de status fica sempre reservada aqui fora; só o card entra e sai, encolhendo.
                // Assim a tela de baixo sobe junto com ele, sem pular nem ir para trás da barra de status.
                Column(
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                ) {
                    AnimatedVisibility(visible = entradaAtual?.mostraIdentificacao != false) {
                        IdentificacaoCard(
                            contexto = contexto,
                            aluno = aluno,
                            anosLetivos = anosLetivos,
                            temNotificacoesNovas = temNotificacoesNovas,
                            onAbrirNotificacoes = { navController.abrirNotificacoes() },
                            onAbrirAjustesAnoLetivo = { navController.abrirAjustesAnoLetivo() },
                            onAbrirPerfil = { navController.abrirPerfilDoAluno() },
                            seletor = {
                                SeletorDaSecao(
                                    secao = secao,
                                    contexto = contexto,
                                    anosLetivos = anosLetivos,
                                    visaoDaAgenda = visaoDaAgenda,
                                    visaoDosHorarios = visaoDosHorarios,
                                    onSelecionarPeriodo = onSelecionarPeriodo,
                                    onEscolherVisaoDaAgenda = onEscolherVisaoDaAgenda,
                                    onEscolherVisaoDosHorarios = onEscolherVisaoDosHorarios,
                                )
                            },
                        )
                    }
                }
            },
        ) { paddingValues ->
            CompositionLocalProvider(LocalEspacoDaBarraDeNavegacao provides espacoDaBarraDeNavegacao()) {
                Row(
                    modifier = Modifier
                        .padding(
                            start = paddingValues.calculateStartPadding(direcao),
                            top = paddingValues.calculateTopPadding(),
                            end = paddingValues.calculateEndPadding(direcao),
                            // Com a barra, a tela e as abas vão até embaixo e rolam por trás dela; nas telas
                            // que abrem por cima, sem a barra, param na barra do sistema
                            bottom = if (comBarra) 0.dp else paddingValues.calculateBottomPadding(),
                        )
                        // As telas têm Scaffold próprio: assim elas não somam de novo as barras do sistema
                        .consumeWindowInsets(paddingValues)
                        .fillMaxSize()
                        .fundoDaBarra(fundoDaBarra),
                ) {
                    AppNavHost(
                        navController = navController,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            // Com a barra, a tela some aos poucos no pé, como as abas: a faixa desfocada
                            // repete a última linha da tela além da borda, e algo claro chegando ali
                            // acendia a borda de uma vez. Nas telas que abrem por cima, como os ajustes,
                            // o pé fica inteiro (lá embaixo está a barra de salvar)
                            .then(if (comBarra) Modifier.esmaecerPontas(topo = 0.dp, base = ESMAECIDO_DO_PE) else Modifier)
                    )
                    // As abas entram e saem deslizando pela direita (por exemplo, ao abrir os ajustes do
                    // ano), e a tela do centro acompanha, crescendo ou encolhendo no lugar delas
                    AnimatedVisibility(
                        visible = entradaAtual?.mostraAbasDisciplinas == true,
                        enter = slideInHorizontally { largura -> largura } + expandHorizontally(),
                        exit = slideOutHorizontally { largura -> largura } + shrinkHorizontally(),
                    ) {
                        AbasDaSecao(
                            entrada = entradaDaSecao,
                            disciplinas = disciplinas,
                            siglas = siglas,
                            estilo = estiloDasAbas,
                            onAbrirBoletimGeral = { navController.abrirBoletimGeral() },
                            onAbrirDisciplina = { id -> navController.abrirDisciplina(id) },
                        )
                    }
                }
            }
        }
        // Por cima da tela e das abas. Desce e sobe como as abas saem e entram pela direita: nas telas
        // que abrem por cima, sai
        AnimatedVisibility(
            visible = comBarra,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { altura -> altura } + fadeIn(),
            exit = slideOutVertically { altura -> altura } + fadeOut(),
        ) {
            BarraDeNavegacao(
                itens = ITENS_DA_BARRA,
                aberto = secao?.ordinal ?: 0,
                onTocar = { i -> navController.tocarNaSecao(Secao.entries[i], aberta = secao) },
                fundo = fundoDaBarra,
            )
        }
    }
}

private val ITENS_DA_BARRA = Secao.entries.map { it.item }

// O pé da tela da seção que some aos poucos, atrás da barra do sistema e da faixa desfocada
private val ESMAECIDO_DO_PE = 24.dp

/**
 * O seletor embaixo do aluno, o da seção aberta: os períodos no Boletim, dia, semana ou mês na
 * agenda, dia ou semana nos horários. Trocando de seção, um dá lugar ao outro sem pular a altura do topo.
 */
@Composable
private fun SeletorDaSecao(
    secao: Secao?,
    contexto: Contexto,
    anosLetivos: List<AnoLetivoDomain>,
    visaoDaAgenda: VisaoDaAgenda,
    visaoDosHorarios: VisaoDosHorarios,
    onSelecionarPeriodo: (PeriodoDomain?) -> Unit,
    onEscolherVisaoDaAgenda: (VisaoDaAgenda) -> Unit,
    onEscolherVisaoDosHorarios: (VisaoDosHorarios) -> Unit,
) {
    AnimatedContent(
        targetState = secao,
        transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(clip = false) },
        label = "seletorDaSecao",
    ) { aberta ->
        val margem = Modifier.padding(horizontal = Espacos.l)
        when (aberta) {
            Secao.BOLETIM -> SeletorDePeriodo(contexto, anosLetivos, onSelecionarPeriodo, margem)
            Secao.AGENDA -> SeletorDaVisao(visaoDaAgenda, onEscolherVisaoDaAgenda, margem)
            Secao.HORARIOS -> SeletorDaVisaoDosHorarios(visaoDosHorarios, onEscolherVisaoDosHorarios, margem)
            null -> Unit
        }
    }
}

/**
 * As abas das disciplinas, ligadas à seção da [entrada]. No Boletim, abrem a disciplina; na agenda,
 * filtram as avaliações e as atividades pela matéria, e nos horários, as aulas. Nessas duas, a
 * primeira aba é a de todas.
 */
@Composable
private fun AbasDaSecao(
    entrada: NavBackStackEntry?,
    disciplinas: List<DisciplinaDomain>,
    siglas: Map<Long, String>,
    estilo: EstiloDasAbas,
    onAbrirBoletimGeral: () -> Unit,
    onAbrirDisciplina: (Long) -> Unit,
) {
    if (entrada?.secao == Secao.AGENDA) {
        val filtro by remember(entrada) { entrada.filtroDaAgenda }.collectAsStateWithLifecycle()
        AbasDisciplinas(
            disciplinas = disciplinas,
            disciplinaAbertaId = filtro,
            onAbrirBoletimGeral = { entrada.filtrarAgenda(null) },
            onAbrirDisciplina = { id -> entrada.filtrarAgenda(id) },
            estilo = estilo,
            siglas = siglas,
            // A primeira aba, de todas as matérias, como o Boletim Geral; a sigla é o mesmo "Geral"
            nomeDoGeral = "Agenda Geral",
        )
    } else if (entrada?.secao == Secao.HORARIOS) {
        val filtro by remember(entrada) { entrada.filtroDosHorarios }.collectAsStateWithLifecycle()
        AbasDisciplinas(
            disciplinas = disciplinas,
            disciplinaAbertaId = filtro,
            onAbrirBoletimGeral = { entrada.filtrarHorarios(null) },
            onAbrirDisciplina = { id -> entrada.filtrarHorarios(id) },
            estilo = estilo,
            siglas = siglas,
            nomeDoGeral = "Horário Geral",
        )
    } else {
        AbasDisciplinas(
            disciplinas = disciplinas,
            disciplinaAbertaId = entrada?.disciplinaAbertaId,
            onAbrirBoletimGeral = onAbrirBoletimGeral,
            onAbrirDisciplina = onAbrirDisciplina,
            estilo = estilo,
            siglas = siglas,
        )
    }
}
