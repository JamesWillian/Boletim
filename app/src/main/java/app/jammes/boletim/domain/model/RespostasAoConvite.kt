package app.jammes.boletim.domain.model

import java.time.LocalDate

/**
 * O que a pessoa já respondeu ao convite para avaliar o app na loja: quem tocou em Avaliar não é
 * convidado de novo, e cada "Agora não" deixa maior a espera até o próximo convite.
 */
data class RespostasAoConvite(
    val aceitou: Boolean = false,
    /** Quantas vezes a pessoa disse "Agora não", ou fechou o convite sem escolher. */
    val recusas: Int = 0,
    val ultimaRecusa: LocalDate? = null,
)
