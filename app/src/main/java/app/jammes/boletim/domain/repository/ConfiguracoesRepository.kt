package app.jammes.boletim.domain.repository

import app.jammes.boletim.domain.model.Configuracoes
import app.jammes.boletim.domain.model.DisposicaoDoBoletim
import app.jammes.boletim.domain.model.VisaoDaAgenda
import app.jammes.boletim.domain.model.VisaoDosHorarios
import app.jammes.boletim.domain.model.EstiloDasAbas
import app.jammes.boletim.domain.model.Tema
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalTime

/**
 * As configurações do app: o tema, o estilo das abas laterais, as colunas do Boletim Geral, o
 * backup automático e as notificações.
 */
interface ConfiguracoesRepository {

    /** As gravadas; o que nunca foi escolhido vem no padrão. */
    val configuracoes: Flow<Configuracoes>

    suspend fun salvarTema(tema: Tema)

    suspend fun salvarEstiloDasAbas(estilo: EstiloDasAbas)

    suspend fun salvarDisposicaoDoBoletim(disposicao: DisposicaoDoBoletim)

    suspend fun salvarVisaoDaAgenda(visao: VisaoDaAgenda)

    suspend fun salvarVisaoDosHorarios(visao: VisaoDosHorarios)

    suspend fun salvarBackupAutomatico(ligado: Boolean)

    suspend fun salvarNotificacoesAtivas(ativas: Boolean)

    /**
     * Troca os horários das notificações pelo que [mudar] devolver a partir dos gravados, na mesma
     * edição: dois toques seguidos não se atropelam.
     */
    suspend fun editarHorariosDasNotificacoes(mudar: (List<LocalTime>) -> List<LocalTime>)

    /** Se o app já mostrou o pedido de permissão de notificações do Android (Android 13 em diante). */
    val permissaoDeNotificacoesPedida: Flow<Boolean>

    suspend fun marcarPermissaoDeNotificacoesPedida()

    /**
     * Até quando o lembrete das aulas já tocou: os de antes não tocam de novo. null antes de o despertador
     * dele ser marcado pela primeira vez.
     */
    suspend fun lembreteDasAulasAte(): Instant?

    suspend fun marcarLembreteDasAulasAte(instante: Instant)
}
