package app.jammes.boletim.domain.repository

import java.time.ZonedDateTime

/** O despertador do lembrete das aulas: um só, à parte do dos avisos, que tem os horários dele. */
interface AgendaDoLembrete {

    /** Marca o próximo para [quando]; o que estava marcado sai. */
    fun marcar(quando: ZonedDateTime)

    /** Desmarca: as notificações foram desligadas, ou não há grade nenhuma. */
    fun desmarcar()
}
