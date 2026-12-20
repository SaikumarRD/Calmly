package app.calmly.study.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.calmly.study.CalmlyApp
import app.calmly.study.ui.screens.exams.ExamsScreen
import app.calmly.study.ui.screens.exams.ExamsViewModel
import app.calmly.study.ui.screens.focus.FocusScreen
import app.calmly.study.ui.screens.focus.FocusViewModel
import app.calmly.study.ui.screens.settings.SettingsScreen
import app.calmly.study.ui.screens.settings.SettingsViewModel
import app.calmly.study.ui.screens.today.TodayScreen
import app.calmly.study.ui.screens.today.TodayViewModel

private enum class CalmlyTab(val route: String, val label: String, val icon: ImageVector) {
    TODAY("today", "Today", Icons.Rounded.WbSunny),
    EXAMS("exams", "Exams", Icons.Rounded.School),
    FOCUS("focus", "Focus", Icons.Rounded.Timer),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings),
}

@Composable
fun CalmlyNavHost(
    app: CalmlyApp,
    requestedRoute: String? = null,
    onRouteConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var pendingFocusTaskKey by remember { mutableStateOf<String?>(null) }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(requestedRoute) {
        val valid = CalmlyTab.entries.any { it.route == requestedRoute }
        if (requestedRoute != null && valid) {
            navigateToTab(requestedRoute)
            onRouteConsumed()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                CalmlyTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { navigateToTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = CalmlyTab.TODAY.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(CalmlyTab.TODAY.route) {
                val vm: TodayViewModel = viewModel(
                    factory = TodayViewModel.factory(app.repository),
                )
                TodayScreen(
                    viewModel = vm,
                    onStartFocus = { task ->
                        pendingFocusTaskKey = task.key
                        navigateToTab(CalmlyTab.FOCUS.route)
                    },
                    onOpenExams = { navigateToTab(CalmlyTab.EXAMS.route) },
                )
            }

            composable(CalmlyTab.EXAMS.route) {
                val vm: ExamsViewModel = viewModel(
                    factory = ExamsViewModel.factory(app.repository),
                )
                ExamsScreen(viewModel = vm)
            }

            composable(CalmlyTab.FOCUS.route) {
                val vm: FocusViewModel = viewModel(
                    factory = FocusViewModel.factory(context, app.repository),
                )
                FocusScreen(
                    viewModel = vm,
                    initialTaskKey = pendingFocusTaskKey,
                )
            }

            composable(CalmlyTab.SETTINGS.route) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(context, app.repository),
                )
                SettingsScreen(viewModel = vm)
            }
        }
    }
}
