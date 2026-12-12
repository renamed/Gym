package br.treino.app

import br.treino.app.backup.Backup
import br.treino.app.backup.BackupCodec
import br.treino.app.backup.InvalidBackupException
import br.treino.app.data.DaySchedule
import br.treino.app.data.Exercise
import br.treino.app.data.ExerciseLog
import br.treino.app.data.Session
import br.treino.app.data.SessionWorkout
import br.treino.app.data.SetLog
import br.treino.app.data.Workout
import br.treino.app.data.WorkoutExercise
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupCodecTest {
    private val sample = Backup(
        exportedAt = "2026-11-28T10:00:00",
        workouts = listOf(Workout(1, "Quadríceps e panturrilha", 0), Workout(2, "Posterior e panturrilha", 1)),
        schedule = listOf(DaySchedule(3, 1), DaySchedule(6, 2), DaySchedule(7, null)),
        exercises = listOf(Exercise(10, "Agachamento"), Exercise(11, "Serrote", unilateral = true)),
        workoutExercises = listOf(WorkoutExercise(100, 1, 10, 0, 3, 8, 12)),
        sessions = listOf(Session(1000, "2026-11-28")),
        sessionWorkouts = listOf(SessionWorkout(1, 1000, 1, "Quadríceps e panturrilha")),
        exerciseLogs = listOf(
            ExerciseLog(5000, 1000, 10, 0, 3, 8, 12, skipped = false, note = "leve incômodo no pé", increaseNext = true),
            ExerciseLog(5001, 1000, 11, 1, 3, 8, 12, skipped = true),
        ),
        setLogs = listOf(
            SetLog(1, 5000, 0, "20+2,5", 22.5, 12, null, null, true),
            SetLog(2, 5000, 1, "6 em cada mão", 6.0, null, 10, 9, false),
        ),
    )

    @Test fun idaEVolta() {
        val back = BackupCodec.decode(BackupCodec.encode(sample))
        assertEquals(sample, back)
    }

    @Test fun semPesoNaIdaEVolta() {
        val b = sample.copy(setLogs = sample.setLogs + SetLog(3, 5000, 2, "", null, 15, null, null, true, noWeight = true))
        assertEquals(b, BackupCodec.decode(BackupCodec.encode(b)))
    }

    /** Backup exportado pela versão 1.0 (sem o campo noWeight) continua importando. */
    /** Backup de versões anteriores (sem o campo increaseNext) continua importando. */
    @Test fun backupAntigoSemCampoIncreaseNext() {
        val b = sample.copy(exerciseLogs = sample.exerciseLogs.map { it.copy(increaseNext = false) })
        val old = BackupCodec.encode(b).replace(Regex(""",\s*"increaseNext":\s*false"""), "")
        assertEquals(false, old.contains("increaseNext"))
        assertEquals(b, BackupCodec.decode(old))
    }

    @Test fun backupAntigoSemCampoNoWeight() {
        val old = BackupCodec.encode(sample).replace(Regex(""",\s*"noWeight":\s*false"""), "")
        assertEquals(false, old.contains("noWeight"))
        assertEquals(sample, BackupCodec.decode(old))
    }

    @Test(expected = InvalidBackupException::class)
    fun textoQualquer() {
        BackupCodec.decode("isto não é json")
    }

    @Test(expected = InvalidBackupException::class)
    fun outroApp() {
        BackupCodec.decode(BackupCodec.encode(sample.copy(app = "outro")))
    }

    @Test(expected = InvalidBackupException::class)
    fun referenciaQuebrada() {
        BackupCodec.decode(BackupCodec.encode(sample.copy(exercises = sample.exercises.drop(1))))
    }
}
