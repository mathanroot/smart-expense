package com.smartexpense.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.smartexpense.presentation.categories.CategoriesScreen
import com.smartexpense.presentation.categories.CategoriesViewModel
import com.smartexpense.presentation.dashboard.DashboardScreen
import com.smartexpense.presentation.dashboard.DashboardViewModel
import com.smartexpense.presentation.expenses.ExpensesScreen
import com.smartexpense.presentation.expenses.ExpensesViewModel
import com.smartexpense.presentation.reports.ReportsScreen
import com.smartexpense.presentation.reports.ReportsViewModel
import com.smartexpense.presentation.settings.SettingsScreen
import com.smartexpense.presentation.settings.SettingsViewModel
import com.smartexpense.ui.theme.BrandPrimary
import com.smartexpense.ui.theme.DarkBackground
import com.smartexpense.ui.theme.DarkSurfaceCard

val bottomNavScreens = listOf(
    Screen.Home,
    Screen.Expenses,
    Screen.Reports,
    Screen.Settings
)

@Composable
fun AppNavigation(
    navController: NavHostController,
    dashboardViewModel: DashboardViewModel,
    expensesViewModel: ExpensesViewModel,
    reportsViewModel: ReportsViewModel,
    settingsViewModel: SettingsViewModel,
    categoriesViewModel: CategoriesViewModel,
    onLaunchQuickEntry: () -> Unit
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = DarkSurfaceCard,
                contentColor = Color.White
            ) {
                bottomNavScreens.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = { Text(screen.title) },
                        selected = isSelected,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = BrandPrimary,
                            indicatorColor = BrandPrimary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onLaunchQuickEntry,
                containerColor = BrandPrimary,
                contentColor = Color.Black,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Expense",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                DashboardScreen(
                    viewModel = dashboardViewModel,
                    onNavigateToQuickEntry = onLaunchQuickEntry
                )
            }
            composable(Screen.Expenses.route) {
                ExpensesScreen(
                    viewModel = expensesViewModel,
                    onNavigateToQuickEntry = onLaunchQuickEntry
                )
            }
            composable(Screen.Reports.route) {
                ReportsScreen(
                    viewModel = reportsViewModel
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateToCategories = {
                        navController.navigate(Screen.Categories.route)
                    }
                )
            }
            composable(Screen.Categories.route) {
                CategoriesScreen(
                    viewModel = categoriesViewModel
                )
            }
        }
    }
}
