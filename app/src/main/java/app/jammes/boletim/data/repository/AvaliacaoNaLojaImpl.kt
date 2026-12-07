package app.jammes.boletim.data.repository

import app.jammes.boletim.data.local.preferences.AvaliacaoNaLojaPreferences
import app.jammes.boletim.domain.model.RespostasAoConvite
import app.jammes.boletim.domain.repository.AvaliacaoNaLoja
import jakarta.inject.Inject
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class AvaliacaoNaLojaImpl @Inject constructor(
    private val prefs: AvaliacaoNaLojaPreferences
) : AvaliacaoNaLoja {

    override suspend fun respostas(): RespostasAoConvite = prefs.respostas.first()

    override suspend fun aceitou() = prefs.salvarAceite()

    override suspend fun recusou(dia: LocalDate) = prefs.salvarRecusa(dia)
}
