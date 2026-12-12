package br.treino.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.treino.app.data.Exercise
import br.treino.app.domain.PT_BR
import br.treino.app.ui.timer.RestTimerBar
import br.treino.app.ui.timer.RestTimerButton
import java.text.Collator

/** Altura mínima dos botões: fáceis de acertar com o polegar. */
val BigButtonHeight = 56.dp

/**
 * Scaffold das telas. Telas de aba (com barra inferior) não somam o inset de baixo;
 * telas de detalhe somam barra do sistema e teclado.
 */
@Composable
fun ScreenScaffold(
    title: String,
    tab: Boolean,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val insets = if (tab) WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    else WindowInsets.systemBars.union(WindowInsets.ime)
    Scaffold(
        contentWindowInsets = insets,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                actions = {
                    actions()
                    RestTimerButton()
                },
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
        },
        bottomBar = {
            // Telas de detalhe: a barra do timer fica acima da barra do sistema e do teclado.
            val barInsets = if (tab) Modifier
            else Modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))
            RestTimerBar(barInsets)
        },
        content = content,
    )
}

@Composable
fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, shape = MaterialTheme.shapes.medium,
        modifier = modifier.heightIn(min = BigButtonHeight),
    ) { Text(text) }
}

/** Botão secundário: preenchido em tom neutro (sem contorno). */
@Composable
fun BigTonalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(
        onClick = onClick, enabled = enabled, shape = MaterialTheme.shapes.medium,
        modifier = modifier.heightIn(min = BigButtonHeight),
    ) { Text(text) }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = value, onValueChange = { value = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            TextButton(enabled = value.isNotBlank(), onClick = { onConfirm(value.trim()); onDismiss() }) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Campo numérico inteiro pequeno (séries, repetições) para diálogos. */
@Composable
fun IntField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(3)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

data class PlanValues(val name: String, val unilateral: Boolean, val sets: Int, val min: Int, val max: Int)

/** Formulário de exercício: nome, unilateral, séries e faixa de repetições. */
@Composable
fun PlanItemDialog(
    title: String,
    initial: PlanValues,
    confirm: String,
    note: String? = null,
    onConfirm: (PlanValues) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var unilateral by rememberSaveable { mutableStateOf(initial.unilateral) }
    var sets by rememberSaveable { mutableStateOf(initial.sets.toString()) }
    var min by rememberSaveable { mutableStateOf(initial.min.toString()) }
    var max by rememberSaveable { mutableStateOf(initial.max.toString()) }
    val s = sets.toIntOrNull()
    val lo = min.toIntOrNull()
    val hi = max.toIntOrNull()
    val valid = name.isNotBlank() && s != null && s in 1..20 && lo != null && hi != null && lo >= 1 && hi >= lo
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, label = { Text("Nome") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Unilateral (E/D)", modifier = Modifier.weight(1f))
                    Switch(checked = unilateral, onCheckedChange = { unilateral = it })
                }
                IntField("Séries", sets, { sets = it }, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IntField("Reps mín.", min, { min = it }, Modifier.weight(1f))
                    IntField("Reps máx.", max, { max = it }, Modifier.weight(1f))
                }
                if (lo != null && hi != null && hi < lo) {
                    Text("O máximo precisa ser ≥ o mínimo.", color = MaterialTheme.colorScheme.error)
                }
                if (note != null) {
                    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onConfirm(PlanValues(name.trim(), unilateral, s!!, lo!!, hi!!)); onDismiss()
            }) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private val collator: Collator = Collator.getInstance(PT_BR).apply { strength = Collator.PRIMARY }

fun <T> List<T>.sortedByName(name: (T) -> String): List<T> = sortedWith { a, b -> collator.compare(name(a), name(b)) }

/** Normaliza para busca sem acento. */
fun String.searchKey(): String =
    java.text.Normalizer.normalize(lowercase(PT_BR), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

/**
 * Escolher um exercício já cadastrado (com busca) ou criar um novo.
 * excluded = ids que não podem ser escolhidos (já estão na lista).
 */
@Composable
fun ExercisePickerDialog(
    title: String,
    exercises: List<Exercise>,
    excluded: Set<Long>,
    onPick: (Exercise) -> Unit,
    onCreateNew: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val key = query.searchKey()
    val list = remember(exercises, excluded, key) {
        exercises.filter { it.id !in excluded && it.name.searchKey().contains(key) }.sortedByName { it.name }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    label = { Text("Buscar ou nome do novo") }, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.padding(4.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(list, key = { it.id }) { ex ->
                        Text(
                            ex.name + if (ex.unilateral) "  (E/D)" else "",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(ex); onDismiss() }
                                .padding(vertical = 14.dp),
                        )
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreateNew(query.trim()); onDismiss() }) {
                Text(if (query.isBlank()) "Criar novo" else "Criar \"${query.trim()}\"")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}
