package app.jammes.boletim.domain.repository

import app.jammes.boletim.domain.model.GradeHoraria
import kotlinx.coroutines.flow.Flow

/** A grade de horários das aulas de cada ano letivo. */
interface HorarioRepository {

    /** A grade do ano letivo; sem nenhuma linha, a grade vazia. */
    fun observeGrade(anoLetivoId: Long): Flow<GradeHoraria>

    /** Grava a [grade] no lugar da que o ano tinha, inteira e de uma vez. */
    suspend fun salvarGrade(anoLetivoId: Long, grade: GradeHoraria)
}
