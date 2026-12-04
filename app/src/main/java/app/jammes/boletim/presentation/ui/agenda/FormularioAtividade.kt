package app.jammes.boletim.presentation.ui.agenda

import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.model.PeriodoDomain
import app.jammes.boletim.presentation.ui.components.DiasDoCalendario
import app.jammes.boletim.presentation.ui.disciplina.intervaloDaFinal
import java.io.Serializable
import java.time.LocalDate

/**
 * Os campos do formulário de atividade, do jeito que estão na tela. É Serializable para o
 * rememberSaveable guardar: o que já foi digitado sobrevive a girar a tela. Só o nome é obrigatório;
 * a descrição é opcional, e "feita" só aparece editando.
 */
data class FormularioAtividade(
    val nome: String,
    val descricao: String,
    val data: LocalDate,
    val feita: Boolean,
) : Serializable {

    /** O que impede de gravar, ou null quando dá para gravar. */
    fun problema(): Problema? = if (nome.isBlank()) Problema.SEM_NOME else null

    /** A atividade pronta para gravar, a partir da [original], ou null enquanto houver um [problema]. */
    fun paraGravar(original: AtividadeDomain): AtividadeDomain? {
        if (problema() != null) return null
        return original.copy(
            nome = nome.trim(),
            descricao = descricao.trim().ifEmpty { null },
            data = data,
            concluida = feita,
        )
    }

    /** O que o botão faz com a atividade, que é o que ele diz. */
    fun acao(original: AtividadeDomain): Acao = if (original.id == 0L) Acao.AGENDAR else Acao.SALVAR

    enum class Problema { SEM_NOME }

    enum class Acao(val texto: String) {
        AGENDAR("Agendar atividade"),
        SALVAR("Salvar alterações"),
    }

    companion object {
        /** O formulário com os valores da [atividade], como ela está gravada (ou nova). */
        fun de(atividade: AtividadeDomain) = FormularioAtividade(
            nome = atividade.nome,
            descricao = atividade.descricao.orEmpty(),
            data = atividade.data,
            feita = atividade.concluida,
        )
    }
}

/**
 * Os dias em que uma atividade pode ficar: os do ano letivo, até o fim do ano no calendário, como a
 * final (um trabalho pode ser para entregar depois do último período). Sem períodos, qualquer dia.
 */
internal fun diasDasAtividades(periodos: List<PeriodoDomain>): DiasDoCalendario =
    DiasDoCalendario.de(intervaloDaFinal(periodos))
