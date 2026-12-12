package br.treino.app

import br.treino.app.data.LogSummary
import br.treino.app.data.Seed
import br.treino.app.data.SetLog
import br.treino.app.domain.HistoryStats
import br.treino.app.domain.LastTime
import br.treino.app.domain.WeightParser
import br.treino.app.domain.formatNumber
import br.treino.app.domain.hasReps
import br.treino.app.domain.label
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeightParserTest {
    @Test fun inteiro() = assertEquals(20.0, WeightParser.parse("20")!!, 0.0)
    @Test fun decimalComVirgula() = assertEquals(2.5, WeightParser.parse("2,5")!!, 0.0)
    @Test fun decimalComPonto() = assertEquals(12.5, WeightParser.parse("12.5")!!, 0.0)
    @Test fun virgulaNoFimValeOInteiro() = assertEquals(22.0, WeightParser.parse("22,")!!, 0.0)

    // O peso é só número: texto não vale (não soma mais "20+2,5" nem pega o 6 de "6 em cada mão").
    @Test fun comEspacoNaoVale() = assertNull(WeightParser.parse("22, 5"))
    @Test fun somaNaoVale() = assertNull(WeightParser.parse("20+2,5"))
    @Test fun textoNaoVale() = assertNull(WeightParser.parse("6 em cada mão"))
    @Test fun semNumero() = assertNull(WeightParser.parse("elástico"))
    @Test fun duasVirgulasNaoVale() = assertNull(WeightParser.parse("22,5,5"))
    @Test fun comecaComVirgulaNaoVale() = assertNull(WeightParser.parse(",5"))
    @Test fun vazio() = assertNull(WeightParser.parse(""))

    // Campo de peso: ignora o que não é número.
    @Test fun campoIgnoraEspaco() = assertEquals("22,5", WeightParser.sanitizeInput("22, 5"))
    @Test fun campoIgnoraLetrasEMais() = assertEquals("2025", WeightParser.sanitizeInput("20+2 5kg"))
    @Test fun campoSoUmaVirgula() = assertEquals("22,55", WeightParser.sanitizeInput("22,5.5"))
    @Test fun campoNaoComecaComVirgula() = assertEquals("5", WeightParser.sanitizeInput(",5"))
    @Test fun campoAceitaPonto() = assertEquals("12.5", WeightParser.sanitizeInput("12.5"))
    @Test fun campoLimiteDeTamanho() = assertEquals("1234567", WeightParser.sanitizeInput("123456789"))

    // Conserto automático dos pesos antigos: só o simples (espaços).
    @Test fun consertaEspacoDepoisDaVirgula() = assertEquals("22,5", WeightParser.autoFix("22, 5"))
    @Test fun consertaEspacosNasPontas() = assertEquals("20", WeightParser.autoFix(" 20 "))
    @Test fun naoConsertaSoma() = assertNull(WeightParser.autoFix("20+2,5"))
    @Test fun naoConsertaTexto() = assertNull(WeightParser.autoFix("6 em cada mão"))
}

class HasRepsTest {
    @Test fun normal() = assertTrue(SetLog(exerciseLogId = 1, idx = 0, reps = 12).hasReps())
    @Test fun unilateral() = assertTrue(SetLog(exerciseLogId = 1, idx = 0, repsLeft = 12).hasReps())
    @Test fun soPesoNaoConta() = assertFalse(SetLog(exerciseLogId = 1, idx = 0, weightText = "20", weightKg = 20.0).hasReps())
}

class LastTimeTest {
    private val today = LocalDate.of(2026, 11, 28)

    @Test fun pegaMaisRecenteAntesDeHoje() {
        val logs = listOf(
            LogSummary(1, "2026-11-14", false, 3),
            LogSummary(2, "2026-11-21", false, 3), // feito num sábado de "perna completa", vale do mesmo jeito
            LogSummary(3, "2026-11-28", false, 2), // hoje: não conta
        )
        assertEquals(2L, LastTime.pick(logs, today)!!.logId)
    }

    @Test fun ignoraPuladoEPendente() {
        val logs = listOf(
            LogSummary(1, "2026-11-14", false, 3),
            LogSummary(2, "2026-11-21", true, 0), // pulado
            LogSummary(3, "2026-11-25", false, 0), // aberto mas nada feito
        )
        assertEquals(1L, LastTime.pick(logs, today)!!.logId)
    }

    @Test fun primeiraVez() = assertNull(LastTime.pick(emptyList(), today))
}

class HistoryStatsTest {
    private val d = LocalDate.of(2026, 11, 28)
    private fun s(kg: Double?, reps: Int, done: Boolean = true) =
        SetLog(exerciseLogId = 1, idx = 0, weightText = kg?.toString() ?: "x", weightKg = kg, reps = reps, done = done)

    private val semPeso = SetLog(exerciseLogId = 1, idx = 0, reps = 15, done = true, noWeight = true)

    /** Com peso: peso × nº de repetições × nº de séries. */
    @Test fun comPeso() {
        val st = HistoryStats.of(d, listOf(s(20.0, 12), s(20.0, 12), s(20.0, 12)))!!
        assertEquals(20.0 * 12 * 3, st.score, 0.0)
    }

    /** Sem peso: nº de repetições × nº de séries. */
    @Test fun semPeso() {
        val st = HistoryStats.of(d, listOf(semPeso, semPeso, semPeso))!!
        assertEquals(15.0 * 3, st.score, 0.0)
    }

    /** Com e sem peso no mesmo dia: cada série calculada pela regra dela. */
    @Test fun misto() {
        val st = HistoryStats.of(d, listOf(semPeso, s(10.0, 12), s(10.0, 10)))!!
        assertEquals(15.0 + 10.0 * 12 + 10.0 * 10, st.score, 0.0)
    }

    @Test fun ignoraNaoFeitasEPesoNaoAnotado() {
        val st = HistoryStats.of(d, listOf(s(30.0, 10, done = false), s(null, 10), s(20.0, 12)))!!
        assertEquals(240.0, st.score, 0.0)
    }

    @Test fun nadaQueConte() = assertNull(HistoryStats.of(d, listOf(s(null, 10), semPeso.copy(done = false))))

    @Test fun unilateralSomaOsDoisLados() {
        val comPeso = SetLog(exerciseLogId = 1, idx = 0, weightText = "10", weightKg = 10.0, repsLeft = 12, repsRight = 11, done = true)
        assertEquals(230.0, HistoryStats.of(d, listOf(comPeso))!!.score, 0.0)
        val sem = SetLog(exerciseLogId = 1, idx = 0, repsLeft = 12, repsRight = 11, done = true, noWeight = true)
        assertEquals(23.0, HistoryStats.of(d, listOf(sem))!!.score, 0.0)
    }

    /** Exemplo do usuário: agachamento 12 sem peso, 12×5 kg, 12×5 kg, 8×10 kg = 12 + 60 + 60 + 80 = 212. */
    @Test fun exemploAgachamento212() {
        val st = HistoryStats.of(d, listOf(semPeso.copy(reps = 12), s(5.0, 12), s(5.0, 12), s(10.0, 8)))!!
        assertEquals(212.0, st.score, 0.0)
        assertEquals("212", formatNumber(st.score))
    }
}

class FormatTest {
    @Test fun numeros() {
        assertEquals("22,5", formatNumber(22.5))
        assertEquals("20", formatNumber(20.0))
        assertEquals("1.350", formatNumber(1350.0))
    }

    @Test fun rotuloSerie() {
        assertEquals("22,5 kg × 12", SetLog(exerciseLogId = 1, idx = 0, weightText = "22,5", reps = 12).label())
        assertEquals("22 kg × 12", SetLog(exerciseLogId = 1, idx = 0, weightText = "22,", reps = 12).label())
        // Texto antigo ainda não corrigido aparece como está.
        assertEquals("20+2,5 × 10", SetLog(exerciseLogId = 1, idx = 0, weightText = "20+2,5", reps = 10).label())
        assertEquals("15 reps", SetLog(exerciseLogId = 1, idx = 0, reps = 15, noWeight = true).label())
        assertEquals(
            "E 12 / D 11 reps",
            SetLog(exerciseLogId = 1, idx = 0, repsLeft = 12, repsRight = 11, noWeight = true).label(),
        )
        assertEquals("— × 15", SetLog(exerciseLogId = 1, idx = 0, reps = 15).label())
        assertEquals(
            "8 kg · E 12 / D 11",
            SetLog(exerciseLogId = 1, idx = 0, weightText = "8", repsLeft = 12, repsRight = 11).label(),
        )
    }
}

class SeedTest {
    private val all = Seed.days.flatMap { it.items }

    @Test fun seisTreinosDeSegundaASabado() =
        assertEquals((1..6).toList(), Seed.days.map { it.dayOfWeek })

    @Test fun quantidadeDeExercicios() = assertEquals(listOf(3, 3, 4, 5, 4, 3), Seed.days.map { it.items.size })

    @Test fun elevacaoLateralCompartilhada() {
        val mon = Seed.days.first { it.dayOfWeek == 1 }.items.map { it.name }
        val thu = Seed.days.first { it.dayOfWeek == 4 }.items.map { it.name }
        assertTrue(mon.intersect(thu.toSet()).any { it.startsWith("Elevação lateral") })
    }

    @Test fun unilaterais() =
        assertEquals(
            setOf("Tríceps francês unilateral com haltere", "Serrote"),
            all.filter { it.unilateral }.map { it.name }.toSet(),
        )

    @Test fun cadeiraFlexoraQuatroSeries() = assertEquals(4, all.first { it.name == "Cadeira flexora" }.sets)

    @Test fun agachamento8a12() {
        val a = all.first { it.name == "Agachamento" }
        assertEquals(8, a.min); assertEquals(12, a.max)
    }
}
