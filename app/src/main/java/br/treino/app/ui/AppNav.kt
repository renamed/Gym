package br.treino.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.treino.app.TreinoApp
import br.treino.app.ui.exercise.ExerciseScreen
import br.treino.app.ui.history.HistoryDetailScreen
import br.treino.app.ui.history.DaysScreen
import java.time.LocalDate
import br.treino.app.ui.plan.PlanScreen
import br.treino.app.ui.plan.WorkoutEditScreen
import br.treino.app.ui.settings.SettingsScreen
import br.treino.app.ui.today.TodayScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("today", "Hoje", Icons.Filled.Home),
    Tab("history", "Histórico", Icons.Filled.DateRange),
    Tab("plan", "Plano", Icons.AutoMirrored.Filled.List),
    Tab("settings", "Ajustes", Icons.Filled.Settings),
)

@Composable
fun AppNav(app: TreinoApp) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }

    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.goTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "today", modifier = Modifier.padding(padding)) {
            composable("today") {
                TodayScreen(app.repo, onOpenLog = { nav.navigate("exercise/$it") })
            }
            composable("history") {
                DaysScreen(app.repo, onOpenDay = { nav.navigate("day/$it") })
            }
            composable("day/{date}", arguments = listOf(navArgument("date") { type = NavType.StringType })) {
                TodayScreen(
                    app.repo,
                    onOpenLog = { id -> nav.navigate("exercise/$id") },
                    initialDate = LocalDate.parse(it.arguments!!.getString("date")),
                    onBack = { nav.popBackStack() },
                )
            }
            composable("plan") {
                PlanScreen(app.repo, onOpenWorkout = { nav.navigate("workout/$it") })
            }
            composable("settings") {
                SettingsScreen(app)
            }
            composable("exercise/{logId}", arguments = listOf(navArgument("logId") { type = NavType.LongType })) {
                ExerciseScreen(
                    app.repo,
                    logId = it.arguments!!.getLong("logId"),
                    onBack = { nav.popBackStack() },
                    onHistory = { exId -> nav.navigate("historyDetail/$exId") },
                )
            }
            composable(
                "historyDetail/{exerciseId}",
                arguments = listOf(navArgument("exerciseId") { type = NavType.LongType }),
            ) {
                HistoryDetailScreen(app.repo, it.arguments!!.getLong("exerciseId"), onBack = { nav.popBackStack() })
            }
            composable("workout/{workoutId}", arguments = listOf(navArgument("workoutId") { type = NavType.LongType })) {
                WorkoutEditScreen(app.repo, it.arguments!!.getLong("workoutId"), onBack = { nav.popBackStack() })
            }
        }
    }
    FixWeightsPrompt(app.repo)
}

private fun NavHostController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
