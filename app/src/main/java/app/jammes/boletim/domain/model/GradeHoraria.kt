package app.jammes.boletim.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** O que uma linha da grade é: uma aula ou uma pausa entre as aulas. */
enum class TipoDoHorario {
    AULA,
    INTERVALO, // o recreio, no Fundamental; o intervalo, no Médio
    ALMOCO; // no integral, entre a manhã e a tarde

    companion object {
        /** Gravado pelo nome; um nome que não existe mais vira aula. */
        fun fromString(value: String?): TipoDoHorario = entries.firstOrNull { it.name == value } ?: AULA
    }
}

/**
 * Uma linha da grade de horários, a mesma em todos os dias. Numa aula, [aulas] diz a disciplina de
 * cada dia (o dia que não está ali fica vago); numa pausa, fica vazio.
 */
data class Horario(
    val inicio: LocalTime,
    val fim: LocalTime,
    val tipo: TipoDoHorario = TipoDoHorario.AULA,
    val aulas: Map<DayOfWeek, Long> = emptyMap(), // dia → id da disciplina
)

/**
 * A grade de horários de um ano letivo: as linhas, de cima para baixo. Uma só para o ano inteiro,
 * como na maioria das escolas.
 */
data class GradeHoraria(val horarios: List<Horario> = emptyList()) {

    /** Ainda sem nenhuma linha: a tela mostra o caminho para montar. */
    val vazia: Boolean get() = horarios.isEmpty()
}

/**
 * Aulas seguidas da mesma disciplina num dia, sem pausa no meio: a aula dupla é um bloco só. [linhas]
 * são os índices na grade, e [numeros], de que aula a que aula ("5ª e 6ª").
 */
data class BlocoDeAulas(
    val dia: DayOfWeek,
    val disciplinaId: Long,
    val linhas: IntRange,
    val numeros: IntRange,
    val inicio: LocalTime,
    val fim: LocalTime,
) {
    val quantas: Int get() = numeros.last - numeros.first + 1
}

/** O número de cada aula ("1ª", "2ª"), pelo índice da linha; as pausas não contam e ficam null. */
fun GradeHoraria.numeros(): List<Int?> {
    var numero = 0
    return horarios.map { if (it.tipo == TipoDoHorario.AULA) ++numero else null }
}

/** As aulas do [dia], de cima para baixo, com as seguidas da mesma disciplina num bloco só. */
fun GradeHoraria.blocosDoDia(dia: DayOfWeek): List<BlocoDeAulas> {
    val numeros = numeros()
    val blocos = mutableListOf<BlocoDeAulas>()
    horarios.forEachIndexed { i, horario ->
        val disciplinaId = horario.aulas[dia]
        val numero = numeros[i]
        if (disciplinaId == null || numero == null) return@forEachIndexed
        val anterior = blocos.lastOrNull()
        // Emenda só na linha logo de cima: com uma pausa no meio, são duas aulas
        if (anterior != null && anterior.disciplinaId == disciplinaId && anterior.linhas.last == i - 1) {
            blocos[blocos.lastIndex] = anterior.copy(
                linhas = anterior.linhas.first..i,
                numeros = anterior.numeros.first..numero,
                fim = horario.fim,
            )
        } else {
            blocos += BlocoDeAulas(dia, disciplinaId, i..i, numero..numero, horario.inicio, horario.fim)
        }
    }
    return blocos
}

/**
 * Os dias da grade, em colunas: de segunda a sexta sempre, e o sábado e o domingo quando têm alguma
 * aula. Com [comSabado], o sábado aparece mesmo vazio (na edição, para dar onde pôr as aulas dele).
 */
fun GradeHoraria.dias(comSabado: Boolean = false): List<DayOfWeek> {
    val comAula = horarios.flatMap { it.aulas.keys }.toSet()
    return DayOfWeek.entries.filter { dia ->
        dia <= DayOfWeek.FRIDAY || dia in comAula || (dia == DayOfWeek.SATURDAY && comSabado)
    }
}

/** Quantas aulas da disciplina a semana tem. */
fun GradeHoraria.aulasPorSemana(disciplinaId: Long): Int =
    horarios.sumOf { horario -> if (horario.tipo == TipoDoHorario.AULA) horario.aulas.count { it.value == disciplinaId } else 0 }

/** Em quantos dias da semana a disciplina tem aula. */
fun GradeHoraria.diasComAula(disciplinaId: Long): Int =
    horarios.flatMap { horario -> horario.aulas.filterValues { it == disciplinaId }.keys }.toSet().size

/** Quantas aulas de cada disciplina o [dia] da semana tem: id da disciplina → aulas. */
fun GradeHoraria.aulasNoDia(dia: DayOfWeek): Map<Long, Int> =
    blocosDoDia(dia).groupBy { it.disciplinaId }.mapValues { (_, blocos) -> blocos.sumOf { it.quantas } }

/** O bloco em andamento na [hora] do [dia]; null numa pausa, antes da primeira aula ou depois da última. */
fun GradeHoraria.blocoEm(dia: DayOfWeek, hora: LocalTime): BlocoDeAulas? =
    blocosDoDia(dia).firstOrNull { hora >= it.inicio && hora < it.fim }

/**
 * Se a disciplina tem aula na [data]: dentro dos períodos do ano (fora deles são férias) e, quando ela
 * só existe numa parte do ano, dentro dessa parte.
 */
fun DisciplinaDomain.temAulaEm(data: LocalDate, periodos: List<PeriodoDomain>): Boolean =
    !periodos.semAula(data) &&
        (periodoInicio == null || data >= periodoInicio) &&
        (periodoFim == null || data <= periodoFim)

/**
 * A próxima aula da [disciplina] depois de [agora]: o dia e o bloco. Procura até [DIAS_DE_PROCURA] dias
 * à frente, o que passa por cima das férias do meio do ano; sem nenhuma, null.
 */
fun GradeHoraria.proximaAula(
    disciplina: DisciplinaDomain,
    agora: LocalDateTime,
    periodos: List<PeriodoDomain>,
): Pair<LocalDate, BlocoDeAulas>? {
    val hoje = agora.toLocalDate()
    for (adiante in 0..DIAS_DE_PROCURA) {
        val data = hoje.plusDays(adiante.toLong())
        if (!disciplina.temAulaEm(data, periodos)) continue
        val bloco = blocosDoDia(data.dayOfWeek).firstOrNull { bloco ->
            bloco.disciplinaId == disciplina.id && (adiante > 0 || bloco.inicio > agora.toLocalTime())
        }
        if (bloco != null) return data to bloco
    }
    return null
}

private const val DIAS_DE_PROCURA = 120

/** Quantas aulas da [disciplina] a grade dá de [de] até [ate], os dois incluídos, só nos dias em que ela tem aula. */
fun GradeHoraria.aulasEntre(
    disciplina: DisciplinaDomain,
    de: LocalDate,
    ate: LocalDate,
    periodos: List<PeriodoDomain>,
): Int {
    if (ate < de) return 0
    val porDia = DayOfWeek.entries.associateWith { dia -> aulasNoDia(dia)[disciplina.id] ?: 0 }
    return generateSequence(de) { it.plusDays(1) }
        .takeWhile { it <= ate }
        .filter { disciplina.temAulaEm(it, periodos) }
        .sumOf { porDia.getValue(it.dayOfWeek) }
}

/** As aulas de uma disciplina num período: as que já foram e as que ele tem ao todo, pela grade. */
data class AulasNoPeriodo(val dadas: Int, val previstas: Int)

/**
 * As aulas da [disciplina] no [periodo], pela grade: as que já foram até [agora] (as de hoje que já
 * terminaram contam) e as do período inteiro.
 */
fun GradeHoraria.aulasNoPeriodo(
    disciplina: DisciplinaDomain,
    periodo: PeriodoDomain,
    agora: LocalDateTime,
    periodos: List<PeriodoDomain>,
): AulasNoPeriodo {
    val hoje = agora.toLocalDate()
    val previstas = aulasEntre(disciplina, periodo.dataInicio, periodo.dataFim, periodos)
    val ateOntem = aulasEntre(disciplina, periodo.dataInicio, minOf(hoje.minusDays(1), periodo.dataFim), periodos)
    val deHoje = if (hoje in periodo.dataInicio..periodo.dataFim && disciplina.temAulaEm(hoje, periodos)) {
        blocosDoDia(hoje.dayOfWeek)
            .filter { it.disciplinaId == disciplina.id && it.fim <= agora.toLocalTime() }
            .sumOf { it.quantas }
    } else {
        0
    }
    return AulasNoPeriodo(dadas = ateOntem + deHoje, previstas = previstas)
}

/** Quantas aulas da [disciplina] o ano letivo tem, somando os [periodos]: a previsão do total de aulas. */
fun GradeHoraria.aulasNoAno(disciplina: DisciplinaDomain, periodos: List<PeriodoDomain>): Int =
    periodos.sumOf { aulasEntre(disciplina, it.dataInicio, it.dataFim, periodos) }

/** Quantas aulas da [disciplina] a grade dá na [data]: nenhuma nas férias, fora da parte do ano dela ou num dia sem ela. */
fun GradeHoraria.aulasEm(disciplina: DisciplinaDomain, data: LocalDate, periodos: List<PeriodoDomain>): Int =
    if (disciplina.temAulaEm(data, periodos)) aulasNoDia(data.dayOfWeek)[disciplina.id] ?: 0 else 0

/**
 * O dia em que uma falta nova da [disciplina] começa: o [dia] (hoje), quando ela tem aula nele; senão, o
 * último dia com aula dela na semana antes dele, sem voltar para antes de [desde] (o começo dos dias que o
 * formulário deixa escolher). A falta é lançada depois da aula: no sábado, por exemplo, é a da sexta.
 * Sem aula nesse caminho (ou sem a grade), o próprio [dia].
 */
fun GradeHoraria.diaDaFalta(
    disciplina: DisciplinaDomain,
    dia: LocalDate,
    periodos: List<PeriodoDomain>,
    desde: LocalDate,
): LocalDate =
    generateSequence(dia) { it.minusDays(1) }
        .take(DayOfWeek.entries.size)
        .takeWhile { it >= desde }
        .firstOrNull { aulasEm(disciplina, it, periodos) > 0 }
        ?: dia

// A pausa -------------------------------------------------------------------------------------

/**
 * A etapa que a série do ano letivo diz. O onboarding escreve "7º Ano" no Fundamental e "2ª Série" no
 * Médio; escrita à mão, só quando dá para ter certeza ("1º Ano EM" é do Médio). Senão, null.
 */
fun etapaDaSerie(serie: String?): Etapa? {
    val texto = serie?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        MEDIO_ESCRITO.containsMatchIn(texto) || SERIE.containsMatchIn(texto) -> Etapa.MEDIO
        FUNDAMENTAL_ESCRITO.containsMatchIn(texto) || ANO.containsMatchIn(texto) -> Etapa.FUNDAMENTAL
        else -> null
    }
}

private val MEDIO_ESCRITO = Regex("""(^|\s)(em|médio|medio)(\s|$)""")
private val SERIE = Regex("""^\d+\s*[ªa°º]?\s*s[ée]rie""")
private val FUNDAMENTAL_ESCRITO = Regex("""fundamental|(^|\s)ef(\s|$)""")
private val ANO = Regex("""^\d+\s*[ºo°]?\s*ano""")

/**
 * O nome de uma pausa na grade: recreio no Fundamental e intervalo no Médio (e quando a etapa não se
 * sabe); o almoço é sempre almoço. Numa aula, null.
 */
fun TipoDoHorario.nomeDaPausa(etapa: Etapa?): String? = when (this) {
    TipoDoHorario.AULA -> null
    TipoDoHorario.INTERVALO -> if (etapa == Etapa.FUNDAMENTAL) "Recreio" else "Intervalo"
    TipoDoHorario.ALMOCO -> "Almoço"
}

// A edição ------------------------------------------------------------------------------------

/** Com [disciplinaId] na aula da linha [indice] no [dia]; null deixa a aula vaga. Numa pausa, nada muda. */
fun GradeHoraria.comAula(indice: Int, dia: DayOfWeek, disciplinaId: Long?): GradeHoraria {
    val horario = horarios.getOrNull(indice)?.takeIf { it.tipo == TipoDoHorario.AULA } ?: return this
    val aulas = if (disciplinaId == null) horario.aulas - dia else horario.aulas + (dia to disciplinaId)
    return GradeHoraria(horarios.toMutableList().also { it[indice] = horario.copy(aulas = aulas) })
}

/** Com a linha [indice] das [inicio] às [fim]. */
fun GradeHoraria.comHorario(indice: Int, inicio: LocalTime, fim: LocalTime): GradeHoraria {
    val horario = horarios.getOrNull(indice) ?: return this
    return GradeHoraria(horarios.toMutableList().also { it[indice] = horario.copy(inicio = inicio, fim = fim) })
}

/** Uma aula a mais, embaixo de todas, logo depois da última linha e com a duração da última aula. */
fun GradeHoraria.comAulaNoFim(): GradeHoraria {
    val ultima = horarios.lastOrNull() ?: return this
    val duracao = horarios.lastOrNull { it.tipo == TipoDoHorario.AULA }?.minutos() ?: DURACAO_PADRAO
    val fim = ultima.fim.plusMinutes(duracao.toLong()).takeIf { it > ultima.fim } ?: LocalTime.MAX.withNano(0).withSecond(0)
    return GradeHoraria(horarios + Horario(inicio = ultima.fim, fim = fim))
}

/** Sem a linha [indice], e as aulas que estavam nela. */
fun GradeHoraria.semLinha(indice: Int): GradeHoraria =
    GradeHoraria(horarios.filterIndexed { i, _ -> i != indice })

/** As aulas de [de] em cada um dos dias [para], por cima do que eles tinham. */
fun GradeHoraria.copiandoDia(de: DayOfWeek, para: Set<DayOfWeek>): GradeHoraria =
    GradeHoraria(
        horarios.map { horario ->
            if (horario.tipo != TipoDoHorario.AULA) return@map horario
            val disciplinaId = horario.aulas[de]
            val semOsDestinos = horario.aulas - para
            horario.copy(aulas = if (disciplinaId == null) semOsDestinos else semOsDestinos + para.associateWith { disciplinaId })
        }
    )

/**
 * O que impede de gravar a grade: uma linha que termina antes de começar, ou que começa antes de a
 * de cima terminar. null quando dá para gravar.
 */
fun GradeHoraria.problema(etapa: Etapa?): String? {
    val numeros = numeros()
    horarios.forEachIndexed { i, horario ->
        val nome = numeros[i]?.let { "A ${it}ª aula" } ?: "O ${horario.tipo.nomeDaPausa(etapa)?.lowercase()}"
        if (horario.fim <= horario.inicio) return "$nome termina antes de começar"
        if (i > 0 && horario.inicio < horarios[i - 1].fim) {
            val acima = numeros[i - 1]?.let { "a ${it}ª aula" } ?: "o ${horarios[i - 1].tipo.nomeDaPausa(etapa)?.lowercase()}"
            return "$nome começa antes de $acima terminar"
        }
    }
    return null
}

/**
 * Quantas mudanças a [nova] tem em relação a esta grade: cada aula trocada num dia e cada linha com
 * outro horário, a mais ou a menos. É o número da barra de salvar.
 */
fun GradeHoraria.mudancasAte(nova: GradeHoraria): Int =
    (0 until maxOf(horarios.size, nova.horarios.size)).sumOf { i ->
        val antes = horarios.getOrNull(i)
        val depois = nova.horarios.getOrNull(i)
        when {
            antes == null -> 1 + depois!!.aulas.size
            depois == null -> 1 + antes.aulas.size
            else -> {
                val linha = if (antes.inicio != depois.inicio || antes.fim != depois.fim || antes.tipo != depois.tipo) 1 else 0
                linha + (antes.aulas.keys + depois.aulas.keys).count { antes.aulas[it] != depois.aulas[it] }
            }
        }
    }

/** Quantos minutos a linha dura. */
fun Horario.minutos(): Int = (fim.toSecondOfDay() - inicio.toSecondOfDay()) / 60

private const val DURACAO_PADRAO = 50
