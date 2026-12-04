package app.jammes.boletim.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import app.jammes.boletim.presentation.ui.components.ItemDaBarra

/**
 * As seções da barra de baixo, na ordem dela. O Boletim é a base do app: a agenda e os horários abrem
 * por cima dele, um de cada vez, e o voltar deles leva de novo ao Boletim, na tela em que ele estava.
 */
enum class Secao(val item: ItemDaBarra) {
    BOLETIM(ItemDaBarra("Boletim", Icons.Outlined.AutoStories, Icons.Filled.AutoStories)),
    AGENDA(ItemDaBarra("Agenda", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth)),
    HORARIOS(ItemDaBarra("Horários", Icons.Outlined.Schedule, Icons.Filled.Schedule)),
}

/**
 * A seção da barra de baixo a que a tela pertence; null nas que abrem por cima de uma seção (os
 * ajustes, o perfil, as notificações), onde a barra sai.
 */
val NavBackStackEntry.secao: Secao?
    get() = when {
        destination.hierarchy.any { it.hasRoute<Routes.Boletim>() } -> Secao.BOLETIM
        destination.hasRoute<Routes.Agenda>() -> Secao.AGENDA
        destination.hasRoute<Routes.Horarios>() -> Secao.HORARIOS
        else -> null
    }

/**
 * O toque num item da barra de baixo. Noutra seção, ela abre. Na que já está aberta, o Boletim volta
 * ao Geral, saindo da disciplina aberta; a agenda e os horários ficam como estão.
 */
fun NavController.tocarNaSecao(secao: Secao, aberta: Secao?) {
    when {
        secao != aberta -> abrirSecao(secao)
        secao == Secao.BOLETIM -> abrirBoletimGeral()
    }
}

/**
 * Abre a [secao], vinda de outra. A agenda e os horários entram no lugar um do outro, sem empilhar;
 * o Boletim é o que fica embaixo deles, então abrir o Boletim é só tirar os dois da frente.
 */
fun NavController.abrirSecao(secao: Secao) {
    when (secao) {
        Secao.BOLETIM -> {
            popBackStack<Routes.Agenda>(inclusive = true)
            popBackStack<Routes.Horarios>(inclusive = true)
        }
        Secao.AGENDA -> navigate(Routes.Agenda) {
            popUpTo<Routes.Horarios> { inclusive = true }
            launchSingleTop = true
        }
        Secao.HORARIOS -> navigate(Routes.Horarios) {
            popUpTo<Routes.Agenda> { inclusive = true }
            launchSingleTop = true
        }
    }
}
