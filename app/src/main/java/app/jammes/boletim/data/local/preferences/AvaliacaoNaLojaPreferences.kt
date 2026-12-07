package app.jammes.boletim.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.jammes.boletim.domain.model.RespostasAoConvite
import app.jammes.boletim.domain.usecase.DIAS_DE_ESPERA_DEPOIS_DA_RECUSA
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

// Separado das dicas: este não é da pessoa dispensar, é o app lembrando o que ela respondeu ao convite
private val Context.dataStore by preferencesDataStore(name = "avaliacao_na_loja")

@Singleton
class AvaliacaoNaLojaPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ACEITOU = booleanPreferencesKey("aceitou")
        val RECUSAS = intPreferencesKey("recusas")
        val ULTIMA_RECUSA = longPreferencesKey("ultima_recusa") // o dia, em LocalDate.toEpochDay

        // De quando o app mostrava o cartão de avaliação do Google direto: o dia do último pedido
        val ULTIMO_PEDIDO = longPreferencesKey("ultimo_pedido")
    }

    val respostas: Flow<RespostasAoConvite> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> prefs.respostasGravadas() }
        .distinctUntilChanged()

    suspend fun salvarAceite() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACEITOU] = true
            prefs.remove(Keys.ULTIMO_PEDIDO)
        }
    }

    suspend fun salvarRecusa(dia: LocalDate) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RECUSAS] = prefs.respostasGravadas().recusas + 1
            prefs[Keys.ULTIMA_RECUSA] = dia.toEpochDay()
            prefs.remove(Keys.ULTIMO_PEDIDO)
        }
    }

    private fun Preferences.respostasGravadas() = lerRespostas(
        aceitou = this[Keys.ACEITOU],
        recusas = this[Keys.RECUSAS],
        ultimaRecusa = this[Keys.ULTIMA_RECUSA],
        ultimoPedido = this[Keys.ULTIMO_PEDIDO],
    )
}

/**
 * As respostas gravadas, com os dias em LocalDate.toEpochDay. O app de antes não convidava: mostrava o
 * cartão do Google e guardava só o dia (ultimoPedido). Esse dia vale como uma recusa já na espera mais
 * longa, perto dos 4 meses que o cartão esperava, e sai na próxima resposta.
 */
internal fun lerRespostas(aceitou: Boolean?, recusas: Int?, ultimaRecusa: Long?, ultimoPedido: Long?): RespostasAoConvite =
    if (aceitou == null && recusas == null && ultimoPedido != null) {
        RespostasAoConvite(recusas = DIAS_DE_ESPERA_DEPOIS_DA_RECUSA.size, ultimaRecusa = LocalDate.ofEpochDay(ultimoPedido))
    } else {
        RespostasAoConvite(
            aceitou = aceitou ?: false,
            recusas = recusas ?: 0,
            ultimaRecusa = ultimaRecusa?.let(LocalDate::ofEpochDay),
        )
    }
