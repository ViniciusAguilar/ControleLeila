package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vinicius.controleleila.data.local.entity.Expense
import com.vinicius.controleleila.data.local.entity.ExpenseType
import com.vinicius.controleleila.data.local.entity.UserProfile
import com.vinicius.controleleila.ui.FinanceViewModel
import com.vinicius.controleleila.ui.theme.TextDark
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ExpensesScreen(viewModel: FinanceViewModel) {
    val expenses by viewModel.expenses.collectAsState()
    val profiles by viewModel.userProfiles.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Todos os Gastos",
            style = MaterialTheme.typography.titleLarge,
            color = TextDark,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(expenses) { expense ->
                val owner = profiles.find { it.id == expense.userId }
                ExpenseItem(expense, owner) {
                    viewModel.deleteExpense(expense)
                }
            }
        }
    }
}

@Composable
fun ExpenseItem(expense: Expense, owner: UserProfile?, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = expense.description, fontWeight = FontWeight.Bold, color = TextDark)
                Text(
                    text = "${expense.type}${if (owner != null) " • ${owner.name}" else ""} • ${dateFormat.format(Date(expense.date))}",
                    fontSize = 12.sp,
                    color = TextDark.copy(alpha = 0.6f)
                )
            }
            Row {
                Text(
                    text = "R$ ${"%.2f".format(expense.amount)}",
                    fontWeight = FontWeight.Bold,
                    color = if (expense.type == ExpenseType.FIXED) Color(0xFFC62828) else TextDark
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = Color.Gray)
                }
            }
        }
    }
}
