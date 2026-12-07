package app.jammes.boletim.presentation.ui.aluno

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.jammes.boletim.BuildConfig
import app.jammes.boletim.R
import app.jammes.boletim.domain.model.AlunoComAno
import app.jammes.boletim.domain.model.AlunoDomain
import app.jammes.boletim.domain.model.AnoLetivoDomain
import app.jammes.boletim.domain.model.PerfilAluno
import app.jammes.boletim.domain.model.ResumoDoAluno
import app.jammes.boletim.domain.model.TipoPeriodo
import app.jammes.boletim.domain.usecase.nomeDoAluno
import app.jammes.boletim.presentation.ui.anoletivo.Cartao
import app.jammes.boletim.presentation.ui.anoletivo.Divisoria
import app.jammes.boletim.presentation.ui.anoletivo.LinhaQueAbre
import app.jammes.boletim.presentation.ui.anoletivo.SetaDeAbrir
import app.jammes.boletim.presentation.ui.components.Avatar
import app.jammes.boletim.presentation.ui.components.DURACAO_SAIDA
import app.jammes.boletim.presentation.ui.components.DURACAO_TRANSICAO
import app.jammes.boletim.presentation.ui.components.EstadoVazio
import app.jammes.boletim.presentation.ui.components.SeloDisciplina
import app.jammes.boletim.presentation.ui.components.abrirPaginaNaLoja
import app.jammes.boletim.presentation.ui.components.descricaoDoAno
import app.jammes.boletim.presentation.ui.plano.EtiquetaPro
import app.jammes.boletim.presentation.ui.plano.FolhaDoPro
import app.jammes.boletim.presentation.ui.theme.Espacos

/**
 * Perfil do aluno, aberto como dialog ao tocar na identificação do topo. Em cima, o aluno e o ano
 * abertos no app, como no card de identificação; embaixo, o que dá para fazer com eles.
 *
 * As opções do aluno e as do ano letivo ficam em dois grupos que abrem ali mesmo, um de cada vez. Editar
 * o aluno, trocar de aluno e trocar de ano abrem uma página dentro do próprio card, que cresce ou encolhe
 * até ela. O voltar do sistema volta à página anterior (o início, ou a edição do aluno na
 * exclusão dele), e no início fecha. Um aluno ou um ano novo têm tela própria, com os passos do onboarding.
 * No grátis, o aluno novo é do Pro quando já há um, e o ano novo quando o deste ano já existe: o Novo
 * aluno e o Novo ano letivo abrem a folha do Pro no lugar dos passos.
 *
 * O dialog ocupa a janela toda e o card fica no alto, perto da identificação que o abriu. Assim a
 * janela não muda de tamanho a cada quadro enquanto o card anima; o toque fora dele é tratado aqui.
 */
@Composable
fun AlunoScreen(
    onFechar: () -> Unit,
    onContextoTrocado: () -> Unit, // aluno ou ano trocado: o que estava aberto era do anterior
    onNovoAnoLetivo: () -> Unit, // abre a criação do ano, nos passos do onboarding que fazem o ano
    onNovoAluno: () -> Unit, // abre o cadastro, que é o onboarding a partir do passo do aluno
    onMaterias: () -> Unit, // fecha o perfil e abre o cadastro de matérias
    onBackup: () -> Unit, // fecha o perfil e abre o backup e a restauração
    onConfiguracoes: () -> Unit, // fecha o perfil e abre as configurações do app
    modifier: Modifier = Modifier,
    viewModel: AlunoViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val resumo by viewModel.resumo.collectAsStateWithLifecycle()
    val mudanca by viewModel.mudanca.collectAsStateWithLifecycle()
    // rememberSaveable: a página aberta sobrevive a girar a tela
    var pagina by rememberSaveable { mutableStateOf(Pagina.Inicio) }
    // O grupo aberto no início. Fica aqui, fora da página: ao voltar de uma opção, ele continua aberto
    var grupoAberto by rememberSaveable { mutableStateOf<GrupoDoPerfil?>(null) }
    // O perfil no toque em Excluir. O app troca de aluno (ou volta ao onboarding) e só depois apaga:
    // até o perfil fechar, o card continua como estava, sem mostrar o outro aluno nem números zerados
    var naExclusao by remember { mutableStateOf<RetratoDoPerfil?>(null) }
    // rememberSaveable: aberta, a folha do Pro volta depois de girar a tela
    var folhaDoPro by rememberSaveable { mutableStateOf(false) }
    val haptico = LocalHapticFeedback.current
    val contexto = LocalContext.current
    // O detector de toque do fundo não reinicia: assim ele chama sempre o onFechar atual
    val fechar by rememberUpdatedState(onFechar)

    BackHandler(enabled = pagina != Pagina.Inicio) { pagina = pagina.anterior }

    LaunchedEffect(mudanca) {
        when (mudanca) {
            Mudanca.Trocou -> onContextoTrocado()
            // O início já mostra o nome novo
            Mudanca.Renomeou -> {
                haptico.performHapticFeedback(HapticFeedbackType.Confirm)
                pagina = Pagina.Inicio
                viewModel.mudancaVista()
            }
            // As telas abertas eram do aluno excluído. Sem nenhum aluno, o onboarding já tomou o lugar
            // do app, e com ele o do perfil
            Mudanca.Excluiu -> onContextoTrocado()
            else -> Unit
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { fechar() } }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Espacos.l, vertical = Espacos.s),
    ) {
        val cartao = Modifier
            .align(Alignment.TopCenter)
            .widthIn(max = LARGURA_MAXIMA)
            .fillMaxWidth()

        val mostrado = naExclusao?.let { AlunoUiState.Sucesso(it.perfil) } ?: state
        when (val s = mostrado) {
            // O Room responde em milissegundos: o card já aparece pronto, sem um carregando no meio
            AlunoUiState.Carregando -> Unit

            AlunoUiState.NaoEncontrado -> CartaoDoPerfil(cartao) {
                EstadoVazio(
                    icone = Icons.Outlined.PersonOff,
                    titulo = "Aluno não encontrado",
                    mensagem = "Ele pode ter sido apagado.",
                )
            }

            is AlunoUiState.Sucesso -> {
                val perfil = s.perfil
                // Do toque até o perfil fechar. Depois de gravar, o perfil já mostra o outro aluno ou
                // ano enquanto fecha, e as páginas não podem reagir a isso
                val mudando = mudanca == Mudanca.Mudando ||
                    mudanca == Mudanca.Trocou ||
                    mudanca == Mudanca.Excluiu
                CartaoDoPerfil(cartao) {
                    PaginasDoPerfil(
                        pagina = pagina,
                        grupoAberto = grupoAberto,
                        perfil = perfil,
                        resumo = naExclusao?.resumo ?: resumo,
                        novoAlunoSoNoPro = s.novoAlunoSoNoPro,
                        novoAnoSoNoPro = s.novoAnoSoNoPro,
                        mudando = mudando,
                        onAbrir = { pagina = it },
                        onAlternarGrupo = { grupo -> grupoAberto = if (grupoAberto == grupo) null else grupo },
                        onFechar = onFechar,
                        onEscolherAluno = { escolhido ->
                            // O que já está aberto não muda nada: só fecha
                            if (escolhido.aluno.id == perfil.aluno.id) {
                                onFechar()
                            } else {
                                haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                viewModel.trocarAluno(escolhido)
                            }
                        },
                        onEscolherAno = { escolhido ->
                            if (escolhido.id == perfil.anoLetivo?.id) {
                                onFechar()
                            } else {
                                haptico.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                viewModel.trocarAnoLetivo(escolhido)
                            }
                        },
                        onRenomearAluno = viewModel::renomearAluno,
                        onExcluirAluno = {
                            haptico.performHapticFeedback(HapticFeedbackType.Confirm)
                            naExclusao = RetratoDoPerfil(perfil, resumo)
                            viewModel.excluirAluno()
                        },
                        onNovoAnoLetivo = { if (s.novoAnoSoNoPro) folhaDoPro = true else onNovoAnoLetivo() },
                        onNovoAluno = { if (s.novoAlunoSoNoPro) folhaDoPro = true else onNovoAluno() },
                        onMaterias = onMaterias,
                        onBackup = onBackup,
                        onConfiguracoes = onConfiguracoes,
                        onAvaliarApp = {
                            viewModel.avaliouNaLoja()
                            abrirPaginaNaLoja(contexto)
                        },
                    )
                }
            }
        }
    }

    // Com o Pro desbloqueado, ela fecha sozinha, e as linhas perdem a etiqueta
    if (folhaDoPro) FolhaDoPro(onFechar = { folhaDoPro = false })
}

/**
 * As páginas do card. A ordem diz para que lado a troca desliza: sair do Início é ir para a frente,
 * e da edição do aluno para a exclusão dele também.
 */
private enum class Pagina {
    Inicio, EditarAluno, ExcluirAluno, TrocarAluno, TrocarAnoLetivo;

    /** Para onde o voltar leva: da exclusão, de volta à edição do aluno; das outras, ao início. */
    val anterior: Pagina
        get() = if (this == ExcluirAluno) EditarAluno else Inicio
}

/** Os grupos do início que abrem ali mesmo, um de cada vez. */
private enum class GrupoDoPerfil { ALUNO, ANO_LETIVO }

/** O que o card mostrava no toque em Excluir. */
private data class RetratoDoPerfil(val perfil: PerfilAluno, val resumo: ResumoDoAluno?)

@Composable
private fun CartaoDoPerfil(
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit,
) {
    Surface(
        // Um toque no card que não cai num botão fica nele: não chega ao fundo, que fecharia o perfil
        modifier = modifier.pointerInput(Unit) { detectTapGestures { } },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        content = conteudo,
    )
}

@Composable
private fun PaginasDoPerfil(
    pagina: Pagina,
    grupoAberto: GrupoDoPerfil?,
    perfil: PerfilAluno,
    resumo: ResumoDoAluno?, // o que o aluno aberto tem; null enquanto carrega
    novoAlunoSoNoPro: Boolean,
    novoAnoSoNoPro: Boolean,
    mudando: Boolean, // uma troca ou criação em andamento: os toques esperam ela acabar
    onAbrir: (Pagina) -> Unit,
    onAlternarGrupo: (GrupoDoPerfil) -> Unit,
    onFechar: () -> Unit,
    onEscolherAluno: (AlunoComAno) -> Unit,
    onEscolherAno: (AnoLetivoDomain) -> Unit,
    onRenomearAluno: (nome: String) -> Unit,
    onExcluirAluno: () -> Unit,
    onNovoAnoLetivo: () -> Unit,
    onNovoAluno: () -> Unit,
    onMaterias: () -> Unit,
    onBackup: () -> Unit,
    onConfiguracoes: () -> Unit,
    onAvaliarApp: () -> Unit,
) {
    AnimatedContent(
        targetState = pagina,
        transitionSpec = {
            // Abrir uma página traz ela da direita; voltar ao início traz ele da esquerda. Como na
            // navegação, a que sai some rápido e só então a nova aparece: os textos não se misturam
            val sentido = if (targetState.ordinal > initialState.ordinal) 1 else -1
            val deslize = tween<IntOffset>(DURACAO_TRANSICAO)
            (slideInHorizontally(deslize) { largura -> sentido * largura / 5 } +
                fadeIn(tween(DURACAO_TRANSICAO - DURACAO_SAIDA, delayMillis = DURACAO_SAIDA))) togetherWith
                (slideOutHorizontally(deslize) { largura -> -sentido * largura / 5 } +
                    fadeOut(tween(DURACAO_SAIDA))) using
                SizeTransform(clip = true) { _, _ -> tween(DURACAO_TRANSICAO) }
        },
        label = "paginaDoPerfil",
    ) { atual ->
        val voltar = { onAbrir(atual.anterior) }
        when (atual) {
            Pagina.Inicio -> PaginaInicio(
                perfil = perfil,
                grupoAberto = grupoAberto,
                novoAlunoSoNoPro = novoAlunoSoNoPro,
                novoAnoSoNoPro = novoAnoSoNoPro,
                onFechar = onFechar,
                onAbrir = onAbrir,
                onAlternarGrupo = onAlternarGrupo,
                onNovoAnoLetivo = onNovoAnoLetivo,
                onNovoAluno = onNovoAluno,
                onMaterias = onMaterias,
                onBackup = onBackup,
                onConfiguracoes = onConfiguracoes,
                onAvaliarApp = onAvaliarApp,
            )
            Pagina.EditarAluno -> PaginaEditarAluno(
                aluno = perfil.aluno,
                mudando = mudando,
                onVoltar = voltar,
                onSalvar = onRenomearAluno,
                onExcluir = { onAbrir(Pagina.ExcluirAluno) },
            )
            Pagina.ExcluirAluno -> PaginaExcluirAluno(
                aluno = perfil.aluno,
                resumo = resumo,
                unico = perfil.alunos.size == 1,
                mudando = mudando,
                onVoltar = voltar,
                onBackup = onBackup,
                onExcluir = onExcluirAluno,
            )
            Pagina.TrocarAluno -> PaginaTrocarAluno(
                perfil = perfil,
                mudando = mudando,
                onVoltar = voltar,
                onEscolher = onEscolherAluno,
            )
            Pagina.TrocarAnoLetivo -> PaginaTrocarAnoLetivo(
                perfil = perfil,
                mudando = mudando,
                onVoltar = voltar,
                onEscolher = onEscolherAno,
            )
        }
    }
}

// Páginas ------------------------------------------------------------------------------------

/** O aluno e o ano abertos, como no card de identificação, e as opções em grupos. */
@Composable
private fun PaginaInicio(
    perfil: PerfilAluno,
    grupoAberto: GrupoDoPerfil?,
    novoAlunoSoNoPro: Boolean,
    novoAnoSoNoPro: Boolean,
    onFechar: () -> Unit,
    onAbrir: (Pagina) -> Unit,
    onAlternarGrupo: (GrupoDoPerfil) -> Unit,
    onNovoAnoLetivo: () -> Unit,
    onNovoAluno: () -> Unit,
    onMaterias: () -> Unit,
    onBackup: () -> Unit,
    onConfiguracoes: () -> Unit,
    onAvaliarApp: () -> Unit,
) {
    Column(Modifier.padding(bottom = Espacos.m)) {
        // A mesma linha do card de identificação, com o fechar no lugar do calendário
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Espacos.m + Espacos.l, end = Espacos.s, top = Espacos.l, bottom = Espacos.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(nome = perfil.aluno.nome)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = Espacos.m)
            ) {
                Text(
                    text = perfil.aluno.nome,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                perfil.anoLetivo?.let { ano ->
                    Text(
                        text = descricaoDoAno(ano),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onFechar) {
                Icon(Icons.Filled.Close, contentDescription = "Fechar")
            }
        }

        CorpoDaPagina(Arrangement.spacedBy(Espacos.s)) {
            GrupoQueAbre(
                titulo = "Aluno",
                resumo = "Editar, trocar ou cadastrar",
                icone = Icons.Outlined.Person,
                aberto = grupoAberto == GrupoDoPerfil.ALUNO,
                onAlternar = { onAlternarGrupo(GrupoDoPerfil.ALUNO) },
            ) {
                LinhaQueAbre(
                    titulo = "Editar aluno",
                    resumo = "Mudar o nome ou excluir",
                    rotuloDoClique = "Mudar o nome ou excluir o aluno",
                    onClick = { onAbrir(Pagina.EditarAluno) },
                ) { Selo(Icons.Outlined.ManageAccounts) }
                Divisoria()
                LinhaQueAbre(
                    titulo = "Trocar aluno",
                    resumo = resumoDosAlunos(perfil.alunos.size),
                    rotuloDoClique = "Escolher outro aluno",
                    onClick = { onAbrir(Pagina.TrocarAluno) },
                ) { Selo(Icons.Outlined.SwitchAccount) }
                Divisoria()
                LinhaQueAbre(
                    titulo = "Novo aluno",
                    rotuloDoClique = if (novoAlunoSoNoPro) "Ver o Pro, que libera mais alunos" else "Cadastrar um aluno",
                    onClick = onNovoAluno,
                    // A etiqueta no lugar da seta avisa antes do toque que este abre a folha do Pro
                    fim = etiquetaSe(novoAlunoSoNoPro),
                ) { Selo(Icons.Outlined.PersonAdd) }
            }
            GrupoQueAbre(
                titulo = "Ano letivo",
                resumo = "Criar ou trocar",
                icone = Icons.Outlined.CalendarMonth,
                aberto = grupoAberto == GrupoDoPerfil.ANO_LETIVO,
                onAlternar = { onAlternarGrupo(GrupoDoPerfil.ANO_LETIVO) },
            ) {
                LinhaQueAbre(
                    titulo = "Novo ano letivo",
                    rotuloDoClique = if (novoAnoSoNoPro) "Ver o Pro, que libera mais anos letivos" else "Criar um ano letivo",
                    onClick = onNovoAnoLetivo,
                    fim = etiquetaSe(novoAnoSoNoPro),
                ) { Selo(Icons.Outlined.EditCalendar) }
                Divisoria()
                LinhaQueAbre(
                    titulo = "Trocar ano letivo",
                    resumo = resumoDosAnos(perfil.anosLetivos.size),
                    rotuloDoClique = "Escolher outro ano letivo",
                    onClick = { onAbrir(Pagina.TrocarAnoLetivo) },
                ) { Selo(Icons.Outlined.EventRepeat) }
            }
            Cartao {
                LinhaQueAbre(
                    titulo = "Matérias",
                    resumo = "Criar, editar ou excluir",
                    rotuloDoClique = "Abrir as matérias",
                    onClick = onMaterias,
                ) { Selo(Icons.AutoMirrored.Outlined.LibraryBooks) }
            }
            // runCatching no link da política: sem navegador no aparelho, não faz nada em vez de fechar o app
            val uriHandler = LocalUriHandler.current
            Cartao {
                LinhaQueAbre(
                    titulo = "Backup e Restauração",
                    rotuloDoClique = "Abrir o backup e a restauração",
                    onClick = onBackup,
                ) { Selo(Icons.Outlined.SettingsBackupRestore) }
                Divisoria()
                LinhaQueAbre(
                    titulo = "Configurações",
                    rotuloDoClique = "Abrir as configurações do app",
                    onClick = onConfiguracoes,
                ) { Selo(Icons.Outlined.Settings) }
                Divisoria()
                LinhaQueAbre(
                    titulo = "Avaliar o app",
                    rotuloDoClique = "Avaliar o app na Play Store",
                    onClick = onAvaliarApp,
                    // Este sai do app: o ícone de abrir fora, no lugar da seta
                    fim = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                ) { Selo(Icons.Outlined.StarOutline) }
            }
            TextButton(
                onClick = { runCatching { uriHandler.openUri(URL_PRIVACIDADE) } },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("Política de Privacidade") }
            Text(
                text = textoDaVersao(stringResource(R.string.app_name), BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/**
 * Um grupo do início que abre ali mesmo: a linha com o nome dele, que mostra ou esconde as [opcoes]
 * embaixo, no mesmo cartão. Uma linha de ponta a ponta separa o grupo, e as opções vêm recuadas, como
 * numa tabela.
 */
@Composable
private fun GrupoQueAbre(
    titulo: String,
    resumo: String,
    icone: ImageVector,
    aberto: Boolean,
    onAlternar: () -> Unit,
    opcoes: @Composable () -> Unit,
) {
    Cartao {
        LinhaQueAbre(
            titulo = titulo,
            resumo = resumo,
            rotuloDoClique = if (aberto) "Esconder as opções" else "Mostrar as opções",
            onClick = onAlternar,
            modifier = Modifier.semantics { stateDescription = if (aberto) "Aberto" else "Fechado" },
            fim = { SetaDeAbrir(aberta = aberto) },
        ) { Selo(icone) }
        AnimatedVisibility(visible = aberto) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.padding(start = RECUO_DAS_OPCOES)) {
                    opcoes()
                }
            }
        }
    }
}

private val RECUO_DAS_OPCOES = 18.dp

private const val URL_PRIVACIDADE = "https://jameswillian.github.io/Boletim/privacidade/"

/** O fim de uma linha que abre a folha do Pro: a etiqueta no lugar da seta. null deixa a seta. */
private fun etiquetaSe(soNoPro: Boolean): (@Composable () -> Unit)? =
    if (soNoPro) {
        { EtiquetaPro() }
    } else {
        null
    }

/**
 * O nome do aluno aberto, para corrigir, e embaixo a exclusão dele, que a página seguinte confirma.
 * Salvar grava o nome e volta ao início, que já mostra o novo.
 */
@Composable
private fun PaginaEditarAluno(
    aluno: AlunoDomain,
    mudando: Boolean,
    onVoltar: () -> Unit,
    onSalvar: (nome: String) -> Unit,
    onExcluir: () -> Unit,
) {
    // rememberSaveable: o que já foi digitado sobrevive a girar a tela
    var nome by rememberSaveable { mutableStateOf(aluno.nome) }
    val problema = problemaDoNome(nome)
    // Sem mudança não há o que salvar: "Ana " é o mesmo nome de "Ana"
    val podeSalvar = problema == null && nomeDoAluno(nome) != aluno.nome && !mudando
    val foco = LocalFocusManager.current

    Column(Modifier.padding(bottom = Espacos.l)) {
        CabecalhoDaPagina("Editar aluno", onVoltar)
        CorpoDaPagina(
            arranjo = Arrangement.spacedBy(Espacos.m),
            modifier = Modifier.padding(horizontal = Espacos.xs),
        ) {
            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it },
                label = { Text("Nome do aluno") },
                isError = problema != null,
                supportingText = problema?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = {
                    foco.clearFocus()
                    if (podeSalvar) onSalvar(nome)
                }),
                trailingIcon = if (nome.isNotEmpty()) {
                    {
                        IconButton(onClick = { nome = "" }) {
                            Icon(Icons.Filled.Cancel, contentDescription = "Apagar o nome")
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Espacos.m)
            ) {
                OutlinedButton(
                    onClick = onVoltar,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Cancelar") }

                Button(
                    onClick = { onSalvar(nome) },
                    modifier = Modifier.weight(1f),
                    enabled = podeSalvar,
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Salvar") }
            }

            // Num cartão só dela, longe do Salvar
            Cartao(Modifier.padding(top = Espacos.s)) {
                LinhaQueAbre(
                    titulo = "Excluir aluno",
                    resumo = "Apaga também as notas e as faltas",
                    rotuloDoClique = "Excluir o aluno",
                    corDoTitulo = MaterialTheme.colorScheme.error,
                    onClick = onExcluir,
                ) { Selo(Icons.Outlined.PersonRemove, cor = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

/**
 * A confirmação da exclusão: quem sai, o que sai junto em números, e o atalho para um backup antes.
 * Excluir apaga e fecha o perfil; o app abre outro aluno, ou volta às boas-vindas se era o único.
 */
@Composable
private fun PaginaExcluirAluno(
    aluno: AlunoDomain,
    resumo: ResumoDoAluno?,
    unico: Boolean, // o único aluno do aparelho
    mudando: Boolean,
    onVoltar: () -> Unit,
    onBackup: () -> Unit,
    onExcluir: () -> Unit,
) {
    Column(Modifier.padding(bottom = Espacos.l)) {
        CabecalhoDaPagina("Excluir aluno", onVoltar)
        CorpoDaPagina(
            arranjo = Arrangement.spacedBy(Espacos.m),
            modifier = Modifier.padding(horizontal = Espacos.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(nome = aluno.nome)
                Spacer(Modifier.width(Espacos.m))
                Text(
                    text = aluno.nome,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = avisoDaExclusao(resumo, unico),
                style = MaterialTheme.typography.bodyMedium,
            )

            Cartao {
                LinhaQueAbre(
                    titulo = "Fazer um backup antes",
                    resumo = "Para poder trazer tudo de volta",
                    rotuloDoClique = "Abrir o backup e a restauração",
                    onClick = onBackup,
                ) { Selo(Icons.Outlined.SettingsBackupRestore) }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Espacos.m)
            ) {
                OutlinedButton(
                    onClick = onVoltar,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Cancelar") }

                Button(
                    onClick = onExcluir,
                    modifier = Modifier.weight(1f),
                    enabled = !mudando,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Excluir") }
            }
        }
    }
}

/** Os alunos deste aparelho; o aberto vem marcado. Escolher outro troca e fecha o perfil. */
@Composable
private fun PaginaTrocarAluno(
    perfil: PerfilAluno,
    mudando: Boolean,
    onVoltar: () -> Unit,
    onEscolher: (AlunoComAno) -> Unit,
) {
    Column(Modifier.padding(bottom = Espacos.m)) {
        CabecalhoDaPagina("Trocar aluno", onVoltar)
        CorpoDaPagina {
            Cartao(Modifier.selectableGroup()) {
                perfil.alunos.forEachIndexed { i, opcao ->
                    if (i > 0) Divisoria()
                    LinhaDeEscolha(
                        titulo = opcao.aluno.nome,
                        // Sem ano letivo não há boletim para abrir: o aluno aparece, mas não dá para escolher
                        resumo = opcao.anoLetivo?.let(::descricaoDoAno) ?: "Sem ano letivo",
                        escolhida = opcao.aluno.id == perfil.aluno.id,
                        disponivel = opcao.anoLetivo != null,
                        mudando = mudando,
                        onClick = { onEscolher(opcao) },
                    ) {
                        Avatar(nome = opcao.aluno.nome)
                    }
                }
            }
        }
    }
}

/** Os anos letivos do aluno aberto, do mais recente ao mais antigo; escolher troca e fecha o perfil. */
@Composable
private fun PaginaTrocarAnoLetivo(
    perfil: PerfilAluno,
    mudando: Boolean,
    onVoltar: () -> Unit,
    onEscolher: (AnoLetivoDomain) -> Unit,
) {
    Column(Modifier.padding(bottom = Espacos.m)) {
        CabecalhoDaPagina("Trocar ano letivo", onVoltar)
        CorpoDaPagina {
            Cartao(Modifier.selectableGroup()) {
                perfil.anosLetivos.forEachIndexed { i, ano ->
                    if (i > 0) Divisoria()
                    LinhaDeEscolha(
                        titulo = ano.ano.toString(),
                        resumo = resumoDoAnoLetivo(ano),
                        escolhida = ano.id == perfil.anoLetivo?.id,
                        mudando = mudando,
                        onClick = { onEscolher(ano) },
                    ) {
                        Selo(Icons.Outlined.CalendarMonth)
                    }
                }
            }
        }
    }
}

// Peças das páginas --------------------------------------------------------------------------

/** O voltar e o título de uma página; o voltar leva ao início do perfil. */
@Composable
private fun CabecalhoDaPagina(titulo: String, onVoltar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Espacos.xs, end = Espacos.l, top = Espacos.s, bottom = Espacos.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onVoltar) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
        }
        Spacer(Modifier.width(Espacos.xs))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/**
 * O que vem embaixo do cabeçalho. Só ele rola quando não cabe (muitos alunos, tela deitada): o
 * cabeçalho, com o fechar e o voltar, fica sempre à vista.
 */
@Composable
private fun CorpoDaPagina(
    arranjo: Arrangement.Vertical = Arrangement.Top,
    modifier: Modifier = Modifier,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Espacos.m)
            .then(modifier),
        verticalArrangement = arranjo,
    ) {
        conteudo()
    }
}

/**
 * Uma opção de uma lista de escolha única: o [inicio] (avatar ou selo), o nome e o [resumo], e o
 * visto na escolhida. [disponivel] falso apaga a linha e não deixa escolher. As configurações do app
 * usam a mesma.
 */
@Composable
internal fun LinhaDeEscolha(
    titulo: String,
    resumo: String,
    escolhida: Boolean,
    onClick: () -> Unit,
    mudando: Boolean = false,
    disponivel: Boolean = true,
    inicio: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = escolhida,
                // Durante uma troca a linha não responde, mas também não apaga: logo o perfil fecha
                enabled = disponivel && !mudando,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = Espacos.l, vertical = Espacos.m)
            .alpha(if (disponivel) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        inicio()
        Spacer(Modifier.width(Espacos.m))
        Column(Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (escolhida) FontWeight.SemiBold else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = resumo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (escolhida) {
            Spacer(Modifier.width(Espacos.s))
            // O leitor de tela já diz "selecionado" pelo selectable
            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** O ícone da opção num quadrado tingido de azul, como as linhas dos ajustes do ano; de vermelho, se apaga dados. */
@Composable
internal fun Selo(icone: ImageVector, cor: Color = MaterialTheme.colorScheme.primary) {
    SeloDisciplina(cor = cor, icone = icone)
}

// O máximo do Material para dialogs: num tablet ou com a tela deitada, o card não estica demais
private val LARGURA_MAXIMA = 560.dp

// Textos ------------------------------------------------------------------------------------

/** "Boletim Escolar · versão 1.0": o rodapé do início. */
internal fun textoDaVersao(nomeDoApp: String, versao: String): String = "$nomeDoApp · versão $versao"

/** "2 alunos neste aparelho"; com um só, "1 aluno neste aparelho". */
internal fun resumoDosAlunos(quantidade: Int): String =
    if (quantidade == 1) "1 aluno neste aparelho" else "$quantidade alunos neste aparelho"

/** "3 anos letivos"; com um só, "1 ano letivo". */
internal fun resumoDosAnos(quantidade: Int): String =
    if (quantidade == 1) "1 ano letivo" else "$quantidade anos letivos"

/** "4 unidades", "1 bimestre"; null quando não há nenhum. */
internal fun quantosPeriodos(quantidade: Int, tipo: TipoPeriodo): String? = when (quantidade) {
    0 -> null
    1 -> "1 ${tipo.displayName.lowercase()}"
    else -> "$quantidade ${tipo.displayName.lowercase()}s"
}

/** "9º Ano · 4 unidades": a série e como o ano se divide, embaixo do ano na lista. */
internal fun resumoDoAnoLetivo(ano: AnoLetivoDomain): String = listOfNotNull(
    ano.serie?.takeIf { it.isNotBlank() } ?: "Sem série",
    quantosPeriodos(ano.periodo.size, ano.tipoPeriodo),
).joinToString(" · ")

/** O que impede de salvar o nome, embaixo do campo; null quando dá. */
internal fun problemaDoNome(digitado: String): String? =
    if (nomeDoAluno(digitado) == null) "Escreva o nome" else null

/**
 * "2 anos letivos, 10 disciplinas, 53 avaliações e 8 faltas": o que o aluno tem no aparelho, sem o
 * que está zerado. null quando ele não tem nada.
 */
internal fun oQueEDoAluno(resumo: ResumoDoAluno): String? {
    val partes = listOfNotNull(
        resumo.anosLetivos.takeIf { it > 0 }?.let(::resumoDosAnos),
        resumo.disciplinas.takeIf { it > 0 }?.let { if (it == 1) "1 disciplina" else "$it disciplinas" },
        resumo.avaliacoes.takeIf { it > 0 }?.let { if (it == 1) "1 avaliação" else "$it avaliações" },
        resumo.faltas.takeIf { it > 0 }?.let { if (it == 1) "1 falta" else "$it faltas" },
    )
    return when (partes.size) {
        0 -> null
        1 -> partes.single()
        else -> partes.dropLast(1).joinToString(", ") + " e " + partes.last()
    }
}

/**
 * "ATENÇÃO! Serão excluídos: 1 ano letivo e 5 disciplinas. Não dá para desfazer." Sem o [resumo]
 * (ainda carregando), sem a lista. Do [unico] aluno, diz também que o app recomeça.
 */
internal fun avisoDaExclusao(resumo: ResumoDoAluno?, unico: Boolean): String {
    val oQue = resumo?.let(::oQueEDoAluno)
    val sai = if (oQue == null) {
        "ATENÇÃO! Serão excluídos todos os dados do aluno."
    } else {
        "ATENÇÃO! Serão excluídos: $oQue."
    }
    val depois = if (unico) " Como é o único aluno, o app volta ao começo, para um cadastro novo." else ""
    return "$sai Não dá para desfazer.$depois"
}

