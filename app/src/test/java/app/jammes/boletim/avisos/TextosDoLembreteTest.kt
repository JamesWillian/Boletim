package app.jammes.boletim.avisos

import app.jammes.boletim.domain.model.AulaDoLembrete
import app.jammes.boletim.domain.model.LembreteDasAulas
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Os textos do lembrete das aulas na barra do celular. */
class TextosDoLembreteTest {

    @Test fun `na vespera, as aulas de amanha, e no proprio dia, as de hoje`() {
        assertEquals("Aulas de amanhã", tituloDoLembrete(lembrete(amanha = true)))
        assertEquals("Aulas de hoje", tituloDoLembrete(lembrete(amanha = false)))
    }

    @Test fun `fechado, as materias do dia, na ordem e sem repetir`() {
        val lembrete = lembrete(
            aula("Matemática", 7, 0, quantas = 2),
            aula("Português", 8, 40),
            aula("Matemática", 9, 50),
            aula("História", 10, 40),
        )

        assertEquals("Matemática, Português e História", textoDoLembrete(lembrete))
    }

    @Test fun `com uma materia so, ela sozinha`() {
        assertEquals("Educação Física", textoDoLembrete(lembrete(aula("Educação Física", 13, 0, quantas = 2))))
    }

    @Test fun `aberto, uma aula por linha, e a dupla diz quantas sao`() {
        val lembrete = lembrete(aula("Matemática", 7, 0, quantas = 2), aula("Português", 8, 40))

        assertEquals(listOf("7h00 Matemática (2 aulas)", "8h40 Português"), linhasDoLembrete(lembrete))
    }

    private fun lembrete(vararg aulas: AulaDoLembrete, amanha: Boolean = true) = LembreteDasAulas(
        alunoId = 1,
        anoLetivoId = 1,
        nome = null,
        dia = LocalDate.of(2026, 11, 30),
        amanha = amanha,
        aulas = aulas.toList().ifEmpty { listOf(aula("Matemática", 7, 0)) },
    )

    private fun aula(disciplina: String, hora: Int, minuto: Int, quantas: Int = 1): AulaDoLembrete {
        val inicio = LocalTime.of(hora, minuto)
        return AulaDoLembrete(disciplina, inicio, inicio.plusMinutes(50L * quantas), quantas)
    }
}
