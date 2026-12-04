package app.jammes.boletim.domain.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * O ano letivo visto pela agenda: as avaliações com data e as atividades de todas as disciplinas, em
 * ordem de dia, com o que a tela precisa para mostrar e editar cada uma.
 */
data class Agenda(
    val disciplinas: List<DisciplinaDomain>, // as do ano, na ordem das abas
    val periodos: List<PeriodoDomain>,
    val tipoPeriodo: TipoPeriodo,
    val itens: List<ItemDaAgenda>, // por dia; no mesmo dia, as avaliações antes das atividades
    val regras: List<RegraAvaliacaoDomain>,
    // Todas as do ano, até as sem data: o formulário vê por elas se cabe uma recuperação ou uma final
    val avaliacoes: List<AvaliacaoDomain>,
) {
    /** As disciplinas que ainda aceitam lançamentos: as finalizadas ficam só para ler. */
    val disciplinasAbertas: List<DisciplinaDomain>
        get() = disciplinas.filter { it.ativa }
}

/** Uma coisa marcada num dia da agenda: uma avaliação ou uma atividade, de uma disciplina. */
sealed interface ItemDaAgenda {
    val disciplina: DisciplinaDomain
    val data: LocalDate
    val nome: String
    val descricao: String?

    /**
     * Uma avaliação no dia dela. [media] é a da disciplina no [periodo] da avaliação, como está agora
     * (com a recuperação, se for maior); na final, que não tem período, a do ano. null sem nota ainda.
     */
    data class Avaliacao(
        val avaliacao: AvaliacaoDomain,
        override val disciplina: DisciplinaDomain,
        override val data: LocalDate,
        val periodo: PeriodoDomain?,
        val regra: RegraAvaliacaoDomain,
        val media: Double?,
    ) : ItemDaAgenda {
        override val nome: String get() = avaliacao.nome
        override val descricao: String? get() = avaliacao.descricao
    }

    /** Uma atividade no dia da entrega. */
    data class Atividade(
        val atividade: AtividadeDomain,
        override val disciplina: DisciplinaDomain,
    ) : ItemDaAgenda {
        override val data: LocalDate get() = atividade.data
        override val nome: String get() = atividade.nome
        override val descricao: String? get() = atividade.descricao
    }
}

/** Como um item da agenda está, que dá a cor e o ícone dele. */
enum class SituacaoNaAgenda {
    AGENDADA, // avaliação sem nota, de hoje em diante
    SEM_NOTA, // avaliação sem nota, de um dia que já passou: falta lançar
    COM_NOTA, // avaliação com a nota lançada
    A_FAZER, // atividade não feita, de hoje em diante
    ATRASADA, // atividade não feita, de um dia que já passou
    FEITA, // atividade feita
}

fun ItemDaAgenda.situacao(hoje: LocalDate): SituacaoNaAgenda = when (this) {
    is ItemDaAgenda.Avaliacao -> when {
        avaliacao.nota != null -> SituacaoNaAgenda.COM_NOTA
        data < hoje -> SituacaoNaAgenda.SEM_NOTA
        else -> SituacaoNaAgenda.AGENDADA
    }
    is ItemDaAgenda.Atividade -> when {
        atividade.concluida -> SituacaoNaAgenda.FEITA
        data < hoje -> SituacaoNaAgenda.ATRASADA
        else -> SituacaoNaAgenda.A_FAZER
    }
}

/** Só os itens da disciplina [disciplinaId], a da aba aberta; null, todos. */
fun List<ItemDaAgenda>.daDisciplina(disciplinaId: Long?): List<ItemDaAgenda> =
    if (disciplinaId == null) this else filter { it.disciplina.id == disciplinaId }

/**
 * Tudo o que está marcado nos próximos [quantos] dias com alguma coisa, depois de [dia] (ele não conta),
 * na ordem da agenda. Um dia entra inteiro, com todos os itens dele.
 */
fun List<ItemDaAgenda>.dosProximosDias(dia: LocalDate, quantos: Int): List<ItemDaAgenda> {
    val dias = asSequence().map { it.data }.filter { it > dia }.distinct().take(quantos).toSet()
    return filter { it.data in dias }
}

// O calendário ---------------------------------------------------------------------------------

/** Os sete dias da semana de [dia], de domingo a sábado, como nos calendários do Brasil. */
fun semanaDe(dia: LocalDate): List<LocalDate> {
    // DayOfWeek vai de segunda (1) a domingo (7): o resto da divisão por 7 é quantos dias o domingo ficou para trás
    val domingo = dia.minusDays((dia.dayOfWeek.value % 7).toLong())
    return (0L..6L).map { domingo.plusDays(it) }
}

/** A grade do [mes]: do domingo da semana do dia 1 ao sábado da do último dia, de 4 a 6 semanas inteiras. */
fun gradeDoMes(mes: YearMonth): List<LocalDate> {
    val inicio = semanaDe(mes.atDay(1)).first()
    val fim = semanaDe(mes.atEndOfMonth()).last()
    return generateSequence(inicio) { it.plusDays(1) }.takeWhile { it <= fim }.toList()
}

/** Os dias do [mes], do 1 ao último. */
fun diasDoMes(mes: YearMonth): List<LocalDate> = (1..mes.lengthOfMonth()).map(mes::atDay)

/** O período em que o [dia] cai; null fora de todos (férias, recesso, antes ou depois do ano letivo). */
fun List<PeriodoDomain>.periodoComAulaEm(dia: LocalDate): PeriodoDomain? =
    firstOrNull { dia in it.dataInicio..it.dataFim }

/** O [dia] não cai em nenhum período: não tem aula. Sem nenhum período, não dá para saber, e conta como tendo. */
fun List<PeriodoDomain>.semAula(dia: LocalDate): Boolean = isNotEmpty() && periodoComAulaEm(dia) == null
