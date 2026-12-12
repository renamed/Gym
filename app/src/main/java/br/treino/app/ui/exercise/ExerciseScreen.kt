package br.treino.app.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.data.LastTimeInfo
import br.treino.app.data.LogRow
import br.treino.app.data.Repository
import br.treino.app.data.SetLog
import br.treino.app.domain.WeightParser
import br.treino.app.domain.label
import br.treino.app.domain.SideCopy
import br.treino.app.domain.setsMissingWeightOnConclude
import br.treino.app.domain.setsOverwrittenByCopyDown
import br.treino.app.domain.sideCopy
import br.treino.app.domain.weightMissing
import br.treino.app.domain.setsRemovedByConclude
import br.treino.app.domain.short
import br.treino.app.domain.startsRest
import br.treino.app.ui.timer.LocalRestTimer
import br.treino.app.ui.components.BigButton
import br.treino.app.ui.components.BigTonalButton
import br.treino.app.ui.components.ConfirmDialog
import br.treino.app.ui.components.ScreenScaffold
import br.treino.app.ui.theme.FieldText
import java.time.LocalDate

/** Holder para distinguir "carregando" (null) de "não tem última vez" (info = null). */
private data class LastHolder(val info: LastTimeInfo?)

@Composable
fun ExerciseScreen(repo: Repository, logId: Long, onBack: () -> Unit, onHistory: (Long) -> Unit) {
    val row by remember(logId) { repo.logRow(logId) }.collectAsStateWithLifecycle(initialValue = null)
    val sets by remember(logId) { repo.sets(logId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val r = row
    if (r == null) {
        ScreenScaffold(title = "", tab = false, onBack = onBack) {}
        return
    }
    val today = remember(r.date) { LocalDate.parse(r.date) }
    val last by produceState<LastHolder?>(initialValue = null, r.log.exerciseId, today) {
        value = LastHolder(repo.lastTime(r.log.exerciseId, today))
    }
    var confirmRemove by remember { mutableStateOf<SetLog?>(null) }
    var confirmConclude by remember { mutableStateOf<List<SetLog>>(emptyList()) }
    var confirmCopy by remember { mutableStateOf<Pair<SetLog, List<SetLog>>?>(null) }
    var missingWeight by remember { mutableStateOf<List<SetLog>>(emptyList()) }
    var weightErrorIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val focus = LocalFocusManager.current
    val restTimer = LocalRestTimer.current
    val conclude = {
        // Grava depois das digitações pendentes (a fila é sequencial).
        if (!r.log.skipped) repo.concludeLog(logId)
        onBack()
    }

    ScreenScaffold(
        title = r.name,
        tab = false,
        onBack = onBack,
        actions = {
            IconButton(onClick = { onHistory(r.log.exerciseId) }) {
                Icon(Icons.Filled.DateRange, contentDescription = "Ver evolução")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { LastTimeCard(last, r) }
            item {
                BigTonalButton(
                    "📈 Ver evolução (gráfico)",
                    onClick = { focus.clearFocus(); onHistory(r.log.exerciseId) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val info = last?.info
            if (info != null && !r.log.skipped && info.log.increaseNext) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "↑ Subir o peso",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Você marcou isso na última vez (${info.date.short()}).",
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }
            item {
                Column {
                    Text(
                        "Meta: ${r.log.plannedSets} × ${r.log.repMin}–${r.log.repMax} reps" +
                            if (r.unilateral) " (cada lado)" else "",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (r.log.skipped) {
                        Text(
                            "Exercício pulado hoje. Não conta como falta nem entra na progressão.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            itemsIndexed(sets, key = { _, s -> s.id }) { i, s ->
                SetRow(
                    number = i + 1,
                    set = s,
                    unilateral = r.unilateral,
                    enabled = !r.log.skipped,
                    repo = repo,
                    // Concluir bloqueado por falta de peso: a série fica com o campo kg vermelho.
                    weightErrorRequested = s.id in weightErrorIds,
                    // ⏬ copia para as séries de baixo; a última não tem.
                    onCopyDown = if (i == sets.lastIndex) null else {
                        {
                            focus.clearFocus()
                            // Se alguma série de baixo vai perder o que está digitado, pergunta antes.
                            val overwritten = setsOverwrittenByCopyDown(sets, s.id)
                            if (overwritten.isEmpty()) repo.copySetDown(logId, s.id)
                            else confirmCopy = s to overwritten
                        }
                    },
                    onDone = { done ->
                        focus.clearFocus()
                        // Descanso de 2 min, menos no ✓ que fecha o exercício.
                        if (startsRest(sets, s.id, done)) restTimer?.start()
                        repo.setDone(s.id, done)
                    },
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigTonalButton(
                        "− série",
                        enabled = sets.size > 1 && !r.log.skipped,
                        onClick = { focus.clearFocus(); confirmRemove = sets.last() },
                        modifier = Modifier.weight(1f),
                    )
                    BigTonalButton(
                        "+ série",
                        enabled = !r.log.skipped,
                        onClick = { repo.addSet(logId) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item { NoteField(r, repo) }
            if (!r.log.skipped) {
                item {
                    // Quem decide subir o peso é você; o app só lembra na próxima vez.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .toggleable(
                                value = r.log.increaseNext,
                                role = Role.Switch,
                                onValueChange = { v -> repo.setIncreaseNext(r.log.id, v) },
                            ),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Na próxima vez, subir o peso", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "O aviso aparece na próxima vez que você fizer este exercício.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = r.log.increaseNext, onCheckedChange = null)
                    }
                }
            }
            item {
                BigTonalButton(
                    if (r.log.skipped) "Desfazer: não pulei" else "Pular exercício",
                    onClick = { repo.setSkipped(r.log.id, !r.log.skipped) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                BigButton(
                    "Concluir",
                    onClick = {
                        focus.clearFocus()
                        // Peso é obrigatório: série que vai ficar feita precisa de peso ou "sem peso".
                        val missing = if (r.log.skipped) emptyList() else setsMissingWeightOnConclude(sets)
                        if (missing.isNotEmpty()) {
                            weightErrorIds = missing.map { it.id }.toSet()
                            missingWeight = missing
                            return@BigButton
                        }
                        // Se o Concluir vai apagar séries sem repetições, pergunta antes.
                        val removed = if (r.log.skipped) emptyList() else setsRemovedByConclude(sets)
                        if (removed.isEmpty()) conclude() else confirmConclude = removed
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    confirmRemove?.let { s ->
        val n = sets.indexOf(s) + 1
        ConfirmDialog(
            title = "Remover a série $n?",
            text = if (s.done) "A série $n já está marcada como feita. Ela será apagada."
            else "A série $n será apagada, com o que estiver digitado nela.",
            confirm = "Remover",
            onConfirm = { repo.removeSet(s.id) },
            onDismiss = { confirmRemove = null },
        )
    }
    if (confirmConclude.isNotEmpty()) {
        val numbers = confirmConclude.map { sets.indexOf(it) + 1 }.filter { it > 0 }
        val what = if (numbers.size == 1) "A série ${numbers[0]} não tem repetições e será apagada."
        else "As séries ${numbers.joinToString(", ")} não têm repetições e serão apagadas."
        ConfirmDialog(
            title = "Concluir o exercício?",
            text = "$what As séries com repetições ficam marcadas como feitas.",
            confirm = "Concluir",
            onConfirm = { conclude() },
            onDismiss = { confirmConclude = emptyList() },
        )
    }
    if (missingWeight.isNotEmpty()) {
        val numbers = missingWeight.map { m -> sets.indexOfFirst { it.id == m.id } + 1 }.filter { it > 0 }
        val where = if (numbers.size == 1) "na série ${numbers[0]}" else "nas séries ${numbers.joinToString(", ")}"
        AlertDialog(
            onDismissRequest = { missingWeight = emptyList() },
            title = { Text("Falta o peso") },
            text = { Text("Informe o peso ou marque \"sem peso\" $where.") },
            confirmButton = { TextButton(onClick = { missingWeight = emptyList() }) { Text("OK") } },
        )
    }
    confirmCopy?.let { (from, overwritten) ->
        val n = sets.indexOf(from) + 1
        val numbers = overwritten.map { o -> sets.indexOfFirst { it.id == o.id } + 1 }.filter { it > 0 }
        val what = if (numbers.size == 1) "A série ${numbers[0]} já tem valores e será substituída."
        else "As séries ${numbers.joinToString(", ")} já têm valores e serão substituídas."
        ConfirmDialog(
            title = "Copiar a série $n para baixo?",
            text = "$what As séries de baixo ficam com o peso e as repetições da série $n.",
            confirm = "Copiar",
            onConfirm = { repo.copySetDown(logId, from.id) },
            onDismiss = { confirmCopy = null },
        )
    }
}

@Composable
private fun LastTimeCard(last: LastHolder?, r: LogRow) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val info = last?.info
            when {
                last == null -> Text("Carregando…")
                info == null -> {
                    Text("Primeira vez", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Ainda não há registro deste exercício.")
                }
                else -> {
                    Text(
                        "Última vez — ${info.date.short()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    info.sets.forEachIndexed { i, s ->
                        Text(
                            "${i + 1})  ${s.label()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (info.log.repMin != r.log.repMin || info.log.repMax != r.log.repMax) {
                        Text("(faixa naquele dia: ${info.log.repMin}–${info.log.repMax})", style = MaterialTheme.typography.bodySmall)
                    }
                    if (info.log.note.isNotBlank()) {
                        Text("Obs.: ${info.log.note}", color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun SetRow(
    number: Int,
    set: SetLog,
    unilateral: Boolean,
    enabled: Boolean,
    repo: Repository,
    weightErrorRequested: Boolean,
    onCopyDown: (() -> Unit)?,
    onDone: (Boolean) -> Unit,
) {
    // Estado local por série: o campo não "pula" enquanto a gravação vai para o banco.
    var weight by remember(set.id) { mutableStateOf(set.weightText) }
    var reps by remember(set.id) { mutableStateOf(set.reps?.toString() ?: "") }
    var left by remember(set.id) { mutableStateOf(set.repsLeft?.toString() ?: "") }
    var right by remember(set.id) { mutableStateOf(set.repsRight?.toString() ?: "") }
    val focus = LocalFocusManager.current

    // Valores gravados por fora deste campo (o ⏬ de uma série de cima) aparecem aqui.
    // Só com o campo sem foco: enquanto você digita, vale o que está no campo.
    var weightFocused by remember { mutableStateOf(false) }
    var repsFocused by remember { mutableStateOf(false) }
    var leftFocused by remember { mutableStateOf(false) }
    var rightFocused by remember { mutableStateOf(false) }
    LaunchedEffect(set.weightText) { if (!weightFocused) weight = set.weightText }
    LaunchedEffect(set.reps) { if (!repsFocused) reps = set.reps?.toString() ?: "" }
    LaunchedEffect(set.repsLeft) { if (!leftFocused) left = set.repsLeft?.toString() ?: "" }
    LaunchedEffect(set.repsRight) { if (!rightFocused) right = set.repsRight?.toString() ?: "" }

    // Peso obrigatório: o ✓ (ou o Concluir) sem peso deixa o campo kg vermelho até informar o peso
    // ou marcar "sem peso".
    var weightErrorTapped by remember(set.id) { mutableStateOf(false) }
    val missing = weightMissing(set.noWeight, weight)
    val showWeightError = (weightErrorTapped || weightErrorRequested) && missing

    val containerColor = if (set.done) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHigh

    Card(colors = CardDefaults.cardColors(containerColor = containerColor)) {
      Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "$number", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.width(22.dp),
            )
            if (set.noWeight) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.weight(1.5f).padding(top = 8.dp).heightIn(min = 56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("sem peso", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else OutlinedTextField(
                value = weight,
                onValueChange = { v ->
                    // Só número: espaço, letras e "+" são ignorados ("22, 5" vira "22,5").
                    weight = WeightParser.sanitizeInput(v)
                    repo.updateWeight(set.id, weight)
                },
                label = { Text("kg") },
                isError = showWeightError,
                enabled = enabled,
                singleLine = true,
                textStyle = FieldText,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1.5f).onFocusChanged { weightFocused = it.isFocused },
            )
            if (unilateral) {
                RepsField("E", left, enabled, Modifier.weight(0.85f).onFocusChanged { leftFocused = it.isFocused }) { v ->
                    left = v; repo.updateRepsLeft(set.id, v.toIntOrNull())
                }
                // Seta entre E e D: só quando um dos dois está preenchido; copia para o vazio.
                // O espaço fica reservado para os campos não mudarem de tamanho.
                Box(Modifier.padding(top = 6.dp).width(32.dp), contentAlignment = Alignment.Center) {
                    when (sideCopy(left, right)) {
                        SideCopy.LEFT_TO_RIGHT -> IconButton(
                            onClick = { right = left; repo.updateRepsRight(set.id, left.toIntOrNull()) },
                            enabled = enabled,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Copiar E para D")
                        }
                        SideCopy.RIGHT_TO_LEFT -> IconButton(
                            onClick = { left = right; repo.updateRepsLeft(set.id, right.toIntOrNull()) },
                            enabled = enabled,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Copiar D para E")
                        }
                        null -> {}
                    }
                }
                RepsField("D", right, enabled, Modifier.weight(0.85f).onFocusChanged { rightFocused = it.isFocused }) { v ->
                    right = v; repo.updateRepsRight(set.id, v.toIntOrNull())
                }
            } else {
                RepsField("reps", reps, enabled, Modifier.weight(1f).onFocusChanged { repsFocused = it.isFocused }) { v ->
                    reps = v; repo.updateReps(set.id, v.toIntOrNull())
                }
            }
            FilledIconToggleButton(
                checked = set.done,
                onCheckedChange = { checked ->
                    // Sem peso informado (nem "sem peso" marcado), o ✓ não marca a série.
                    if (checked && missing) {
                        weightErrorTapped = true
                        focus.clearFocus()
                    } else onDone(checked)
                },
                enabled = enabled,
                modifier = Modifier.padding(top = 6.dp).size(56.dp),
            ) {
                Icon(Icons.Filled.Check, contentDescription = if (set.done) "Série feita" else "Marcar série como feita")
            }
        }
        // Embaixo do número: ⏬ copia para as séries de baixo (a última série não tem).
        // Depois, a opção "sem peso" (só repetições).
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(40.dp)) {
                if (onCopyDown != null) {
                    IconButton(
                        onClick = onCopyDown,
                        enabled = enabled,
                        modifier = Modifier.size(40.dp).semantics {
                            contentDescription = "Copiar peso e repetições para as séries de baixo"
                        },
                    ) {
                        Text("⏬", fontSize = 22.sp)
                    }
                }
            }
            FilterChip(
                selected = set.noWeight,
                enabled = enabled,
                onClick = { focus.clearFocus(); repo.setNoWeight(set.id, !set.noWeight) },
                label = { Text("sem peso") },
                leadingIcon = if (set.noWeight) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null,
            )
        }
        if (showWeightError) {
            Text(
                "Informe o peso ou marque \"sem peso\".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 48.dp, bottom = 4.dp),
            )
        }
      }
    }
}

@Composable
private fun RepsField(label: String, value: String, enabled: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(3)) },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        textStyle = FieldText,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = modifier,
    )
}

@Composable
private fun NoteField(r: LogRow, repo: Repository) {
    var note by remember(r.log.id) { mutableStateOf(r.log.note) }
    OutlinedTextField(
        value = note,
        onValueChange = { v -> note = v.take(300); repo.setNote(r.log.id, note) },
        label = { Text("Observação (opcional)") },
        placeholder = { Text("ex.: leve incômodo no pé") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
    )
}
