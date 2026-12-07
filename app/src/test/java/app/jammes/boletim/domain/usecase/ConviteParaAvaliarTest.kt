package app.jammes.boletim.domain.usecase

import app.jammes.boletim.domain.model.RespostasAoConvite
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Quando o app convida a pessoa para avaliar o Boletim na loja, e o que guarda da resposta. */
class ConviteParaAvaliarTest {

    @Test fun `com menos de 5 notas ainda nao convida`() {
        assertFalse(podeConvidarParaAvaliar(notasLancadas = 0, NUNCA_RESPONDEU, HOJE))
        assertFalse(podeConvidarParaAvaliar(notasLancadas = 4, NUNCA_RESPONDEU, HOJE))
    }

    @Test fun `da 5a nota em diante convida, se a pessoa nunca respondeu`() {
        assertTrue(podeConvidarParaAvaliar(notasLancadas = 5, NUNCA_RESPONDEU, HOJE))
        assertTrue(podeConvidarParaAvaliar(notasLancadas = 40, NUNCA_RESPONDEU, HOJE))
    }

    @Test fun `quem aceitou nunca mais e convidado`() {
        val aceitou = RespostasAoConvite(aceitou = true)

        assertFalse(podeConvidarParaAvaliar(5, aceitou, HOJE))
        assertFalse(podeConvidarParaAvaliar(500, aceitou, HOJE.plusYears(3)))
    }

    @Test fun `depois do primeiro agora nao, espera 15 dias`() {
        val respostas = RespostasAoConvite(recusas = 1, ultimaRecusa = HOJE)

        assertFalse(podeConvidarParaAvaliar(5, respostas, HOJE))
        assertFalse(podeConvidarParaAvaliar(5, respostas, HOJE.plusDays(14)))
        assertTrue(podeConvidarParaAvaliar(5, respostas, HOJE.plusDays(15)))
    }

    @Test fun `depois do segundo, 60 dias`() {
        val respostas = RespostasAoConvite(recusas = 2, ultimaRecusa = HOJE)

        assertFalse(podeConvidarParaAvaliar(5, respostas, HOJE.plusDays(59)))
        assertTrue(podeConvidarParaAvaliar(5, respostas, HOJE.plusDays(60)))
    }

    @Test fun `do terceiro em diante, sempre 120 dias`() {
        for (recusas in listOf(3, 4, 10)) {
            val respostas = RespostasAoConvite(recusas = recusas, ultimaRecusa = HOJE)

            assertFalse(podeConvidarParaAvaliar(5, respostas, HOJE.plusDays(119)))
            assertTrue(podeConvidarParaAvaliar(5, respostas, HOJE.plusDays(120)))
        }
    }

    @Test fun `um relogio atrasado nao repete o convite`() {
        val respostas = RespostasAoConvite(recusas = 1, ultimaRecusa = HOJE)

        assertFalse(podeConvidarParaAvaliar(5, respostas, HOJE.minusYears(1)))
    }

    @Test fun `chegou a hora, deve convidar`() = runBlocking {
        assertTrue(ConviteParaAvaliar(NotasLancadas(5), RespostasNaMemoria()).deveConvidar(HOJE))
    }

    @Test fun `antes da 5a nota, ou com um agora nao de ontem, ainda nao`() = runBlocking {
        val recusouOntem = RespostasNaMemoria(RespostasAoConvite(recusas = 1, ultimaRecusa = HOJE.minusDays(1)))

        assertFalse(ConviteParaAvaliar(NotasLancadas(4), RespostasNaMemoria()).deveConvidar(HOJE))
        assertFalse(ConviteParaAvaliar(NotasLancadas(9), recusouOntem).deveConvidar(HOJE))
    }

    @Test fun `cada agora nao conta mais uma e guarda o dia`() = runBlocking {
        val respostas = RespostasNaMemoria()
        val convite = ConviteParaAvaliar(NotasLancadas(5), respostas)

        convite.recusar(HOJE)
        convite.recusar(HOJE.plusDays(15))

        assertEquals(RespostasAoConvite(recusas = 2, ultimaRecusa = HOJE.plusDays(15)), respostas.guardadas)
    }

    @Test fun `aceitar encerra os convites`() = runBlocking {
        val respostas = RespostasNaMemoria()
        val convite = ConviteParaAvaliar(NotasLancadas(5), respostas)

        convite.aceitar()

        assertTrue(respostas.guardadas.aceitou)
        assertFalse(convite.deveConvidar(HOJE.plusYears(1)))
    }

    private companion object {
        val HOJE: LocalDate = LocalDate.of(2026, 12, 5)
        val NUNCA_RESPONDEU = RespostasAoConvite()
    }
}
