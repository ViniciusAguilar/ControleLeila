package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vinicius.controleleila.data.local.entity.Expense
import com.vinicius.controleleila.data.local.entity.ExpenseType
import com.vinicius.controleleila.ui.FinanceViewModel
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(viewModel: FinanceViewModel, navController: NavController, expenseId: Long? = null) {
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ExpenseType.DEBIT) }
    var installments by remember { mutableStateOf("1") }
    var selectedCardId by remember { mutableStateOf<Long?>(null) }
    var selectedUserId by remember { mutableStateOf<Long?>(null) }
    var date by remember { mutableLongStateOf(System.currentTimeMillis()) }
    
    var userExpanded by remember { mutableStateOf(false) }
    val editingExpense = remember(expenseId) { expenseId?.let { viewModel.getExpenseById(it) } }

    val cards by viewModel.cards.collectAsState()
    val profiles by viewModel.userProfiles.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Pre-fill if editing
    LaunchedEffect(editingExpense) {
        editingExpense?.let {
            description = it.description
            amount = it.amount.toString()
            selectedType = it.type
            selectedCardId = it.cardId
            selectedUserId = it.userId
            installments = it.totalInstallments.toString()
            date = it.date
        }
    }

    // Default selections
    LaunchedEffect(cards, profiles, editingExpense) {
        if (editingExpense == null) {
            if (selectedUserId == null && profiles.isNotEmpty()) {
                selectedUserId = profiles.first().id
            }
            if (selectedCardId == null && cards.isNotEmpty()) {
                selectedCardId = cards.find { it.ownerId == selectedUserId }?.id ?: cards.first().id
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            // Botão flutuante movido mais para cima para não sobrepor o botão de salvar
            ExtendedFloatingActionButton(
                onClick = { navController.navigate(Screen.Investments.route) },
                icon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                text = { Text("Rendimentos") },
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(bottom = 70.dp) 
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                if (editingExpense == null) "Novo Gasto" else "Editar Gasto", 
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descrição") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Valor (R$)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            // Selector for Person
            ExposedDropdownMenuBox(
                expanded = userExpanded,
                onExpandedChange = { userExpanded = !userExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                val currentProfile = profiles.find { it.id == selectedUserId }
                OutlinedTextField(
                    value = currentProfile?.name ?: "Selecione o responsável",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Responsável") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = userExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )

                ExposedDropdownMenu(
                    expanded = userExpanded,
                    onDismissRequest = { userExpanded = false }
                ) {
                    profiles.forEach { profile ->
                        DropdownMenuItem(
                            text = { Text(profile.name) },
                            onClick = {
                                selectedUserId = profile.id
                                userExpanded = false
                            }
                        )
                    }
                }
            }

            Text("Tipo de Gasto", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(when(type) {
                            ExpenseType.FIXED -> "Fixo"
                            ExpenseType.DEBIT -> "Débito"
                            ExpenseType.CREDIT -> "Crédito"
                        }) }
                    )
                }
            }

            if (selectedType == ExpenseType.CREDIT) {
                val filteredCards = cards.filter { it.ownerId == selectedUserId }
                if (filteredCards.isNotEmpty()) {
                    Text("Cartão", style = MaterialTheme.typography.titleSmall)
                    val selectedIndex = filteredCards.indexOfFirst { it.id == selectedCardId }.coerceAtLeast(0)
                    if (selectedCardId == null) selectedCardId = filteredCards.first().id
                    
                    ScrollableTabRow(
                        selectedTabIndex = selectedIndex,
                        edgePadding = 0.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        divider = {}
                    ) {
                        filteredCards.forEach { card ->
                            Tab(
                                selected = selectedCardId == card.id,
                                onClick = { selectedCardId = card.id },
                                text = { Text(card.name) }
                            )
                        }
                    }
                }

                if (editingExpense == null) {
                    OutlinedTextField(
                        value = installments,
                        onValueChange = { installments = it },
                        label = { Text("Número de Parcelas") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (profiles.isEmpty()) {
                        scope.launch { snackbarHostState.showSnackbar("Cadastre uma pessoa primeiro.") }
                        return@Button
                    }
                    if (description.isBlank() || amount.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar("Preencha a descrição e o valor.") }
                        return@Button
                    }

                    val amt = amount.toDoubleOrNull() ?: 0.0
                    
                    if (editingExpense == null) {
                        val inst = installments.toIntOrNull() ?: 1
                        viewModel.addExpense(description, amt, selectedType, selectedCardId, inst, selectedUserId)
                    } else {
                        viewModel.updateExpense(editingExpense.copy(
                            description = description,
                            amount = amt,
                            type = selectedType,
                            cardId = selectedCardId,
                            userId = selectedUserId
                        ))
                    }
                    
                    navController.navigateUp()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(if (editingExpense == null) "Salvar Gasto" else "Atualizar Gasto")
            }
        }
    }
}
