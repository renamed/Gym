package br.treino.app.ui.plan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.data.PlanItemRow
import br.treino.app.data.Repository
import br.treino.app.data.Workout
import br.treino.app.domain.dayName
import br.treino.app.ui.components.BigButton
import br.treino.app.ui.components.ConfirmDialog
import br.treino.app.ui.components.ExercisePickerDialog
import br.treino.app.ui.components.PlanItemDialog
import br.treino.app.ui.components.PlanValues
import br.treino.app.ui.components.ScreenScaffold
import br.treino.app.ui.components.SectionTitle
import br.treino.app.ui.components.TextInputDialog
import br.treino.app.ui.today.workoutSubtitle
import kotlinx.coroutines.launch

@Composable
fun PlanScreen(repo: Repository, onOpenWorkout: (Long) -> Unit) {
    val workouts by remember { repo.workouts() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val schedule by remember { repo.schedule() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var pickDay by remember { mutableStateOf<Int?>(null) }
    var newWorkout by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ScreenScaffold(title = "Plano", tab = true) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(horizontal = 16.dp)) {
            item {
                Text(
                    "Mudanças aqui são definitivas e valem para os próximos treinos. O histórico já salvo não muda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            item { SectionTitle("Semana") }
            items((1..7).toList(), key = { "day$it" }) { day ->
                val wid = schedule.firstOrNull { it.dayOfWeek == day }?.workoutId
                val name = workouts.firstOrNull { it.id == wid }?.name ?: "Descanso"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { pickDay = day }
                        .padding(vertical = 8.dp),
                ) {
                    Text(dayName(day), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(0.35f))
                    Text(
                        name, modifier = Modifier.weight(0.65f),
                        color = if (wid == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    )
                }
                HorizontalDivider()
            }
            item { SectionTitle("Treinos") }
            items(workouts, key = { it.id }) { w ->
                Card(
                    onClick = { onOpenWorkout(w.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(w.name, style = MaterialTheme.typography.titleMedium)
                        Text(workoutSubtitle(w, schedule), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                BigButton(
                    "+ Novo treino", onClick = { newWorkout = true },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                )
            }
        }
    }

    pickDay?.let { day ->
        DayWorkoutDialog(
            day = day, workouts = workouts,
            onPick = { wid -> repo.setSchedule(day, wid) },
            onDismiss = { pickDay = null },
        )
    }
    if (newWorkout) {
        TextInputDialog(
            title = "Novo treino", initial = "", confirm = "Criar",
            onConfirm = { name -> scope.launch { onOpenWorkout(repo.addWorkout(name)) } },
            onDismiss = { newWorkout = false },
        )
    }
}

@Composable
private fun DayWorkoutDialog(day: Int, workouts: List<Workout>, onPick: (Long?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${dayName(day)}: qual treino?") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    Text(
                        "Descanso",
                        modifier = Modifier.fillMaxWidth().clickable { onPick(null); onDismiss() }.padding(vertical = 14.dp),
                    )
                    HorizontalDivider()
                }
                items(workouts, key = { it.id }) { w ->
                    Text(
                        w.name,
                        modifier = Modifier.fillMaxWidth().clickable { onPick(w.id); onDismiss() }.padding(vertical = 14.dp),
                    )
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private sealed interface EditDialog {
    data object None : EditDialog
    data object Rename : EditDialog
    data object DeleteWorkout : EditDialog
    data object Add : EditDialog
    data class New(val name: String) : EditDialog
    data class Edit(val item: PlanItemRow) : EditDialog
    data class Remove(val item: PlanItemRow) : EditDialog
}

@Composable
fun WorkoutEditScreen(repo: Repository, workoutId: Long, onBack: () -> Unit) {
    val workout by remember(workoutId) { repo.workoutFlow(workoutId) }.collectAsStateWithLifecycle(initialValue = null)
    val items by remember(workoutId) { repo.planItems(workoutId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val exercises by remember { repo.exercises() }.collectAsStateWithLifecycle(initialValue = emptyList())
    var dialog by remember { mutableStateOf<EditDialog>(EditDialog.None) }
    var deleted by remember { mutableStateOf(false) }
    val close = { dialog = EditDialog.None }

    LaunchedEffect(deleted) { if (deleted) onBack() }

    ScreenScaffold(
        title = workout?.name ?: "",
        tab = false,
        onBack = onBack,
        actions = {
            IconButton(onClick = { dialog = EditDialog.Rename }) { Icon(Icons.Filled.Edit, contentDescription = "Renomear treino") }
            IconButton(onClick = { dialog = EditDialog.DeleteWorkout }) { Icon(Icons.Filled.Delete, contentDescription = "Apagar treino") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (items.isEmpty()) {
                item { Text("Nenhum exercício neste treino.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            itemsIndexed(items, key = { _, it -> it.id }) { i, item ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                        Column(
                            modifier = Modifier.weight(1f).clickable { dialog = EditDialog.Edit(item) }.padding(vertical = 12.dp),
                        ) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.plannedSets} × ${item.repMin}–${item.repMax}" + if (item.unilateral) " · unilateral" else "",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(enabled = i > 0, onClick = { repo.movePlanItem(workoutId, item.id, -1) }) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Subir")
                        }
                        IconButton(enabled = i < items.size - 1, onClick = { repo.movePlanItem(workoutId, item.id, 1) }) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Descer")
                        }
                        IconButton(onClick = { dialog = EditDialog.Remove(item) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remover do treino")
                        }
                    }
                }
            }
            item {
                BigButton("+ Adicionar exercício", onClick = { dialog = EditDialog.Add }, modifier = Modifier.fillMaxWidth())
            }
            item {
                Text(
                    "Toque num exercício para mudar nome, séries, faixa de repetições ou unilateral.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    when (val d = dialog) {
        EditDialog.None -> Unit
        EditDialog.Rename -> TextInputDialog(
            title = "Renomear treino", initial = workout?.name ?: "", confirm = "Salvar",
            onConfirm = { repo.renameWorkout(workoutId, it) }, onDismiss = close,
        )
        EditDialog.DeleteWorkout -> ConfirmDialog(
            title = "Apagar treino?",
            text = "Os dias da semana com este treino viram descanso. O histórico dos exercícios continua salvo.",
            confirm = "Apagar",
            onConfirm = { repo.deleteWorkout(workoutId); deleted = true },
            onDismiss = close,
        )
        EditDialog.Add -> ExercisePickerDialog(
            title = "Adicionar ao treino",
            exercises = exercises,
            excluded = items.map { it.exerciseId }.toSet(),
            onPick = { ex -> repo.addPlanItemExisting(workoutId, ex.id) },
            onCreateNew = { name -> dialog = EditDialog.New(name) },
            onDismiss = { if (dialog == EditDialog.Add) close() },
        )
        is EditDialog.New -> PlanItemDialog(
            title = "Novo exercício",
            initial = PlanValues(d.name, false, 3, 10, 15),
            confirm = "Adicionar",
            onConfirm = { v -> repo.addPlanItemNew(workoutId, v.name, v.unilateral, v.sets, v.min, v.max) },
            onDismiss = close,
        )
        is EditDialog.Edit -> PlanItemDialog(
            title = "Editar exercício",
            initial = PlanValues(d.item.name, d.item.unilateral, d.item.plannedSets, d.item.repMin, d.item.repMax),
            confirm = "Salvar",
            note = "Nome e unilateral valem para este exercício em todos os treinos e no histórico. " +
                "Séries e faixa valem só para este treino, a partir do próximo dia.",
            onConfirm = { v -> repo.updatePlanItem(d.item.id, v.name, v.unilateral, v.sets, v.min, v.max) },
            onDismiss = close,
        )
        is EditDialog.Remove -> ConfirmDialog(
            title = "Remover do treino?",
            text = "\"${d.item.name}\" sai deste treino. O histórico dele continua salvo.",
            confirm = "Remover",
            onConfirm = { repo.removePlanItem(d.item.id) },
            onDismiss = close,
        )
    }
}
