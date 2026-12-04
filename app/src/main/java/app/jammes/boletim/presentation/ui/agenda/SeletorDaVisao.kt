package app.jammes.boletim.presentation.ui.agenda

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.jammes.boletim.domain.model.VisaoDaAgenda
import app.jammes.boletim.presentation.ui.components.OpcaoDoSeletor
import app.jammes.boletim.presentation.ui.components.SeletorEmPilula

/** Dia, semana ou mês: o seletor do topo na agenda, no lugar dos períodos do Boletim. */
@Composable
fun SeletorDaVisao(
    visao: VisaoDaAgenda,
    onEscolher: (VisaoDaAgenda) -> Unit,
    modifier: Modifier = Modifier,
) {
    SeletorEmPilula(
        opcoes = OPCOES_DA_VISAO,
        selecionada = visao.ordinal,
        onSelecionar = { onEscolher(VisaoDaAgenda.entries[it]) },
        modifier = modifier,
    )
}

private val OPCOES_DA_VISAO = VisaoDaAgenda.entries.map { visao ->
    OpcaoDoSeletor(
        when (visao) {
            VisaoDaAgenda.DIA -> "Dia"
            VisaoDaAgenda.SEMANA -> "Semana"
            VisaoDaAgenda.MES -> "Mês"
        }
    )
}
