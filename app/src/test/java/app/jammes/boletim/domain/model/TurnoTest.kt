package app.jammes.boletim.domain.model

import app.jammes.boletim.domain.model.ExemplosDaGrade.GRADE
import app.jammes.boletim.domain.model.ExemplosDaGrade.materia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.LocalTime

/** Os horários do turno: as linhas que ele monta, o turno que uma grade já tem e a troca de turno. */
class TurnoTest {

    @Test fun `a manha monta a grade do rascunho`() {
        val linhas = turnoPadrao(TipoDeTurno.MANHA).horarios()

        assertEquals(GRADE.horarios.map { Triple(it.inicio, it.fim, it.tipo) }, linhas.map { Triple(it.inicio, it.fim, it.tipo) })
    }

    @Test fun `a noite tem aulas mais curtas e o intervalo depois da 2ª`() {
        val noite = turnoPadrao(TipoDeTurno.NOITE)

        val linhas = noite.horarios()

        assertEquals(
            listOf("19:00-19:45 AULA", "19:45-20:30 AULA", "20:30-20:50 INTERVALO", "20:50-21:35 AULA", "21:35-22:20 AULA"),
            linhas.map { "${it.inicio}-${it.fim} ${it.tipo}" },
        )
        assertEquals(LocalTime.of(22, 20), noite.saida())
    }

    @Test fun `o integral tem o almoco no meio`() {
        val linhas = turnoPadrao(TipoDeTurno.INTEGRAL).horarios()

        assertEquals(9, linhas.count { it.tipo == TipoDoHorario.AULA })
        val almoco = linhas.single { it.tipo == TipoDoHorario.ALMOCO }
        assertEquals(LocalTime.of(11, 30), almoco.inicio)
        assertEquals(LocalTime.of(12, 50), almoco.fim)
    }

    @Test fun `sem pausa, ou com a pausa depois da ultima, nao tem pausa`() {
        val semPausa = turnoPadrao(TipoDeTurno.MANHA).copy(pausaDepoisDa = 0)
        val pausaNoFim = turnoPadrao(TipoDeTurno.MANHA).copy(pausaDepoisDa = 6)

        assertTrue(semPausa.horarios().all { it.tipo == TipoDoHorario.AULA })
        assertTrue(pausaNoFim.horarios().all { it.tipo == TipoDoHorario.AULA })
        assertEquals(LocalTime.of(12, 0), semPausa.saida())
    }

    @Test fun `um dia que passa da meia-noite nao tem saida`() {
        val tarde = turnoPadrao(TipoDeTurno.NOITE).copy(entrada = LocalTime.of(22, 0))

        assertNull(tarde.saida())
    }

    @Test fun `a grade diz o turno que tem`() {
        assertEquals(turnoPadrao(TipoDeTurno.MANHA), GRADE.turno())
        assertEquals(turnoPadrao(TipoDeTurno.NOITE), GradeHoraria(turnoPadrao(TipoDeTurno.NOITE).horarios()).turno())
        assertEquals(turnoPadrao(TipoDeTurno.INTEGRAL), GradeHoraria(turnoPadrao(TipoDeTurno.INTEGRAL).horarios()).turno())
        assertNull(GradeHoraria().turno())
    }

    @Test fun `trocar o turno mantem as materias de cada aula`() {
        val tarde = turnoPadrao(TipoDeTurno.TARDE).copy(aulas = 5)

        val nova = GRADE.comTurno(tarde)

        assertEquals(LocalTime.of(13, 0), nova.horarios.first().inicio)
        assertEquals(5, nova.horarios.count { it.tipo == TipoDoHorario.AULA })
        // A 1ª continua com as da 1ª; a 6ª saiu
        assertEquals(materia(MONDAY, 1), nova.horarios[0].aulas[MONDAY])
        assertEquals(materia(THURSDAY, 5), nova.horarios.last().aulas[THURSDAY])
    }
}
