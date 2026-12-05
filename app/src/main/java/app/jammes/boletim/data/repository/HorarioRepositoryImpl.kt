package app.jammes.boletim.data.repository

import app.jammes.boletim.data.local.dao.HorarioDao
import app.jammes.boletim.data.mapper.toDomain
import app.jammes.boletim.data.mapper.toEntities
import app.jammes.boletim.domain.model.GradeHoraria
import app.jammes.boletim.domain.repository.HorarioRepository
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class HorarioRepositoryImpl @Inject constructor(
    private val horarioDao: HorarioDao
) : HorarioRepository {

    override fun observeGrade(anoLetivoId: Long): Flow<GradeHoraria> =
        horarioDao.observarGrade(anoLetivoId)
            .map { linhas -> linhas.toDomain() }
            // O Room reemite a cada escrita nas tabelas, mesmo quando a grade do ano não mudou
            .distinctUntilChanged()

    override fun observeTodasAsGrades(): Flow<Map<Long, GradeHoraria>> =
        horarioDao.observarTodasAsGrades()
            .map { linhas -> linhas.groupBy { it.horario.anoLetivoId }.mapValues { (_, doAno) -> doAno.toDomain() } }
            .distinctUntilChanged()

    override suspend fun salvarGrade(anoLetivoId: Long, grade: GradeHoraria) {
        horarioDao.substituirGrade(anoLetivoId, grade.toEntities(anoLetivoId))
    }
}
