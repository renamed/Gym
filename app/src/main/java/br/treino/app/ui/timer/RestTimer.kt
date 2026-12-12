package br.treino.app.ui.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.domain.REST_DONE_VIBRATION
import br.treino.app.domain.RestTimerState
import br.treino.app.domain.formatRest
import br.treino.app.ui.components.BigButtonHeight
import br.treino.app.ui.components.ConfirmDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Timer de descanso, um só para o app todo. Fica salvo em SharedPreferences
 * para continuar certo se o Android fechar o app enquanto o celular está bloqueado.
 * A vibração do fim fica agendada no AlarmManager, para vibrar também com o celular
 * bloqueado ou o app em segundo plano.
 */
class RestTimer(context: Context) {
    private val prefs = context.getSharedPreferences("rest_timer", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val doneIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, RestDoneReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private val _state = MutableStateFlow(
        RestTimerState(prefs.getBoolean("visible", false), prefs.getLong("endAt", 0L))
    )
    val state: StateFlow<RestTimerState> = _state

    init {
        // Reagenda caso o alarme tenha se perdido (ex.: app forçado a parar com o timer contando).
        scheduleVibration(_state.value)
    }

    fun start() = set(_state.value.start(now()))
    fun add(ms: Long) = set(_state.value.add(now(), ms))
    fun open() = set(_state.value.open())
    fun stop() = set(_state.value.stop())

    private fun set(s: RestTimerState) {
        _state.value = s
        prefs.edit().putBoolean("visible", s.visible).putLong("endAt", s.endAt).apply()
        scheduleVibration(s)
    }

    /** Agenda a vibração para quando o timer zerar, ou cancela se não há contagem. */
    private fun scheduleVibration(s: RestTimerState) {
        alarms.cancel(doneIntent)
        val at = s.vibrateAt(now()) ?: return
        if (Build.VERSION.SDK_INT >= 31 && !alarms.canScheduleExactAlarms()) {
            // Sem permissão de alarme exato: o Android pode atrasar um pouco.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, doneIntent)
        } else {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, doneIntent)
        }
    }

    private fun now() = System.currentTimeMillis()
}

/** O timer de descanso zerou: vibra curto 3 vezes. Sem som. */
class RestDoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!vibrator.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(REST_DONE_VIBRATION, -1)
        // Uso "alarme": o Android deixa vibrar com o app em segundo plano e com o celular no silencioso.
        if (Build.VERSION.SDK_INT >= 33) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }
}

val LocalRestTimer = staticCompositionLocalOf<RestTimer?> { null }

/** Ícone do topo das telas: abre a barra do timer em 0:00. Some enquanto a barra aparece. */
@Composable
fun RestTimerButton() {
    val timer = LocalRestTimer.current ?: return
    val state by timer.state.collectAsStateWithLifecycle()
    if (state.visible) return
    IconButton(
        onClick = { timer.open() },
        modifier = Modifier.semantics { contentDescription = "Timer de descanso" },
    ) {
        Text("⏱", fontSize = 22.sp)
    }
}

/** Barra do timer: contagem, Parar, −30s, +30s e +1min. Ao zerar, vibra (RestDoneReceiver) e fica em 0:00. */
@Composable
fun RestTimerBar(modifier: Modifier = Modifier) {
    val timer = LocalRestTimer.current ?: return
    val state by timer.state.collectAsStateWithLifecycle()
    if (!state.visible) return
    var confirmStop by remember { mutableStateOf(false) }
    val remaining by produceState(state.remainingMs(System.currentTimeMillis()), state) {
        while (true) {
            value = state.remainingMs(System.currentTimeMillis())
            if (value == 0L) break
            delay(200)
        }
    }
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                formatRest(remaining),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1.2f),
            )
            TimerButton("Parar", Modifier.weight(1f)) { confirmStop = true }
            TimerButton("−30s", Modifier.weight(1f)) { timer.add(-30_000L) }
            TimerButton("+30s", Modifier.weight(1f)) { timer.add(30_000L) }
            TimerButton("+1min", Modifier.weight(1f)) { timer.add(60_000L) }
        }
    }
    if (confirmStop) {
        ConfirmDialog(
            title = "Parar o timer?",
            text = "O timer some da tela. Para usar de novo, toque no ⏱ no topo.",
            confirm = "Parar",
            onConfirm = { timer.stop() },
            onDismiss = { confirmStop = false },
        )
    }
}

@Composable
private fun TimerButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = 4.dp),
        modifier = modifier.heightIn(min = BigButtonHeight),
    ) { Text(text, maxLines = 1) }
}
