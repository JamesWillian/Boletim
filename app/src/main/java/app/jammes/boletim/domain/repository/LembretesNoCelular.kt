package app.jammes.boletim.domain.repository

import app.jammes.boletim.domain.model.LembreteDasAulas

/** O lembrete das aulas na barra do celular. */
interface LembretesNoCelular {

    /** Se o Android deixa o app mostrar o lembrete agora: a permissão e o canal das aulas. */
    fun podeMostrar(): Boolean

    /** Mostra o lembrete no lugar do anterior do mesmo ano letivo, que ainda estiver na barra. */
    fun mostrar(lembrete: LembreteDasAulas)
}
