package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vinicius.controleleila.ui.FinanceViewModel

sealed class Screen(val route: String, val icon: @Composable () -> Unit, val label: String) {
    object Dashboard : Screen("dashboard", { Icon(Icons.Default.Home, null) }, "Início")
    object Expenses : Screen("expenses", { Icon(Icons.Default.List, null) }, "Gastos")
    object AddExpense : Screen("add_expense", { Icon(Icons.Default.Add, null) }, "Adicionar")
    object Cards : Screen("cards", { Icon(Icons.Default.CreditCard, null) }, "Cartões")
    object Profile : Screen("profile", { Icon(Icons.Default.Person, null) }, "Perfil")
}

@Composable
fun MainScreen(viewModel: FinanceViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                val items = listOf(Screen.Dashboard, Screen.Expenses, Screen.AddExpense, Screen.Cards, Screen.Profile)
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = screen.icon,
                        label = { Text(screen.label) },
                        selected = currentDestination?.route == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) { DashboardScreen(viewModel) }
            composable(Screen.Expenses.route) { ExpensesScreen(viewModel) }
            composable(Screen.AddExpense.route) { AddExpenseScreen(viewModel) }
            composable(Screen.Cards.route) { CardsScreen(viewModel) }
            composable(Screen.Profile.route) { ProfileScreen(viewModel) }
        }
    }
}
