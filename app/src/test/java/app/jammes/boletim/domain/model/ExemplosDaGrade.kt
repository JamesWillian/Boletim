package app.jammes.boletim.domain.model

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalTime

/**
 * A grade dos testes, a mesma do rascunho: seis aulas de 50 minutos pela manhã, das 7h00 às 12h20,
 * com o recreio depois da 3ª. Matemática tem aula dupla na segunda e duas aulas separadas pelo recreio
 * na quarta; História tem aula dupla na quinta.
 */
internal object ExemplosDaGrade {

    const val POR = 1L
    const val MAT = 2L
    const val HIS = 3L
    const val GEO = 4L
    const val CIE = 5L
    const val ING = 6L
    const val EDF = 7L

    val MATEMATICA = ExemplosDaAgenda.disciplina(MAT, "Matemática")

    // As matérias de cada dia, da 1ª à 6ª aula
    private val SEMANA = mapOf(
        MONDAY to listOf(MAT, MAT, POR, HIS, GEO, ING),
        TUESDAY to listOf(POR, POR, HIS, CIE, EDF, EDF),
        WEDNESDAY to listOf(GEO, CIE, MAT, MAT, POR, GEO),
        THURSDAY to listOf(CIE, ING, MAT, POR, HIS, HIS),
        FRIDAY to listOf(POR, CIE, ING, GEO, MAT, EDF),
    )

    val GRADE = GradeHoraria(
        listOf(
            aula(7, 0, 7, 50, numero = 1),
            aula(7, 50, 8, 40, numero = 2),
            aula(8, 40, 9, 30, numero = 3),
            Horario(LocalTime.of(9, 30), LocalTime.of(9, 50), TipoDoHorario.INTERVALO),
            aula(9, 50, 10, 40, numero = 4),
            aula(10, 40, 11, 30, numero = 5),
            aula(11, 30, 12, 20, numero = 6),
        )
    )

    private fun aula(h1: Int, m1: Int, h2: Int, m2: Int, numero: Int) = Horario(
        inicio = LocalTime.of(h1, m1),
        fim = LocalTime.of(h2, m2),
        aulas = SEMANA.mapValues { (_, materias) -> materias[numero - 1] },
    )

    /** A disciplina da [numero]ª aula do [dia] na grade dos testes. */
    fun materia(dia: DayOfWeek, numero: Int): Long = SEMANA.getValue(dia)[numero - 1]
}
