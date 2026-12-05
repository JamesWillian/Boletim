package app.jammes.boletim.avisos

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.jammes.boletim.domain.repository.AgendaDoLembrete
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.time.ZonedDateTime

/**
 * O despertador do lembrete das aulas, no AlarmManager, exato ou não como o dos avisos
 * ([marcarDespertador]). Ele tem o próprio receiver: marcar um não tira o outro.
 */
@Singleton
class AgendaDoLembreteImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AgendaDoLembrete {

    private val alarmes = context.getSystemService(AlarmManager::class.java)

    override fun marcar(quando: ZonedDateTime) {
        alarmes.marcarDespertador(quando, despertar())
    }

    override fun desmarcar() {
        alarmes.cancel(despertar())
    }

    // Sempre o mesmo, para o novo tomar o lugar do anterior
    private fun despertar(): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, LembreteDasAulasReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
