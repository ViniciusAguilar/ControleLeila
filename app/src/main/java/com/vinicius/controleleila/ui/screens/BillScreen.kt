package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vinicius.controleleila.data.local.entity.Bill
import com.vinicius.controleleila.ui.FinanceViewModel
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.filled.Edit
@Composable
fun BillsScreen(viewModel: FinanceViewModel) {
    val bills by viewModel.monthlyBills.collectAsState()
    val payments by viewModel.billPayments.collectAsState()

    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("") }

    val profiles by viewModel.userProfiles.collectAsState()
    var selectedUserId by remember { mutableStateOf<Long?>(null) }
    var userExpanded by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<Bill?>(null) }

    LaunchedEffect(editingBill) {
        editingBill?.let { bill ->
            description = bill.description
            amount = bill.amount.toString()
            dueDay = bill.dueDay.toString()
            selectedUserId = bill.userId
        }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Contas Recorrentes", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descrição da conta") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Valor") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = dueDay,
                onValueChange = { dueDay = it },
                label = { Text("Dia do vencimento") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            var expanded by remember { mutableStateOf(false) }

            Box {

                OutlinedButton(
                    onClick = {
                        expanded = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Text(
                        profiles.find { it.id == selectedUserId }?.name
                            ?: "Selecione quem vai pagar"
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = {
                        expanded = false
                    }
                ) {

                    profiles.forEach { profile ->

                        DropdownMenuItem(
                            text = {
                                Text(profile.name)
                            },
                            onClick = {
                                selectedUserId = profile.id
                                expanded = false
                            }
                        )

                    }

                }
            }

            Button(
                onClick = {
                    val value = amount.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val day = dueDay.toIntOrNull() ?: 1

                    if (description.isNotBlank() && value > 0 && selectedUserId != null) {
                        if (editingBill == null) {
                            viewModel.addBill(
                                description = description,
                                amount = value,
                                dueDay = day,
                                userId = selectedUserId
                            )
                        } else {
                            viewModel.updateBillForCurrentMonth(
                                bill = editingBill!!,
                                description = description,
                                amount = value,
                                dueDay = day,
                                userId = selectedUserId
                            )
                        }

                        description = ""
                        amount = ""
                        dueDay = ""
                        selectedUserId = null
                        editingBill = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Text(if (editingBill == null) "Salvar Conta" else "Salvar Alterações")
            }
        }

        items(bills) { bill ->
            val payment = payments.find { it.billId == bill.id }
            BillItem(

                description = payment?.customDescription ?: bill.description,
                amount = payment?.customAmount ?: bill.amount,
                dueDay = payment?.customDueDay ?: bill.dueDay,
                userId = payment?.customUserId ?: bill.userId,
                isPaid = payment?.isPaid == true,
                onTogglePaid = {
                    viewModel.toggleBillPaid(bill)
                },
                onDelete = {
                    viewModel.deleteBill(bill)
                },
                onEdit = {
                    editingBill = bill
                }

            )
        }
    }
}

@Composable
fun BillItem(
    description: String,
    amount: Double,
    dueDay: Int,
    userId: Long?,
    isPaid: Boolean,
    onTogglePaid: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isPaid,
                onCheckedChange = { onTogglePaid() }
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(description, style = MaterialTheme.typography.titleMedium)
                Text("Vence dia $dueDay")
                Text("R$ ${"%.2f".format(amount)}")
            }

            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Editar")
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Excluir")
            }
        }
    }
}