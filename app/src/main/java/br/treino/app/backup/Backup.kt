package br.treino.app.backup

import br.treino.app.data.DaySchedule
import br.treino.app.data.Exercise
import br.treino.app.data.ExerciseLog
import br.treino.app.data.Session
import br.treino.app.data.SessionWorkout
import br.treino.app.data.SetLog
import br.treino.app.data.Workout
import br.treino.app.data.WorkoutExercise
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Backup(
    val app: String = APP_ID,
    val formatVersion: Int = FORMAT_VERSION,
    val exportedAt: String,
    val workouts: List<Workout>,
    val schedule: List<DaySchedule>,
    val exercises: List<Exercise>,
    val workoutExercises: List<WorkoutExercise>,
    val sessions: List<Session>,
    val sessionWorkouts: List<SessionWorkout>,
    val exerciseLogs: List<ExerciseLog>,
    val setLogs: List<SetLog>,
) {
    companion object {
        const val APP_ID = "treino"
        const val FORMAT_VERSION = 1
    }
}

class InvalidBackupException(message: String) : Exception(message)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(b: Backup): String = json.encodeToString(Backup.serializer(), b)

    /** Lê e valida. Lança InvalidBackupException com mensagem em português se algo estiver errado. */
    fun decode(text: String): Backup {
        val b = try {
            json.decodeFromString(Backup.serializer(), text)
        } catch (e: Exception) {
            throw InvalidBackupException("O arquivo não é um backup válido do Treino.")
        }
        if (b.app != Backup.APP_ID) throw InvalidBackupException("O arquivo não é um backup do Treino.")
        if (b.formatVersion > Backup.FORMAT_VERSION) {
            throw InvalidBackupException("Backup feito por uma versão mais nova do app.")
        }
        validate(b)
        return b
    }

    private fun validate(b: Backup) {
        val workouts = b.workouts.map { it.id }.toSet()
        val exercises = b.exercises.map { it.id }.toSet()
        val sessions = b.sessions.map { it.id }.toSet()
        val logs = b.exerciseLogs.map { it.id }.toSet()
        fun check(ok: Boolean) { if (!ok) throw InvalidBackupException("O backup está incompleto ou corrompido.") }
        check(b.schedule.all { it.workoutId == null || it.workoutId in workouts })
        check(b.workoutExercises.all { it.workoutId in workouts && it.exerciseId in exercises })
        check(b.sessionWorkouts.all { it.sessionId in sessions })
        check(b.exerciseLogs.all { it.sessionId in sessions && it.exerciseId in exercises })
        check(b.setLogs.all { it.exerciseLogId in logs })
        check(b.sessions.map { it.date }.distinct().size == b.sessions.size)
    }
}
