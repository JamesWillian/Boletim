package app.jammes.boletim.domain.usecase

import app.jammes.boletim.domain.model.RespostasAoConvite
import app.jammes.boletim.domain.repository.AvaliacaoNaLoja
import app.jammes.boletim.domain.repository.AvaliacaoRepository
import jakarta.inject.Inject
import java.time.LocalDate

/** Quantas notas lançadas, somando todas as matérias, até o primeiro convite para avaliar o app. */
internal const val NOTAS_ANTES_DO_CONVITE = 5

/**
 * Quantos dias o convite espera depois de cada "Agora não": 15 depois do primeiro, 60 depois do
 * segundo e 120 do terceiro em diante.
 */
internal val DIAS_DE_ESPERA_DEPOIS_DA_RECUSA = listOf(15L, 60L, 120L)

/**
 * Se a pessoa já lançou notas o bastante para opinar, ainda não aceitou o convite e a espera depois
 * da última recusa já passou.
 */
internal fun podeConvidarParaAvaliar(notasLancadas: Int, respostas: RespostasAoConvite, hoje: LocalDate): Boolean {
    if (notasLancadas < NOTAS_ANTES_DO_CONVITE || respostas.aceitou) return false
    val ultimaRecusa = respostas.ultimaRecusa ?: return true
    val espera = DIAS_DE_ESPERA_DEPOIS_DA_RECUSA.getOrElse(respostas.recusas - 1) { DIAS_DE_ESPERA_DEPOIS_DA_RECUSA.last() }
    // Com o relógio do aparelho atrasado, hoje fica antes da recusa e o convite continua esperando
    return !hoje.isBefore(ultimaRecusa.plusDays(espera))
}

/**
 * O convite do app para avaliar o Boletim na loja. Quem toca em Avaliar vai para a página do app na
 * loja e não é convidado de novo; "Agora não" adia o próximo convite.
 */
class ConviteParaAvaliar @Inject constructor(
    private val avaliacaoRepository: AvaliacaoRepository,
    private val avaliacaoNaLoja: AvaliacaoNaLoja,
) {
    suspend fun deveConvidar(hoje: LocalDate = LocalDate.now()): Boolean =
        podeConvidarParaAvaliar(avaliacaoRepository.contarComNota(), avaliacaoNaLoja.respostas(), hoje)

    suspend fun aceitar() = avaliacaoNaLoja.aceitou()

    suspend fun recusar(hoje: LocalDate = LocalDate.now()) = avaliacaoNaLoja.recusou(hoje)
}
