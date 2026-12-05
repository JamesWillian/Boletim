package app.jammes.boletim.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.preferencesDataStoreFile
import app.jammes.boletim.domain.model.Configuracoes
import app.jammes.boletim.domain.model.DisposicaoDoBoletim
import app.jammes.boletim.domain.model.VisaoDaAgenda
import app.jammes.boletim.domain.model.VisaoDosHorarios
import app.jammes.boletim.domain.model.EstiloDasAbas
import app.jammes.boletim.domain.model.HORARIOS_PADRAO
import app.jammes.boletim.domain.model.Tema
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

// Separado do contexto, como as dicas: são preferências da pessoa, não do aluno aberto
private const val NOME_DO_DATASTORE = "configuracoes"

private val Context.dataStore by preferencesDataStore(name = NOME_DO_DATASTORE)

/** O arquivo das preferências: é o que vai para a nuvem com o backup automático desligado. */
internal fun Context.arquivoDasConfiguracoes(): File = preferencesDataStoreFile(NOME_DO_DATASTORE)

@Singleton
class ConfiguracoesPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // Gravados pelo nome do enum. Um nome que não existe mais volta ao padrão
    private object Keys {
        val TEMA = stringPreferencesKey("tema")
        val ESTILO_DAS_ABAS = stringPreferencesKey("estilo_das_abas")
        val DISPOSICAO_DO_BOLETIM = stringPreferencesKey("disposicao_do_boletim")
        val VISAO_DA_AGENDA = stringPreferencesKey("visao_da_agenda")
        val VISAO_DOS_HORARIOS = stringPreferencesKey("visao_dos_horarios")
        val BACKUP_AUTOMATICO = booleanPreferencesKey("backup_automatico")
        val NOTIFICACOES_ATIVAS = booleanPreferencesKey("notificacoes_ativas")
        val HORARIOS_DAS_NOTIFICACOES = stringSetPreferencesKey("horarios_das_notificacoes") // "19:00"
        val PERMISSAO_DE_NOTIFICACOES_PEDIDA = booleanPreferencesKey("permissao_de_notificacoes_pedida")
        val LEMBRETE_DAS_AULAS_ATE = longPreferencesKey("lembrete_das_aulas_ate") // em milissegundos
    }

    private val preferencias: Flow<Preferences> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    val configuracoes: Flow<Configuracoes> = preferencias
        .map { it.toConfiguracoes() }
        .distinctUntilChanged()

    /**
     * Se o app já mostrou o pedido de permissão de notificações do Android. Não é uma escolha da
     * pessoa, por isso fica fora das Configuracoes: só diz se o pedido ainda pode aparecer.
     */
    val permissaoDeNotificacoesPedida: Flow<Boolean> = preferencias
        .map { it[Keys.PERMISSAO_DE_NOTIFICACOES_PEDIDA] == true }
        .distinctUntilChanged()

    suspend fun marcarPermissaoDeNotificacoesPedida() {
        context.dataStore.edit { it[Keys.PERMISSAO_DE_NOTIFICACOES_PEDIDA] = true }
    }

    /** Até quando o lembrete das aulas já tocou. Como o pedido de permissão, fica fora das Configuracoes. */
    suspend fun lembreteDasAulasAte(): Instant? =
        preferencias.first()[Keys.LEMBRETE_DAS_AULAS_ATE]?.let(Instant::ofEpochMilli)

    suspend fun marcarLembreteDasAulasAte(instante: Instant) {
        context.dataStore.edit { it[Keys.LEMBRETE_DAS_AULAS_ATE] = instante.toEpochMilli() }
    }

    suspend fun salvarTema(tema: Tema) {
        context.dataStore.edit { it[Keys.TEMA] = tema.name }
    }

    suspend fun salvarEstiloDasAbas(estilo: EstiloDasAbas) {
        context.dataStore.edit { it[Keys.ESTILO_DAS_ABAS] = estilo.name }
    }

    suspend fun salvarDisposicaoDoBoletim(disposicao: DisposicaoDoBoletim) {
        context.dataStore.edit { it[Keys.DISPOSICAO_DO_BOLETIM] = disposicao.name }
    }

    suspend fun salvarVisaoDaAgenda(visao: VisaoDaAgenda) {
        context.dataStore.edit { it[Keys.VISAO_DA_AGENDA] = visao.name }
    }

    suspend fun salvarVisaoDosHorarios(visao: VisaoDosHorarios) {
        context.dataStore.edit { it[Keys.VISAO_DOS_HORARIOS] = visao.name }
    }

    suspend fun salvarBackupAutomatico(ligado: Boolean) {
        context.dataStore.edit { it[Keys.BACKUP_AUTOMATICO] = ligado }
    }

    suspend fun salvarNotificacoesAtivas(ativas: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICACOES_ATIVAS] = ativas }
    }

    /** Lê e grava os horários na mesma edição: duas mudanças seguidas não se atropelam. */
    suspend fun editarHorariosDasNotificacoes(mudar: (List<LocalTime>) -> List<LocalTime>) {
        context.dataStore.edit { prefs ->
            val novos = mudar(lerHorarios(prefs[Keys.HORARIOS_DAS_NOTIFICACOES]))
            prefs[Keys.HORARIOS_DAS_NOTIFICACOES] = novos.map(::escreverHorario).toSet()
        }
    }

    private fun Preferences.toConfiguracoes(): Configuracoes {
        val padrao = Configuracoes()
        return Configuracoes(
            tema = Tema.entries.find { it.name == this[Keys.TEMA] } ?: padrao.tema,
            estiloDasAbas = EstiloDasAbas.entries.find { it.name == this[Keys.ESTILO_DAS_ABAS] }
                ?: padrao.estiloDasAbas,
            disposicaoDoBoletim = DisposicaoDoBoletim.entries.find { it.name == this[Keys.DISPOSICAO_DO_BOLETIM] }
                ?: padrao.disposicaoDoBoletim,
            visaoDaAgenda = VisaoDaAgenda.entries.find { it.name == this[Keys.VISAO_DA_AGENDA] }
                ?: padrao.visaoDaAgenda,
            visaoDosHorarios = VisaoDosHorarios.entries.find { it.name == this[Keys.VISAO_DOS_HORARIOS] }
                ?: padrao.visaoDosHorarios,
            backupAutomatico = this[Keys.BACKUP_AUTOMATICO] ?: padrao.backupAutomatico,
            notificacoesAtivas = this[Keys.NOTIFICACOES_ATIVAS] ?: padrao.notificacoesAtivas,
            horariosDasNotificacoes = lerHorarios(this[Keys.HORARIOS_DAS_NOTIFICACOES]),
        )
    }
}

/**
 * Os horários gravados, em ordem. Um texto que não se lê fica de fora; sem nenhum (nunca foram
 * escolhidos), vale o padrão.
 */
internal fun lerHorarios(gravados: Set<String>?): List<LocalTime> =
    gravados.orEmpty()
        .mapNotNull { texto ->
            try {
                LocalTime.parse(texto).truncatedTo(ChronoUnit.MINUTES)
            } catch (e: DateTimeParseException) {
                null
            }
        }
        .distinct()
        .sorted()
        .ifEmpty { HORARIOS_PADRAO }

/** "07:05": horas e minutos, sempre com dois dígitos. */
internal fun escreverHorario(horario: LocalTime): String = horario.format(FORMATO_DO_HORARIO)

private val FORMATO_DO_HORARIO = DateTimeFormatter.ofPattern("HH:mm")
