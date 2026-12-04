package app.jammes.boletim.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.jammes.boletim.data.local.entity.AtividadeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AtividadeDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(atividade: AtividadeEntity): Long

    @Update
    suspend fun update(atividade: AtividadeEntity)

    @Delete
    suspend fun delete(atividade: AtividadeEntity)

    // As do ano inteiro, de todas as disciplinas: a agenda troca de mês e de filtro sem voltar ao banco
    @Query(
        """
        SELECT a.* FROM atividade a
        INNER JOIN disciplina d ON d.id = a.disciplina_id
        WHERE d.ano_letivo_id = :anoLetivoId
        ORDER BY a.data, a.id
        """
    )
    fun observarPorAnoLetivo(anoLetivoId: Long): Flow<List<AtividadeEntity>>

    // Só a coluna: marcar como feita não regrava o resto da linha
    @Query("UPDATE atividade SET concluida = :concluida WHERE id = :id")
    suspend fun definirConcluida(id: Long, concluida: Boolean)
}
