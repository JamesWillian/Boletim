package app.jammes.boletim.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.LocalTime

/**
 * Uma linha da grade de horários de um ano letivo: uma aula (a 1ª, a 2ª…) ou uma pausa (o recreio, o
 * almoço), com a hora em que começa e a em que termina. A linha vale para todos os dias da semana; a
 * matéria de cada dia fica na [AulaEntity]. O ano letivo tem uma grade só, que sai junto com ele.
 */
@Entity(
    tableName = "horario",
    foreignKeys = [
        ForeignKey(
            entity = AnoLetivoEntity::class,
            parentColumns = ["id"],
            childColumns = ["ano_letivo_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ano_letivo_id", "ordem"], unique = true)]
)
data class HorarioEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "ano_letivo_id") val anoLetivoId: Long,
    @ColumnInfo(name = "ordem") val ordem: Int, // de cima para baixo, a partir de 0
    @ColumnInfo(name = "inicio") val inicio: LocalTime, // gravado em minutos desde a meia-noite
    @ColumnInfo(name = "fim") val fim: LocalTime,
    @ColumnInfo(name = "tipo") val tipo: String // TipoDoHorario pelo nome
)

/**
 * A matéria de um dia numa linha de aula: segunda, 1ª aula, Matemática. O dia sem aula naquela linha
 * fica sem linha aqui. Sai junto com o horário e com a disciplina.
 */
@Entity(
    tableName = "aula",
    foreignKeys = [
        ForeignKey(
            entity = HorarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["horario_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DisciplinaEntity::class,
            parentColumns = ["id"],
            childColumns = ["disciplina_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["horario_id", "dia_da_semana"], unique = true),
        Index(value = ["disciplina_id"])
    ]
)
data class AulaEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "horario_id") val horarioId: Long,
    @ColumnInfo(name = "dia_da_semana") val diaDaSemana: Int, // 1 segunda … 7 domingo, como o DayOfWeek
    @ColumnInfo(name = "disciplina_id") val disciplinaId: Long
)

/** Uma linha da grade com as aulas dela, lidas na mesma transação. */
data class HorarioComAulas(
    @Embedded val horario: HorarioEntity,

    @Relation(parentColumn = "id", entityColumn = "horario_id")
    val aulas: List<AulaEntity>
)
