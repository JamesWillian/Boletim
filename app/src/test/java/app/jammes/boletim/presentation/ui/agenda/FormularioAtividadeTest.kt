package app.jammes.boletim.presentation.ui.agenda

import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.ExemplosDaAgenda.PERIODOS
import app.jammes.boletim.presentation.ui.agenda.FormularioAtividade.Acao
import app.jammes.boletim.presentation.ui.agenda.FormularioAtividade.Problema
import app.jammes.boletim.presentation.ui.components.DiasDoCalendario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import kotlin.time.Instant

/** O formulário de atividade: o que impede de gravar, o que vai gravado e o que o botão diz. */
class FormularioAtividadeTest {

    @Test fun `sem nome a atividade nao grava`() {
        val vazio = FormularioAtividade.de(NOVA)
        val soEspacos = vazio.copy(nome = "   ")

        assertEquals(Problema.SEM_NOME, vazio.problema())
        assertNull(vazio.paraGravar(NOVA))
        assertNull(soEspacos.paraGravar(NOVA))
    }

    @Test fun `grava o nome e a descricao sem os espacos das pontas`() {
        val formulario = FormularioAtividade.de(NOVA).copy(nome = "  Ler o capítulo 5 ", descricao = " Páginas 80 a 95\n")

        val gravada = formulario.paraGravar(NOVA)!!

        assertEquals("Ler o capítulo 5", gravada.nome)
        assertEquals("Páginas 80 a 95", gravada.descricao)
    }

    @Test fun `descricao so com espacos grava sem descricao`() {
        val formulario = FormularioAtividade.de(NOVA).copy(nome = "Lista 3", descricao = "  \n ")

        assertNull(formulario.paraGravar(NOVA)!!.descricao)
    }

    @Test fun `a data e o feita vao para a atividade, com o id e a materia da original`() {
        val gravada = NOVA.copy(id = 7, nome = "Lista 3")
        val formulario = FormularioAtividade.de(gravada).copy(data = LocalDate.of(2026, 12, 4), feita = true)

        assertEquals(gravada.copy(data = LocalDate.of(2026, 12, 4), concluida = true), formulario.paraGravar(gravada))
    }

    @Test fun `a nova agenda, e a gravada salva`() {
        val gravada = NOVA.copy(id = 7, nome = "Lista 3")

        assertEquals(Acao.AGENDAR, FormularioAtividade.de(NOVA).acao(NOVA))
        assertEquals(Acao.SALVAR, FormularioAtividade.de(gravada).acao(gravada))
    }

    @Test fun `o formulario abre com o que esta gravado`() {
        val gravada = NOVA.copy(id = 7, nome = "Lista 3", descricao = "Exercícios 1 a 10", concluida = true)

        assertEquals(FormularioAtividade("Lista 3", "Exercícios 1 a 10", NOVA.data, feita = true), FormularioAtividade.de(gravada))
        assertEquals("", FormularioAtividade.de(NOVA).descricao)
    }

    @Test fun `a atividade pode ir do comeco do ano letivo ate o fim do ano no calendario`() {
        assertEquals(DiasDoCalendario(LocalDate.of(2026, 2, 4), LocalDate.of(2026, 12, 31)), diasDasAtividades(PERIODOS))
        assertEquals(DiasDoCalendario(null, null), diasDasAtividades(emptyList()))
    }

    private companion object {
        val NOVA = AtividadeDomain(
            disciplinaId = 1,
            nome = "",
            data = LocalDate.of(2026, 12, 3),
            criadoEm = Instant.fromEpochMilliseconds(0),
        )
    }
}
