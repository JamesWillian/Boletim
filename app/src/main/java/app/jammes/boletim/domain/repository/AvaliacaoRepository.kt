package app.jammes.boletim.domain.repository

import app.jammes.boletim.domain.model.AvaliacaoDomain
import kotlinx.coroutines.flow.Flow

interface AvaliacaoRepository {

    fun observeByDisciplina(disciplinaId: Long): Flow<List<AvaliacaoDomain>>
    fun observeByPeriodo(periodoId: Long): Flow<List<AvaliacaoDomain>>

    /** As avaliações de todas as disciplinas do ano letivo, pela data. */
    fun observeByAnoLetivo(anoLetivoId: Long): Flow<List<AvaliacaoDomain>>

    /** Quantas avaliações já têm nota, somando todos os alunos e todas as matérias. */
    suspend fun contarComNota(): Int

    suspend fun upsert(avaliacao: AvaliacaoDomain): Long
    suspend fun delete(avaliacao: AvaliacaoDomain)
}