package br.treino.app

import br.treino.app.domain.HistoryStats
import br.treino.app.domain.SessionStat
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WeeklyChartTest {
    private fun d(day: Int, month: Int = 11) = LocalDate.of(2026, month, day)

    @Test fun semanaComecaNoDomingo() {
        // 2026-11-22 é domingo.
        assertEquals(d(22), HistoryStats.weekStart(d(22))) // domingo
        assertEquals(d(22), HistoryStats.weekStart(d(23))) // segunda
        assertEquals(d(22), HistoryStats.weekStart(d(28))) // sábado
        assertEquals(d(29), HistoryStats.weekStart(d(29))) // domingo seguinte
    }

    @Test fun somaDaSemanaENaDataDoDomingo() {
        val days = listOf(
            SessionStat(d(23), 600.0), SessionStat(d(26), 500.0), // seg + qui
            SessionStat(d(30), 600.0),                            // semana seguinte: faltou a quinta
        )
        val weeks = HistoryStats.weekly(days)
        assertEquals(listOf(d(22), d(29)), weeks.map { it.date })
        assertEquals(listOf(1100.0, 600.0), weeks.map { it.score })
    }

    @Test fun semanaQueViraOMes() {
        // 2026-11-29 (domingo) a 2026-12-05 (sábado) é uma semana só.
        val weeks = HistoryStats.weekly(listOf(SessionStat(d(30), 100.0), SessionStat(d(3, 12), 50.0)))
        assertEquals(listOf(d(29)), weeks.map { it.date })
        assertEquals(150.0, weeks.single().score, 0.0)
    }

    @Test fun semanaSemTreinoNaoTemPonto() {
        val weeks = HistoryStats.weekly(listOf(SessionStat(d(2), 100.0), SessionStat(d(16), 100.0)))
        assertEquals(2, weeks.size)
    }
}
