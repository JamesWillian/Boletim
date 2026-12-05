package app.jammes.boletim.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import app.jammes.boletim.data.local.entity.AulaEntity
import app.jammes.boletim.data.local.entity.HorarioComAulas
import app.jammes.boletim.data.local.entity.HorarioEntity
import kotlinx.coroutines.flow.Flow

/** A grade de horários de um ano letivo: as linhas e as aulas de cada uma, lidas e gravadas juntas. */
@Dao
interface HorarioDao {

    // As linhas e as aulas na mesma leitura: gravar a grade nunca mostra as linhas novas com as aulas velhas
    @Transaction
    @Query("SELECT * FROM horario WHERE ano_letivo_id = :anoLetivoId ORDER BY ordem")
    fun observarGrade(anoLetivoId: Long): Flow<List<HorarioComAulas>>

    // As grades de todos os anos: o lembrete das aulas toca na hora do turno de cada uma
    @Transaction
    @Query("SELECT * FROM horario ORDER BY ano_letivo_id, ordem")
    fun observarTodasAsGrades(): Flow<List<HorarioComAulas>>

    // As aulas saem junto, pela chave estrangeira
    @Query("DELETE FROM horario WHERE ano_letivo_id = :anoLetivoId")
    suspend fun apagarGrade(anoLetivoId: Long)

    @Insert
    suspend fun inserirHorario(horario: HorarioEntity): Long

    @Insert
    suspend fun inserirAulas(aulas: List<AulaEntity>)

    /**
     * Troca a grade inteira do ano pela nova, numa transação só: as linhas saem e entram de novo, na
     * ordem, cada uma com as suas aulas. A edição da grade grava assim, de uma vez, no Salvar.
     */
    @Transaction
    suspend fun substituirGrade(anoLetivoId: Long, linhas: List<Pair<HorarioEntity, List<AulaEntity>>>) {
        apagarGrade(anoLetivoId)
        linhas.forEach { (horario, aulas) ->
            val id = inserirHorario(horario)
            if (aulas.isNotEmpty()) inserirAulas(aulas.map { it.copy(horarioId = id) })
        }
    }
}
