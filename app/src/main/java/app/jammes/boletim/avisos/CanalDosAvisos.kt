package app.jammes.boletim.avisos

import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat

// Os avisos do celular são uma notificação por aluno, todas no mesmo grupo, e o resumo do grupo. Cada
// uma é achada pela tag e pelo id: a do aluno tem o id dele, e o resumo, um id que nenhum aluno tem
internal const val CANAL_DOS_AVISOS = "avisos"
internal const val GRUPO_DOS_AVISOS = "app.jammes.boletim.AVISOS"
internal const val TAG_DO_ALUNO = "aluno"
internal const val TAG_DO_RESUMO = "resumo"
internal const val ID_DO_RESUMO = 0

// O lembrete das aulas tem um canal à parte, e cada ano letivo, o seu: a tag é a das aulas e o id, o do ano
internal const val CANAL_DAS_AULAS = "aulas"
internal const val TAG_DAS_AULAS = "aulas"

/**
 * O canal dos avisos, que aparece nas configurações do Android como "Avisos do Boletim Escolar". Criar de
 * novo não muda o que a pessoa já ajustou nele, então dá para chamar sempre que o app abre.
 */
fun criarCanalDosAvisos(context: Context) {
    NotificationManagerCompat.from(context).createNotificationChannel(
        NotificationChannelCompat.Builder(CANAL_DOS_AVISOS, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName("Avisos do Boletim Escolar")
            .setDescription("Provas chegando, notas para lançar, médias abaixo da mínima e faltas")
            .build()
    )
}

/**
 * O canal do lembrete das aulas, à parte do dos avisos: nas configurações do Android, dá para desligar um
 * sem o outro. Como o dos avisos, criar de novo não muda o que a pessoa ajustou.
 */
fun criarCanalDasAulas(context: Context) {
    NotificationManagerCompat.from(context).createNotificationChannel(
        NotificationChannelCompat.Builder(CANAL_DAS_AULAS, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName("Aulas do dia")
            .setDescription(
                "As aulas de cada dia: na véspera, para quem estuda de manhã ou em tempo integral; " +
                    "no próprio dia, para quem estuda à tarde ou à noite"
            )
            .build()
    )
}

/**
 * Se o Android deixa o app mostrar notificações no [canal]: a permissão (do Android 13 em diante), as
 * notificações do app ligadas e o canal ligado.
 */
fun notificacoesLiberadas(context: Context, canal: String = CANAL_DOS_AVISOS): Boolean {
    val gerente = NotificationManagerCompat.from(context)
    if (!gerente.areNotificationsEnabled()) return false
    // Antes de o canal existir, vale o que o app inteiro diz
    val doCanal = gerente.getNotificationChannelCompat(canal) ?: return true
    return doCanal.importance != NotificationManagerCompat.IMPORTANCE_NONE
}
