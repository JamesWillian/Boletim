package app.jammes.boletim.presentation.navigation

import kotlinx.serialization.Serializable

/**
 * Uma rota por tela, aninhadas na mesma hierarquia do grafo ([AppNavHost]):
 *
 * ```
 * Routes
 * ├── Boletim                  grafo: telas COM as abas de disciplinas ┐
 * │   ├── Geral                BoletimScreen                           │ as seções da barra de baixo (Secao):
 * │   └── Disciplina(id)       DisciplinaDetailScreen                  │ a agenda e os horários abrem por
 * ├── Agenda                   AgendaScreen, COM as abas, que filtram  │ cima do Boletim, um de cada vez
 * ├── Horarios                 HorariosScreen, COM as abas, que filtram┘
 * ├── EditarHorario            EditarHorarioScreen       a edição da grade, aberta pelos horários: COM as abas, de paleta
 * ├── Materia                  MateriaScreen           ┐ telas SEM as abas; o cadastro de matérias, aberta pelo perfil
 * ├── AnoLetivo                AnoLetivoScreen         │
 * ├── EditarDisciplina(id)     EditarDisciplinaScreen  │ aberta pelo Editar do detalhe
 * ├── NovoAluno                OnboardingScreen        │ o cadastro de outro aluno, sem as boas-vindas
 * ├── NovoAnoLetivo            NovoAnoLetivoScreen     │ outro ano do aluno aberto, nos passos do onboarding
 * ├── Configuracoes            ConfiguracoesScreen     │ o tema e o estilo das abas, aberta pelo perfil
 * ├── Backup                   BackupScreen            │ backup e restauração, aberta pelo perfil
 * ├── Notificacoes             NotificacoesScreen      │ a lista, aberta pelo sino do topo
 * ├── ConfiguracoesDasNotificacoes  ConfiguracoesDasNotificacoesScreen
 * │                                                    ┘ a chave e os horários, aberta pela lista
 * └── Aluno                    AlunoScreen               dialog: o perfil, por cima da tela atual
 * ```
 *
 * São @Serializable para a navegação type-safe: `navigate(Routes.Boletim.Disciplina(id))`
 * já leva o argumento, sem montar string na mão.
 */
object Routes {

    @Serializable
    data object Boletim {
        @Serializable data object Geral

        /**
         * Vinda de uma notificação, a tela já abre a [avaliacaoId] no formulário, ou a aba das faltas
         * com [abaDeFaltas]; nas outras vezes, os dois ficam no padrão.
         */
        @Serializable
        data class Disciplina(
            val disciplinaId: Long,
            val avaliacaoId: Long? = null,
            val abaDeFaltas: Boolean = false,
        )
    }

    /** As avaliações e as atividades por dia, semana ou mês; as abas da lateral filtram a matéria. */
    @Serializable data object Agenda

    /** A grade de horários das aulas, por dia ou por semana; as abas da lateral filtram a matéria. */
    @Serializable data object Horarios

    /**
     * A edição da grade. O [pincel] é a matéria que já vem escolhida (a da aba aberta nos horários); com
     * [montar], a edição abre com a folha dos horários do turno, para montar a grade do zero.
     */
    @Serializable data class EditarHorario(val pincel: Long? = null, val montar: Boolean = false)

    @Serializable data object Materia
    @Serializable data object AnoLetivo
    @Serializable data class EditarDisciplina(val disciplinaId: Long)
    @Serializable data object NovoAluno
    @Serializable data object NovoAnoLetivo
    @Serializable data object Configuracoes
    @Serializable data object Backup
    @Serializable data object Notificacoes
    @Serializable data object ConfiguracoesDasNotificacoes
    @Serializable data object Aluno
}

/**
 * O nome da tela no registro de uso, tirado do modelo da rota: `…Routes.Boletim.Disciplina/{disciplinaId}`
 * vira `Boletim.Disciplina`. O modelo só tem os nomes dos argumentos, nunca os valores.
 */
fun nomeDaTela(rota: String): String =
    rota.substringAfter("Routes.").substringBefore('/').substringBefore('?')
