package br.treino.app.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.data.DaySchedule
import br.treino.app.data.LogRow
import br.treino.app.data.PlanItemRow
import br.treino.app.data.Repository
import br.treino.app.data.Session
import br.treino.app.data.TodayCard
import br.treino.app.data.Workout
import br.treino.app.domain.dayShort
import br.treino.app.domain.full
import br.treino.app.ui.components.BigButton
import br.treino.app.ui.components.BigTonalButton
import br.treino.app.ui.components.ConfirmDialog
import br.treino.app.ui.components.ExercisePickerDialog
import br.treino.app.ui.components.PlanItemDialog
import br.treino.app.ui.components.PlanValues
import br.treino.app.ui.components.ScreenScaffold
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.CheckCircle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.saveable.rememberSaveable
import br.treino.app.domain.dayName
import br.treino.app.domain.short

private sealed interface TodayDialog {
    data object None : TodayDialog
    data object Switch : TodayDialog
    data object MergePick : TodayDialog
    data class MergeItems(val workout: Workout) : TodayDialog
    data object AddExercise : TodayDialog
    data class CreateExercise(val name: String) : TodayDialog
    data class Remove(val row: LogRow) : TodayDialog
    data class ConfirmSwitch(val workout: Workout, val leaving: List<String>) : TodayDialog
}

/** null dentro do holder = não existe; holder null = ainda carregando. */
private data class SessionHolder(val session: Session?)

/**
 * Tela de um dia de treino. Na aba Hoje começa no dia atual; as setas ‹ › e o calendário
 * permitem registrar dias passados e ver dias futuros (só ver). initialDate != null = aberta pelo Histórico.
 */
@Composable
fun TodayScreen(
    repo: Repository,
    onOpenLog: (Long) -> Unit,
    initialDate: LocalDate? = null,
    onBack: (() -> Unit)? = null,
) {
    var today by remember { mutableStateOf(LocalDate.now()) }
    var date by rememberSaveable { mutableStateOf(initialDate ?: LocalDate.now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // Se estava vendo "hoje" e o dia virou, acompanha. Se estava em outro dia, fica nele.
        val now = LocalDate.now()
        if (date == today) date = now
        today = now
    }
    val isToday = date == today
    val isFuture = date > today

    val holder by remember(date) { repo.sessionFlow(date).map { SessionHolder(it) } }
        .collectAsStateWithLifecycle(initialValue = null)
    val session = holder?.session
    // Hoje: cria a sessão do dia automaticamente. Dias passados: só quando você pede (botões abaixo).
    LaunchedEffect(date, holder, isToday) {
        if (isToday && holder != null && holder?.session == null) repo.ensureSession(date)
    }
    val cards by remember(session?.id, date) {
        if (session == null) flowOf(emptyList()) else repo.todayCards(session.id, date)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val sessionWorkouts by remember(session?.id) {
        if (session == null) flowOf(emptyList()) else repo.sessionWorkouts(session.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val workouts by remember { repo.workouts() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val schedule by remember { repo.schedule() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val exercises by remember { repo.exercises() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scheduled = schedule.firstOrNull { it.dayOfWeek == date.dayOfWeek.value }?.workoutId
        ?.let { wid -> workouts.firstOrNull { it.id == wid } }
    // Dia futuro: os exercícios que o plano põe naquele dia (só para ver).
    val planned by remember(isFuture, scheduled?.id) {
        if (isFuture && scheduled != null) repo.planItems(scheduled.id) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var dialog by remember { mutableStateOf<TodayDialog>(TodayDialog.None) }
    var pickDate by remember { mutableStateOf(false) }
    var reorder by remember(date) { mutableStateOf(false) }
    val close = { dialog = TodayDialog.None }

    ScreenScaffold(
        title = when {
            isToday -> "Hoje"
            isFuture -> "Treino futuro"
            else -> "Treino passado"
        },
        tab = onBack == null,
        onBack = onBack,
    ) { padding ->
        val listModifier = Modifier.fillMaxSize().padding(padding)
        val dateBar = @Composable {
            DateBar(
                date = date,
                isToday = isToday,
                onPrev = { date = date.minusDays(1) },
                onNext = { date = date.plusDays(1) },
                onPick = { pickDate = true },
                onToday = { date = today },
            )
        }
        if (isFuture) {
            FutureDay(scheduled, planned, dateBar, listModifier)
        } else LazyColumn(
            modifier = listModifier,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { dateBar() }
            item {
                Column {
                    val title = when {
                        holder == null -> ""
                        sessionWorkouts.isNotEmpty() -> sessionWorkouts.joinToString(" + ") { it.name }
                        session == null && !isToday -> "Nada registrado"
                        cards.isEmpty() -> "Descanso"
                        else -> "Treino livre"
                    }
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    if (cards.isNotEmpty()) {
                        val done = cards.count { it.row.doneCount > 0 && it.row.doneCount >= it.row.setCount }
                        val skipped = cards.count { it.row.log.skipped }
                        Text(
                            "$done de ${cards.size} feitos" + if (skipped > 0) " · $skipped pulado(s)" else "",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (holder != null && session == null && !isToday) {
                // Dia passado sem registro: registrar o treino daquele dia da semana ou outro.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Registre o que você fez neste dia. Fica salvo na data ${date.short()}.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (scheduled != null) {
                            BigButton(
                                "Registrar ${scheduled.name}",
                                onClick = { repo.createSessionWith(date, scheduled.id) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        BigTonalButton(
                            if (scheduled != null) "Escolher outro treino" else "Escolher treino",
                            onClick = { dialog = TodayDialog.Switch },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (session != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BigTonalButton(
                                if (sessionWorkouts.isEmpty()) "Escolher treino" else "Trocar treino",
                                onClick = { dialog = TodayDialog.Switch },
                                modifier = Modifier.weight(1f),
                            )
                            BigTonalButton(
                                "+ Juntar treino",
                                onClick = { dialog = TodayDialog.MergePick },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        BigTonalButton(
                            "+ Exercício só neste dia",
                            onClick = { dialog = TodayDialog.AddExercise },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (cards.isEmpty()) {
                    item {
                        Text(
                            if (sessionWorkouts.isEmpty()) "Dia de descanso. Se quiser treinar, escolha um treino acima."
                            else "Nenhum exercício na lista.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                }
            }
            if (cards.size > 1) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (reorder) "Use ↑ ↓ para mudar a ordem deste dia" else "Exercícios",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { reorder = !reorder }) { Text(if (reorder) "Pronto" else "Mudar ordem") }
                    }
                }
            }
            itemsIndexed(cards, key = { _, c -> c.row.log.id }) { i, card ->
                ExerciseCard(
                    card,
                    onClick = { onOpenLog(card.row.log.id) },
                    onRemove = { dialog = TodayDialog.Remove(card.row) },
                    reorder = reorder,
                    canUp = i > 0,
                    canDown = i < cards.size - 1,
                    onMove = { delta -> session?.let { repo.moveLog(it.id, card.row.log.id, delta) } },
                    modifier = Modifier.animateItem(),
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (pickDate) {
        DayPicker(
            current = date,
            onPick = { date = it },
            onDismiss = { pickDate = false },
        )
    }

    val inSession = cards.map { it.row.log.exerciseId }.toSet()
    when (val d = dialog) {
        TodayDialog.None -> Unit
        TodayDialog.Switch -> WorkoutListDialog(
            title = if (isToday) "Treino de hoje" else "Treino de ${date.short()}",
            workouts = workouts,
            schedule = schedule,
            onPick = { w ->
                // Sai do dia quem não tem série com ✓ e não foi pulado (mesma regra do switchWorkout).
                val leaving = cards.filter { !it.row.log.skipped && it.row.doneCount == 0 }.map { it.row.name }
                when {
                    session == null -> { repo.createSessionWith(date, w.id); close() }
                    leaving.isEmpty() -> { repo.switchWorkout(session.id, w.id); close() }
                    else -> dialog = TodayDialog.ConfirmSwitch(w, leaving)
                }
            },
            onDismiss = close,
            footer = "Exercícios já feitos ou pulados continuam na lista. O plano da semana não muda.",
            closeOnPick = false,
        )
        is TodayDialog.ConfirmSwitch -> ConfirmDialog(
            title = "Trocar para ${d.workout.name}?",
            text = "Estes exercícios saem do dia, com o que estiver digitado neles:\n" +
                d.leaving.joinToString("\n") { "• $it" },
            confirm = "Trocar",
            onConfirm = { session?.let { repo.switchWorkout(it.id, d.workout.id) } },
            onDismiss = close,
        )
        TodayDialog.MergePick -> WorkoutListDialog(
            title = "Juntar qual treino?",
            workouts = workouts.filter { w -> sessionWorkouts.none { it.workoutId == w.id } },
            schedule = schedule,
            onPick = { w -> dialog = TodayDialog.MergeItems(w) },
            onDismiss = close,
            closeOnPick = false,
        )
        is TodayDialog.MergeItems -> MergeItemsDialog(
            repo, d.workout, inSession,
            onConfirm = { ids -> session?.let { repo.mergeWorkout(it.id, d.workout.id, ids) } },
            onDismiss = close,
        )
        TodayDialog.AddExercise -> ExercisePickerDialog(
            title = "Adicionar só neste dia",
            exercises = exercises,
            excluded = inSession,
            onPick = { ex -> session?.let { repo.addExerciseToday(it.id, ex.id) } },
            onCreateNew = { name -> dialog = TodayDialog.CreateExercise(name) },
            onDismiss = { if (dialog == TodayDialog.AddExercise) close() },
        )
        is TodayDialog.CreateExercise -> PlanItemDialog(
            title = "Novo exercício (só neste dia)",
            initial = PlanValues(d.name, false, 3, 10, 15),
            confirm = "Adicionar",
            note = "Ele não entra no plano. Para colocá-lo no plano, use a aba Plano.",
            onConfirm = { v ->
                session?.let { repo.createExerciseToday(it.id, v.name, v.unilateral, v.sets, v.min, v.max) }
            },
            onDismiss = close,
        )
        is TodayDialog.Remove -> ConfirmDialog(
            title = "Tirar deste dia?",
            text = if (d.row.doneCount > 0) "\"${d.row.name}\" já tem séries feitas. Elas serão apagadas. O plano não muda."
            else "\"${d.row.name}\" sai deste dia, com o que estiver digitado nele. O plano não muda.",
            confirm = "Tirar",
            onConfirm = { repo.removeFromToday(d.row.log.id) },
            onDismiss = close,
        )
    }
}

/** Dia futuro: só mostra o treino que o plano põe naquele dia. Não cria registro. */
@Composable
private fun FutureDay(
    workout: Workout?,
    items: List<PlanItemRow>,
    dateBar: @Composable () -> Unit,
    modifier: Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { dateBar() }
        item {
            Column {
                Text(workout?.name ?: "Descanso", style = MaterialTheme.typography.headlineSmall)
                Text(
                    if (workout != null) "Pelo plano da semana. Dia futuro: só para ver. Você registra quando o dia chegar."
                    else "O plano não tem treino neste dia da semana.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(items, key = { it.id }) { p ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${p.plannedSets} × ${p.repMin}–${p.repMax}" + if (p.unilateral) " · E/D" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** ‹ data › — tocar na data abre o calendário. */
@Composable
private fun DateBar(
    date: LocalDate,
    isToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit,
    onToday: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onPrev, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Dia anterior")
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).clickable(onClick = onPick).padding(vertical = 8.dp),
                ) {
                    Text(
                        if (isToday) "Hoje" else dayName(date.dayOfWeek.value),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(date.full(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo dia")
                }
            }
            if (!isToday) {
                TextButton(onClick = onToday, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Voltar para hoje")
                }
            }
        }
    }
}

/** Calendário para escolher qualquer dia: passado, hoje ou futuro. */
@Composable
private fun DayPicker(current: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = 2000..2100,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { ms ->
                    onPick(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    ) {
        DatePicker(state = state)
    }
}

/** Verde de "feito": legível no tema escuro e no claro. */
private val DoneGreen = Color(0xFF34C759)

/** ✅ quando o exercício está feito (todas as séries com ✓); círculo vazio quando não. */
@Composable
private fun DoneMark(done: Boolean, skipped: Boolean) {
    if (done) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = "Exercício feito",
            tint = DoneGreen,
            modifier = Modifier.size(30.dp),
        )
    } else {
        val ring = MaterialTheme.colorScheme.outline.copy(alpha = if (skipped) 0.4f else 1f)
        Box(
            Modifier
                .padding(2.dp)
                .size(26.dp)
                .border(2.dp, ring, CircleShape),
        )
    }
}

@Composable
private fun ExerciseCard(
    card: TodayCard,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    reorder: Boolean,
    canUp: Boolean,
    canDown: Boolean,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val row = card.row
    val allDone = row.doneCount > 0 && row.doneCount >= row.setCount
    val colors = when {
        row.log.skipped -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        allDone -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        else -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    }
    var menu by remember { mutableStateOf(false) }
    Card(onClick = onClick, colors = colors, modifier = modifier.fillMaxWidth().heightIn(min = 72.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp)) {
            DoneMark(done = allDone, skipped = row.log.skipped)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    row.name, style = MaterialTheme.typography.titleMedium,
                    color = if (row.log.skipped) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                )
                val status = when {
                    row.log.skipped -> "Pulado"
                    allDone -> "Feito"
                    row.doneCount > 0 -> "${row.doneCount}/${row.setCount} séries"
                    else -> "Pendente"
                }
                Text(
                    "$status · ${row.log.plannedSets} × ${row.log.repMin}–${row.log.repMax}" +
                        if (row.unilateral) " · E/D" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (card.increaseMarked && !row.log.skipped) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            "↑ subir o peso (você marcou)",
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (reorder) {
                IconButton(enabled = canUp, onClick = { onMove(-1) }) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Subir")
                }
                IconButton(enabled = canDown, onClick = { onMove(1) }) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Descer")
                }
            } else {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Tirar deste dia") }, onClick = { menu = false; onRemove() })
                    }
                }
            }
        }
    }
}

/** Nome do treino + dias da semana em que ele cai no plano. */
fun workoutSubtitle(w: Workout, schedule: List<DaySchedule>): String {
    val days = schedule.filter { it.workoutId == w.id }.joinToString(", ") { dayShort(it.dayOfWeek) }
    return if (days.isEmpty()) "fora da semana" else days
}

@Composable
private fun WorkoutListDialog(
    title: String,
    workouts: List<Workout>,
    schedule: List<DaySchedule>,
    onPick: (Workout) -> Unit,
    onDismiss: () -> Unit,
    footer: String? = null,
    closeOnPick: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(workouts, key = { it.id }) { w ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(w); if (closeOnPick) onDismiss() }
                            .padding(vertical = 12.dp),
                    ) {
                        Text(w.name, style = MaterialTheme.typography.titleMedium)
                        Text(workoutSubtitle(w, schedule), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
                if (footer != null) {
                    item {
                        Text(
                            footer, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Lista com caixas de seleção (todas marcadas) dos exercícios do treino a juntar. */
@Composable
private fun MergeItemsDialog(
    repo: Repository,
    workout: Workout,
    inSession: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    val items by remember(workout.id) { repo.planItems(workout.id) }.collectAsStateWithLifecycle(initialValue = null)
    var unchecked by remember { mutableStateOf(emptySet<Long>()) }
    val list = items
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Juntar: ${workout.name}") },
        text = {
            if (list == null) {
                Text("Carregando…")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    item {
                        Text(
                            "Desmarque o que você não vai fazer hoje.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    items(list, key = { it.id }) { item ->
                        val already = item.exerciseId in inSession
                        val checked = !already && item.id !in unchecked
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !already) {
                                    unchecked = if (item.id in unchecked) unchecked - item.id else unchecked + item.id
                                }
                                .padding(vertical = 4.dp),
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, enabled = !already)
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                Text(item.name)
                                Text(
                                    if (already) "já está na lista de hoje"
                                    else "${item.plannedSets} × ${item.repMin}–${item.repMax}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val selected = list.orEmpty().filter { it.exerciseId !in inSession && it.id !in unchecked }.map { it.id }.toSet()
            BigButton(
                "Juntar (${selected.size})",
                enabled = list != null && selected.isNotEmpty(),
                onClick = { onConfirm(selected); onDismiss() },
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
