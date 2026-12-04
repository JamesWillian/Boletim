package app.jammes.boletim.presentation.ui.disciplina

import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.model.StatusDisciplina
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.usecase.PedirAvaliacaoNaLoja
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Se gravar esta avaliação é um bom momento para pedir a avaliação na loja: ela ganhou nota, e a nota
 * não ficou abaixo da mínima. A final fica de fora: depois dela a tela já pergunta se a disciplina acabou.
 */
internal fun horaDePedirAvaliacaoNaLoja(avaliacao: AvaliacaoDomain, regra: RegraAvaliacaoDomain): Boolean {
    val nota = avaliacao.nota
    if (nota == null || avaliacao.tipo == TipoAvaliacao.FINAL) return false
    val status = statusDaNota(nota, avaliacao.notaMaxima, regra, avaliacao.tipo)
    return status != StatusDisciplina.ABAIXO && status != StatusDisciplina.REPROVADO
}

/**
 * O pedido de avaliação do app na loja depois de uma nota boa. Ele espera o formulário fechar, porque
 * "Outra" grava sem fechar, e vale a última avaliação gravada, que é a nota que a pessoa acabou de ver.
 * O detalhe da disciplina e a agenda, que lançam notas, usam o mesmo.
 */
internal class PedidoNaLojaAoFechar(
    private val scope: CoroutineScope,
    private val pedirAvaliacaoNaLoja: PedirAvaliacaoNaLoja,
) {
    private var pedirAoFechar = false
    private var ultimaGravacao: Job? = null

    /** A [avaliacao] está sendo gravada em [gravacao]. Sem a [regra] (a tela ainda não carregou), não pede. */
    fun gravando(avaliacao: AvaliacaoDomain, regra: RegraAvaliacaoDomain?, gravacao: Job) {
        pedirAoFechar = regra != null && horaDePedirAvaliacaoNaLoja(avaliacao, regra)
        ultimaGravacao = gravacao
    }

    /** O formulário fechou: se for a hora, a loja mostra o cartão de avaliação do app. */
    fun formularioFechou() {
        if (!pedirAoFechar) return
        pedirAoFechar = false
        val gravacao = ultimaGravacao
        scope.launch {
            gravacao?.join() // a nota recém-lançada entra na conta
            pedirAvaliacaoNaLoja()
        }
    }
}
