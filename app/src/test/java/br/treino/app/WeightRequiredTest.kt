package br.treino.app

import br.treino.app.data.SetLog
import br.treino.app.domain.SideCopy
import br.treino.app.domain.setsMissingWeightOnConclude
import br.treino.app.domain.sideCopy
import br.treino.app.domain.weightMissing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightRequiredTest {
    private fun set(id: Long, weight: String = "", reps: Int? = null, noWeight: Boolean = false, done: Boolean = false) =
        SetLog(id = id, exerciseLogId = 1, idx = id.toInt(), weightText = weight, reps = reps, noWeight = noWeight, done = done)

    @Test fun vazioSemSemPesoFalta() = assertTrue(weightMissing(noWeight = false, weightText = ""))
    @Test fun comNumeroNaoFalta() = assertFalse(weightMissing(noWeight = false, weightText = "22,5"))
    @Test fun semPesoNaoFalta() = assertFalse(weightMissing(noWeight = true, weightText = ""))
    @Test fun textoAntigoFalta() = assertTrue(weightMissing(noWeight = false, weightText = "6 em cada mão"))

    @Test fun concluirBloqueiaSeriesComRepsSemPeso() {
        val sets = listOf(
            set(1, "20", reps = 12),            // ok
            set(2, reps = 12),                  // sem peso informado: bloqueia
            set(3, reps = 10, noWeight = true), // "sem peso": ok
            set(4),                             // vazia: o Concluir apaga, não bloqueia
            set(5, done = true),                // feita sem peso: bloqueia
        )
        assertEquals(listOf(2L, 5L), setsMissingWeightOnConclude(sets).map { it.id })
    }

    @Test fun concluirLiberaQuandoTudoTemPeso() {
        val sets = listOf(set(1, "20", reps = 12), set(2, reps = 12, noWeight = true))
        assertTrue(setsMissingWeightOnConclude(sets).isEmpty())
    }
}

class SideCopyTest {
    @Test fun soEPreenchidoSetaParaD() = assertEquals(SideCopy.LEFT_TO_RIGHT, sideCopy("12", ""))
    @Test fun soDPreenchidoSetaParaE() = assertEquals(SideCopy.RIGHT_TO_LEFT, sideCopy("", "11"))
    @Test fun osDoisPreenchidosSemSeta() = assertNull(sideCopy("12", "11"))
    @Test fun nenhumPreenchidoSemSeta() = assertNull(sideCopy("", ""))
}
