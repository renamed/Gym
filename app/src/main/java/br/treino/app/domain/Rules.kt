package br.treino.app.domain

import br.treino.app.data.LogSummary
import br.treino.app.data.SetLog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Extrai um número do peso em texto livre somando os números: "20+2,5" = 22,5; "6 em cada mão" = 6. */
object WeightParser {
    private val number = Regex("""\d+(?:[.,]\d+)?""")

    fun parse(text: String): Double? {
        val values = number.findAll(text).map { it.value.replace(',', '.').toDouble() }.toList()
        return if (values.isEmpty()) null else values.sum()
    }
}


/** Repetições de uma série. Unilateral: o lado mais fraco (o que limita a série). */
fun SetLog.effectiveReps(): Int? = reps ?: listOfNotNull(repsLeft, repsRight).minOrNull()

/** A série tem repetições preenchidas (normal ou E/D). */
fun SetLog.hasReps(): Boolean = reps != null || repsLeft != null || repsRight != null

/**
 * Séries que o "Concluir" apaga: as não feitas e sem repetições.
 * Se nenhuma série tem repetições, o Concluir não muda nada (lista vazia).
 */
fun setsRemovedByConclude(sets: List<SetLog>): List<SetLog> {
    val (filled, empty) = sets.partition { it.done || it.hasReps() }
    return if (filled.isEmpty()) emptyList() else empty
}

/** A série com o peso, o "sem peso" e as repetições (normal ou E/D) de [src]. O ✓ não muda. */
private fun SetLog.withValuesOf(src: SetLog): SetLog = copy(
    weightText = src.weightText, weightKg = src.weightKg, noWeight = src.noWeight,
    reps = src.reps, repsLeft = src.repsLeft, repsRight = src.repsRight,
)

/** A série tem algo digitado: peso, "sem peso" ou repetições. */
private fun SetLog.hasValues(): Boolean = weightText.isNotBlank() || noWeight || hasReps()

/** Botão ⏬: as séries abaixo de [fromId], com os valores dela. As de cima não mudam. */
fun copiedDown(sets: List<SetLog>, fromId: Long): List<SetLog> {
    val i = sets.indexOfFirst { it.id == fromId }
    if (i < 0) return emptyList()
    return sets.drop(i + 1).map { it.withValuesOf(sets[i]) }
}

/** Séries que o ⏬ substitui: as de baixo que já têm algo digitado diferente da série copiada. */
fun setsOverwrittenByCopyDown(sets: List<SetLog>, fromId: Long): List<SetLog> {
    val byId = sets.associateBy { it.id }
    return copiedDown(sets, fromId).filter { new ->
        val old = byId.getValue(new.id)
        old.hasValues() && old != new
    }
}

/** Repetições totais (unilateral = esquerda + direita), para o volume. */
fun SetLog.totalReps(): Int? = reps ?: if (repsLeft == null && repsRight == null) null else (repsLeft ?: 0) + (repsRight ?: 0)

/** "Última vez": registro mais recente antes de hoje, não pulado, com ao menos uma série feita — em qualquer treino. */
object LastTime {
    fun pick(logs: List<LogSummary>, today: LocalDate): LogSummary? =
        logs.filter { !it.skipped && it.doneCount > 0 && LocalDate.parse(it.date) < today }
            .maxByOrNull { it.date }
}

/**
 * Regra do gráfico de evolução (definida pelo usuário):
 * - exercício com peso: peso × nº de repetições × nº de séries;
 * - exercício sem peso: nº de repetições × nº de séries;
 * - com séries com e sem peso: cada série é calculada conforme a regra dela.
 * Por isso a conta é feita série a série (uma série = nº de séries 1) e somada no dia.
 * Peso não anotado (vazio ou texto sem número) fica fora da conta.
 */
fun SetLog.evolutionScore(): Double? {
    if (!done) return null
    val r = totalReps() ?: return null
    if (noWeight) return r.toDouble()
    val kg = weightKg ?: return null
    return kg * r
}

/** Um ponto do gráfico de evolução. */
data class SessionStat(
    val date: LocalDate,
    /** Soma dos pontos de evolução das séries do dia. */
    val score: Double,
)

object HistoryStats {
    /** Evolução do dia, ou null se nenhuma série feita entrou na conta. */
    fun of(date: LocalDate, sets: List<SetLog>): SessionStat? {
        val counted = sets.filter { it.evolutionScore() != null }
        if (counted.isEmpty()) return null
        return SessionStat(date, counted.sumOf { it.evolutionScore()!! })
    }

    /** Domingo que começa a semana da data (semana de domingo a sábado). */
    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

    /**
     * Evolução por semana: soma da semana, ou seja, a mesma conta com todas as séries da semana.
     * O ponto fica na data do domingo. Semana sem treino não tem ponto.
     */
    fun weekly(days: List<SessionStat>): List<SessionStat> =
        days.groupBy { weekStart(it.date) }
            .map { (week, list) -> SessionStat(week, list.sumOf { it.score }) }
            .sortedBy { it.date }
}
