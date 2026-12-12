package br.treino.app.domain

import br.treino.app.data.SetLog
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

private val DAY_NAMES = listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo")
private val DAY_SHORT = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

fun dayName(dayOfWeek: Int): String = DAY_NAMES[dayOfWeek - 1]
fun dayShort(dayOfWeek: Int): String = DAY_SHORT[dayOfWeek - 1]
fun DayOfWeek.ptName(): String = dayName(value)

private val shortDate = DateTimeFormatter.ofPattern("dd/MM", PT_BR)
private val fullDate = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)

/** "sáb, 28/11" */
fun LocalDate.short(): String = "${dayShort(dayOfWeek.value).lowercase(PT_BR)}, ${format(shortDate)}"

/** "Sábado, 28/11/2026" */
fun LocalDate.full(): String = "${dayName(dayOfWeek.value)}, ${format(fullDate)}"

/** 22.5 -> "22,5"; 20.0 -> "20"; 1350.0 -> "1.350" */
fun formatNumber(v: Double): String {
    val nf = NumberFormat.getNumberInstance(PT_BR)
    nf.maximumFractionDigits = 2
    nf.minimumFractionDigits = 0
    return nf.format(v)
}

/** Peso como digitado, com "kg". Texto antigo que ainda não foi corrigido aparece como está. */
fun weightLabel(text: String): String {
    val t = text.trim()
    if (t.isEmpty()) return "—"
    return if (WeightParser.isValid(t)) "${t.trimEnd(',', '.')} kg" else t
}

/** "22,5 kg × 12" ou "20 kg · E 12 / D 11" */
fun SetLog.label(): String {
    if (noWeight) {
        // Sem peso: só repetições.
        return if (repsLeft != null || repsRight != null) "E ${repsLeft ?: "—"} / D ${repsRight ?: "—"} reps"
        else "${reps ?: "—"} reps"
    }
    val w = weightLabel(weightText)
    return if (repsLeft != null || repsRight != null) {
        "$w · E ${repsLeft ?: "—"} / D ${repsRight ?: "—"}"
    } else {
        "$w × ${reps ?: "—"}"
    }
}
