package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.jammes.boletim.presentation.ui.components.EstadoVazio

/**
 * Os horários das aulas. A tela ainda não existe: por enquanto, a seção só conta o que vem aí, para a
 * barra de baixo já ter o lugar dela.
 */
@Composable
fun HorariosScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EstadoVazio(
            icone = Icons.Outlined.Schedule,
            titulo = "Os horários vêm aí",
            mensagem = "Aqui vai ficar a grade da semana, com o horário de cada aula.",
        )
    }
}
