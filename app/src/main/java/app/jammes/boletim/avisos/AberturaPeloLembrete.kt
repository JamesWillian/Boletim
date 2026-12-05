package app.jammes.boletim.avisos

import android.content.Context
import android.content.Intent
import app.jammes.boletim.MainActivity
import java.time.LocalDate

/**
 * O toque no lembrete das aulas abre os horários do aluno e do ano letivo dele, no dia das aulas. Aqui
 * ficam o intent que o lembrete leva e a leitura dele na MainActivity, como no [AberturaPeloAviso].
 */
object AberturaPeloLembrete {

    private const val ACAO = "app.jammes.boletim.ABRIR_HORARIOS"
    private const val EXTRA_ALUNO = "aluno_id"
    private const val EXTRA_ANO_LETIVO = "ano_letivo_id"
    private const val EXTRA_DIA = "dia" // em dias desde 1970

    fun intent(context: Context, alunoId: Long, anoLetivoId: Long, dia: LocalDate): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(ACAO)
            // Com o app aberto, a mesma tela recebe o pedido, em vez de outra abrir por cima dela
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_ALUNO, alunoId)
            .putExtra(EXTRA_ANO_LETIVO, anoLetivoId)
            .putExtra(EXTRA_DIA, dia.toEpochDay())

    /**
     * O que o [intent] pede: os horários de um dia. null quando ele não veio do lembrete, ou quando o
     * app foi reaberto pelos recentes, que repetem o intent do toque.
     */
    fun ler(intent: Intent): Pedido? {
        if (intent.action != ACAO) return null
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        return Pedido(
            alunoId = intent.getLongExtra(EXTRA_ALUNO, 0L),
            anoLetivoId = intent.getLongExtra(EXTRA_ANO_LETIVO, 0L),
            dia = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_DIA, 0L)),
        )
    }

    /** Abrir os horários do ano letivo [anoLetivoId], do aluno [alunoId], no [dia]. */
    data class Pedido(val alunoId: Long, val anoLetivoId: Long, val dia: LocalDate)
}
