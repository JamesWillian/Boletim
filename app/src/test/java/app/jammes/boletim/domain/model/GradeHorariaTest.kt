package app.jammes.boletim.domain.model

import app.jammes.boletim.domain.model.ExemplosDaAgenda.PERIODOS
import app.jammes.boletim.domain.model.ExemplosDaAgenda.disciplina
import app.jammes.boletim.domain.model.ExemplosDaAgenda.periodo
import app.jammes.boletim.domain.model.ExemplosDaGrade.CIE
import app.jammes.boletim.domain.model.ExemplosDaGrade.GEO
import app.jammes.boletim.domain.model.ExemplosDaGrade.GRADE
import app.jammes.boletim.domain.model.ExemplosDaGrade.HIS
import app.jammes.boletim.domain.model.ExemplosDaGrade.ING
import app.jammes.boletim.domain.model.ExemplosDaGrade.MAT
import app.jammes.boletim.domain.model.ExemplosDaGrade.MATEMATICA
import app.jammes.boletim.domain.model.ExemplosDaGrade.POR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** A grade de horários: as aulas em blocos, as contas da semana e do período, e a edição. */
class GradeHorariaTest {

    // As aulas do dia --------------------------------------------------------------------------

    @Test fun `as aulas tem numero, e as pausas nao contam`() {
        assertEquals(listOf(1, 2, 3, null, 4, 5, 6), GRADE.numeros())
    }

    @Test fun `aulas seguidas da mesma materia viram um bloco so`() {
        val segunda = GRADE.blocosDoDia(MONDAY)

        assertEquals(listOf(MAT, POR, HIS, GEO, ING), segunda.map { it.disciplinaId })
        val dupla = segunda.first()
        assertEquals(1..2, dupla.numeros)
        assertEquals(0..1, dupla.linhas)
        assertEquals(2, dupla.quantas)
        assertEquals(LocalTime.of(7, 0), dupla.inicio)
        assertEquals(LocalTime.of(8, 40), dupla.fim)
    }

    @Test fun `com o recreio no meio, sao duas aulas`() {
        val matematica = GRADE.blocosDoDia(WEDNESDAY).filter { it.disciplinaId == MAT }

        assertEquals(listOf(3..3, 4..4), matematica.map { it.numeros })
    }

    @Test fun `a aula dupla do fim do dia vai ate a ultima aula`() {
        val historia = GRADE.blocosDoDia(THURSDAY).last()

        assertEquals(HIS, historia.disciplinaId)
        assertEquals(5..6, historia.numeros)
        assertEquals(LocalTime.of(12, 20), historia.fim)
    }

    @Test fun `quantas aulas de cada materia o dia tem`() {
        assertEquals(mapOf(CIE to 1, ING to 1, MAT to 1, POR to 1, HIS to 2), GRADE.aulasNoDia(THURSDAY))
    }

    @Test fun `a aula em andamento, e nenhuma no recreio`() {
        assertEquals(MAT, GRADE.blocoEm(THURSDAY, LocalTime.of(9, 12))?.disciplinaId)
        assertNull(GRADE.blocoEm(THURSDAY, LocalTime.of(9, 35)))
        assertEquals(HIS, GRADE.blocoEm(THURSDAY, LocalTime.of(11, 50))?.disciplinaId)
        assertNull(GRADE.blocoEm(THURSDAY, LocalTime.of(12, 20)))
    }

    // A semana ---------------------------------------------------------------------------------

    @Test fun `os dias vao de segunda a sexta, e o sabado so com aula`() {
        assertEquals(listOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY), GRADE.dias())

        val comSabado = GRADE.comAula(0, SATURDAY, POR)
        assertEquals(SATURDAY, comSabado.dias().last())
        assertEquals(SATURDAY, GRADE.dias(comSabado = true).last())
    }

    @Test fun `quantas aulas por semana e em quantos dias`() {
        assertEquals(6, GRADE.aulasPorSemana(MAT))
        assertEquals(4, GRADE.diasComAula(MAT))
        assertEquals(0, GRADE.aulasPorSemana(99))
    }

    // Os dias com aula -------------------------------------------------------------------------

    @Test fun `nas ferias nao tem aula`() {
        assertTrue(MATEMATICA.temAulaEm(LocalDate.of(2026, 7, 10), PERIODOS))
        assertFalse(MATEMATICA.temAulaEm(LocalDate.of(2026, 7, 15), PERIODOS))
    }

    @Test fun `a disciplina de uma parte do ano so tem aula nela`() {
        val noSegundoSemestre = MATEMATICA.copy(periodoInicio = LocalDate.of(2026, 7, 28))

        assertFalse(noSegundoSemestre.temAulaEm(LocalDate.of(2026, 3, 2), PERIODOS))
        assertTrue(noSegundoSemestre.temAulaEm(LocalDate.of(2026, 8, 3), PERIODOS))
    }

    @Test fun `a proxima aula e a seguinte, mesmo com uma em andamento`() {
        val agora = LocalDateTime.of(2026, 12, 3, 9, 12) // quinta, no meio da aula de Matemática

        val (dia, bloco) = GRADE.proximaAula(MATEMATICA, agora, PERIODOS)!!

        assertEquals(LocalDate.of(2026, 12, 4), dia)
        assertEquals(5..5, bloco.numeros)
    }

    @Test fun `a proxima aula pula o fim de semana`() {
        val sextaDepoisDaAula = LocalDateTime.of(2026, 12, 4, 12, 0)

        val (dia, bloco) = GRADE.proximaAula(MATEMATICA, sextaDepoisDaAula, PERIODOS)!!

        assertEquals(LocalDate.of(2026, 12, 7), dia)
        assertEquals(1..2, bloco.numeros)
    }

    @Test fun `depois do ultimo periodo nao ha proxima aula`() {
        assertNull(GRADE.proximaAula(MATEMATICA, LocalDateTime.of(2026, 12, 18, 13, 0), PERIODOS))
    }

    // As contas --------------------------------------------------------------------------------

    @Test fun `as aulas de uma semana, sem o fim de semana`() {
        assertEquals(6, GRADE.aulasEntre(MATEMATICA, LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 5), PERIODOS))
    }

    @Test fun `as ferias nao entram na conta`() {
        // De 6 a 10 de julho, uma semana inteira; de 28 a 31, terça a sexta, sem a terça
        val total = GRADE.aulasEntre(MATEMATICA, LocalDate.of(2026, 7, 6), LocalDate.of(2026, 7, 31), PERIODOS)

        assertEquals(6 + 4, total)
    }

    @Test fun `as aulas do periodo, as que ja foram e as previstas`() {
        // O 4º bimestre começa numa quinta, 1º de outubro, e vai até a sexta, 18 de dezembro
        val quarto = PERIODOS[3]
        val agora = LocalDateTime.of(2026, 12, 3, 9, 40) // a aula de quinta já terminou

        val aulas = GRADE.aulasNoPeriodo(MATEMATICA, quarto, agora, PERIODOS)

        // 1 e 2 de outubro, mais 11 semanas inteiras
        assertEquals(2 + 11 * 6, aulas.previstas)
        // 1 e 2 de outubro, 8 semanas, a segunda e a quarta desta, e a de hoje
        assertEquals(2 + 8 * 6 + 4 + 1, aulas.dadas)
    }

    @Test fun `a aula de hoje ainda em andamento nao conta como dada`() {
        val quarto = PERIODOS[3]

        val antes = GRADE.aulasNoPeriodo(MATEMATICA, quarto, LocalDateTime.of(2026, 12, 3, 9, 12), PERIODOS)
        val depois = GRADE.aulasNoPeriodo(MATEMATICA, quarto, LocalDateTime.of(2026, 12, 3, 9, 30), PERIODOS)

        assertEquals(antes.dadas + 1, depois.dadas)
    }

    @Test fun `as aulas do ano somam as dos periodos`() {
        val duasSemanas = listOf(
            periodo(1, LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 6)),
            periodo(2, LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 7)),
        )

        assertEquals(12, GRADE.aulasNoAno(MATEMATICA, duasSemanas))
    }

    // A pausa ----------------------------------------------------------------------------------

    @Test fun `a serie diz a etapa`() {
        assertEquals(Etapa.FUNDAMENTAL, etapaDaSerie("7º Ano"))
        assertEquals(Etapa.FUNDAMENTAL, etapaDaSerie("9º ano"))
        assertEquals(Etapa.FUNDAMENTAL, etapaDaSerie("6º ano do Fundamental"))
        assertEquals(Etapa.MEDIO, etapaDaSerie("2ª Série"))
        assertEquals(Etapa.MEDIO, etapaDaSerie("1ª série"))
        assertEquals(Etapa.MEDIO, etapaDaSerie("1º Ano EM"))
        assertEquals(Etapa.MEDIO, etapaDaSerie("3º ano do ensino médio"))
        assertNull(etapaDaSerie("Turma B"))
        assertNull(etapaDaSerie(" "))
        assertNull(etapaDaSerie(null))
    }

    @Test fun `recreio no Fundamental, intervalo no Medio e quando nao se sabe`() {
        assertEquals("Recreio", TipoDoHorario.INTERVALO.nomeDaPausa(Etapa.FUNDAMENTAL))
        assertEquals("Intervalo", TipoDoHorario.INTERVALO.nomeDaPausa(Etapa.MEDIO))
        assertEquals("Intervalo", TipoDoHorario.INTERVALO.nomeDaPausa(null))
        assertEquals("Almoço", TipoDoHorario.ALMOCO.nomeDaPausa(Etapa.FUNDAMENTAL))
        assertNull(TipoDoHorario.AULA.nomeDaPausa(Etapa.FUNDAMENTAL))
    }

    // A edição ---------------------------------------------------------------------------------

    @Test fun `pintar e apagar uma aula`() {
        val pintada = GRADE.comAula(0, TUESDAY, MAT)
        assertEquals(MAT, pintada.horarios[0].aulas[TUESDAY])

        val apagada = pintada.comAula(0, TUESDAY, null)
        assertNull(apagada.horarios[0].aulas[TUESDAY])
        assertEquals(GRADE.horarios[0].aulas - TUESDAY, apagada.horarios[0].aulas)
    }

    @Test fun `o recreio nao recebe aula`() {
        assertEquals(GRADE, GRADE.comAula(3, MONDAY, MAT))
    }

    @Test fun `uma aula a mais vem depois da ultima, com a duracao dela`() {
        val comSetima = GRADE.comAulaNoFim()

        val setima = comSetima.horarios.last()
        assertEquals(LocalTime.of(12, 20), setima.inicio)
        assertEquals(LocalTime.of(13, 10), setima.fim)
        assertEquals(TipoDoHorario.AULA, setima.tipo)
        assertTrue(setima.aulas.isEmpty())
    }

    @Test fun `tirar uma linha tira as aulas dela`() {
        val semAPrimeira = GRADE.semLinha(0)

        assertEquals(6, semAPrimeira.horarios.size)
        assertEquals(GRADE.horarios[1], semAPrimeira.horarios[0])
    }

    @Test fun `copiar um dia leva as aulas dele, ate as vagas`() {
        val comVaga = GRADE.comAula(5, MONDAY, null)

        val copiada = comVaga.copiandoDia(MONDAY, setOf(FRIDAY))

        assertEquals(comVaga.blocosDoDia(MONDAY).map { it.disciplinaId to it.numeros }, copiada.blocosDoDia(FRIDAY).map { it.disciplinaId to it.numeros })
        assertNull(copiada.horarios[5].aulas[FRIDAY])
        assertEquals(comVaga.horarios.map { it.aulas[TUESDAY] }, copiada.horarios.map { it.aulas[TUESDAY] })
    }

    @Test fun `um horario fora de ordem nao deixa gravar`() {
        val sobreposta = GRADE.comHorario(1, LocalTime.of(7, 40), LocalTime.of(8, 40))
        assertEquals("A 2ª aula começa antes de a 1ª aula terminar", sobreposta.problema(Etapa.FUNDAMENTAL))

        val invertida = GRADE.comHorario(0, LocalTime.of(7, 50), LocalTime.of(7, 0))
        assertEquals("A 1ª aula termina antes de começar", invertida.problema(Etapa.FUNDAMENTAL))

        val recreioCedo = GRADE.comHorario(3, LocalTime.of(9, 20), LocalTime.of(9, 50))
        assertEquals("O recreio começa antes de a 3ª aula terminar", recreioCedo.problema(Etapa.FUNDAMENTAL))

        assertNull(GRADE.problema(Etapa.FUNDAMENTAL))
    }

    @Test fun `as mudancas contam cada aula e cada linha`() {
        assertEquals(0, GRADE.mudancasAte(GRADE))
        assertEquals(1, GRADE.mudancasAte(GRADE.comAula(0, MONDAY, GEO)))
        assertEquals(2, GRADE.mudancasAte(GRADE.comAula(0, MONDAY, GEO).comAula(1, MONDAY, null)))
        assertEquals(1, GRADE.mudancasAte(GRADE.comHorario(0, LocalTime.of(7, 5), LocalTime.of(7, 50))))
        assertEquals(1, GRADE.mudancasAte(GRADE.comAulaNoFim()))
        assertEquals(1 + 5, GRADE.mudancasAte(GRADE.semLinha(6)))
    }

    @Test fun `uma disciplina qualquer nao tem aula na grade`() {
        val outra = disciplina(99, "Robótica")

        assertNull(GRADE.proximaAula(outra, LocalDateTime.of(2026, 12, 3, 9, 0), PERIODOS))
        assertEquals(0, GRADE.aulasNoAno(outra, PERIODOS))
    }

    // A falta nova -----------------------------------------------------------------------------

    @Test fun `as aulas da materia numa data`() {
        assertEquals(2, GRADE.aulasEm(MATEMATICA, LocalDate.of(2026, 11, 30), PERIODOS)) // segunda, a dupla
        assertEquals(0, GRADE.aulasEm(MATEMATICA, LocalDate.of(2026, 12, 1), PERIODOS)) // terça, sem
        assertEquals(2, GRADE.aulasEm(MATEMATICA, LocalDate.of(2026, 12, 2), PERIODOS)) // quarta, com o recreio no meio
        assertEquals(0, GRADE.aulasEm(MATEMATICA, LocalDate.of(2026, 12, 5), PERIODOS)) // sábado
        assertEquals(0, GRADE.aulasEm(MATEMATICA, LocalDate.of(2026, 7, 15), PERIODOS)) // quarta, nas férias
    }

    @Test fun `a falta nova fica no dia, quando ele tem aula`() {
        val quarta = LocalDate.of(2026, 12, 2)

        assertEquals(quarta, GRADE.diaDaFalta(MATEMATICA, quarta, PERIODOS, desde = PERIODOS[3].dataInicio))
    }

    @Test fun `sem aula no dia, a falta nova e a da ultima aula antes dele`() {
        val desde = PERIODOS[3].dataInicio

        // No sábado, a da sexta; na terça, a da segunda
        assertEquals(LocalDate.of(2026, 12, 4), GRADE.diaDaFalta(MATEMATICA, LocalDate.of(2026, 12, 5), PERIODOS, desde))
        assertEquals(LocalDate.of(2026, 11, 30), GRADE.diaDaFalta(MATEMATICA, LocalDate.of(2026, 12, 1), PERIODOS, desde))
    }

    @Test fun `a falta nova nao volta para antes dos dias do formulario, nem para as ferias`() {
        val terca = LocalDate.of(2026, 12, 1)
        val primeiroDiaDepoisDasFerias = PERIODOS[2].dataInicio // uma terça

        assertEquals(terca, GRADE.diaDaFalta(MATEMATICA, terca, PERIODOS, desde = terca))
        assertEquals(
            primeiroDiaDepoisDasFerias,
            GRADE.diaDaFalta(MATEMATICA, primeiroDiaDepoisDasFerias, PERIODOS, desde = PERIODOS[0].dataInicio),
        )
    }

    @Test fun `sem a materia na grade, a falta nova fica no dia`() {
        val sabado = LocalDate.of(2026, 12, 5)

        assertEquals(sabado, GRADE.diaDaFalta(disciplina(99, "Robótica"), sabado, PERIODOS, PERIODOS[3].dataInicio))
        assertEquals(sabado, GradeHoraria().diaDaFalta(MATEMATICA, sabado, PERIODOS, PERIODOS[3].dataInicio))
    }
}
