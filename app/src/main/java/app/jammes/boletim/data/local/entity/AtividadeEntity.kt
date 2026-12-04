package app.jammes.boletim.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import kotlin.time.Instant

/**
 * Uma atividade de uma disciplina, para a agenda: dever de casa, leitura, trabalho para entregar. Não
 * tem nota nem entra na média (o que vale nota é a avaliação): tem o dia da entrega e se já foi feita.
 *
 * Não fica num período, como a avaliação: a agenda acha a atividade pelo dia. Sai junto com a disciplina.
 */
@Entity(
    tableName = "atividade",
    foreignKeys = [
        ForeignKey(
            entity = DisciplinaEntity::class,
            parentColumns = ["id"],
            childColumns = ["disciplina_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["disciplina_id"]),
        Index(value = ["data"])
    ]
)
data class AtividadeEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "disciplina_id") val disciplinaId: Long,
    @ColumnInfo(name = "nome") val nome: String,
    @ColumnInfo(name = "descricao") val descricao: String?,
    @ColumnInfo(name = "data") val data: LocalDate,
    @ColumnInfo(name = "concluida") val concluida: Boolean = false,
    @ColumnInfo(name = "created_at") val criadoEm: Instant
)
