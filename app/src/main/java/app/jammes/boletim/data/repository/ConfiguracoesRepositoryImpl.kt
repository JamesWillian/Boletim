package app.jammes.boletim.data.repository

import app.jammes.boletim.data.local.preferences.ConfiguracoesPreferences
import app.jammes.boletim.domain.model.Configuracoes
import app.jammes.boletim.domain.model.DisposicaoDoBoletim
import app.jammes.boletim.domain.model.VisaoDaAgenda
import app.jammes.boletim.domain.model.VisaoDosHorarios
import app.jammes.boletim.domain.model.EstiloDasAbas
import app.jammes.boletim.domain.model.Tema
import app.jammes.boletim.domain.repository.ConfiguracoesRepository
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalTime

class ConfiguracoesRepositoryImpl @Inject constructor(
    private val prefs: ConfiguracoesPreferences
) : ConfiguracoesRepository {

    override val configuracoes: Flow<Configuracoes> = prefs.configuracoes

    override suspend fun salvarTema(tema: Tema) = prefs.salvarTema(tema)

    override suspend fun salvarEstiloDasAbas(estilo: EstiloDasAbas) = prefs.salvarEstiloDasAbas(estilo)

    override suspend fun salvarDisposicaoDoBoletim(disposicao: DisposicaoDoBoletim) =
        prefs.salvarDisposicaoDoBoletim(disposicao)

    override suspend fun salvarVisaoDaAgenda(visao: VisaoDaAgenda) = prefs.salvarVisaoDaAgenda(visao)

    override suspend fun salvarVisaoDosHorarios(visao: VisaoDosHorarios) = prefs.salvarVisaoDosHorarios(visao)

    override suspend fun salvarBackupAutomatico(ligado: Boolean) = prefs.salvarBackupAutomatico(ligado)

    override suspend fun salvarNotificacoesAtivas(ativas: Boolean) = prefs.salvarNotificacoesAtivas(ativas)

    override suspend fun editarHorariosDasNotificacoes(mudar: (List<LocalTime>) -> List<LocalTime>) =
        prefs.editarHorariosDasNotificacoes(mudar)

    override val permissaoDeNotificacoesPedida: Flow<Boolean> = prefs.permissaoDeNotificacoesPedida

    override suspend fun marcarPermissaoDeNotificacoesPedida() = prefs.marcarPermissaoDeNotificacoesPedida()

    override suspend fun lembreteDasAulasAte(): Instant? = prefs.lembreteDasAulasAte()

    override suspend fun marcarLembreteDasAulasAte(instante: Instant) = prefs.marcarLembreteDasAulasAte(instante)
}
