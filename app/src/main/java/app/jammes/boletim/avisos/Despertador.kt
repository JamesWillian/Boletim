package app.jammes.boletim.avisos

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.os.Build
import java.time.ZonedDateTime

/**
 * Marca o [despertar] para [quando]. Acorda o app mesmo com o celular parado há horas (Doze).
 *
 * É exato quando o Android deixa sem perguntar nada à pessoa: até o Android 11, sempre; no 12 e no
 * 13, com a permissão de alarmes e lembretes, que vem ligada. Do 14 em diante ela vem desligada, e o
 * despertador fica inexato: o Android pode atrasar até uma hora, o que pode cair no horário das aulas.
 */
@SuppressLint("MissingPermission") // podeSerExato() confere a permissão antes
internal fun AlarmManager.marcarDespertador(quando: ZonedDateTime, despertar: PendingIntent) {
    val millis = quando.toInstant().toEpochMilli()
    if (podeSerExato()) {
        setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, despertar)
    } else {
        setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, despertar)
    }
}

private fun AlarmManager.podeSerExato(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || canScheduleExactAlarms()
