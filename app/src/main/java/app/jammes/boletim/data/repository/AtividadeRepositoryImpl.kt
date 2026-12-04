package app.jammes.boletim.data.repository

import app.jammes.boletim.data.local.dao.AtividadeDao
import app.jammes.boletim.data.mapper.toDomain
import app.jammes.boletim.data.mapper.toEntity
import app.jammes.boletim.domain.model.AtividadeDomain
import app.jammes.boletim.domain.repository.AtividadeRepository
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AtividadeRepositoryImpl @Inject constructor(
    private val atividadeDao: AtividadeDao
) : AtividadeRepository {

    override fun observeByAnoLetivo(anoLetivoId: Long): Flow<List<AtividadeDomain>> =
        atividadeDao.observarPorAnoLetivo(anoLetivoId).map { atividades -> atividades.map { it.toDomain() } }

    override suspend fun upsert(atividade: AtividadeDomain): Long {
        val entity = atividade.toEntity()
        return if (atividade.id == 0L) {
            atividadeDao.insert(entity)
        } else {
            atividadeDao.update(entity)
            entity.id
        }
    }

    override suspend fun delete(atividade: AtividadeDomain) {
        atividadeDao.delete(atividade.toEntity())
    }

    override suspend fun setConcluida(atividadeId: Long, concluida: Boolean) {
        atividadeDao.definirConcluida(atividadeId, concluida)
    }
}
