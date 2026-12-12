package br.treino.app

import br.treino.app.data.SetLog
import br.treino.app.domain.RestTimerState
import br.treino.app.domain.formatRest
import br.treino.app.domain.startsRest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestTimerTest {
    private val t0 = 1_000_000L

    @Test fun comecaComDoisMinutos() {
        val s = RestTimerState().start(t0)
        assertTrue(s.visible)
        assertEquals(120_000L, s.remainingMs(t0))
    }

    @Test fun novaSerieRecomecaEmDoisMinutos() {
        val s = RestTimerState().start(t0).start(t0 + 90_000L)
        assertEquals(120_000L, s.remainingMs(t0 + 90_000L))
    }

    @Test fun zeraEFicaEmZero() {
        val s = RestTimerState().start(t0)
        assertEquals(0L, s.remainingMs(t0 + 500_000L))
        assertTrue(s.visible)
    }

    @Test fun somaContando() {
        val s = RestTimerState().start(t0).add(t0 + 20_000L, 30_000L).add(t0 + 20_000L, 60_000L)
        assertEquals(190_000L, s.remainingMs(t0 + 20_000L))
    }

    @Test fun somaDepoisDeZerar() {
        val later = t0 + 500_000L
        val s = RestTimerState().start(t0).add(later, 30_000L)
        assertEquals(30_000L, s.remainingMs(later))
    }

    @Test fun menos30Contando() {
        val s = RestTimerState().start(t0).add(t0, -30_000L)
        assertEquals(90_000L, s.remainingMs(t0))
    }

    @Test fun menos30NaoPassaDeZero() {
        val s = RestTimerState().start(t0).add(t0 + 100_000L, -30_000L)
        assertEquals(0L, s.remainingMs(t0 + 100_000L))
        // Depois de zerar pelo −30s, +30s volta a contar 0:30.
        assertEquals(30_000L, s.add(t0 + 100_000L, 30_000L).remainingMs(t0 + 100_000L))
    }

    @Test fun menos30EmZeroContinuaZero() {
        val s = RestTimerState().open().add(t0, -30_000L)
        assertTrue(s.visible)
        assertEquals(0L, s.remainingMs(t0))
    }

    @Test fun iconeAbreEmZeroETimerManual() {
        val s = RestTimerState().open()
        assertTrue(s.visible)
        assertEquals(0L, s.remainingMs(t0))
        val tres = s.add(t0, 60_000L).add(t0, 60_000L).add(t0, 60_000L)
        assertEquals(180_000L, tres.remainingMs(t0))
    }

    @Test fun iconeNaoMexeNoTimerContando() {
        val s = RestTimerState().start(t0)
        assertEquals(s, s.open())
    }

    @Test fun pararEsconde() {
        val s = RestTimerState().start(t0).stop()
        assertFalse(s.visible)
        assertEquals(0L, s.remainingMs(t0))
    }

    @Test fun vibraQuandoZera() {
        val s = RestTimerState().start(t0)
        assertEquals(t0 + 120_000L, s.vibrateAt(t0))
        // +30s muda a hora da vibração.
        assertEquals(t0 + 150_000L, s.add(t0, 30_000L).vibrateAt(t0))
    }

    @Test fun naoVibraSemContagem() {
        assertNull(RestTimerState().vibrateAt(t0))
        assertNull(RestTimerState().start(t0).stop().vibrateAt(t0))
        assertNull(RestTimerState().open().vibrateAt(t0))
        // Já em 0:00: não vibra de novo.
        assertNull(RestTimerState().start(t0).vibrateAt(t0 + 500_000L))
    }

    @Test fun somaDepoisDeZerarVibraDeNovo() {
        val later = t0 + 500_000L
        assertEquals(later + 30_000L, RestTimerState().start(t0).add(later, 30_000L).vibrateAt(later))
    }

    @Test fun formato() {
        assertEquals("2:00", formatRest(120_000L))
        assertEquals("0:00", formatRest(0L))
        assertEquals("0:01", formatRest(1L))
        assertEquals("10:05", formatRest(605_000L))
    }

    private fun set(id: Long, done: Boolean) = SetLog(id = id, exerciseLogId = 1, idx = id.toInt(), reps = 10, done = done)

    @Test fun serieQueNaoFechaComecaDescanso() {
        val sets = listOf(set(1, false), set(2, false), set(3, false))
        assertTrue(startsRest(sets, 1, done = true))
    }

    @Test fun serieQueFechaOExercicioNaoComeca() {
        val sets = listOf(set(1, true), set(2, true), set(3, false))
        assertFalse(startsRest(sets, 3, done = true))
    }

    @Test fun fechaPelaSerieDoMeioTambemNaoComeca() {
        // Marcou a 3 antes da 2: o ✓ da 2 é o que fecha.
        val sets = listOf(set(1, true), set(2, false), set(3, true))
        assertFalse(startsRest(sets, 2, done = true))
    }

    @Test fun ultimaLinhaComOutraPendenteComeca() {
        val sets = listOf(set(1, true), set(2, false), set(3, false))
        assertTrue(startsRest(sets, 3, done = true))
    }

    @Test fun desmarcarNaoComeca() {
        val sets = listOf(set(1, true), set(2, false))
        assertFalse(startsRest(sets, 1, done = false))
    }
}
