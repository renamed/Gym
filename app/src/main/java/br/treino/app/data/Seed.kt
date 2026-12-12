package br.treino.app.data

/** Plano inicial do REQUISITOS.md. */
object Seed {
    data class Item(val name: String, val sets: Int, val min: Int, val max: Int, val unilateral: Boolean = false)
    data class Day(val dayOfWeek: Int, val workoutName: String, val items: List<Item>)

    /** Mesmo exercício na segunda e na quinta (histórico compartilhado). */
    private const val LATERAL = "Elevação lateral com halteres"

    val days = listOf(
        Day(1, "Peito e ombro", listOf(
            Item("Supino inclinado (halteres)", 3, 10, 15),
            Item("Supino reto com halteres", 3, 10, 15),
            Item(LATERAL, 3, 12, 20),
        )),
        Day(2, "Costas e parte de trás do ombro", listOf(
            Item("Puxada alta", 3, 10, 15),
            Item("Remada sentada com apoio no peito (pegada neutra)", 3, 10, 15),
            Item("Crucifixo invertido", 3, 12, 20),
        )),
        Day(3, "Quadríceps e panturrilha", listOf(
            Item("Agachamento", 3, 8, 12),
            Item("Leg press horizontal", 3, 10, 15),
            Item("Cadeira extensora", 3, 10, 15),
            Item("Panturrilha em pé", 3, 12, 20),
        )),
        Day(4, "Peito, tríceps e ombro", listOf(
            Item("Supino máquina", 3, 10, 15),
            Item("Voador", 3, 10, 15),
            Item("Tríceps na polia (corda)", 3, 12, 20),
            Item("Tríceps francês unilateral com haltere", 3, 12, 20, unilateral = true),
            Item(LATERAL, 3, 12, 20),
        )),
        Day(5, "Costas e bíceps", listOf(
            Item("Puxada com triângulo", 3, 10, 15),
            Item("Serrote", 3, 8, 12, unilateral = true),
            Item("Rosca alternada", 3, 12, 20),
            Item("Rosca martelo", 3, 12, 20),
        )),
        Day(6, "Posterior e panturrilha", listOf(
            Item("Cadeira flexora", 4, 10, 15),
            Item("Stiff com halteres", 3, 8, 12),
            Item("Panturrilha sentada", 3, 12, 20),
        )),
    )

    suspend fun run(dao: TreinoDao) {
        val exerciseIds = mutableMapOf<String, Long>()
        days.forEachIndexed { wIndex, day ->
            val wid = dao.insertWorkout(Workout(name = day.workoutName, position = wIndex))
            dao.upsertSchedule(DaySchedule(day.dayOfWeek, wid))
            day.items.forEachIndexed { i, item ->
                val eid = exerciseIds.getOrPut(item.name) {
                    dao.insertExercise(Exercise(name = item.name, unilateral = item.unilateral))
                }
                dao.insertWorkoutExercise(
                    WorkoutExercise(
                        workoutId = wid, exerciseId = eid, position = i,
                        plannedSets = item.sets, repMin = item.min, repMax = item.max,
                    )
                )
            }
        }
        dao.upsertSchedule(DaySchedule(7, null)) // domingo: descanso
    }
}
