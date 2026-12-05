package app.jammes.boletim.domain.model

import java.time.LocalTime

/** O turno da escola: dá o ponto de partida da folha dos horários das aulas. */
enum class TipoDeTurno { MANHA, TARDE, NOITE, INTEGRAL }

/**
 * O que a folha dos horários do turno pergunta para montar as linhas da grade: a entrada, a duração
 * das aulas, quantas são e onde ficam as pausas. Uma pausa "depois da aula 0" é nenhuma.
 */
data class Turno(
    val tipo: TipoDeTurno,
    val entrada: LocalTime,
    val duracaoDaAula: Int, // em minutos
    val aulas: Int,
    val pausaDepoisDa: Int, // 0: sem pausa
    val duracaoDaPausa: Int,
    val almocoDepoisDa: Int = 0, // só no integral; 0: sem almoço
    val duracaoDoAlmoco: Int = 0,
)

/**
 * O começo de cada turno, para a pessoa só ajustar: de manhã e à tarde, 6 aulas de 50 minutos com a
 * pausa depois da 3ª; à noite, 4 aulas de 45 minutos com a pausa depois da 2ª; o integral junta a
 * manhã e a tarde, com o almoço no meio.
 */
fun turnoPadrao(tipo: TipoDeTurno): Turno = when (tipo) {
    TipoDeTurno.MANHA -> Turno(tipo, LocalTime.of(7, 0), duracaoDaAula = 50, aulas = 6, pausaDepoisDa = 3, duracaoDaPausa = 20)
    TipoDeTurno.TARDE -> Turno(tipo, LocalTime.of(13, 0), duracaoDaAula = 50, aulas = 6, pausaDepoisDa = 3, duracaoDaPausa = 20)
    TipoDeTurno.NOITE -> Turno(tipo, LocalTime.of(19, 0), duracaoDaAula = 45, aulas = 4, pausaDepoisDa = 2, duracaoDaPausa = 20)
    TipoDeTurno.INTEGRAL -> Turno(
        tipo, LocalTime.of(7, 0), duracaoDaAula = 50, aulas = 9, pausaDepoisDa = 3, duracaoDaPausa = 20,
        almocoDepoisDa = 5, duracaoDoAlmoco = 80,
    )
}

/** As linhas que o turno dá: as aulas uma atrás da outra, com a pausa e o almoço no meio. */
fun Turno.horarios(): List<Horario> {
    val linhas = mutableListOf<Horario>()
    var hora = entrada
    fun linha(minutos: Int, tipo: TipoDoHorario) {
        val fim = hora.plusMinutes(minutos.toLong())
        linhas += Horario(inicio = hora, fim = fim, tipo = tipo)
        hora = fim
    }
    for (numero in 1..aulas) {
        linha(duracaoDaAula, TipoDoHorario.AULA)
        if (numero < aulas && numero == pausaDepoisDa) linha(duracaoDaPausa, TipoDoHorario.INTERVALO)
        if (numero < aulas && numero == almocoDepoisDa) linha(duracaoDoAlmoco, TipoDoHorario.ALMOCO)
    }
    return linhas
}

/** A hora da saída, depois da última aula; null quando o dia passaria da meia-noite. */
fun Turno.saida(): LocalTime? {
    val pausa = if (pausaDepoisDa in 1 until aulas) duracaoDaPausa else 0
    val almoco = if (almocoDepoisDa in 1 until aulas) duracaoDoAlmoco else 0
    val minutos = entrada.toSecondOfDay() / 60 + aulas * duracaoDaAula + pausa + almoco
    return if (minutos >= MINUTOS_NO_DIA) null else LocalTime.of(minutos / 60, minutos % 60)
}

private const val MINUTOS_NO_DIA = 24 * 60

/**
 * O turno que a grade parece ter, para a folha abrir com ele: a entrada, a duração da 1ª aula, quantas
 * aulas há e onde ficam a pausa e o almoço. Uma grade com almoço é integral; as outras, pela hora da
 * entrada. Sem nenhuma aula, null.
 */
fun GradeHoraria.turno(): Turno? {
    val aulas = horarios.filter { it.tipo == TipoDoHorario.AULA }
    if (aulas.isEmpty()) return null
    val numeros = numeros()

    // Depois de que aula vem a primeira pausa do [tipo], e quanto ela dura
    fun pausa(tipo: TipoDoHorario): Pair<Int, Int>? {
        val i = horarios.indexOfFirst { it.tipo == tipo }.takeIf { it > 0 } ?: return null
        val depoisDa = numeros.take(i).filterNotNull().lastOrNull() ?: return null
        return depoisDa to horarios[i].minutos()
    }

    val entrada = horarios.first().inicio
    val intervalo = pausa(TipoDoHorario.INTERVALO)
    val almoco = pausa(TipoDoHorario.ALMOCO)
    val tipo = when {
        almoco != null -> TipoDeTurno.INTEGRAL
        entrada.hour >= 18 -> TipoDeTurno.NOITE
        entrada.hour >= 12 -> TipoDeTurno.TARDE
        else -> TipoDeTurno.MANHA
    }
    val padrao = turnoPadrao(tipo)
    return Turno(
        tipo = tipo,
        entrada = entrada,
        duracaoDaAula = aulas.first().minutos(),
        aulas = aulas.size,
        pausaDepoisDa = intervalo?.first ?: 0,
        duracaoDaPausa = intervalo?.second ?: padrao.duracaoDaPausa,
        almocoDepoisDa = almoco?.first ?: 0,
        duracaoDoAlmoco = almoco?.second ?: padrao.duracaoDoAlmoco,
    )
}

/**
 * A grade com as linhas do [turno] no lugar das de agora. Cada aula continua com as matérias que a
 * aula do mesmo número tinha: a 1ª com as da 1ª, a 2ª com as da 2ª. As que passam do número de aulas
 * novo saem.
 */
fun GradeHoraria.comTurno(turno: Turno): GradeHoraria {
    val materiasPorNumero = horarios.filter { it.tipo == TipoDoHorario.AULA }.map { it.aulas }
    var numero = 0
    return GradeHoraria(
        turno.horarios().map { horario ->
            if (horario.tipo == TipoDoHorario.AULA) horario.copy(aulas = materiasPorNumero.getOrElse(numero++) { emptyMap() }) else horario
        }
    )
}
