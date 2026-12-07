package app.jammes.boletim.presentation.ui.disciplina

import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.TipoMedia
import app.jammes.boletim.domain.usecase.ConviteParaAvaliar
import app.jammes.boletim.domain.usecase.NotasLancadas
import app.jammes.boletim.domain.usecase.RespostasNaMemoria
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

/**
 * Qual avaliação gravada deixa a pessoa num bom momento para o convite de avaliar o app na loja, quando
 * ele abre e o que cada resposta guarda.
 */
class ConviteAoFecharTest {

    // A hora do convite -------------------------------------------------------------------------

    @Test fun `nota com folga ou perto da minima e hora boa`() {
        assertTrue(horaDeConvidarParaAvaliar(avaliacao(nota = 9.5), SIMPLES))
        assertTrue(horaDeConvidarParaAvaliar(avaliacao(nota = 7.0), SIMPLES))
    }

    @Test fun `nota abaixo da minima espera a proxima`() {
        assertFalse(horaDeConvidarParaAvaliar(avaliacao(nota = 6.9), SIMPLES))
        assertFalse(horaDeConvidarParaAvaliar(avaliacao(nota = 0.0), SIMPLES))
    }

    @Test fun `agendada nao tem nota, entao nao e hora`() {
        assertFalse(horaDeConvidarParaAvaliar(avaliacao(nota = null), SIMPLES))
    }

    @Test fun `a final nunca e hora, porque a tela ja pergunta se a disciplina acabou`() {
        assertFalse(horaDeConvidarParaAvaliar(avaliacao(nota = 10.0, tipo = TipoAvaliacao.FINAL), SIMPLES))
    }

    @Test fun `a recuperacao vale pela propria nota`() {
        assertTrue(horaDeConvidarParaAvaliar(avaliacao(nota = 8.0, tipo = TipoAvaliacao.RECUPERACAO), SIMPLES))
        assertFalse(horaDeConvidarParaAvaliar(avaliacao(nota = 4.0, tipo = TipoAvaliacao.RECUPERACAO), SIMPLES))
    }

    @Test fun `a nota e comparada na escala de 10`() {
        assertTrue(horaDeConvidarParaAvaliar(avaliacao(nota = 4.0, notaMaxima = 5.0), SIMPLES))
        assertFalse(horaDeConvidarParaAvaliar(avaliacao(nota = 3.0, notaMaxima = 5.0), SIMPLES))
    }

    @Test fun `na soma, uma nota normal e so uma parte do total e nao segura o convite`() {
        assertTrue(horaDeConvidarParaAvaliar(avaliacao(nota = 1.0, notaMaxima = 3.0), SOMA))
    }

    // O convite ao fechar o formulário ----------------------------------------------------------

    @Test fun `nota boa e formulario fechado, o convite abre`() = cenario {
        convite.gravando(avaliacao(nota = 9.0), SIMPLES, gravada())
        convite.formularioFechou()
        esperar()

        assertTrue(convite.aberto.value)
    }

    @Test fun `com o formulario aberto, como no Outra, ainda nao`() = cenario {
        convite.gravando(avaliacao(nota = 9.0), SIMPLES, gravada())
        esperar()

        assertFalse(convite.aberto.value)
    }

    @Test fun `vale a ultima avaliacao gravada antes de fechar`() = cenario {
        convite.gravando(avaliacao(nota = 9.0), SIMPLES, gravada())
        convite.gravando(avaliacao(nota = 3.0), SIMPLES, gravada())
        convite.formularioFechou()
        esperar()

        assertFalse(convite.aberto.value)
    }

    @Test fun `sem a regra, com a tela ainda carregando, nao convida`() = cenario {
        convite.gravando(avaliacao(nota = 9.0), regra = null, gravada())
        convite.formularioFechou()
        esperar()

        assertFalse(convite.aberto.value)
    }

    @Test fun `com 4 notas ainda nao convida`() = cenario(notas = 4) {
        convite.gravando(avaliacao(nota = 9.0), SIMPLES, gravada())
        convite.formularioFechou()
        esperar()

        assertFalse(convite.aberto.value)
    }

    @Test fun `espera a gravacao, e a nota recem-lancada entra na conta`() = cenario(notas = 4) {
        val gravacao = Job()
        convite.gravando(avaliacao(nota = 9.0), SIMPLES, gravacao)
        convite.formularioFechou()
        yield() // o convite já está esperando a gravação

        notas.quantas = 5
        gravacao.complete()
        esperar()

        assertTrue(convite.aberto.value)
    }

    @Test fun `agora nao fecha e guarda uma recusa, uma vez so`() = cenario {
        abrir()

        convite.agoraNao()
        convite.agoraNao() // o voltar e o toque fora, juntos
        esperar()

        assertFalse(convite.aberto.value)
        assertEquals(1, respostas.guardadas.recusas)
    }

    @Test fun `fechar o formulario de novo sem gravar nada nao traz o convite de volta`() = cenario {
        abrir()
        convite.agoraNao()

        convite.formularioFechou()
        esperar()

        assertFalse(convite.aberto.value)
    }

    @Test fun `avaliar fecha, e o convite nao volta nem com outra nota boa`() = cenario {
        abrir()

        convite.avaliar()
        esperar()

        assertFalse(convite.aberto.value)
        assertTrue(respostas.guardadas.aceitou)

        convite.gravando(avaliacao(nota = 10.0), SIMPLES, gravada())
        convite.formularioFechou()
        esperar()

        assertFalse(convite.aberto.value)
    }

    @Test fun `com o convite fechado, os botoes nao guardam nada`() = cenario {
        convite.avaliar()
        convite.agoraNao()
        esperar()

        assertEquals(RespostasNaMemoria().guardadas, respostas.guardadas)
    }

    /** O convite num escopo próprio, sem a espera da tela, com as notas e as respostas na memória. */
    private class Cenario(
        val convite: ConviteAoFechar,
        val notas: NotasLancadas,
        val respostas: RespostasNaMemoria,
        private val trabalho: Job,
    ) {
        /** Deixa terminar tudo o que o convite lançou. */
        suspend fun esperar() = trabalho.children.forEach { it.join() }

        /** Uma nota boa lançada e o formulário fechado: o convite na tela. */
        suspend fun abrir() {
            convite.gravando(avaliacao(nota = 9.0), SIMPLES, gravada())
            convite.formularioFechou()
            esperar()
            assertTrue(convite.aberto.value)
        }
    }

    private fun cenario(notas: Int = 5, bloco: suspend Cenario.() -> Unit) = runBlocking {
        val trabalho = Job()
        val lancadas = NotasLancadas(notas)
        val respostas = RespostasNaMemoria()
        val convite = ConviteAoFechar(
            scope = CoroutineScope(coroutineContext + trabalho),
            convite = ConviteParaAvaliar(lancadas, respostas),
            espera = 0,
        )
        Cenario(convite, lancadas, respostas, trabalho).bloco()
        trabalho.cancel()
    }

    private companion object {
        val SIMPLES = RegraAvaliacaoDomain(
            anoLetivoId = 1,
            disciplinaId = null,
            mediaMinima = 7.0,
            mediaRecuperacao = 5.0,
            frequenciaMinima = 75.0,
            tipoMedia = TipoMedia.SIMPLES,
        )
        val SOMA = SIMPLES.copy(tipoMedia = TipoMedia.SOMA)

        /** Uma gravação que já terminou. */
        fun gravada(): Job = Job().apply { complete() }

        fun avaliacao(nota: Double?, notaMaxima: Double = 10.0, tipo: TipoAvaliacao = TipoAvaliacao.NORMAL) =
            AvaliacaoDomain(
                disciplinaId = 1,
                periodoId = 1,
                nome = "Prova",
                nota = nota,
                notaMaxima = notaMaxima,
                peso = 1.0,
                tipo = tipo,
                data = null,
                criadoEm = Instant.fromEpochMilliseconds(0),
            )
    }
}
