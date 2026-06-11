package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vinicius.controleleila.ui.FinanceViewModel

@Composable
fun CardExpensesScreen(
    viewModel: FinanceViewModel,
    navController: NavController,
    cardId: Long
) {
    val monthlyExpenses by viewModel.monthlyExpenses.collectAsState()
    val cards by viewModel.cards.collectAsState()
    val profiles by viewModel.userProfiles.collectAsState()

    val card = cards.find { it.id == cardId }
    val expenses = monthlyExpenses.filter { it.cardId == cardId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        TextButton(onClick = { navController.navigateUp() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Voltar")
        }

        Text(
            text = card?.name ?: "Cartão",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Total: R$ ${"%.2f".format(expenses.sumOf { it.amount })}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(expenses) { expense ->
                val owner = profiles.find { it.id == expense.userId }

                ExpenseItem(
                    expense = expense,
                    owner = owner,
                    onEdit = {
                        navController.navigate(Screen.AddExpense.route + "?expenseId=${expense.id}")
                    },
                    onDelete = {
                        viewModel.deleteExpense(expense)
                    },
                    onTogglePaid = {}
                )
            }
        }
    }
}