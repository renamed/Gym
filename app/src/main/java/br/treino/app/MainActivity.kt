package br.treino.app

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.ui.AppNav
import br.treino.app.ui.theme.TreinoTheme
import br.treino.app.ui.timer.LocalRestTimer
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as TreinoApp
        setContent {
            // A tela não apaga sozinha enquanto o timer de descanso está contando (só com o app na frente).
            // Sem timer, ou com ele em 0:00, o celular apaga a tela normalmente.
            val timer by app.restTimer.state.collectAsStateWithLifecycle()
            val counting by produceState(timer.remainingMs(System.currentTimeMillis()) > 0, timer) {
                val left = timer.remainingMs(System.currentTimeMillis())
                value = left > 0
                if (left > 0) {
                    delay(left)
                    value = false
                }
            }
            DisposableEffect(counting) {
                if (counting) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                onDispose {}
            }

            val mode by app.settings.theme.collectAsStateWithLifecycle()
            val dark = when (mode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            TreinoTheme(mode) {
                CompositionLocalProvider(LocalRestTimer provides app.restTimer) {
                    AppNav(app)
                }
            }
        }
    }
}
