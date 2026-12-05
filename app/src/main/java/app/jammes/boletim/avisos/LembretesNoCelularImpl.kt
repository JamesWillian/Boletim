package app.jammes.boletim.avisos

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.jammes.boletim.R
import app.jammes.boletim.domain.model.LembreteDasAulas
import app.jammes.boletim.domain.repository.LembretesNoCelular
import app.jammes.boletim.presentation.ui.theme.BoletimColors
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.time.Duration
import java.time.ZonedDateTime

/**
 * O lembrete das aulas na barra do celular, no canal das aulas: uma notificação por ano letivo, que toca
 * e sai sozinha quando a última aula do dia acaba. Fechado, mostra as matérias; aberto, uma aula por linha.
 */
@Singleton
class LembretesNoCelularImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : LembretesNoCelular {

    private val gerente = NotificationManagerCompat.from(context)

    override fun podeMostrar(): Boolean = notificacoesLiberadas(context, CANAL_DAS_AULAS)

    @SuppressLint("MissingPermission") // podeMostrar() confere a permissão antes
    override fun mostrar(lembrete: LembreteDasAulas) {
        if (lembrete.aulas.isEmpty() || !podeMostrar()) return
        criarCanalDasAulas(context)
        gerente.notify(TAG_DAS_AULAS, idDoAno(lembrete.anoLetivoId), notificacao(lembrete))
    }

    private fun notificacao(lembrete: LembreteDasAulas): Notification {
        val agora = ZonedDateTime.now()
        val fimDasAulas = lembrete.dia.atTime(lembrete.aulas.last().fim).atZone(agora.zone)
        return NotificationCompat.Builder(context, CANAL_DAS_AULAS)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setColor(BoletimColors.Primary.toArgb())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentTitle(tituloDoLembrete(lembrete))
            .setContentText(textoDoLembrete(lembrete))
            // No cabeçalho, ao lado do nome do app: de qual aluno é. Com um aluno só, nada
            .setSubText(lembrete.nome)
            .setStyle(NotificationCompat.BigTextStyle().bigText(linhasDoLembrete(lembrete).joinToString("\n")))
            .apply {
                // Depois da última aula, o lembrete não serve mais e sai da barra
                val ateOFim = Duration.between(agora, fimDasAulas)
                if (!ateOFim.isNegative) setTimeoutAfter(ateOFim.toMillis())
            }
            .setContentIntent(abrirHorarios(lembrete))
            .setAutoCancel(true)
            .build()
    }

    /** O toque abre os horários do aluno, no dia das aulas. Cada ano letivo tem o seu PendingIntent. */
    private fun abrirHorarios(lembrete: LembreteDasAulas): PendingIntent =
        PendingIntent.getActivity(
            context,
            idDoAno(lembrete.anoLetivoId),
            AberturaPeloLembrete.intent(context, lembrete.alunoId, lembrete.anoLetivoId, lembrete.dia),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    // Os ids do Room começam em 1 e não chegam perto do limite de um Int
    private fun idDoAno(anoLetivoId: Long): Int = anoLetivoId.toInt()
}
