package app.jammes.boletim.domain.model

import app.jammes.boletim.domain.model.ExemplosDaAgenda.HOJE
import app.jammes.boletim.domain.model.ExemplosDaAgenda.MATEMATICA
import app.jammes.boletim.domain.model.ExemplosDaAgenda.PERIODOS
import app.jammes.boletim.domain.model.ExemplosDaAgenda.PORTUGUES
import app.jammes.boletim.domain.model.ExemplosDaAgenda.atividade
import app.jammes.boletim.domain.model.ExemplosDaAgenda.avaliacao
import app.jammes.boletim.domain.model.ExemplosDaAgenda.disciplina
import app.jammes.boletim.domain.model.ExemplosDaAgenda.itemDeAtividade
import app.jammes.boletim.domain.model.ExemplosDaAgenda.itemDeAvaliacao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** O calendário da agenda e a situação de cada item. */
class AgendaTest {

    // A semana e o mês ---------------------------------------------------------------------------

    @Test fun `a semana vai de domingo a sabado`() {
        val semana = semanaDe(LocalDate.of(2026, 12, 2)) // uma quarta

        assertEquals(7, semana.size)
        assertEquals(LocalDate.of(2026, 11, 29), semana.first())
        assertEquals(LocalDate.of(2026, 12, 5), semana.last())
    }

    @Test fun `o domingo abre a propria semana, e o sabado fecha`() {
        assertEquals(LocalDate.of(2026, 2, 1), semanaDe(LocalDate.of(2026, 2, 1)).first())
        assertEquals(LocalDate.of(2026, 12, 5), semanaDe(LocalDate.of(2026, 12, 5)).last())
    }

    @Test fun `a grade do mes tem semanas inteiras, de quatro a seis`() {
        // Fevereiro de 2026 começa num domingo e tem 28 dias: quatro semanas certas
        assertEquals(28, gradeDoMes(YearMonth.of(2026, 2)).size)

        // Dezembro começa numa terça: a grade vai de 29 de novembro a 2 de janeiro
        val dezembro = gradeDoMes(YearMonth.of(2026, 12))
        assertEquals(35, dezembro.size)
        assertEquals(LocalDate.of(2026, 11, 29), dezembro.first())
        assertEquals(LocalDate.of(2027, 1, 2), dezembro.last())

        // Agosto começa num sábado e tem 31 dias: seis semanas
        assertEquals(42, gradeDoMes(YearMonth.of(2026, 8)).size)
    }

    // Os dias sem aula e a semana do período -----------------------------------------------------

    @Test fun `sem aula e o dia fora de todos os periodos`() {
        assertTrue(PERIODOS.semAula(LocalDate.of(2026, 7, 20))) // as férias de julho
        assertTrue(PERIODOS.semAula(LocalDate.of(2026, 12, 21))) // depois do 4º bimestre
        assertFalse(PERIODOS.semAula(LocalDate.of(2026, 12, 18))) // o último dia conta
        assertFalse(PERIODOS.semAula(LocalDate.of(2026, 12, 6))) // o fim de semana dentro do período também
    }

    @Test fun `sem nenhum periodo nao da para saber, e todo dia conta como tendo aula`() {
        assertFalse(emptyList<PeriodoDomain>().semAula(LocalDate.of(2026, 7, 20)))
    }

    @Test fun `o periodo com aula e o que contem o dia, e nas ferias nenhum`() {
        assertEquals(PERIODOS[3], PERIODOS.periodoComAulaEm(HOJE))
        assertNull(PERIODOS.periodoComAulaEm(LocalDate.of(2026, 7, 20)))
    }

    @Test fun `os dias do mes vao do 1 ao ultimo`() {
        val fevereiro = diasDoMes(YearMonth.of(2026, 2))

        assertEquals(28, fevereiro.size)
        assertEquals(LocalDate.of(2026, 2, 1), fevereiro.first())
        assertEquals(LocalDate.of(2026, 2, 28), fevereiro.last())
    }

    // A situação ---------------------------------------------------------------------------------

    @Test fun `a avaliacao sem nota fica agendada de hoje em diante, e depois fica sem nota`() {
        assertEquals(SituacaoNaAgenda.AGENDADA, itemDeAvaliacao(avaliacao(1, MATEMATICA, HOJE), MATEMATICA).situacao(HOJE))
        assertEquals(SituacaoNaAgenda.AGENDADA, itemDeAvaliacao(avaliacao(2, MATEMATICA, HOJE.plusDays(1)), MATEMATICA).situacao(HOJE))
        assertEquals(SituacaoNaAgenda.SEM_NOTA, itemDeAvaliacao(avaliacao(3, MATEMATICA, HOJE.minusDays(1)), MATEMATICA).situacao(HOJE))
    }

    @Test fun `a avaliacao com nota fica com nota, em qualquer dia`() {
        val item = itemDeAvaliacao(avaliacao(1, MATEMATICA, HOJE.minusDays(5), nota = 8.5), MATEMATICA)

        assertEquals(SituacaoNaAgenda.COM_NOTA, item.situacao(HOJE))
    }

    @Test fun `a atividade fica a fazer, atrasada quando o dia passou, ou feita`() {
        assertEquals(SituacaoNaAgenda.A_FAZER, itemDeAtividade(atividade(1, PORTUGUES, HOJE), PORTUGUES).situacao(HOJE))
        assertEquals(SituacaoNaAgenda.ATRASADA, itemDeAtividade(atividade(2, PORTUGUES, HOJE.minusDays(1)), PORTUGUES).situacao(HOJE))
        assertEquals(
            SituacaoNaAgenda.FEITA,
            itemDeAtividade(atividade(3, PORTUGUES, HOJE.minusDays(1), feita = true), PORTUGUES).situacao(HOJE),
        )
    }

    // O filtro e os próximos ---------------------------------------------------------------------

    @Test fun `o filtro deixa so a materia da aba, e sem filtro ficam todas`() {
        val itens = listOf(
            itemDeAvaliacao(avaliacao(1, MATEMATICA, HOJE), MATEMATICA),
            itemDeAtividade(atividade(1, PORTUGUES, HOJE), PORTUGUES),
        )

        assertEquals(listOf(itens[0]), itens.daDisciplina(MATEMATICA.id))
        assertEquals(itens, itens.daDisciplina(null))
    }

    @Test fun `os proximos dias vem inteiros, sem o proprio dia`() {
        val itens = listOf(
            itemDeAvaliacao(avaliacao(1, MATEMATICA, HOJE), MATEMATICA),
            itemDeAvaliacao(avaliacao(2, MATEMATICA, HOJE.plusDays(1)), MATEMATICA),
            itemDeAtividade(atividade(1, PORTUGUES, HOJE.plusDays(1)), PORTUGUES),
            itemDeAtividade(atividade(2, PORTUGUES, HOJE.plusDays(4)), PORTUGUES),
            itemDeAvaliacao(avaliacao(3, MATEMATICA, HOJE.plusDays(6)), MATEMATICA),
        )

        // Os dois dias seguintes com alguma coisa: amanhã, com os dois itens, e daqui a 4 dias
        assertEquals(itens.subList(1, 4), itens.dosProximosDias(HOJE, quantos = 2))
    }

    @Test fun `as disciplinas abertas sao as que nao foram finalizadas`() {
        val finalizada = disciplina(3, "Arte", ativa = false)
        val agenda = Agenda(
            disciplinas = listOf(PORTUGUES, finalizada, MATEMATICA),
            periodos = PERIODOS,
            tipoPeriodo = TipoPeriodo.BIMESTRE,
            itens = emptyList(),
            regras = emptyList(),
            avaliacoes = emptyList(),
        )

        assertEquals(listOf(PORTUGUES, MATEMATICA), agenda.disciplinasAbertas)
    }
}
