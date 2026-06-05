package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.vinicius.controleleila.data.local.entity.Expense
import com.vinicius.controleleila.data.local.entity.ExpenseType
import com.vinicius.controleleila.data.local.entity.UserProfile
import com.vinicius.controleleila.ui.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ExpensesScreen(viewModel: FinanceViewModel, navController: NavController) {
    val monthlyExpenses by viewModel.monthlyExpenses.collectAsState()
    val profiles by viewModel.userProfiles.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val selectedYear by viewModel.selectedYear.collectAsState()

    val monthName = remember(selectedMonth) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.MONTH, selectedMonth)
        SimpleDateFormat("MMMM", Locale("pt", "BR")).format(cal.time).replaceFirstChar { it.uppercase() }
    }

    val fixedExpenses = remember(monthlyExpenses) {
        monthlyExpenses.filter { it.type == ExpenseType.FIXED }
    }
    val variableExpenses = remember(monthlyExpenses) {
        monthlyExpenses.filter { it.type != ExpenseType.FIXED }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Month Selector
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (selectedMonth == 0) {
                    viewModel.setSelectedMonth(11)
                    viewModel.setSelectedYear(selectedYear - 1)
                } else {
                    viewModel.setSelectedMonth(selectedMonth - 1)
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mês Anterior")
            }

            Text(
                text = "$monthName $selectedYear",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            IconButton(onClick = {
                if (selectedMonth == 11) {
                    viewModel.setSelectedMonth(0)
                    viewModel.setSelectedYear(selectedYear + 1)
                } else {
                    viewModel.setSelectedMonth(selectedMonth + 1)
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Próximo Mês")
            }
        }

        if (monthlyExpenses.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nenhum gasto neste mês.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (fixedExpenses.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Gastos Fixos", amount = fixedExpenses.sumOf { it.amount })
                    }
                    items(fixedExpenses) { expense ->
                        val owner = profiles.find { it.id == expense.userId }
                        ExpenseItem(
                            expense = expense,
                            owner = owner,
                            onEdit = {
                                navController.navigate(Screen.AddExpense.route + "?expenseId=${expense.id}")
                            },
                            onDelete = {
                                viewModel.deleteExpense(expense)
                            }
                        )
                    }
                }

                if (variableExpenses.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(title = "Gastos Variáveis", amount = variableExpenses.sumOf { it.amount })
                    }
                    items(variableExpenses) { expense ->
                        val owner = profiles.find { it.id == expense.userId }
                        ExpenseItem(
                            expense = expense,
                            owner = owner,
                            onEdit = {
                                navController.navigate(Screen.AddExpense.route + "?expenseId=${expense.id}")
                            },
                            onDelete = {
                                viewModel.deleteExpense(expense)
                            }
                        )
                    }
                }
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total do Mês:", fontWeight = FontWeight.Bold)
                Text(
                    "R$ ${"%.2f".format(monthlyExpenses.sumOf { it.amount })}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 18.sp
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, amount: Double) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            text = "Subtotal: R$ ${"%.2f".format(amount)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun ExpenseItem(expense: Expense, owner: UserProfile?, onEdit: () -> Unit, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.description, 
                    fontWeight = FontWeight.Bold, 
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${when(expense.type) {
                        ExpenseType.FIXED -> "Fixo"
                        ExpenseType.DEBIT -> "Débito"
                        ExpenseType.CREDIT -> "Crédito"
                    }}${if (owner != null) " • ${owner.name}" else ""} • ${dateFormat.format(Date(expense.date))}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "R$ ${"%.2f".format(expense.amount)}",
                    fontWeight = FontWeight.Bold,
                    color = if (expense.type == ExpenseType.FIXED) Color(0xFFC62828) else MaterialTheme.colorScheme.primary
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = Color.Gray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
