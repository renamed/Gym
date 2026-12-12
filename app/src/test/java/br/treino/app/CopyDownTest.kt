package br.treino.app

import br.treino.app.data.SetLog
import br.treino.app.domain.copiedDown
import br.treino.app.domain.setsOverwrittenByCopyDown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyDownTest {
    private fun set(
        id: Long, weight: String = "", kg: Double? = null, reps: Int? = null,
        left: Int? = null, right: Int? = null, noWeight: Boolean = false, done: Boolean = false,
    ) = SetLog(
        id = id, exerciseLogId = 1, idx = id.toInt(), weightText = weight, weightKg = kg,
        reps = reps, repsLeft = left, repsRight = right, noWeight = noWeight, done = done,
    )

    @Test fun daSerie1CopiaParaTodasDeBaixo() {
        val sets = listOf(set(1, "22", 22.0, 12), set(2), set(3))
        val out = copiedDown(sets, 1)
        assertEquals(listOf(2L, 3L), out.map { it.id })
        out.forEach {
            assertEquals("22", it.weightText)
            assertEquals(22.0, it.weightKg!!, 0.0)
            assertEquals(12, it.reps)
        }
    }

    @Test fun daSerie2NaoMexeNaSerie1() {
        val sets = listOf(set(1, "20", 20.0, 10), set(2, "22", 22.0, 12), set(3))
        assertEquals(listOf(3L), copiedDown(sets, 2).map { it.id })
    }

    @Test fun ultimaSerieNaoCopiaNada() {
        val sets = listOf(set(1, "20", 20.0, 10), set(2, "22", 22.0, 12))
        assertTrue(copiedDown(sets, 2).isEmpty())
    }

    @Test fun copiaSemPesoEUnilateralMasNaoOCheck() {
        val sets = listOf(set(1, noWeight = true, left = 8, right = 9, done = true), set(2, "20", 20.0))
        val out = copiedDown(sets, 1).single()
        assertTrue(out.noWeight)
        assertEquals("", out.weightText)
        assertEquals(8, out.repsLeft)
        assertEquals(9, out.repsRight)
        assertFalse(out.done)
    }

    @Test fun seriesFeitasDeBaixoContinuamFeitas() {
        val sets = listOf(set(1, "22", 22.0, 12), set(2, "20", 20.0, 10, done = true))
        assertTrue(copiedDown(sets, 1).single().done)
    }

    @Test fun perguntaSoPelasDeBaixoComOutroValor() {
        val sets = listOf(
            set(1, "22", 22.0, 12),
            set(2),                  // vazia: não pergunta
            set(3, "22", 22.0, 12),  // já igual: não pergunta
            set(4, "20", 20.0, 10),  // diferente: pergunta
            set(5, noWeight = true), // só "sem peso": pergunta
        )
        assertEquals(listOf(4L, 5L), setsOverwrittenByCopyDown(sets, 1).map { it.id })
    }

    @Test fun deBaixoVaziasNaoPergunta() {
        val sets = listOf(set(1, "22", 22.0, 12), set(2), set(3))
        assertTrue(setsOverwrittenByCopyDown(sets, 1).isEmpty())
    }
}
