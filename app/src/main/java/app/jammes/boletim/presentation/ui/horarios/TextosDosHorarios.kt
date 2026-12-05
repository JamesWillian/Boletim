package app.jammes.boletim.presentation.ui.horarios

import app.jammes.boletim.presentation.ui.agenda.contagem
import app.jammes.boletim.presentation.ui.anoletivo.dataCurta
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

// Os textos e as contas pequenas dos horários. Ficam fora das telas para serem testados sem o Android.

private val NOMES_DOS_DIAS = listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo")

private val DIAS_CURTOS = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

/** "7h00", "10h40": a hora como se escreve no horário da escola. */
internal fun hora(horario: LocalTime): String = "${horario.hour}h${horario.minute.toString().padStart(2, '0')}"

/** "8h40 – 9h30". */
internal fun intervaloDeHoras(inicio: LocalTime, fim: LocalTime): String = "${hora(inicio)} – ${hora(fim)}"

/** "1ª aula", "5ª e 6ª aulas", "1ª a 3ª aulas". */
internal fun numerosDasAulas(numeros: IntRange): String = when (numeros.last - numeros.first) {
    0 -> "${numeros.first}ª aula"
    1 -> "${numeros.first}ª e ${numeros.last}ª aulas"
    else -> "${numeros.first}ª a ${numeros.last}ª aulas"
}

/** "1 aula", "30 aulas". */
internal fun contagemDeAulas(quantas: Int): String = contagem(quantas, "aula", "aulas")

/** "Seg": o dia no alto da grade. */
internal fun diaCurto(dia: DayOfWeek): String = DIAS_CURTOS[dia.value - 1]

/** "Segunda". */
internal fun nomeDoDia(dia: DayOfWeek): String = NOMES_DOS_DIAS[dia.value - 1]

/** "Segunda, 30 nov": o dia de uma aula na lista da semana, e o título da visão Dia. */
internal fun diaComData(data: LocalDate): String = "${nomeDoDia(data.dayOfWeek)}, ${dataCurta(data, data.year)}"

/**
 * Quando é um dia, perto de [hoje]: "Hoje", "Amanhã", o dia da semana até seis dias à frente e, mais
 * longe que isso, a data ("7 dez").
 */
internal fun quandoE(data: LocalDate, hoje: LocalDate): String = when (ChronoUnit.DAYS.between(hoje, data)) {
    0L -> "Hoje"
    1L -> "Amanhã"
    in 2L..6L -> nomeDoDia(data.dayOfWeek)
    else -> dataCurta(data, hoje.year)
}

/**
 * A presença nas aulas que já foram, em porcentagem e para baixo (93,7% é 93): as faltas descontadas
 * das aulas. Sem nenhuma aula ainda, null.
 */
internal fun presenca(dadas: Int, faltas: Int): Int? =
    if (dadas <= 0) null else ((dadas - faltas).coerceAtLeast(0) * 100) / dadas

/** "3 faltas · 94% de presença"; sem falta, "Nenhuma falta"; sem aula ainda, só as faltas. */
internal fun resumoDaPresenca(dadas: Int, faltas: Int): String {
    val textoDasFaltas = if (faltas == 0) "Nenhuma falta" else contagem(faltas, "falta", "faltas")
    return presenca(dadas, faltas)?.let { "$textoDasFaltas · $it% de presença" } ?: textoDasFaltas
}

// Os dias -------------------------------------------------------------------------------------

/**
 * A segunda-feira da semana que a grade mostra para o [dia]. No sábado e no domingo, quando a grade não
 * tem aula neles, é a da semana que vem: no fim de semana, o que importa é a próxima.
 */
internal fun segundaDaSemana(dia: LocalDate, dias: List<DayOfWeek>): LocalDate {
    val segunda = dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return if (dia.dayOfWeek > DayOfWeek.FRIDAY && dia.dayOfWeek !in dias) segunda.plusWeeks(1) else segunda
}

/** As datas dos [dias] da grade na semana do [dia]. */
internal fun datasDaSemana(dia: LocalDate, dias: List<DayOfWeek>): Map<DayOfWeek, LocalDate> {
    val segunda = segundaDaSemana(dia, dias)
    return dias.associateWith { segunda.plusDays((it.value - 1).toLong()) }
}

/** O dia em que os horários abrem: hoje, ou o próximo dia de aula da grade (no fim de semana, a segunda). */
internal fun diaParaAbrir(hoje: LocalDate, dias: List<DayOfWeek>): LocalDate =
    generateSequence(hoje) { it.plusDays(1) }.take(7).firstOrNull { it.dayOfWeek in dias } ?: hoje

/** O dia de aula da grade antes do [dia] ([passo] -1) ou depois dele ([passo] 1), pulando os que ela não tem. */
internal fun outroDiaDeAula(dia: LocalDate, dias: List<DayOfWeek>, passo: Long): LocalDate =
    generateSequence(dia.plusDays(passo)) { it.plusDays(passo) }.take(7).firstOrNull { it.dayOfWeek in dias }
        ?: dia.plusDays(passo)
