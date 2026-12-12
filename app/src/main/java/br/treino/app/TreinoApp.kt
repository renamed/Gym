package br.treino.app

import android.app.Application
import android.content.Context
import br.treino.app.data.AppDatabase
import br.treino.app.data.Repository
import br.treino.app.ui.timer.RestTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { DARK, LIGHT, SYSTEM }

/** Preferências simples (tema) guardadas em SharedPreferences. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(
        runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: "DARK") }.getOrDefault(ThemeMode.DARK)
    )
    val theme: StateFlow<ThemeMode> = _theme

    fun setTheme(mode: ThemeMode) {
        prefs.edit().putString("theme", mode.name).apply()
        _theme.value = mode
    }

    var seeded: Boolean
        get() = prefs.getBoolean("seeded", false)
        set(v) { prefs.edit().putBoolean("seeded", v).apply() }

    /** Já aplicou o "Concluir" nos registros antigos (atualização para a v1.3). */
    var concludedExisting: Boolean
        get() = prefs.getBoolean("concludedExisting", false)
        set(v) { prefs.edit().putBoolean("concludedExisting", v).apply() }
}

class TreinoApp : Application() {
    lateinit var repo: Repository
        private set
    lateinit var settings: Settings
        private set
    lateinit var restTimer: RestTimer
        private set

    override fun onCreate() {
        super.onCreate()
        settings = Settings(this)
        restTimer = RestTimer(this)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        repo = Repository(AppDatabase.create(this), scope)
        // Primeira coisa da fila: o plano inicial vem antes de qualquer sessão ser criada.
        repo.seedIfNeeded(settings.seeded) { settings.seeded = true }
        repo.concludeExistingOnce(settings.concludedExisting) { settings.concludedExisting = true }
        repo.fixWeights()
    }
}
