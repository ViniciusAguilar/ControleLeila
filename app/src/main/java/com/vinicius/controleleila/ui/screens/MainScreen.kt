package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vinicius.controleleila.ui.FinanceViewModel
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
sealed class Screen(val route: String, val icon: @Composable () -> Unit, val label: String) {
    object Dashboard : Screen("dashboard", { Icon(Icons.Default.Home, null) }, "Início")
    object Expenses : Screen("expenses", { Icon(Icons.Default.List, null) }, "Gastos")
    object AddExpense : Screen("add_expense", { Icon(Icons.Default.AddCircle, null) }, "Adicionar")
    object Investments : Screen("investments", { Icon(Icons.AutoMirrored.Filled.TrendingUp, null) }, "Rendimentos")
    object Cards : Screen("cards", { Icon(Icons.Default.CreditCard, null) }, "Cartões")
    object Profile : Screen("profile", { Icon(Icons.Default.Person, null) }, "Perfil")

    object Bills : Screen("bills", { Icon(Icons.Default.Receipt, null) }, "Contas")

    object More : Screen(
        "more",
        { Icon(Icons.Default.MoreHoriz, null) },
        "Mais"
    )
    object CardExpenses : Screen(
        "card_expenses/{cardId}",
        { Icon(Icons.Default.CreditCard, null) },
        "Gastos do Cartão"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: FinanceViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var showMoreSheet by remember {
        mutableStateOf(false)
    }
    if (showMoreSheet) {

        ModalBottomSheet(
            onDismissRequest = {
                showMoreSheet = false
            }
        ) {

            ListItem(
                headlineContent = { Text("🧾 Contas") },
                modifier = Modifier.clickable {
                    showMoreSheet = false
                    navController.navigate(Screen.Bills.route)
                }
            )

            ListItem(
                headlineContent = { Text("💳 Cartões") },
                modifier = Modifier.clickable {
                    showMoreSheet = false
                    navController.navigate(Screen.Cards.route)
                }
            )

            ListItem(
                headlineContent = { Text("📈 Investimentos") },
                modifier = Modifier.clickable {
                    showMoreSheet = false
                    navController.navigate(Screen.Investments.route)
                }
            )

            ListItem(
                headlineContent = { Text("👤 Perfil") },
                modifier = Modifier.clickable {
                    showMoreSheet = false
                    navController.navigate(Screen.Profile.route)
                }
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Controle Leila", 
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                tonalElevation = 8.dp
            ) {
                val items = listOf(
                    Screen.Dashboard,
                    Screen.Expenses,
                    Screen.AddExpense,
                    Screen.More
                )
                items.forEach { screen ->
                    val selected = when (screen) {
                        Screen.More -> currentDestination?.route in listOf(
                            Screen.Bills.route,
                            Screen.Cards.route,
                            Screen.Investments.route,
                            Screen.Profile.route
                        )
                        else -> currentDestination?.route?.startsWith(screen.route) == true
                    }
                    NavigationBarItem(
                        icon = screen.icon,
                        label = { Text(screen.label) },
                        selected = selected,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.surface
                        ),
                        onClick = {
                            if (screen == Screen.More) {
                                showMoreSheet = true
                            } else {
                                navController.navigate(screen.route) {
                                    launchSingleTop = true
                                    restoreState = true
                                }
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
            composable(Screen.Dashboard.route) {
                DashboardScreen(viewModel, navController)
            }
            composable(Screen.Expenses.route) { ExpensesScreen(viewModel, navController) }
            composable(Screen.Investments.route) { InvestmentsScreen(viewModel, navController) }
            composable(
                route = "card_expenses/{cardId}",
                arguments = listOf(navArgument("cardId") { type = NavType.LongType })
            ) { backStackEntry ->
                val cardId = backStackEntry.arguments?.getLong("cardId") ?: 0L
                CardExpensesScreen(viewModel, navController, cardId)
            }
            // Rota de adicionar gastos corrigida para aceitar ID opcional corretamente
            composable(
                route = Screen.AddExpense.route + "?expenseId={expenseId}",
                arguments = listOf(
                    navArgument("expenseId") { 
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val expenseId = backStackEntry.arguments?.getString("expenseId")?.toLongOrNull()
                AddExpenseScreen(viewModel, navController, expenseId)
            }

            composable(Screen.Cards.route) { CardsScreen(viewModel) }
            composable(Screen.Profile.route) { ProfileScreen(viewModel) }
            composable(Screen.Bills.route) {
                BillsScreen(viewModel)
            }
        }
    }
}
