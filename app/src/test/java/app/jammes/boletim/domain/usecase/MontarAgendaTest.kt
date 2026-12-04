package app.jammes.boletim.domain.usecase

import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.ExemplosDaAgenda.MATEMATICA
import app.jammes.boletim.domain.model.ExemplosDaAgenda.PERIODOS
import app.jammes.boletim.domain.model.ExemplosDaAgenda.PORTUGUES
import app.jammes.boletim.domain.model.ExemplosDaAgenda.REGRA
import app.jammes.boletim.domain.model.ExemplosDaAgenda.atividade
import app.jammes.boletim.domain.model.ExemplosDaAgenda.avaliacao
import app.jammes.boletim.domain.model.ExemplosDaAgenda.disciplina
import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.TipoPeriodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import kotlin.time.Instant

/** O que a agenda junta: os itens em ordem, a média de cada avaliação e as novas de um dia. */
class MontarAgendaTest {

    @Test fun `os itens vem por dia, e no mesmo dia as avaliacoes antes das atividades, na ordem das abas`() {
        val dia3 = LocalDate.of(2026, 12, 3)
        val dia4 = LocalDate.of(2026, 12, 4)

        val agenda = montar(
            avaliacoes = listOf(avaliacao(1, PORTUGUES, dia4), avaliacao(2, MATEMATICA, dia3)),
            atividades = listOf(atividade(1, MATEMATICA, dia3), atividade(2, PORTUGUES, dia3)),
        )

        assertEquals(
            listOf("avaliação 2", "atividade 2", "atividade 1", "avaliação 1"),
            agenda.itens.map(::nomeDoItem),
        )
    }

    @Test fun `avaliacao sem data fica fora dos itens, mas continua nas avaliacoes do ano`() {
        val semData = avaliacao(1, MATEMATICA, data = null)

        val agenda = montar(avaliacoes = listOf(semData))

        assertEquals(emptyList<ItemDaAgenda>(), agenda.itens)
        assertEquals(listOf(semData), agenda.avaliacoes)
    }

    @Test fun `o que e de uma disciplina que nao esta no ano fica de fora`() {
        val outra = disciplina(9, "Robótica")

        val agenda = montar(
            avaliacoes = listOf(avaliacao(1, outra, LocalDate.of(2026, 12, 3))),
            atividades = listOf(atividade(1, outra, LocalDate.of(2026, 12, 3))),
        )

        assertEquals(emptyList<ItemDaAgenda>(), agenda.itens)
    }

    @Test fun `a media da avaliacao e a do periodo dela, com a recuperacao quando e maior`() {
        val agendada = avaliacao(4, MATEMATICA, LocalDate.of(2026, 12, 10))
        val avaliacoes = listOf(
            avaliacao(1, MATEMATICA, LocalDate.of(2026, 10, 5), nota = 6.0),
            avaliacao(2, MATEMATICA, LocalDate.of(2026, 11, 5), nota = 7.0),
            avaliacao(3, MATEMATICA, LocalDate.of(2026, 11, 20), nota = 8.0, tipo = TipoAvaliacao.RECUPERACAO),
            agendada,
            // No 3º bimestre, ainda sem nota nenhuma
            avaliacao(5, MATEMATICA, LocalDate.of(2026, 9, 10), periodoId = 3),
        )

        val itens = montar(avaliacoes = avaliacoes).itens.filterIsInstance<ItemDaAgenda.Avaliacao>()

        // A regular é 6,5; a recuperação, 8, é maior e toma o lugar
        assertEquals(8.0, itens.first { it.avaliacao == agendada }.media!!, 0.0)
        assertEquals(PERIODOS[3], itens.first { it.avaliacao == agendada }.periodo)
        assertNull(itens.first { it.avaliacao.id == 5L }.media)
    }

    @Test fun `a final fica sem periodo e com a media do ano`() {
        val final = avaliacao(3, MATEMATICA, LocalDate.of(2026, 12, 15), periodoId = null, tipo = TipoAvaliacao.FINAL)
        val avaliacoes = listOf(
            avaliacao(1, MATEMATICA, LocalDate.of(2026, 9, 10), nota = 6.0, periodoId = 3),
            avaliacao(2, MATEMATICA, LocalDate.of(2026, 11, 10), nota = 8.0),
            final,
        )

        val item = montar(avaliacoes = avaliacoes).itens
            .filterIsInstance<ItemDaAgenda.Avaliacao>()
            .first { it.avaliacao == final }

        // A média das médias dos períodos: 6 e 8
        assertNull(item.periodo)
        assertEquals(7.0, item.media!!, 0.0)
    }

    @Test fun `avaliacao antiga sem periodo fica no periodo da data`() {
        val antiga = avaliacao(1, MATEMATICA, LocalDate.of(2026, 3, 10), nota = 9.0, periodoId = null)

        val item = montar(avaliacoes = listOf(antiga)).itens.single() as ItemDaAgenda.Avaliacao

        assertEquals(PERIODOS[0], item.periodo)
    }

    // As novas -----------------------------------------------------------------------------------

    @Test fun `a avaliacao nova fica no dia escolhido, no periodo dele, valendo 10 e com peso 1`() {
        val nova = avaliacaoNoDia(MATEMATICA.id, LocalDate.of(2026, 12, 3), PERIODOS, AGORA)

        assertEquals(
            AvaliacaoDomain(
                disciplinaId = MATEMATICA.id, periodoId = 4, nome = "", nota = null, notaMaxima = 10.0, peso = 1.0,
                data = LocalDate.of(2026, 12, 3), criadoEm = AGORA,
            ),
            nova,
        )
    }

    @Test fun `num dia sem aula, a avaliacao nova vai para o dia com aula mais perto`() {
        val nasFeriasDoFim = avaliacaoNoDia(MATEMATICA.id, LocalDate.of(2026, 12, 25), PERIODOS, AGORA)
        val antesDoAno = avaliacaoNoDia(MATEMATICA.id, LocalDate.of(2026, 1, 10), PERIODOS, AGORA)

        assertEquals(LocalDate.of(2026, 12, 18), nasFeriasDoFim.data)
        assertEquals(4L, nasFeriasDoFim.periodoId)
        assertEquals(LocalDate.of(2026, 2, 4), antesDoAno.data)
        assertEquals(1L, antesDoAno.periodoId)
    }

    @Test fun `sem periodos, a avaliacao nova fica no dia escolhido e sem periodo`() {
        val nova = avaliacaoNoDia(MATEMATICA.id, LocalDate.of(2026, 12, 25), emptyList(), AGORA)

        assertEquals(LocalDate.of(2026, 12, 25), nova.data)
        assertNull(nova.periodoId)
    }

    @Test fun `a atividade nova fica no dia escolhido, por fazer`() {
        assertEquals(
            AtividadeDomain(disciplinaId = PORTUGUES.id, nome = "", data = LocalDate.of(2026, 12, 25), criadoEm = AGORA),
            atividadeNoDia(PORTUGUES.id, LocalDate.of(2026, 12, 25), AGORA),
        )
    }

    // Peças --------------------------------------------------------------------------------------

    private fun montar(
        avaliacoes: List<AvaliacaoDomain> = emptyList(),
        atividades: List<AtividadeDomain> = emptyList(),
    ) = montarAgenda(
        disciplinas = listOf(PORTUGUES, MATEMATICA),
        avaliacoes = avaliacoes,
        atividades = atividades,
        regras = listOf(REGRA),
        periodos = PERIODOS,
        tipoPeriodo = TipoPeriodo.BIMESTRE,
    )

    private fun nomeDoItem(item: ItemDaAgenda): String = when (item) {
        is ItemDaAgenda.Avaliacao -> "avaliação ${item.avaliacao.id}"
        is ItemDaAgenda.Atividade -> "atividade ${item.atividade.id}"
    }

    private companion object {
        val AGORA: Instant = Instant.parse("2026-12-02T12:00:00Z")
    }
}
