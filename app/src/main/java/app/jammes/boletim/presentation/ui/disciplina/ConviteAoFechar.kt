package app.jammes.boletim.presentation.ui.disciplina

import app.jammes.boletim.domain.model.AvaliacaoDomain
import app.jammes.boletim.domain.model.RegraAvaliacaoDomain
import app.jammes.boletim.domain.model.StatusDisciplina
import app.jammes.boletim.domain.model.TipoAvaliacao
import app.jammes.boletim.domain.usecase.ConviteParaAvaliar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Se gravar esta avaliação é um bom momento para o convite de avaliar o app na loja: ela ganhou nota, e
 * a nota não ficou abaixo da mínima. A final fica de fora: depois dela a tela já pergunta se a
 * disciplina acabou.
 */
internal fun horaDeConvidarParaAvaliar(avaliacao: AvaliacaoDomain, regra: RegraAvaliacaoDomain): Boolean {
    val nota = avaliacao.nota
    if (nota == null || avaliacao.tipo == TipoAvaliacao.FINAL) return false
    val status = statusDaNota(nota, avaliacao.notaMaxima, regra, avaliacao.tipo)
    return status != StatusDisciplina.ABAIXO && status != StatusDisciplina.REPROVADO
}

/** O tempo da folha terminar de descer e a nota aparecer na tela antes do convite. */
private const val ESPERA_ANTES_DO_CONVITE_MS = 600L

/**
 * O convite para avaliar o app na loja depois de uma nota boa. Ele espera o formulário fechar, porque
 * "Outra" grava sem fechar, e vale a última avaliação gravada, que é a nota que a pessoa acabou de ver.
 * O detalhe da disciplina e a agenda, que lançam notas, usam o mesmo.
 */
internal class ConviteAoFechar(
    private val scope: CoroutineScope,
    private val convite: ConviteParaAvaliar,
    private val espera: Long = ESPERA_ANTES_DO_CONVITE_MS,
) {
    private val _aberto = MutableStateFlow(false)

    /** Se a tela mostra o convite agora. */
    val aberto: StateFlow<Boolean> = _aberto.asStateFlow()

    private var convidarAoFechar = false
    private var ultimaGravacao: Job? = null

    /** A [avaliacao] está sendo gravada em [gravacao]. Sem a [regra] (a tela ainda não carregou), não convida. */
    fun gravando(avaliacao: AvaliacaoDomain, regra: RegraAvaliacaoDomain?, gravacao: Job) {
        convidarAoFechar = regra != null && horaDeConvidarParaAvaliar(avaliacao, regra)
        ultimaGravacao = gravacao
    }

    /** O formulário fechou: se for a hora, o convite abre um instante depois. */
    fun formularioFechou() {
        if (!convidarAoFechar) return
        convidarAoFechar = false
        val gravacao = ultimaGravacao
        scope.launch {
            gravacao?.join() // a nota recém-lançada entra na conta
            if (convite.deveConvidar()) {
                delay(espera)
                _aberto.value = true
            }
        }
    }

    /** Avaliar: o convite não volta. A página da loja, quem abre é a tela. */
    fun avaliar() {
        if (_aberto.compareAndSet(expect = true, update = false)) scope.launch { convite.aceitar() }
    }

    /** "Agora não", o toque fora do convite ou o voltar: ele volta mais tarde. */
    fun agoraNao() {
        if (_aberto.compareAndSet(expect = true, update = false)) scope.launch { convite.recusar() }
    }
}
