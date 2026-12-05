package app.jammes.boletim.domain.model

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * O lembrete das aulas de um dia, como a notificação mostra. [amanha] diz se ele chega na véspera (manhã
 * e integral) ou no próprio dia (tarde e noite); [nome] é o do aluno, quando há mais de um no aparelho.
 */
data class LembreteDasAulas(
    val alunoId: Long,
    val anoLetivoId: Long,
    val nome: String?,
    val dia: LocalDate,
    val amanha: Boolean,
    val aulas: List<AulaDoLembrete>,
)

/** Uma aula do lembrete. A aula dupla vem num item só, com [quantas] 2. */
data class AulaDoLembrete(
    val disciplina: String,
    val inicio: LocalTime,
    val fim: LocalTime,
    val quantas: Int,
)

/** Um ano letivo com grade, com o que o lembrete precisa dele. */
data class AnoParaLembrar(
    val alunoId: Long,
    val nome: String?,
    val anoLetivo: AnoLetivoDomain,
    val grade: GradeHoraria,
    val disciplinas: List<DisciplinaDomain>,
)

/**
 * Quando toca o lembrete das aulas do [dia], pelo turno. De manhã e no integral, na véspera às 20h. À
 * tarde, no próprio dia às 8h; à noite, no próprio dia às 14h.
 */
fun TipoDeTurno.horaDoLembrete(dia: LocalDate): LocalDateTime = when (this) {
    TipoDeTurno.MANHA, TipoDeTurno.INTEGRAL -> dia.minusDays(1).atTime(LEMBRETE_NA_VESPERA)
    TipoDeTurno.TARDE -> dia.atTime(LEMBRETE_DE_MANHA)
    TipoDeTurno.NOITE -> dia.atTime(LEMBRETE_DE_TARDE)
}

/** Os lembretes do turno que tocam depois de [depoisDe] e até [ate]: o dia das aulas e a hora de cada um. */
fun TipoDeTurno.lembretesEntre(depoisDe: LocalDateTime, ate: LocalDateTime): List<Pair<LocalDate, LocalDateTime>> =
    // O lembrete de um dia toca nele ou na véspera: os dias vão até um depois de [ate]
    generateSequence(depoisDe.toLocalDate()) { it.plusDays(1) }
        .takeWhile { it <= ate.toLocalDate().plusDays(1) }
        .map { dia -> dia to horaDoLembrete(dia) }
        .filter { (_, hora) -> hora > depoisDe && hora <= ate }
        .toList()

/** A hora do próximo lembrete de algum dos [turnos] depois de [depoisDe]; sem turno nenhum, null. */
fun proximoLembrete(turnos: Set<TipoDeTurno>, depoisDe: LocalDateTime): LocalDateTime? =
    // Todo turno tem um lembrete por dia: em dois dias, o próximo sempre aparece
    turnos.flatMap { it.lembretesEntre(depoisDe, depoisDe.plusDays(2)) }.minOfOrNull { (_, hora) -> hora }

/** Os turnos das grades, que dizem a que horas o despertador toca. Uma grade sem aula não tem turno. */
fun turnosDasGrades(grades: Collection<GradeHoraria>): Set<TipoDeTurno> =
    grades.mapNotNull { it.turno()?.tipo }.toSet()

/**
 * Desde quando os lembretes ainda podem tocar: depois do último que tocou ([tocouAte]), sem voltar mais
 * que [ATRASO_DO_DESPERTADOR]. O despertador inexato chega até uma hora depois, e o app aberto nesse
 * meio-tempo marca de novo: assim o lembrete atrasado não se perde nem toca duas vezes. Com o relógio
 * voltado para trás, o [tocouAte] fica no futuro e vale o [agora].
 */
fun inicioDosLembretes(tocouAte: LocalDateTime, agora: LocalDateTime): LocalDateTime =
    maxOf(minOf(tocouAte, agora), agora.minus(ATRASO_DO_DESPERTADOR))

/**
 * Os lembretes de todos os [anos] que tocam depois de [depoisDe] e até [agora]. Cada ano lembra pelo turno
 * da grade, e só os dias do calendário dele que têm alguma aula.
 */
fun lembretesDevidos(anos: List<AnoParaLembrar>, depoisDe: LocalDateTime, agora: LocalDateTime): List<LembreteDasAulas> =
    anos.flatMap { ano ->
        val turno = ano.grade.turno()?.tipo ?: return@flatMap emptyList()
        turno.lembretesEntre(depoisDe, agora)
            .filter { (dia, _) -> dia.year == ano.anoLetivo.ano }
            .mapNotNull { (dia, hora) ->
                val aulas = ano.grade.aulasDoLembrete(dia, ano.disciplinas, ano.anoLetivo.periodo)
                if (aulas.isEmpty()) return@mapNotNull null
                LembreteDasAulas(
                    alunoId = ano.alunoId,
                    anoLetivoId = ano.anoLetivo.id,
                    nome = ano.nome,
                    dia = dia,
                    amanha = hora.toLocalDate() < dia,
                    aulas = aulas,
                )
            }
    }

/**
 * As aulas do [dia] no lembrete: as da grade naquele dia da semana, com a aula dupla num item só. Ficam
 * só as disciplinas que têm aula no dia: nada nas férias, nem fora da parte do ano de cada uma.
 */
fun GradeHoraria.aulasDoLembrete(
    dia: LocalDate,
    disciplinas: List<DisciplinaDomain>,
    periodos: List<PeriodoDomain>,
): List<AulaDoLembrete> {
    val porId = disciplinas.associateBy { it.id }
    return blocosDoDia(dia.dayOfWeek).mapNotNull { bloco ->
        val disciplina = porId[bloco.disciplinaId]?.takeIf { it.temAulaEm(dia, periodos) } ?: return@mapNotNull null
        AulaDoLembrete(disciplina.nome, bloco.inicio, bloco.fim, bloco.quantas)
    }
}

/** Quanto o despertador inexato do Android pode atrasar: do 12 em diante, sem a permissão de alarmes exatos. */
val ATRASO_DO_DESPERTADOR: Duration = Duration.ofHours(1)

private val LEMBRETE_NA_VESPERA = LocalTime.of(20, 0)
private val LEMBRETE_DE_MANHA = LocalTime.of(8, 0)
private val LEMBRETE_DE_TARDE = LocalTime.of(14, 0)
