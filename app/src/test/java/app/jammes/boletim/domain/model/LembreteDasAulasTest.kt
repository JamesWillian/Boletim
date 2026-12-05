package app.jammes.boletim.domain.model

import app.jammes.boletim.domain.model.ExemplosDaAgenda.PERIODOS
import app.jammes.boletim.domain.model.ExemplosDaAgenda.disciplina
import app.jammes.boletim.domain.model.ExemplosDaGrade.CIE
import app.jammes.boletim.domain.model.ExemplosDaGrade.EDF
import app.jammes.boletim.domain.model.ExemplosDaGrade.GEO
import app.jammes.boletim.domain.model.ExemplosDaGrade.GRADE
import app.jammes.boletim.domain.model.ExemplosDaGrade.HIS
import app.jammes.boletim.domain.model.ExemplosDaGrade.ING
import app.jammes.boletim.domain.model.ExemplosDaGrade.MAT
import app.jammes.boletim.domain.model.ExemplosDaGrade.POR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** O lembrete das aulas: a hora pelo turno, o próximo a marcar e as aulas de cada dia. */
class LembreteDasAulasTest {

    // Novembro e dezembro de 2026, no 4º bimestre dos exemplos (até 18/12)
    private val domingo = LocalDate.of(2026, 11, 29)
    private val segunda = LocalDate.of(2026, 11, 30)
    private val quarta = LocalDate.of(2026, 12, 2)
    private val sexta = LocalDate.of(2026, 12, 4)

    private val disciplinas = listOf(
        disciplina(POR, "Português"),
        disciplina(MAT, "Matemática"),
        disciplina(HIS, "História"),
        disciplina(GEO, "Geografia"),
        disciplina(CIE, "Ciências"),
        disciplina(ING, "Inglês"),
        disciplina(EDF, "Educação Física"),
    )
    private val anoLetivo = AnoLetivoDomain(id = 9, ano = 2026, serie = "7º Ano", periodo = PERIODOS, qtdPeriodos = 4, alunoId = 3)
    private val tarde = GRADE.comTurno(turnoPadrao(TipoDeTurno.TARDE))

    // A hora pelo turno ------------------------------------------------------------------------

    @Test fun `de manha e no integral, o lembrete toca na vespera as 20h`() {
        assertEquals(domingo.atTime(20, 0), TipoDeTurno.MANHA.horaDoLembrete(segunda))
        assertEquals(domingo.atTime(20, 0), TipoDeTurno.INTEGRAL.horaDoLembrete(segunda))
    }

    @Test fun `a tarde, no proprio dia as 8h, e a noite, as 14h`() {
        assertEquals(segunda.atTime(8, 0), TipoDeTurno.TARDE.horaDoLembrete(segunda))
        assertEquals(segunda.atTime(14, 0), TipoDeTurno.NOITE.horaDoLembrete(segunda))
    }

    @Test fun `os lembretes de um intervalo levam o dia das aulas`() {
        val lembretes = TipoDeTurno.MANHA.lembretesEntre(domingo.atTime(19, 0), domingo.atTime(21, 0))

        assertEquals(listOf(segunda to domingo.atTime(20, 0)), lembretes)
    }

    @Test fun `o lembrete na hora do comeco do intervalo ja tocou`() {
        assertEquals(emptyList<Any>(), TipoDeTurno.MANHA.lembretesEntre(domingo.atTime(20, 0), domingo.atTime(20, 30)))
    }

    // O próximo a marcar -----------------------------------------------------------------------

    @Test fun `o proximo lembrete e o primeiro de todos os turnos`() {
        val dezHoras = quarta.atTime(10, 0)

        assertEquals(quarta.atTime(20, 0), proximoLembrete(setOf(TipoDeTurno.MANHA), dezHoras))
        assertEquals(quarta.atTime(14, 0), proximoLembrete(setOf(TipoDeTurno.TARDE, TipoDeTurno.NOITE), dezHoras))
    }

    @Test fun `depois do lembrete do dia, o proximo e o de amanha`() {
        assertEquals(quarta.plusDays(1).atTime(8, 0), proximoLembrete(setOf(TipoDeTurno.TARDE), quarta.atTime(21, 0)))
    }

    @Test fun `sem turno, nao ha lembrete`() {
        assertNull(proximoLembrete(emptySet(), quarta.atTime(10, 0)))
    }

    @Test fun `o turno de cada grade, e a grade vazia nao tem`() {
        val noite = GRADE.comTurno(turnoPadrao(TipoDeTurno.NOITE))

        assertEquals(setOf(TipoDeTurno.MANHA, TipoDeTurno.NOITE), turnosDasGrades(listOf(GRADE, noite, GradeHoraria())))
    }

    // Desde quando ainda toca ------------------------------------------------------------------

    @Test fun `os lembretes seguem do ultimo que tocou`() {
        val agora = quarta.atTime(20, 10)

        assertEquals(quarta.atTime(19, 30), inicioDosLembretes(quarta.atTime(19, 30), agora))
    }

    @Test fun `sem voltar mais que o atraso do despertador`() {
        val agora = quarta.atTime(20, 10)

        assertEquals(quarta.atTime(19, 10), inicioDosLembretes(quarta.minusDays(3).atTime(8, 0), agora))
    }

    @Test fun `com o relogio voltado para tras, vale o agora`() {
        val agora = quarta.atTime(13, 0)

        assertEquals(agora, inicioDosLembretes(quarta.plusDays(4).atTime(20, 0), agora))
    }

    // Os lembretes que tocam -------------------------------------------------------------------

    @Test fun `no domingo a noite, as aulas de segunda, com a aula dupla num item so`() {
        val lembretes = devidos(GRADE, ate = domingo.atTime(20, 0))

        val lembrete = lembretes.single()
        assertEquals(segunda, lembrete.dia)
        assertTrue(lembrete.amanha)
        assertEquals(3L, lembrete.alunoId)
        assertEquals(9L, lembrete.anoLetivoId)
        assertEquals(
            listOf(
                AulaDoLembrete("Matemática", LocalTime.of(7, 0), LocalTime.of(8, 40), quantas = 2),
                AulaDoLembrete("Português", LocalTime.of(8, 40), LocalTime.of(9, 30), quantas = 1),
                AulaDoLembrete("História", LocalTime.of(9, 50), LocalTime.of(10, 40), quantas = 1),
                AulaDoLembrete("Geografia", LocalTime.of(10, 40), LocalTime.of(11, 30), quantas = 1),
                AulaDoLembrete("Inglês", LocalTime.of(11, 30), LocalTime.of(12, 20), quantas = 1),
            ),
            lembrete.aulas,
        )
    }

    @Test fun `a tarde, o lembrete das 8h e das aulas de hoje`() {
        val lembrete = devidos(tarde, ate = segunda.atTime(8, 0)).single()

        assertEquals(segunda, lembrete.dia)
        assertEquals(false, lembrete.amanha)
        assertEquals(LocalTime.of(13, 0), lembrete.aulas.first().inicio)
    }

    @Test fun `sem aula no dia, nada e lembrado`() {
        // Na sexta à noite, o lembrete seria do sábado
        assertEquals(emptyList<LembreteDasAulas>(), devidos(GRADE, ate = sexta.atTime(20, 0)))
    }

    @Test fun `nas ferias, nada e lembrado`() {
        // O 4º bimestre acaba na sexta, 18/12: a segunda, 21/12, é de férias
        assertEquals(emptyList<LembreteDasAulas>(), devidos(GRADE, ate = LocalDate.of(2026, 12, 20).atTime(20, 0)))
    }

    @Test fun `o ano letivo so lembra os dias do ano dele`() {
        val outroAno = AnoParaLembrar(3, null, anoLetivo.copy(ano = 2027), GRADE, disciplinas)

        assertEquals(emptyList<LembreteDasAulas>(), lembretesDevidos(listOf(outroAno), domingo.atTime(19, 59), domingo.atTime(20, 0)))
    }

    @Test fun `a materia que ja acabou no ano sai do lembrete`() {
        val semHistoria = disciplinas.map { if (it.id == HIS) it.copy(periodoFim = LocalDate.of(2026, 11, 1)) else it }

        val aulas = GRADE.aulasDoLembrete(segunda, semHistoria, PERIODOS)

        assertEquals(listOf("Matemática", "Português", "Geografia", "Inglês"), aulas.map { it.disciplina })
    }

    @Test fun `o lembrete que ja tocou nao toca de novo`() {
        val lembretes = lembretesDevidos(
            listOf(AnoParaLembrar(3, null, anoLetivo, GRADE, disciplinas)),
            depoisDe = domingo.atTime(20, 0),
            agora = domingo.atTime(20, 40),
        )

        assertEquals(emptyList<LembreteDasAulas>(), lembretes)
    }

    // O despertador tocou em [ate], um minuto depois do último que tocou
    private fun devidos(grade: GradeHoraria, ate: LocalDateTime): List<LembreteDasAulas> =
        lembretesDevidos(listOf(AnoParaLembrar(3, null, anoLetivo, grade, disciplinas)), ate.minusMinutes(1), ate)
}
