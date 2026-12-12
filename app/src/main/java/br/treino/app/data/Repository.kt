package br.treino.app.data

import android.util.Log
import androidx.room.withTransaction
import br.treino.app.backup.Backup
import br.treino.app.backup.BackupCodec
import br.treino.app.domain.LastTime
import br.treino.app.domain.WeightParser
import br.treino.app.domain.copiedDown
import br.treino.app.domain.hasReps
import br.treino.app.domain.setsRemovedByConclude
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/** Um exercício da sessão de hoje, pronto para o card da tela Hoje. */
data class TodayCard(val row: LogRow, val increaseMarked: Boolean)

/** Uma entrada do histórico de um exercício. sets = só as séries feitas. */
data class HistoryEntry(val row: LogRow, val date: LocalDate, val sets: List<SetLog>)

/** Um dia treinado, para a aba Histórico. */
data class DaySummary(
    val date: LocalDate,
    val workouts: List<String>,
    val done: List<String>,
    val skipped: List<String>,
)

/** A "última vez" de um exercício. */
data class LastTimeInfo(val date: LocalDate, val log: ExerciseLog, val sets: List<SetLog>)

private const val DEFAULT_SETS = 3
private const val DEFAULT_MIN = 10
private const val DEFAULT_MAX = 15

/**
 * Toda escrita passa por uma fila única e sequencial: digitar rápido nunca grava fora de ordem
 * e sair da tela nunca cancela uma gravação pendente.
 */
class Repository(private val db: AppDatabase, scope: CoroutineScope) {
    val dao = db.dao()
    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (job in queue) {
                try {
                    job()
                } catch (e: Exception) {
                    Log.e("Treino", "Falha ao gravar", e)
                }
            }
        }
    }

    fun enqueue(block: suspend () -> Unit) {
        queue.trySend(block)
    }

    /** Enfileira e espera o resultado (usado por backup e criação de itens). */
    suspend fun <T> runQueued(block: suspend () -> T): T {
        val result = CompletableDeferred<T>()
        queue.trySend {
            try {
                result.complete(block())
            } catch (e: Throwable) {
                result.completeExceptionally(e)
            }
        }
        return result.await()
    }

    // ================= Sessão de hoje =================

    fun seedIfNeeded(alreadySeeded: Boolean, markSeeded: () -> Unit) = enqueue {
        if (!alreadySeeded && dao.workoutCount() == 0 && dao.exerciseCount() == 0) {
            db.withTransaction { Seed.run(dao) }
        }
        markSeeded()
    }

    fun sessionFlow(date: LocalDate): Flow<Session?> = dao.sessionByDate(date.toString())

    /** Cria a sessão do dia (cópia do treino do dia da semana), se ainda não existir. */
    fun ensureSession(date: LocalDate) = enqueue {
        db.withTransaction {
            if (dao.sessionByDateOnce(date.toString()) == null) {
                val sid = dao.insertSession(Session(date = date.toString()))
                val wid = dao.scheduleFor(date.dayOfWeek.value)?.workoutId
                if (wid != null) addWorkout(sid, wid, null)
            }
        }
    }

    /**
     * Registro de um dia passado: cria a sessão daquele dia com o treino escolhido
     * (ou vazia, se workoutId = null). Se a sessão já existe, troca o treino.
     */
    fun createSessionWith(date: LocalDate, workoutId: Long?) = enqueue {
        db.withTransaction {
            val existing = dao.sessionByDateOnce(date.toString())
            val sid = existing?.id ?: dao.insertSession(Session(date = date.toString()))
            if (workoutId != null) addWorkout(sid, workoutId, null)
        }
    }

    /** Dias com algo feito ou pulado, mais recente primeiro. Dias só com pendentes não aparecem. */
    fun days(): Flow<List<DaySummary>> =
        combine(dao.dayLogRows(), dao.allSessionWorkoutsFlow()) { rows, workouts ->
            val workoutsBySession = workouts.groupBy { it.sessionId }
            rows.groupBy { it.sessionId }.mapNotNull { (sid, logs) ->
                val done = logs.filter { !it.skipped && it.doneCount > 0 }.map { it.name }
                val skipped = logs.filter { it.skipped }.map { it.name }
                if (done.isEmpty() && skipped.isEmpty()) null
                else DaySummary(
                    date = LocalDate.parse(logs.first().date),
                    workouts = workoutsBySession[sid].orEmpty().map { it.name },
                    done = done,
                    skipped = skipped,
                )
            }.sortedByDescending { it.date }
        }

    fun todayCards(sessionId: Long, date: LocalDate): Flow<List<TodayCard>> =
        dao.logRows(sessionId).mapLatest { rows ->
            rows.map { row ->
                val last = lastTime(row.log.exerciseId, date)
                TodayCard(row, last?.log?.increaseNext == true)
            }
        }

    fun sessionWorkouts(sessionId: Long) = dao.sessionWorkouts(sessionId)

    /** Troca o treino de hoje. Exercícios com série feita ou pulados continuam. */
    fun switchWorkout(sessionId: Long, workoutId: Long) = enqueue {
        db.withTransaction {
            for (l in dao.logsForSession(sessionId)) {
                val hasDone = dao.setsOnce(l.id).any { it.done }
                if (!l.skipped && !hasDone) dao.deleteLog(l.id)
            }
            dao.deleteSessionWorkouts(sessionId)
            addWorkout(sessionId, workoutId, null)
        }
    }

    /** Junta outro treino à sessão de hoje, só com os itens escolhidos. */
    fun mergeWorkout(sessionId: Long, workoutId: Long, planItemIds: Set<Long>) = enqueue {
        db.withTransaction { addWorkout(sessionId, workoutId, planItemIds) }
    }

    private suspend fun addWorkout(sessionId: Long, workoutId: Long, only: Set<Long>?) {
        val w = dao.workout(workoutId) ?: return
        if (dao.sessionWorkoutCount(sessionId, workoutId) == 0) {
            dao.insertSessionWorkout(SessionWorkout(sessionId = sessionId, workoutId = workoutId, name = w.name))
        }
        val present = dao.logsForSession(sessionId).map { it.exerciseId }.toMutableSet()
        for (item in dao.planItemsOnce(workoutId)) {
            if (only != null && item.id !in only) continue
            if (!present.add(item.exerciseId)) continue
            createLog(sessionId, item.exerciseId, item.plannedSets, item.repMin, item.repMax)
        }
    }

    /** Adiciona um exercício só à sessão de hoje. */
    fun addExerciseToday(sessionId: Long, exerciseId: Long) = enqueue {
        db.withTransaction {
            if (dao.logsForSession(sessionId).any { it.exerciseId == exerciseId }) return@withTransaction
            val plan = dao.anyPlanFor(exerciseId)
            createLog(
                sessionId, exerciseId,
                plan?.plannedSets ?: DEFAULT_SETS, plan?.repMin ?: DEFAULT_MIN, plan?.repMax ?: DEFAULT_MAX,
            )
        }
    }

    fun createExerciseToday(
        sessionId: Long, name: String, unilateral: Boolean, sets: Int, min: Int, max: Int,
    ) = enqueue {
        db.withTransaction {
            val eid = findOrCreateExercise(name, unilateral)
            if (dao.logsForSession(sessionId).none { it.exerciseId == eid }) {
                createLog(sessionId, eid, sets, min, max)
            }
        }
    }

    fun removeFromToday(logId: Long) = enqueue { dao.deleteLog(logId) }

    /** Muda a ordem de um exercício só naquele dia (o plano não muda). delta = -1 sobe, +1 desce. */
    fun moveLog(sessionId: Long, logId: Long, delta: Int) = enqueue {
        db.withTransaction {
            val logs = dao.logsForSession(sessionId).toMutableList()
            val i = logs.indexOfFirst { it.id == logId }
            val j = i + delta
            if (i < 0 || j !in logs.indices) return@withTransaction
            logs.add(j, logs.removeAt(i))
            logs.forEachIndexed { pos, l -> dao.setLogPosition(l.id, pos) }
        }
    }

    /**
     * Cria o registro do exercício com as séries vazias: peso, repetições e "sem peso" não vêm
     * da última vez (ela aparece só no card "Última vez" da tela do exercício).
     */
    private suspend fun createLog(sessionId: Long, exerciseId: Long, sets: Int, min: Int, max: Int) {
        val pos = (dao.maxLogPosition(sessionId) ?: -1) + 1
        val logId = dao.insertLog(
            ExerciseLog(
                sessionId = sessionId, exerciseId = exerciseId, position = pos,
                plannedSets = sets, repMin = min, repMax = max,
            )
        )
        for (i in 0 until sets) {
            dao.insertSet(SetLog(exerciseLogId = logId, idx = i))
        }
    }

    // ================= Exercício =================

    fun logRow(logId: Long) = dao.logRow(logId)
    fun sets(logId: Long) = dao.sets(logId)

    suspend fun lastTime(exerciseId: Long, today: LocalDate): LastTimeInfo? {
        val pick = LastTime.pick(dao.logSummaries(exerciseId), today) ?: return null
        val log = dao.log(pick.logId) ?: return null
        return LastTimeInfo(LocalDate.parse(pick.date), log, dao.setsOnce(log.id).filter { it.done })
    }

    /** Você marca no fim do exercício; o aviso aparece na próxima vez que fizer esse exercício. */
    fun setIncreaseNext(logId: Long, value: Boolean) = enqueue { dao.setIncreaseNext(logId, value) }

    fun updateWeight(setId: Long, text: String) = enqueue { dao.updateWeight(setId, text, WeightParser.parse(text)) }

    /**
     * Pesos para corrigir um por um: texto que o conserto automático não resolveu
     * e séries feitas com o peso vazio (sem "sem peso").
     */
    fun badWeights(): Flow<List<BadWeightRow>> = dao.badWeights()

    /** Na correção um por um: a série passa a ser "sem peso" (para texto sem número, ex.: "elástico"). */
    fun fixWeightAsNoWeight(setId: Long) = enqueue {
        db.withTransaction {
            dao.updateWeight(setId, "", null)
            dao.setNoWeight(setId, true)
        }
    }

    /**
     * O peso é só número desde a v1.13.1. Conserta sozinho o que é simples (espaços: "22, 5" → "22,5").
     * O resto (letras, "+") fica fora do gráfico até ser corrigido um por um ([badWeights]).
     * Roda ao abrir o app e depois de importar backup; não muda nada se já está tudo certo.
     */
    fun fixWeights() = enqueue { fixWeightsNow() }

    private suspend fun fixWeightsNow() {
        db.withTransaction {
            for (s in dao.setsWithWeight()) {
                val text = WeightParser.autoFix(s.weightText) ?: s.weightText
                val kg = WeightParser.parse(text)
                if (text != s.weightText || kg != s.weightKg) dao.updateWeight(s.id, text, kg)
            }
        }
    }
    fun updateReps(setId: Long, reps: Int?) = enqueue { dao.updateReps(setId, reps) }
    fun updateRepsLeft(setId: Long, reps: Int?) = enqueue { dao.updateRepsLeft(setId, reps) }
    fun updateRepsRight(setId: Long, reps: Int?) = enqueue { dao.updateRepsRight(setId, reps) }
    fun setDone(setId: Long, done: Boolean) = enqueue { dao.setDone(setId, done) }
    fun setSkipped(logId: Long, skipped: Boolean) = enqueue { dao.setSkipped(logId, skipped) }
    fun setNote(logId: Long, note: String) = enqueue { dao.setNote(logId, note) }

    /** Nova série copiando os valores da anterior (não marcada como feita). */
    fun addSet(logId: Long) = enqueue {
        val last = dao.setsOnce(logId).lastOrNull()
        dao.insertSet(
            SetLog(
                exerciseLogId = logId, idx = (last?.idx ?: -1) + 1,
                weightText = last?.weightText ?: "", weightKg = last?.weightKg,
                reps = last?.reps, repsLeft = last?.repsLeft, repsRight = last?.repsRight,
                noWeight = last?.noWeight ?: false,
            )
        )
    }

    /** Série "sem peso": conta só repetições. */
    fun setNoWeight(setId: Long, noWeight: Boolean) = enqueue { dao.setNoWeight(setId, noWeight) }

    fun removeSet(setId: Long) = enqueue { dao.deleteSet(setId) }

    /** Botão ⏬: copia peso, "sem peso" e repetições da série para todas as de baixo (o ✓ não). */
    fun copySetDown(logId: Long, setId: Long) = enqueue {
        dao.updateSets(copiedDown(dao.setsOnce(logId), setId))
    }

    /**
     * Botão "Concluir": séries com repetições preenchidas viram feitas; séries sem repetições
     * (não feitas) são removidas. Se nenhuma série tem repetições, nada muda.
     */
    fun concludeLog(logId: Long) = enqueue {
        db.withTransaction { concludeSets(logId) }
    }

    private suspend fun concludeSets(logId: Long) {
        val sets = dao.setsOnce(logId)
        val (filled, _) = sets.partition { it.done || it.hasReps() }
        if (filled.isEmpty()) return
        filled.filter { !it.done }.forEach { dao.setDone(it.id, true) }
        setsRemovedByConclude(sets).forEach { dao.deleteSet(it.id) }
    }

    /**
     * Uma vez só, ao atualizar para a versão com "Concluir": aplica o Concluir em todos os
     * exercícios já cadastrados (não pulados), para quem preencheu valores sem tocar no ✓.
     */
    fun concludeExistingOnce(alreadyDone: Boolean, markDone: () -> Unit) = enqueue {
        if (!alreadyDone) {
            db.withTransaction {
                for (log in dao.allLogs()) if (!log.skipped) concludeSets(log.id)
            }
        }
        markDone()
    }

    // ================= Histórico =================

    fun exercisesWithLast() = dao.exercisesWithLast()
    fun exerciseFlow(id: Long) = dao.exerciseFlow(id)

    /** Registros do exercício com série feita ou pulados (pendentes não aparecem), mais recente primeiro. */
    fun history(exerciseId: Long): Flow<List<HistoryEntry>> =
        combine(dao.historyRows(exerciseId), dao.doneSetsForExercise(exerciseId)) { rows, sets ->
            val byLog = sets.groupBy { it.exerciseLogId }
            rows.mapNotNull { row ->
                val done = byLog[row.log.id].orEmpty()
                if (!row.log.skipped && done.isEmpty()) null
                else HistoryEntry(row, LocalDate.parse(row.date), done)
            }
        }

    // ================= Plano =================

    fun workouts() = dao.workouts()
    fun workoutFlow(id: Long) = dao.workoutFlow(id)
    fun schedule() = dao.schedule()
    fun exercises() = dao.exercises()
    fun planItems(workoutId: Long) = dao.planItems(workoutId)

    suspend fun planItemsOnce(workoutId: Long) = runQueued { dao.planItemsOnce(workoutId) }

    suspend fun addWorkout(name: String): Long = runQueued {
        val pos = dao.workoutsOnce().maxOfOrNull { it.position + 1 } ?: 0
        dao.insertWorkout(Workout(name = name.trim(), position = pos))
    }

    fun renameWorkout(id: Long, name: String) = enqueue {
        dao.workout(id)?.let { dao.updateWorkout(it.copy(name = name.trim())) }
    }

    fun deleteWorkout(id: Long) = enqueue { dao.deleteWorkout(id) }

    fun setSchedule(dayOfWeek: Int, workoutId: Long?) = enqueue { dao.upsertSchedule(DaySchedule(dayOfWeek, workoutId)) }

    fun addPlanItemExisting(workoutId: Long, exerciseId: Long) = enqueue {
        db.withTransaction {
            val items = dao.planItemsOnce(workoutId)
            if (items.any { it.exerciseId == exerciseId }) return@withTransaction
            val ref = dao.anyPlanFor(exerciseId)
            dao.insertWorkoutExercise(
                WorkoutExercise(
                    workoutId = workoutId, exerciseId = exerciseId,
                    position = (items.maxOfOrNull { it.position } ?: -1) + 1,
                    plannedSets = ref?.plannedSets ?: DEFAULT_SETS,
                    repMin = ref?.repMin ?: DEFAULT_MIN, repMax = ref?.repMax ?: DEFAULT_MAX,
                )
            )
        }
    }

    fun addPlanItemNew(workoutId: Long, name: String, unilateral: Boolean, sets: Int, min: Int, max: Int) = enqueue {
        db.withTransaction {
            val eid = findOrCreateExercise(name, unilateral)
            val items = dao.planItemsOnce(workoutId)
            if (items.any { it.exerciseId == eid }) return@withTransaction
            dao.insertWorkoutExercise(
                WorkoutExercise(
                    workoutId = workoutId, exerciseId = eid,
                    position = (items.maxOfOrNull { it.position } ?: -1) + 1,
                    plannedSets = sets, repMin = min, repMax = max,
                )
            )
        }
    }

    /** Muda o plano daqui para frente. Nome e unilateral pertencem ao exercício (valem em todos os treinos). */
    fun updatePlanItem(itemId: Long, name: String, unilateral: Boolean, sets: Int, min: Int, max: Int) = enqueue {
        db.withTransaction {
            val we = dao.workoutExercise(itemId) ?: return@withTransaction
            dao.updateWorkoutExercise(we.copy(plannedSets = sets, repMin = min, repMax = max))
            dao.exercise(we.exerciseId)?.let { dao.updateExercise(it.copy(name = name.trim(), unilateral = unilateral)) }
        }
    }

    fun removePlanItem(itemId: Long) = enqueue { dao.deleteWorkoutExercise(itemId) }

    fun movePlanItem(workoutId: Long, itemId: Long, delta: Int) = enqueue {
        db.withTransaction {
            val items = dao.planItemsOnce(workoutId).toMutableList()
            val i = items.indexOfFirst { it.id == itemId }
            val j = i + delta
            if (i < 0 || j !in items.indices) return@withTransaction
            items.add(j, items.removeAt(i))
            items.forEachIndexed { pos, row ->
                dao.workoutExercise(row.id)?.let { dao.updateWorkoutExercise(it.copy(position = pos)) }
            }
        }
    }

    private suspend fun findOrCreateExercise(name: String, unilateral: Boolean): Long =
        dao.exerciseByName(name)?.id ?: dao.insertExercise(Exercise(name = name.trim(), unilateral = unilateral))

    // ================= Backup =================

    suspend fun exportJson(): String = runQueued {
        db.withTransaction {
            BackupCodec.encode(
                Backup(
                    exportedAt = LocalDateTime.now().withNano(0).toString(),
                    workouts = dao.allWorkouts(),
                    schedule = dao.allSchedule(),
                    exercises = dao.allExercises(),
                    workoutExercises = dao.allWorkoutExercises(),
                    sessions = dao.allSessions(),
                    sessionWorkouts = dao.allSessionWorkouts(),
                    exerciseLogs = dao.allLogs(),
                    setLogs = dao.allSets(),
                )
            )
        }
    }

    /** Apaga tudo e restaura o backup, numa transação (se falhar, nada muda). */
    suspend fun importBackup(b: Backup) = runQueued {
        db.withTransaction {
            dao.clearSets(); dao.clearLogs(); dao.clearSessionWorkouts(); dao.clearSessions()
            dao.clearSchedule(); dao.clearWorkoutExercises(); dao.clearWorkouts(); dao.clearExercises()
            dao.insertExercises(b.exercises)
            dao.insertWorkouts(b.workouts)
            dao.insertWorkoutExercises(b.workoutExercises)
            dao.insertSchedule(b.schedule)
            dao.insertSessions(b.sessions)
            dao.insertSessionWorkouts(b.sessionWorkouts)
            dao.insertLogs(b.exerciseLogs)
            dao.insertSets(b.setLogs)
        }
        // Backup antigo pode ter peso em texto.
        fixWeightsNow()
    }
}
