package br.treino.app.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.data.DaySummary
import br.treino.app.data.HistoryEntry
import br.treino.app.data.Repository
import br.treino.app.domain.HistoryStats
import br.treino.app.domain.formatNumber
import br.treino.app.domain.full
import br.treino.app.domain.label
import br.treino.app.domain.short
import br.treino.app.ui.components.ScreenScaffold
import br.treino.app.ui.components.SectionTitle
import br.treino.app.ui.components.sortedByName
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Aba Histórico: dias treinados, do mais recente para o mais antigo. Tocar abre o dia para ver/editar. */
@Composable
fun DaysScreen(repo: Repository, onOpenDay: (LocalDate) -> Unit) {
    val days by remember { repo.days() }.collectAsStateWithLifecycle(initialValue = null)

    ScreenScaffold(title = "Histórico", tab = true) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val list = days
            if (list != null && list.isEmpty()) {
                item {
                    Text(
                        "Nenhum treino registrado ainda. Para registrar um dia passado, use as setas ‹ › na aba Hoje.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(list.orEmpty(), key = { it.date.toString() }) { day -> DayCard(day, onClick = { onOpenDay(day.date) }) }
        }
    }
}

@Composable
private fun DayCard(day: DaySummary, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                day.date.full() + if (day.date == LocalDate.now()) " (hoje)" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                day.workouts.joinToString(" + ").ifEmpty { "Treino livre" },
                style = MaterialTheme.typography.titleMedium,
            )
            if (day.done.isNotEmpty()) {
                Text(day.done.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            }
            if (day.skipped.isNotEmpty()) {
                Text(
                    "Pulado: " + day.skipped.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val chartDate = DateTimeFormatter.ofPattern("dd/MM")

@Composable
fun HistoryDetailScreen(repo: Repository, exerciseId: Long, onBack: () -> Unit) {
    val exercise by remember(exerciseId) { repo.exerciseFlow(exerciseId) }.collectAsStateWithLifecycle(initialValue = null)
    val entries by remember(exerciseId) { repo.history(exerciseId) }.collectAsStateWithLifecycle(initialValue = emptyList())

    // Abre sempre em Dia; Semana = domingo a sábado, soma da semana.
    var weekly by remember(exerciseId) { mutableStateOf(false) }
    val points = remember(entries, weekly) {
        val days = entries.filter { !it.row.log.skipped }.reversed()
            .mapNotNull { HistoryStats.of(it.date, it.sets) }
        (if (weekly) HistoryStats.weekly(days) else days)
            .map { s -> ChartPoint(s.score, formatNumber(s.score), s.date.format(chartDate)) }
    }

    ScreenScaffold(title = exercise?.name ?: "", tab = false, onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("Evolução", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Com peso: peso × nº de repetições × nº de séries.\n" +
                            "Sem peso: nº de repetições × nº de séries.\n" +
                            "Com e sem peso no mesmo dia: cada série é calculada pela sua regra." +
                            if (weekly) "\nSemana (domingo a sábado): soma da semana. A data é a do domingo." else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Dia" to false, "Semana" to true).forEachIndexed { i, (label, value) ->
                        SegmentedButton(
                            selected = weekly == value,
                            onClick = { weekly = value },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                        ) { Text(label) }
                    }
                }
            }
            item {
                if (points.isEmpty()) {
                    Text(
                        "Sem dados numéricos para o gráfico ainda.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LineChart(points)
                }
            }
            if (entries.isNotEmpty()) item { SectionTitle("Por data") }
            items(entries, key = { it.row.log.id }) { HistoryCard(it) }
        }
    }
}

@Composable
private fun HistoryCard(e: HistoryEntry) {
    val skipped = e.row.log.skipped
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (skipped) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    e.date.full() + if (e.date == LocalDate.now()) " (hoje)" else "",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (skipped) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.small) {
                        Text(
                            "pulado", color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (!skipped) {
                e.sets.forEachIndexed { i, s ->
                    Text("${i + 1})  ${s.label()}", fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Meta: ${e.row.log.plannedSets} × ${e.row.log.repMin}–${e.row.log.repMax}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (e.row.log.note.isNotBlank()) {
                Text("Obs.: ${e.row.log.note}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
