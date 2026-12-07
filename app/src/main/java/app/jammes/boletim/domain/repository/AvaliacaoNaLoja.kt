package app.jammes.boletim.domain.repository

import app.jammes.boletim.domain.model.RespostasAoConvite
import java.time.LocalDate

/**
 * O que a pessoa respondeu ao convite do app para avaliar o Boletim na loja. A avaliação em si é feita
 * na página do app na loja, e o app nunca sabe se ela aconteceu.
 */
interface AvaliacaoNaLoja {

    suspend fun respostas(): RespostasAoConvite

    /** A pessoa tocou em Avaliar: o convite não volta. */
    suspend fun aceitou()

    /** A pessoa disse "Agora não", ou fechou o convite sem escolher. */
    suspend fun recusou(dia: LocalDate)
}
