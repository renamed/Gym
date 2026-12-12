package br.treino.app.domain

import br.treino.app.data.LogSummary
import br.treino.app.data.SetLog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * O peso é só número: dígitos e no máximo uma vírgula ou ponto ("22", "22,5", "12.5").
 * "22," (vírgula no fim, enquanto digita) vale 22.
 */
object WeightParser {
    private val valid = Regex("""\d+(?:[.,]\d*)?""")

    fun isValid(text: String): Boolean = valid.matches(text)

    /** "22,5" = 22,5. Peso que não é só número (texto antigo, ex.: "6 em cada mão") = null. */
    fun parse(text: String): Double? = if (isValid(text)) text.replace(',', '.').toDouble() else null

    /**
     * Filtro do campo de peso: fica só com dígitos e uma vírgula ou ponto (depois de um dígito).
     * Espaço, letras e "+" são ignorados: "22, 5" vira "22,5".
     */
    fun sanitizeInput(text: String): String {
        val out = StringBuilder()
        var sep = false
        for (c in text) {
            if (c in '0'..'9') out.append(c)
            else if ((c == ',' || c == '.') && !sep && out.isNotEmpty()) { out.append(c); sep = true }
        }
        return out.take(MAX_WEIGHT_CHARS).toString()
    }

    /** Conserto automático de peso antigo: tira os espaços ("22, 5" → "22,5"). null se não fica só número. */
    fun autoFix(text: String): String? = text.filterNot { it.isWhitespace() }.takeIf { isValid(it) }

    private const val MAX_WEIGHT_CHARS = 7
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

/** Falta o peso: o campo kg não tem número e "sem peso" não está marcado. */
fun weightMissing(noWeight: Boolean, weightText: String): Boolean = !noWeight && WeightParser.parse(weightText) == null

fun SetLog.missingWeight(): Boolean = weightMissing(noWeight, weightText)

/**
 * Séries que impedem o "Concluir": as que vão ficar feitas (já feitas ou com repetições)
 * e estão sem peso. É preciso informar o peso ou marcar "sem peso".
 */
fun setsMissingWeightOnConclude(sets: List<SetLog>): List<SetLog> =
    sets.filter { (it.done || it.hasReps()) && it.missingWeight() }

/** Seta entre E e D: copia as repetições do lado preenchido para o vazio. */
enum class SideCopy { LEFT_TO_RIGHT, RIGHT_TO_LEFT }

/** A seta só aparece quando um dos dois (E ou D) está preenchido; os dois ou nenhum = sem seta. */
fun sideCopy(left: String, right: String): SideCopy? = when {
    left.isNotEmpty() && right.isEmpty() -> SideCopy.LEFT_TO_RIGHT
    right.isNotEmpty() && left.isEmpty() -> SideCopy.RIGHT_TO_LEFT
    else -> null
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
