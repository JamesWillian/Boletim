package app.jammes.boletim.domain.repository

import app.jammes.boletim.domain.model.AtividadeDomain
import kotlinx.coroutines.flow.Flow

interface AtividadeRepository {

    /** As atividades de todas as disciplinas do ano letivo, pela data. */
    fun observeByAnoLetivo(anoLetivoId: Long): Flow<List<AtividadeDomain>>

    suspend fun upsert(atividade: AtividadeDomain): Long
    suspend fun delete(atividade: AtividadeDomain)

    /** true marca a atividade como feita; false desfaz. */
    suspend fun setConcluida(atividadeId: Long, concluida: Boolean)
}
