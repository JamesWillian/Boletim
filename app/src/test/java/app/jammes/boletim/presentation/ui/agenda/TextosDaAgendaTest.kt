package app.jammes.boletim.presentation.ui.agenda

import app.jammes.boletim.domain.model.ExemplosDaAgenda.HOJE
import app.jammes.boletim.domain.model.ExemplosDaAgenda.MATEMATICA
import app.jammes.boletim.domain.model.ExemplosDaAgenda.PERIODOS
import app.jammes.boletim.domain.model.ExemplosDaAgenda.PORTUGUES
import app.jammes.boletim.domain.model.ExemplosDaAgenda.atividade
import app.jammes.boletim.domain.model.ExemplosDaAgenda.avaliacao
import app.jammes.boletim.domain.model.ExemplosDaAgenda.itemDeAtividade
import app.jammes.boletim.domain.model.ExemplosDaAgenda.itemDeAvaliacao
import app.jammes.boletim.domain.model.SituacaoNaAgenda
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.TipoPeriodo
import app.jammes.boletim.domain.model.diasDoMes
import app.jammes.boletim.domain.model.semanaDe
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Os textos da agenda: os títulos, os subtítulos com os períodos e o que o leitor de tela fala. */
class TextosDaAgendaTest {

    // Os títulos ---------------------------------------------------------------------------------

    @Test fun `o mes vai por extenso, com o ano`() {
        assertEquals("Dezembro 2026", tituloDoMes(YearMonth.of(2026, 12)))
        assertEquals("Março 2027", tituloDoMes(YearMonth.of(2027, 3)))
    }

    @Test fun `o dia vai com o dia da semana e o mes por extenso`() {
        assertEquals("Quinta, 3 de dezembro", tituloDoDia(LocalDate.of(2026, 12, 3)))
        assertEquals("Domingo, 1 de fevereiro", tituloDoDia(LocalDate.of(2026, 2, 1)))
    }

    @Test fun `a semana dentro de um mes mostra o mes uma vez so`() {
        assertEquals("1 – 7 nov", tituloDaSemana(semanaDe(LocalDate.of(2026, 11, 4))))
    }

    @Test fun `a semana que vira o mes mostra os dois`() {
        assertEquals("29 nov – 5 dez", tituloDaSemana(semanaDe(HOJE)))
    }

    @Test fun `a semana que vira o ano mostra os dois anos`() {
        assertEquals("27 dez 2026 – 2 jan 2027", tituloDaSemana(semanaDe(LocalDate.of(2026, 12, 31))))
    }

    @Test fun `o dia da semana curto e o do resto do app`() {
        assertEquals("qua", diaDaSemanaCurto(HOJE))
        assertEquals("dom", diaDaSemanaCurto(LocalDate.of(2026, 11, 29)))
    }

    // O período embaixo do título ------------------------------------------------------------------

    @Test fun `o periodo e o do dia escolhido`() {
        assertEquals("4º Bimestre", periodoDoIntervalo(HOJE, listOf(HOJE), PERIODOS, TipoPeriodo.BIMESTRE))
    }

    @Test fun `no mes com dois periodos, vale o do dia escolhido`() {
        val julho = diasDoMes(YearMonth.of(2026, 7))

        assertEquals("2º Bimestre", periodoDoIntervalo(LocalDate.of(2026, 7, 6), julho, PERIODOS, TipoPeriodo.BIMESTRE))
        assertEquals("3º Bimestre", periodoDoIntervalo(LocalDate.of(2026, 7, 29), julho, PERIODOS, TipoPeriodo.BIMESTRE))
    }

    @Test fun `num dia sem aula, o periodo vem do primeiro dia do intervalo que tem`() {
        // Domingo, 26 de julho, ainda é férias; o 3º bimestre começa na terça, 28
        val domingo = LocalDate.of(2026, 7, 26)
        // Natal: depois do fim do 4º, que vai até o dia 18
        val natal = LocalDate.of(2026, 12, 25)

        assertEquals("3º Bimestre", periodoDoIntervalo(domingo, semanaDe(domingo), PERIODOS, TipoPeriodo.BIMESTRE))
        assertEquals("4º Bimestre", periodoDoIntervalo(natal, diasDoMes(YearMonth.of(2026, 12)), PERIODOS, TipoPeriodo.BIMESTRE))
    }

    @Test fun `sem nenhum dia com aula no intervalo, sem aula`() {
        val ferias = LocalDate.of(2026, 7, 20)

        assertEquals("Sem aula", periodoDoIntervalo(ferias, listOf(ferias), PERIODOS, TipoPeriodo.BIMESTRE))
        assertEquals("Sem aula", periodoDoIntervalo(ferias, semanaDe(ferias), PERIODOS, TipoPeriodo.BIMESTRE))
        assertEquals(
            "Sem aula",
            periodoDoIntervalo(LocalDate.of(2026, 1, 10), diasDoMes(YearMonth.of(2026, 1)), PERIODOS, TipoPeriodo.BIMESTRE),
        )
    }

    @Test fun `na unidade, o periodo e a unidade`() {
        assertEquals("4ª Unidade", periodoDoIntervalo(HOJE, listOf(HOJE), PERIODOS, TipoPeriodo.UNIDADE))
    }

    // Os itens -----------------------------------------------------------------------------------

    @Test fun `o detalhe do item diz a materia e o que ele e`() {
        val dia = LocalDate.of(2026, 12, 3)
        val normal = itemDeAvaliacao(avaliacao(1, MATEMATICA, dia), MATEMATICA)
        val recuperacao = itemDeAvaliacao(avaliacao(2, MATEMATICA, dia, tipo = TipoAvaliacao.RECUPERACAO), MATEMATICA)
        val licao = itemDeAtividade(atividade(1, PORTUGUES, dia), PORTUGUES)

        assertEquals("Matemática", detalheDoItem(normal))
        assertEquals("Matemática · Recuperação", detalheDoItem(recuperacao))
        assertEquals("Português · Atividade", detalheDoItem(licao))
    }

    @Test fun `o resumo da semana conta as agendadas, as sem nota e as atividades feitas`() {
        val itens = listOf(
            itemDeAvaliacao(avaliacao(1, MATEMATICA, LocalDate.of(2026, 12, 3)), MATEMATICA), // agendada
            itemDeAvaliacao(avaliacao(2, MATEMATICA, LocalDate.of(2026, 12, 4)), MATEMATICA), // agendada
            itemDeAvaliacao(avaliacao(3, MATEMATICA, LocalDate.of(2026, 11, 30)), MATEMATICA), // sem nota
            itemDeAvaliacao(avaliacao(4, MATEMATICA, LocalDate.of(2026, 12, 1), nota = 8.0), MATEMATICA), // com nota
            itemDeAtividade(atividade(1, PORTUGUES, LocalDate.of(2026, 12, 1), feita = true), PORTUGUES),
            itemDeAtividade(atividade(2, PORTUGUES, LocalDate.of(2026, 12, 3)), PORTUGUES),
        )

        assertEquals(
            listOf(
                SituacaoNaAgenda.AGENDADA to "2 agendadas",
                SituacaoNaAgenda.SEM_NOTA to "1 sem nota",
                SituacaoNaAgenda.FEITA to "1 de 2 atividades",
            ),
            resumoDaSemana(itens, HOJE),
        )
    }

    @Test fun `uma atividade so fica no singular, e a semana sem nada nao tem resumo`() {
        val uma = listOf(itemDeAtividade(atividade(1, PORTUGUES, LocalDate.of(2026, 12, 3)), PORTUGUES))

        assertEquals(listOf(SituacaoNaAgenda.FEITA to "0 de 1 atividade"), resumoDaSemana(uma, HOJE))
        assertEquals(emptyList<Pair<SituacaoNaAgenda, String>>(), resumoDaSemana(emptyList(), HOJE))
    }

    @Test fun `o leitor de tela ouve o dia, se e hoje e o que tem nele`() {
        val itens = listOf(
            itemDeAvaliacao(avaliacao(1, MATEMATICA, HOJE), MATEMATICA),
            itemDeAvaliacao(avaliacao(2, MATEMATICA, HOJE), MATEMATICA),
            itemDeAtividade(atividade(1, PORTUGUES, HOJE), PORTUGUES),
        )

        assertEquals("Quarta, 2 de dezembro, hoje, 2 avaliações e 1 atividade", descricaoDoDia(HOJE, HOJE, itens, semAula = false))
        assertEquals(
            "Sexta, 25 de dezembro, sem aula, nada marcado",
            descricaoDoDia(LocalDate.of(2026, 12, 25), HOJE, emptyList(), semAula = true),
        )
    }
}
