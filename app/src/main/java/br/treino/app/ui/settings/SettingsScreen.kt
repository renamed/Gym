package br.treino.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.treino.app.ThemeMode
import br.treino.app.TreinoApp
import br.treino.app.backup.Backup
import br.treino.app.backup.BackupCodec
import br.treino.app.backup.InvalidBackupException
import br.treino.app.ui.components.BigButton
import br.treino.app.ui.components.BigTonalButton
import br.treino.app.ui.components.ConfirmDialog
import br.treino.app.ui.components.ScreenScaffold
import br.treino.app.ui.components.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(app: TreinoApp) {
    val repo = app.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme by app.settings.theme.collectAsStateWithLifecycle()
    var message by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<Backup?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val json = repo.exportJson()
                writeText(context, uri, json)
                "Backup exportado."
            } catch (e: Exception) {
                "Não foi possível exportar: ${e.message}"
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val text = readText(context, uri)
                pending = withContext(Dispatchers.Default) { BackupCodec.decode(text) }
            } catch (e: InvalidBackupException) {
                message = e.message
            } catch (e: Exception) {
                message = "Não foi possível ler o arquivo."
            }
        }
    }

    ScreenScaffold(title = "Ajustes", tab = true) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionTitle("Tema")
            listOf(ThemeMode.DARK to "Escuro", ThemeMode.LIGHT to "Claro", ThemeMode.SYSTEM to "Seguir o sistema").forEach { (mode, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .selectable(selected = theme == mode, onClick = { app.settings.setTheme(mode) }),
                ) {
                    RadioButton(selected = theme == mode, onClick = null)
                    Text(label, modifier = Modifier.padding(start = 12.dp))
                }
            }

            SectionTitle("Backup")
            Text(
                "Exporta tudo (plano, semana e histórico) para um arquivo JSON. " +
                    "Guarde o arquivo fora do celular (Drive, e-mail, computador).",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BigButton(
                "Exportar backup (JSON)",
                onClick = { exportLauncher.launch("treino-backup-${LocalDate.now()}.json") },
                modifier = Modifier.fillMaxWidth(),
            )
            BigTonalButton(
                "Importar backup",
                onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Importar substitui todos os dados atuais pelos do arquivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }

    pending?.let { b ->
        ConfirmDialog(
            title = "Substituir todos os dados?",
            text = "O arquivo tem ${b.workouts.size} treinos, ${b.exercises.size} exercícios e ${b.sessions.size} dias registrados " +
                "(exportado em ${b.exportedAt.replace('T', ' ')}). Os dados atuais serão apagados.",
            confirm = "Substituir",
            onConfirm = {
                scope.launch {
                    message = try {
                        repo.importBackup(b)
                        "Backup importado."
                    } catch (e: Exception) {
                        "Falha ao importar; nada foi alterado."
                    }
                }
            },
            onDismiss = { pending = null },
        )
    }
}

private suspend fun writeText(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        ?: error("arquivo indisponível")
}

private suspend fun readText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        ?: error("arquivo indisponível")
}
