package app.jammes.boletim.presentation.ui.agenda

import app.jammes.boletim.domain.model.ItemDaAgenda
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.domain.model.SituacaoNaAgenda
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.model.TipoPeriodo
import app.jammes.boletim.domain.model.periodoComAulaEm
import app.jammes.boletim.domain.model.situacao
import app.jammes.boletim.presentation.ui.anoletivo.dataCurta
import app.jammes.boletim.presentation.ui.anoletivo.nomeDoPeriodo
import java.time.LocalDate
import java.time.YearMonth

// Os textos da agenda. Ficam fora das telas para serem testados sem o Android.

/** As letras dos dias no alto da grade do mês, de domingo a sábado. */
internal val LETRAS_DOS_DIAS = listOf("D", "S", "T", "Q", "Q", "S", "S")

private val NOMES_DOS_DIAS = listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo")

private val DIAS_DA_SEMANA_CURTOS = listOf("seg", "ter", "qua", "qui", "sex", "sáb", "dom")

/** "qua": o dia da semana em três letras, como no resto do app. */
internal fun diaDaSemanaCurto(dia: LocalDate): String = DIAS_DA_SEMANA_CURTOS[dia.dayOfWeek.value - 1]

private val MESES_POR_EXTENSO = listOf(
    "janeiro", "fevereiro", "março", "abril", "maio", "junho",
    "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
)

/** "Dezembro 2026". */
internal fun tituloDoMes(mes: YearMonth): String =
    "${MESES_POR_EXTENSO[mes.monthValue - 1].replaceFirstChar { it.uppercase() }} ${mes.year}"

/** "Quinta, 3 de dezembro". */
internal fun tituloDoDia(dia: LocalDate): String =
    "${NOMES_DOS_DIAS[dia.dayOfWeek.value - 1]}, ${dia.dayOfMonth} de ${MESES_POR_EXTENSO[dia.monthValue - 1]}"

/** "29 nov – 5 dez"; no mesmo mês, "1 – 7 dez"; virando o ano, os dois lados com o ano dele. */
internal fun tituloDaSemana(semana: List<LocalDate>): String {
    val inicio = semana.first()
    val fim = semana.last()
    return when {
        inicio.year != fim.year -> "${dataCurta(inicio, null)} – ${dataCurta(fim, null)}"
        inicio.month == fim.month -> "${inicio.dayOfMonth} – ${dataCurta(fim, fim.year)}"
        else -> "${dataCurta(inicio, inicio.year)} – ${dataCurta(fim, fim.year)}"
    }
}

/**
 * O período embaixo do título de cada visão: o do dia [escolhido] ou, quando ele não tem aula, o do
 * primeiro dos [dias] do intervalo (a semana, o mês) que tem ("4º Bimestre"). Nenhum com aula, "Sem aula".
 */
internal fun periodoDoIntervalo(
    escolhido: LocalDate,
    dias: Iterable<LocalDate>,
    periodos: List<PeriodoDomain>,
    tipo: TipoPeriodo,
): String {
    val periodo = periodos.periodoComAulaEm(escolhido) ?: dias.firstNotNullOfOrNull { periodos.periodoComAulaEm(it) }
    return periodo?.let { nomeDoPeriodo(it.periodo, tipo) } ?: "Sem aula"
}

/**
 * A linha de baixo de um item: a matéria e o que ele é ("Matemática · Recuperação", "Português ·
 * Atividade"). Nas listas de vários dias, a data vai na coluna da esquerda.
 */
internal fun detalheDoItem(item: ItemDaAgenda): String {
    val oQueE = when (item) {
        is ItemDaAgenda.Avaliacao -> item.avaliacao.tipo.takeIf { it != TipoAvaliacao.NORMAL }?.displayname
        is ItemDaAgenda.Atividade -> "Atividade"
    }
    return listOfNotNull(item.disciplina.nome, oQueE).joinToString(" · ")
}

/** "1 agendada", "3 agendadas": a contagem com a palavra certa. */
internal fun contagem(quantos: Int, singular: String, plural: String): String =
    if (quantos == 1) "1 $singular" else "$quantos $plural"

/**
 * O resumo de uma semana, em pílulas: quantas avaliações estão agendadas, quantas passaram sem a nota e
 * quantas atividades já foram feitas. Só as que têm alguma coisa.
 */
internal fun resumoDaSemana(itens: List<ItemDaAgenda>, hoje: LocalDate): List<Pair<SituacaoNaAgenda, String>> {
    val situacoes = itens.map { it.situacao(hoje) }
    val agendadas = situacoes.count { it == SituacaoNaAgenda.AGENDADA }
    val semNota = situacoes.count { it == SituacaoNaAgenda.SEM_NOTA }
    val atividades = itens.count { it is ItemDaAgenda.Atividade }
    val feitas = situacoes.count { it == SituacaoNaAgenda.FEITA }
    return listOfNotNull(
        (SituacaoNaAgenda.AGENDADA to contagem(agendadas, "agendada", "agendadas")).takeIf { agendadas > 0 },
        (SituacaoNaAgenda.SEM_NOTA to contagem(semNota, "sem nota", "sem nota")).takeIf { semNota > 0 },
        (SituacaoNaAgenda.FEITA to "$feitas de ${contagem(atividades, "atividade", "atividades")}").takeIf { atividades > 0 },
    )
}

/**
 * O que o leitor de tela diz de um dia na grade: "Quinta, 3 de dezembro, hoje, 2 avaliações e 1
 * atividade"; sem nada, "nada marcado"; fora dos períodos, também "sem aula".
 */
internal fun descricaoDoDia(dia: LocalDate, hoje: LocalDate, itens: List<ItemDaAgenda>, semAula: Boolean): String {
    val avaliacoes = itens.count { it is ItemDaAgenda.Avaliacao }
    val atividades = itens.size - avaliacoes
    val marcado = listOfNotNull(
        contagem(avaliacoes, "avaliação", "avaliações").takeIf { avaliacoes > 0 },
        contagem(atividades, "atividade", "atividades").takeIf { atividades > 0 },
    ).joinToString(" e ").ifEmpty { "nada marcado" }
    return listOfNotNull(
        tituloDoDia(dia),
        "hoje".takeIf { dia == hoje },
        "sem aula".takeIf { semAula },
        marcado,
    ).joinToString(", ")
}
