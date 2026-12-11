package app.jammes.boletim.presentation.ui.horarios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import app.jammes.boletim.domain.model.VisaoDosHorarios
import app.jammes.boletim.presentation.ui.components.OpcaoDoSeletor
import app.jammes.boletim.presentation.ui.components.SeletorEmPilula
import kotlinx.coroutines.delay
import java.time.LocalDateTime

/** Dia ou semana: o seletor do topo nos horários, no lugar dos períodos do Boletim. */
@Composable
fun SeletorDaVisaoDosHorarios(
    visao: VisaoDosHorarios,
    onEscolher: (VisaoDosHorarios) -> Unit,
    modifier: Modifier = Modifier,
) {
    SeletorEmPilula(
        opcoes = OPCOES_DA_VISAO,
        selecionada = visao.ordinal,
        onSelecionar = { onEscolher(VisaoDosHorarios.entries[it]) },
        modifier = modifier,
    )
}

private val OPCOES_DA_VISAO = VisaoDosHorarios.entries.map { visao ->
    OpcaoDoSeletor(
        when (visao) {
            VisaoDosHorarios.DIA -> "Dia"
            VisaoDosHorarios.SEMANA -> "Semana"
        }
    )
}

/**
 * A data e a hora de agora, que muda na virada de cada minuto: o card da matéria acompanha a próxima
 * aula e as aulas já dadas, sem contar os minutos na tela.
 */
@Composable
internal fun rememberAgora(): LocalDateTime {
    val agora by produceState(LocalDateTime.now()) {
        while (true) {
            val instante = LocalDateTime.now()
            value = instante
            // Até o próximo minuto cheio, com uma folga para não acordar um instante antes dele
            delay(MINUTO - (instante.second * 1_000L + instante.nano / 1_000_000L) + 50L)
        }
    }
    return agora
}

private const val MINUTO = 60_000L
