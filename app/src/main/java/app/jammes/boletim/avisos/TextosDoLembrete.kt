package app.jammes.boletim.avisos

import app.jammes.boletim.domain.model.LembreteDasAulas
import app.jammes.boletim.presentation.ui.horarios.contagemDeAulas
import app.jammes.boletim.presentation.ui.horarios.hora

/** "Aulas de amanhã", quando o lembrete chega na véspera; "Aulas de hoje", no próprio dia. */
internal fun tituloDoLembrete(lembrete: LembreteDasAulas): String =
    if (lembrete.amanha) "Aulas de amanhã" else "Aulas de hoje"

/** A linha do lembrete fechado: as matérias do dia, na ordem e sem repetir ("Matemática, Português e História"). */
internal fun textoDoLembrete(lembrete: LembreteDasAulas): String {
    val materias = lembrete.aulas.map { it.disciplina }.distinct()
    return if (materias.size < 2) materias.joinToString() else materias.dropLast(1).joinToString(", ") + " e " + materias.last()
}

/** O lembrete aberto: uma aula por linha, com a hora, e a dupla diz quantas são ("7h00 Matemática (2 aulas)"). */
internal fun linhasDoLembrete(lembrete: LembreteDasAulas): List<String> =
    lembrete.aulas.map { aula ->
        val quantas = if (aula.quantas > 1) " (${contagemDeAulas(aula.quantas)})" else ""
        "${hora(aula.inicio)} ${aula.disciplina}$quantas"
    }
