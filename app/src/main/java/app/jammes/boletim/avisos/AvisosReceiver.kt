package app.jammes.boletim.avisos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.jammes.boletim.domain.repository.RegistroDeFalhas
import app.jammes.boletim.domain.usecase.AvisarNotificacoes
import app.jammes.boletim.domain.usecase.LembrarAulas
import app.jammes.boletim.domain.usecase.ReagendarAvisos
import app.jammes.boletim.domain.usecase.ReagendarLembreteDasAulas
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.time.ZonedDateTime

/** O despertador do horário das notificações tocou: gera e mostra os avisos, e marca o próximo horário. */
class AvisosReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val dependencias = dependenciasDosAvisos(context)
        emSegundoPlano(dependencias.registroDeFalhas()) {
            try {
                withTimeout(LIMITE_PARA_AVISAR) { dependencias.avisarNotificacoes()(ZonedDateTime.now()) }
            } finally {
                // O próximo fica marcado mesmo se o deste horário falhar ou demorar demais
                withContext(NonCancellable) { dependencias.reagendarAvisos()() }
            }
        }
    }
}

/** O despertador do lembrete das aulas tocou: mostra os lembretes que chegaram e marca o próximo. */
class LembreteDasAulasReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val dependencias = dependenciasDosAvisos(context)
        emSegundoPlano(dependencias.registroDeFalhas()) {
            try {
                withTimeout(LIMITE_PARA_AVISAR) { dependencias.lembrarAulas()(ZonedDateTime.now()) }
            } finally {
                // O próximo fica marcado mesmo se este falhar ou demorar demais
                withContext(NonCancellable) { dependencias.reagendarLembreteDasAulas()() }
            }
        }
    }
}

/**
 * O celular ligou, o relógio ou o fuso mudou, ou o app foi atualizado: os despertadores do Android se
 * perdem ou ficam na hora errada, e precisam ser marcados de novo, o dos avisos e o do lembrete das
 * aulas. Também quando a pessoa libera os alarmes e lembretes: eles, que estavam inexatos, passam a ser exatos.
 */
class ReagendarAvisosReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Só os avisos do sistema que o manifest pede
        if (intent.action !in ACOES_QUE_REAGENDAM) return
        val dependencias = dependenciasDosAvisos(context)
        emSegundoPlano(dependencias.registroDeFalhas()) {
            // Um não deixa de ser marcado porque o outro falhou
            try {
                dependencias.reagendarAvisos()()
            } finally {
                dependencias.reagendarLembreteDasAulas()()
            }
        }
    }
}

private val ACOES_QUE_REAGENDAM = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    // AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED, que só existe do Android 12 em diante
    "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
)

/** O que os receivers usam, tirado do Hilt: eles não são criados por ele. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DependenciasDosAvisos {
    fun avisarNotificacoes(): AvisarNotificacoes
    fun reagendarAvisos(): ReagendarAvisos
    fun lembrarAulas(): LembrarAulas
    fun reagendarLembreteDasAulas(): ReagendarLembreteDasAulas
    fun registroDeFalhas(): RegistroDeFalhas
}

private fun dependenciasDosAvisos(context: Context): DependenciasDosAvisos =
    EntryPointAccessors.fromApplication(context.applicationContext, DependenciasDosAvisos::class.java)

/**
 * Roda [bloco] fora da thread principal, com o receiver vivo até ele terminar. Uma falha fica no log e
 * no [registro], em vez de derrubar o app em segundo plano.
 */
private fun BroadcastReceiver.emSegundoPlano(registro: RegistroDeFalhas, bloco: suspend () -> Unit) {
    val pendente = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        try {
            bloco()
        } catch (e: Exception) {
            Log.e(TAG, "Os avisos falharam", e)
            registro.registrar(e)
        } finally {
            pendente.finish()
        }
    }
}

// O Android dá uns 10 segundos a um receiver; marcar o próximo horário fica com a folga
private const val LIMITE_PARA_AVISAR = 8_000L
private const val TAG = "Avisos"
