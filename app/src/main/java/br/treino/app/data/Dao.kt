package br.treino.app.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class PlanItemRow(
    val id: Long,
    val workoutId: Long,
    val exerciseId: Long,
    val position: Int,
    val plannedSets: Int,
    val repMin: Int,
    val repMax: Int,
    val name: String,
    val unilateral: Boolean,
)

data class LogRow(
    @Embedded val log: ExerciseLog,
    val name: String,
    val unilateral: Boolean,
    val date: String,
    val setCount: Int,
    val doneCount: Int,
)

data class LogSummary(
    val logId: Long,
    val date: String,
    val skipped: Boolean,
    val doneCount: Int,
)

/** Um exercício de um dia, para a lista de dias do histórico. */
data class DayLogRow(
    val sessionId: Long,
    val date: String,
    val name: String,
    val skipped: Boolean,
    val doneCount: Int,
)

data class ExerciseWithLast(
    val id: Long,
    val name: String,
    val unilateral: Boolean,
    val lastDate: String?,
)

/**
 * Uma série para corrigir o peso: peso que não é só número (texto de antes da v1.13.1)
 * ou série feita com o peso vazio sem "sem peso" (antes do peso obrigatório).
 */
data class BadWeightRow(
    val setId: Long,
    val weightText: String,
    val name: String,
    val date: String,
    /** Número da série no exercício daquele dia (1, 2, 3…). */
    val setNumber: Int,
    val reps: Int?,
    val repsLeft: Int?,
    val repsRight: Int?,
)

private const val LOG_ROW_SELECT = """
    SELECT l.*, e.name AS name, e.unilateral AS unilateral, s.date AS date,
      (SELECT COUNT(*) FROM set_log x WHERE x.exerciseLogId = l.id) AS setCount,
      (SELECT COUNT(*) FROM set_log x WHERE x.exerciseLogId = l.id AND x.done = 1) AS doneCount
    FROM exercise_log l
    JOIN exercise e ON e.id = l.exerciseId
    JOIN session s ON s.id = l.sessionId
"""

@Dao
interface TreinoDao {
    // ---------- Plano ----------
    @Query("SELECT * FROM workout ORDER BY position, id")
    fun workouts(): Flow<List<Workout>>

    @Query("SELECT * FROM workout ORDER BY position, id")
    suspend fun workoutsOnce(): List<Workout>

    @Query("SELECT * FROM workout WHERE id = :id")
    suspend fun workout(id: Long): Workout?

    @Query("SELECT * FROM workout WHERE id = :id")
    fun workoutFlow(id: Long): Flow<Workout?>

    @Insert
    suspend fun insertWorkout(w: Workout): Long

    @Update
    suspend fun updateWorkout(w: Workout)

    @Query("DELETE FROM workout WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    @Query("SELECT * FROM day_schedule ORDER BY dayOfWeek")
    fun schedule(): Flow<List<DaySchedule>>

    @Query("SELECT * FROM day_schedule WHERE dayOfWeek = :day")
    suspend fun scheduleFor(day: Int): DaySchedule?

    @Upsert
    suspend fun upsertSchedule(d: DaySchedule)

    @Query("SELECT * FROM exercise")
    fun exercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun exercise(id: Long): Exercise?

    @Query("SELECT * FROM exercise WHERE id = :id")
    fun exerciseFlow(id: Long): Flow<Exercise?>

    @Query("SELECT * FROM exercise WHERE lower(trim(name)) = lower(trim(:name)) LIMIT 1")
    suspend fun exerciseByName(name: String): Exercise?

    @Insert
    suspend fun insertExercise(e: Exercise): Long

    @Update
    suspend fun updateExercise(e: Exercise)

    @Query(
        """SELECT we.id, we.workoutId, we.exerciseId, we.position, we.plannedSets, we.repMin, we.repMax,
                  e.name AS name, e.unilateral AS unilateral
           FROM workout_exercise we JOIN exercise e ON e.id = we.exerciseId
           WHERE we.workoutId = :workoutId ORDER BY we.position, we.id"""
    )
    fun planItems(workoutId: Long): Flow<List<PlanItemRow>>

    @Query(
        """SELECT we.id, we.workoutId, we.exerciseId, we.position, we.plannedSets, we.repMin, we.repMax,
                  e.name AS name, e.unilateral AS unilateral
           FROM workout_exercise we JOIN exercise e ON e.id = we.exerciseId
           WHERE we.workoutId = :workoutId ORDER BY we.position, we.id"""
    )
    suspend fun planItemsOnce(workoutId: Long): List<PlanItemRow>

    @Query("SELECT * FROM workout_exercise WHERE id = :id")
    suspend fun workoutExercise(id: Long): WorkoutExercise?

    @Query("SELECT * FROM workout_exercise WHERE exerciseId = :exerciseId ORDER BY id LIMIT 1")
    suspend fun anyPlanFor(exerciseId: Long): WorkoutExercise?

    @Insert
    suspend fun insertWorkoutExercise(we: WorkoutExercise): Long

    @Update
    suspend fun updateWorkoutExercise(we: WorkoutExercise)

    @Query("DELETE FROM workout_exercise WHERE id = :id")
    suspend fun deleteWorkoutExercise(id: Long)

    // ---------- Sessões ----------
    @Query("SELECT * FROM session WHERE date = :date")
    fun sessionByDate(date: String): Flow<Session?>

    @Query("SELECT * FROM session WHERE date = :date")
    suspend fun sessionByDateOnce(date: String): Session?

    @Insert
    suspend fun insertSession(s: Session): Long

    @Query("SELECT * FROM session_workout WHERE sessionId = :sessionId ORDER BY id")
    fun sessionWorkouts(sessionId: Long): Flow<List<SessionWorkout>>

    @Query("SELECT COUNT(*) FROM session_workout WHERE sessionId = :sessionId AND workoutId = :workoutId")
    suspend fun sessionWorkoutCount(sessionId: Long, workoutId: Long): Int

    @Insert
    suspend fun insertSessionWorkout(sw: SessionWorkout): Long

    @Query("DELETE FROM session_workout WHERE sessionId = :sessionId")
    suspend fun deleteSessionWorkouts(sessionId: Long)

    @Query("$LOG_ROW_SELECT WHERE l.sessionId = :sessionId ORDER BY l.position, l.id")
    fun logRows(sessionId: Long): Flow<List<LogRow>>

    @Query("$LOG_ROW_SELECT WHERE l.id = :logId")
    fun logRow(logId: Long): Flow<LogRow?>

    @Query("SELECT * FROM exercise_log WHERE sessionId = :sessionId ORDER BY position, id")
    suspend fun logsForSession(sessionId: Long): List<ExerciseLog>

    @Query("SELECT MAX(position) FROM exercise_log WHERE sessionId = :sessionId")
    suspend fun maxLogPosition(sessionId: Long): Int?

    @Query("SELECT * FROM exercise_log WHERE id = :id")
    suspend fun log(id: Long): ExerciseLog?

    @Insert
    suspend fun insertLog(l: ExerciseLog): Long

    @Query("DELETE FROM exercise_log WHERE id = :id")
    suspend fun deleteLog(id: Long)

    @Query("UPDATE exercise_log SET position = :position WHERE id = :id")
    suspend fun setLogPosition(id: Long, position: Int)

    @Query("UPDATE exercise_log SET skipped = :skipped WHERE id = :id")
    suspend fun setSkipped(id: Long, skipped: Boolean)

    @Query("UPDATE exercise_log SET increaseNext = :value WHERE id = :id")
    suspend fun setIncreaseNext(id: Long, value: Boolean)

    @Query("UPDATE exercise_log SET note = :note WHERE id = :id")
    suspend fun setNote(id: Long, note: String)

    /** Todos os registros de um exercício, em qualquer treino, com a data e quantas séries foram feitas. */
    @Query(
        """SELECT l.id AS logId, s.date AS date, l.skipped AS skipped,
              (SELECT COUNT(*) FROM set_log x WHERE x.exerciseLogId = l.id AND x.done = 1) AS doneCount
           FROM exercise_log l JOIN session s ON s.id = l.sessionId
           WHERE l.exerciseId = :exerciseId"""
    )
    suspend fun logSummaries(exerciseId: Long): List<LogSummary>

    @Query(
        """SELECT s.id AS sessionId, s.date AS date, e.name AS name, l.skipped AS skipped,
              (SELECT COUNT(*) FROM set_log x WHERE x.exerciseLogId = l.id AND x.done = 1) AS doneCount
           FROM exercise_log l
           JOIN session s ON s.id = l.sessionId
           JOIN exercise e ON e.id = l.exerciseId
           ORDER BY s.date DESC, l.position, l.id"""
    )
    fun dayLogRows(): Flow<List<DayLogRow>>

    @Query("SELECT * FROM session_workout ORDER BY id")
    fun allSessionWorkoutsFlow(): Flow<List<SessionWorkout>>

    @Query("$LOG_ROW_SELECT WHERE l.exerciseId = :exerciseId ORDER BY s.date DESC")
    fun historyRows(exerciseId: Long): Flow<List<LogRow>>

    @Query(
        """SELECT e.id, e.name, e.unilateral,
             (SELECT MAX(s.date) FROM exercise_log l JOIN session s ON s.id = l.sessionId
              WHERE l.exerciseId = e.id
                AND EXISTS (SELECT 1 FROM set_log x WHERE x.exerciseLogId = l.id AND x.done = 1)
             ) AS lastDate
           FROM exercise e"""
    )
    fun exercisesWithLast(): Flow<List<ExerciseWithLast>>

    // ---------- Séries ----------
    @Query("SELECT * FROM set_log WHERE exerciseLogId = :logId ORDER BY idx, id")
    fun sets(logId: Long): Flow<List<SetLog>>

    @Query("SELECT * FROM set_log WHERE exerciseLogId = :logId ORDER BY idx, id")
    suspend fun setsOnce(logId: Long): List<SetLog>

    @Query(
        """SELECT x.* FROM set_log x JOIN exercise_log l ON l.id = x.exerciseLogId
           WHERE l.exerciseId = :exerciseId AND x.done = 1 ORDER BY x.idx, x.id"""
    )
    fun doneSetsForExercise(exerciseId: Long): Flow<List<SetLog>>

    @Insert
    suspend fun insertSet(s: SetLog): Long

    @Query("DELETE FROM set_log WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Update
    suspend fun updateSets(l: List<SetLog>)

    @Query("SELECT * FROM set_log WHERE weightText != ''")
    suspend fun setsWithWeight(): List<SetLog>

    /**
     * Séries para corrigir o peso:
     * - peso que não é só número: tem outro caractere além de dígito, vírgula e ponto,
     *   começa com vírgula/ponto ou tem mais de uma vírgula/ponto;
     * - série feita com o peso vazio e sem "sem peso" (o peso é obrigatório).
     */
    @Query(
        """SELECT x.id AS setId, x.weightText AS weightText, e.name AS name, s.date AS date,
             (SELECT COUNT(*) FROM set_log y WHERE y.exerciseLogId = x.exerciseLogId
                AND (y.idx < x.idx OR (y.idx = x.idx AND y.id < x.id))) + 1 AS setNumber,
             x.reps AS reps, x.repsLeft AS repsLeft, x.repsRight AS repsRight
           FROM set_log x
           JOIN exercise_log l ON l.id = x.exerciseLogId
           JOIN exercise e ON e.id = l.exerciseId
           JOIN session s ON s.id = l.sessionId
           WHERE (x.weightText != '' AND (x.weightText GLOB '*[^0-9.,]*'
                    OR x.weightText GLOB '[.,]*' OR x.weightText GLOB '*[.,]*[.,]*'))
              OR (x.done = 1 AND x.noWeight = 0 AND x.weightText = '')
           ORDER BY s.date, l.position, l.id, x.idx, x.id"""
    )
    fun badWeights(): Flow<List<BadWeightRow>>

    @Query("UPDATE set_log SET weightText = :text, weightKg = :kg WHERE id = :id")
    suspend fun updateWeight(id: Long, text: String, kg: Double?)

    @Query("UPDATE set_log SET reps = :reps WHERE id = :id")
    suspend fun updateReps(id: Long, reps: Int?)

    @Query("UPDATE set_log SET repsLeft = :reps WHERE id = :id")
    suspend fun updateRepsLeft(id: Long, reps: Int?)

    @Query("UPDATE set_log SET repsRight = :reps WHERE id = :id")
    suspend fun updateRepsRight(id: Long, reps: Int?)

    @Query("UPDATE set_log SET done = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean)

    @Query("UPDATE set_log SET noWeight = :noWeight WHERE id = :id")
    suspend fun setNoWeight(id: Long, noWeight: Boolean)

    // ---------- Backup ----------
    @Query("SELECT * FROM workout") suspend fun allWorkouts(): List<Workout>
    @Query("SELECT * FROM day_schedule") suspend fun allSchedule(): List<DaySchedule>
    @Query("SELECT * FROM exercise") suspend fun allExercises(): List<Exercise>
    @Query("SELECT * FROM workout_exercise") suspend fun allWorkoutExercises(): List<WorkoutExercise>
    @Query("SELECT * FROM session") suspend fun allSessions(): List<Session>
    @Query("SELECT * FROM session_workout") suspend fun allSessionWorkouts(): List<SessionWorkout>
    @Query("SELECT * FROM exercise_log") suspend fun allLogs(): List<ExerciseLog>
    @Query("SELECT * FROM set_log") suspend fun allSets(): List<SetLog>

    @Query("DELETE FROM set_log") suspend fun clearSets()
    @Query("DELETE FROM exercise_log") suspend fun clearLogs()
    @Query("DELETE FROM session_workout") suspend fun clearSessionWorkouts()
    @Query("DELETE FROM session") suspend fun clearSessions()
    @Query("DELETE FROM day_schedule") suspend fun clearSchedule()
    @Query("DELETE FROM workout_exercise") suspend fun clearWorkoutExercises()
    @Query("DELETE FROM workout") suspend fun clearWorkouts()
    @Query("DELETE FROM exercise") suspend fun clearExercises()

    @Insert suspend fun insertWorkouts(l: List<Workout>)
    @Insert suspend fun insertSchedule(l: List<DaySchedule>)
    @Insert suspend fun insertExercises(l: List<Exercise>)
    @Insert suspend fun insertWorkoutExercises(l: List<WorkoutExercise>)
    @Insert suspend fun insertSessions(l: List<Session>)
    @Insert suspend fun insertSessionWorkouts(l: List<SessionWorkout>)
    @Insert suspend fun insertLogs(l: List<ExerciseLog>)
    @Insert suspend fun insertSets(l: List<SetLog>)

    @Query("SELECT COUNT(*) FROM workout") suspend fun workoutCount(): Int
    @Query("SELECT COUNT(*) FROM exercise") suspend fun exerciseCount(): Int
}
