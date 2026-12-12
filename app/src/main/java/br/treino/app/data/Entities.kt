package br.treino.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// ---------- Plano (o que cai em cada dia) ----------

@Serializable
@Entity(tableName = "workout")
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int,
)

/** Qual treino cai em cada dia da semana (1 = segunda ... 7 = domingo). null = descanso. */
@Serializable
@Entity(
    tableName = "day_schedule",
    foreignKeys = [ForeignKey(
        entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"],
        onDelete = ForeignKey.SET_NULL,
    )],
    indices = [Index("workoutId")],
)
data class DaySchedule(
    @PrimaryKey val dayOfWeek: Int,
    val workoutId: Long?,
)

/** Identidade do exercício. O histórico fica ligado a ela, não ao treino. */
@Serializable
@Entity(tableName = "exercise")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unilateral: Boolean = false,
)

@Serializable
@Entity(
    tableName = "workout_exercise",
    foreignKeys = [
        ForeignKey(
            entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId"), Index("exerciseId")],
)
data class WorkoutExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long,
    val position: Int,
    val plannedSets: Int,
    val repMin: Int,
    val repMax: Int,
)

// ---------- Sessões / histórico (o que foi feito de verdade) ----------

/** Um registro por data (yyyy-MM-dd). */
@Serializable
@Entity(tableName = "session", indices = [Index(value = ["date"], unique = true)])
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
)

/** Treinos que compõem a sessão (nome copiado: o treino pode ser apagado depois). */
@Serializable
@Entity(
    tableName = "session_workout",
    foreignKeys = [ForeignKey(
        entity = Session::class, parentColumns = ["id"], childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("sessionId")],
)
data class SessionWorkout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val workoutId: Long,
    val name: String,
)

/**
 * Um exercício dentro de uma sessão. plannedSets/repMin/repMax são cópia do plano
 * no dia, para que mudar o plano não reescreva o histórico.
 */
@Serializable
@Entity(
    tableName = "exercise_log",
    foreignKeys = [
        ForeignKey(
            entity = Session::class, parentColumns = ["id"], childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class ExerciseLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val position: Int,
    val plannedSets: Int,
    val repMin: Int,
    val repMax: Int,
    val skipped: Boolean = false,
    val note: String = "",
    /** Escolha do usuário: "na próxima vez, subir o peso". O app não decide isso sozinho. */
    @ColumnInfo(defaultValue = "0") val increaseNext: Boolean = false,
)

/** Uma série. Só conta (histórico, gráfico, progressão) quando done = true. */
@Serializable
@Entity(
    tableName = "set_log",
    foreignKeys = [ForeignKey(
        entity = ExerciseLog::class, parentColumns = ["id"], childColumns = ["exerciseLogId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("exerciseLogId")],
)
data class SetLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseLogId: Long,
    val idx: Int,
    val weightText: String = "",
    val weightKg: Double? = null,
    val reps: Int? = null,
    val repsLeft: Int? = null,
    val repsRight: Int? = null,
    val done: Boolean = false,
    /** "Fiz sem peso": vale 0 kg. Diferente de peso vazio (não anotado), que fica fora do gráfico. */
    @ColumnInfo(defaultValue = "0") val noWeight: Boolean = false,
)
