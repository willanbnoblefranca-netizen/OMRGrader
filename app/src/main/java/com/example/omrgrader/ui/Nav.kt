package com.example.omrgrader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("exams", "Exams", Icons.Outlined.Description),
    Tab("roster", "Roster", Icons.Outlined.People),
    Tab("bank", "Bank", Icons.Outlined.Quiz),
    Tab("scanpick", "Scan", Icons.Outlined.CameraAlt),
    Tab("stats", "Stats", Icons.Outlined.BarChart),
)

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Box(Modifier.fillMaxSize().background(glassBackground())) {
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    tonalElevation = 0.dp,
                ) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo("exams") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "exams", modifier = Modifier.padding(pad)) {
            composable("exams") { ExamsScreen(vm, nav) }
            composable("newexam") { NewExamScreen(vm, nav) }
            composable("exam/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                ExamDetailScreen(vm, nav, it.arguments!!.getLong("id"))
            }
            composable("keys/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                KeysScreen(vm, nav, it.arguments!!.getLong("id"))
            }
            composable("results/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                ResultsScreen(vm, nav, it.arguments!!.getLong("id"))
            }
            composable("paper/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                PaperPreviewScreen(vm, nav, it.arguments!!.getLong("id"))
            }
            composable("review/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                ReviewScreen(vm, nav, it.arguments!!.getLong("id"))
            }

            composable("roster") { RosterScreen(vm, nav) }
            composable("addstudent") { AddStudentScreen(vm, nav) }
            composable("editstudent/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
                EditStudentScreen(vm, nav, it.arguments!!.getString("id").orEmpty())
            }
            composable("import") { ImportCsvScreen(vm, nav) }

            composable("bank") { QuestionsScreen(vm, nav) }
            composable("question/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                QuestionEditScreen(vm, nav, it.arguments!!.getLong("id"))
            }
            composable("qimport") { QuestionImportScreen(vm, nav) }
            composable("toslist") { TosListScreen(vm, nav) }
            composable("tos/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                TosEditorScreen(vm, nav, it.arguments!!.getLong("id"))
            }

            composable("scanpick") { ScanPickScreen(vm, nav) }
            composable("camera/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                CameraScreen(vm, nav, it.arguments!!.getLong("id"))
            }
            composable("scanresult/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                ScanResultScreen(vm, nav, it.arguments!!.getLong("id"))
            }

            composable("stats") { StatsScreen(vm) }
        }
    }
    }
}
