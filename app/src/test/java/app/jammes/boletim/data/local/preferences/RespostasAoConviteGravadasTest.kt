package app.jammes.boletim.data.local.preferences

import app.jammes.boletim.domain.model.RespostasAoConvite
import app.jammes.boletim.domain.usecase.podeConvidarParaAvaliar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Como as respostas ao convite para avaliar voltam do DataStore, inclusive o dia gravado pelo app de antes. */
class RespostasAoConviteGravadasTest {

    @Test fun `nada gravado, a pessoa nunca respondeu`() {
        assertEquals(
            RespostasAoConvite(),
            lerRespostas(aceitou = null, recusas = null, ultimaRecusa = null, ultimoPedido = null),
        )
    }

    @Test fun `voltam como foram gravadas`() {
        assertEquals(
            RespostasAoConvite(recusas = 2, ultimaRecusa = DIA),
            lerRespostas(aceitou = null, recusas = 2, ultimaRecusa = DIA.toEpochDay(), ultimoPedido = null),
        )
        assertEquals(
            RespostasAoConvite(aceitou = true),
            lerRespostas(aceitou = true, recusas = null, ultimaRecusa = null, ultimoPedido = null),
        )
    }

    @Test fun `o cartao do app de antes vale como uma recusa na espera mais longa`() {
        val respostas = lerRespostas(aceitou = null, recusas = null, ultimaRecusa = null, ultimoPedido = DIA.toEpochDay())

        assertEquals(RespostasAoConvite(recusas = 3, ultimaRecusa = DIA), respostas)
        assertFalse(podeConvidarParaAvaliar(5, respostas, DIA.plusDays(119)))
        assertTrue(podeConvidarParaAvaliar(5, respostas, DIA.plusDays(120)))
    }

    @Test fun `com uma resposta nova gravada, o dia antigo nao conta mais`() {
        assertEquals(
            RespostasAoConvite(recusas = 1, ultimaRecusa = DIA),
            lerRespostas(aceitou = null, recusas = 1, ultimaRecusa = DIA.toEpochDay(), ultimoPedido = DIA.minusMonths(6).toEpochDay()),
        )
        assertEquals(
            RespostasAoConvite(aceitou = true),
            lerRespostas(aceitou = true, recusas = null, ultimaRecusa = null, ultimoPedido = DIA.toEpochDay()),
        )
    }

    private companion object {
        val DIA: LocalDate = LocalDate.of(2026, 11, 20)
    }
}
