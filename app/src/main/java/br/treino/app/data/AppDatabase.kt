package br.treino.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Workout::class, DaySchedule::class, Exercise::class, WorkoutExercise::class,
        Session::class, SessionWorkout::class, ExerciseLog::class, SetLog::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): TreinoDao

    companion object {
        /** v2: série "sem peso". Mantém todos os dados da v1. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE set_log ADD COLUMN noWeight INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v3: "na próxima vez, subir o peso" escolhido pelo usuário. Mantém todos os dados. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercise_log ADD COLUMN increaseNext INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "treino.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
