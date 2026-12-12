package br.treino.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.data.BadWeightRow
import br.treino.app.data.Repository
import br.treino.app.domain.WeightParser
import br.treino.app.domain.short
import java.time.LocalDate

/**
 * Pesos antigos gravados como texto ("6 em cada mão", "20+2,5") que o conserto automático
 * não resolve: o app pergunta um por um. "Depois" volta a perguntar na próxima vez que abrir o app.
 */
@Composable
fun FixWeightsPrompt(repo: Repository) {
    val bad by remember { repo.badWeights() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var later by rememberSaveable { mutableStateOf(false) }
    val row = bad.firstOrNull()
    if (row != null && !later) {
        FixWeightDialog(
            row = row,
            remaining = bad.size,
            onSave = { repo.updateWeight(row.setId, it) },
            onNoWeight = { repo.fixWeightAsNoWeight(row.setId) },
            onLater = { later = true },
        )
    }
}

@Composable
private fun FixWeightDialog(
    row: BadWeightRow,
    remaining: Int,
    onSave: (String) -> Unit,
    onNoWeight: () -> Unit,
    onLater: () -> Unit,
) {
    var value by rememberSaveable(row.setId) { mutableStateOf("") }
    val valid = WeightParser.parse(value) != null
    AlertDialog(
        // Só sai por um dos botões, para não pular um peso sem querer.
        onDismissRequest = {},
        title = { Text(if (remaining == 1) "Corrigir peso" else "Corrigir peso (faltam $remaining)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("O peso agora é só número. Este peso foi gravado como texto:")
                Text("“${row.weightText}”", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${row.name} · ${LocalDate.parse(row.date).short()} · série ${row.setNumber}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = WeightParser.sanitizeInput(it) },
                    label = { Text("Peso em kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onNoWeight) { Text("Sem peso") }
                TextButton(enabled = valid, onClick = { onSave(value) }) { Text("Salvar") }
            }
        },
        dismissButton = { TextButton(onClick = onLater) { Text("Depois") } },
    )
}
