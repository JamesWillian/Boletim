package app.jammes.boletim.domain.model

import java.time.LocalDate
import kotlin.time.Instant

/**
 * Uma atividade da agenda: dever de casa, leitura, trabalho para entregar. Não tem nota nem entra na
 * média; tem o dia da entrega e se já foi [concluida].
 */
data class AtividadeDomain(
    val id: Long = 0L,
    val disciplinaId: Long,
    val nome: String,
    val descricao: String? = null,
    val data: LocalDate,
    val concluida: Boolean = false,
    val criadoEm: Instant,
)
