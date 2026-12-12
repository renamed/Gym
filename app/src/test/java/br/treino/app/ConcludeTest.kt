package br.treino.app

import br.treino.app.data.SetLog
import br.treino.app.domain.setsRemovedByConclude
import org.junit.Assert.assertEquals
import org.junit.Test

class ConcludeTest {
    private fun set(id: Long, reps: Int? = null, done: Boolean = false, weight: String = "") =
        SetLog(id = id, exerciseLogId = 1, idx = id.toInt(), reps = reps, done = done, weightText = weight)

    @Test fun apagaSoAsSemRepeticoes() {
        val sets = listOf(set(1, reps = 12), set(2, reps = 10), set(3), set(4, weight = "20"))
        assertEquals(listOf(3L, 4L), setsRemovedByConclude(sets).map { it.id })
    }

    @Test fun nadaApagadoQuandoTodasTemRepeticoes() {
        val sets = listOf(set(1, reps = 12), set(2, reps = 10, done = true))
        assertEquals(emptyList<Long>(), setsRemovedByConclude(sets).map { it.id })
    }

    @Test fun nenhumaComRepeticoesNaoApagaNada() {
        val sets = listOf(set(1), set(2, weight = "20"))
        assertEquals(emptyList<Long>(), setsRemovedByConclude(sets).map { it.id })
    }
}
