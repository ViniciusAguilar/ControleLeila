package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vinicius.controleleila.data.local.entity.ExpenseType
import com.vinicius.controleleila.data.local.entity.UserProfile
import com.vinicius.controleleila.ui.FinanceViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(viewModel: FinanceViewModel) {
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ExpenseType.DEBIT) }
    var installments by remember { mutableStateOf("1") }
    var selectedCardId by remember { mutableStateOf<Long?>(null) }
    var selectedUserId by remember { mutableStateOf<Long?>(null) }
    
    var userExpanded by remember { mutableStateOf(false) }
    
    val cards by viewModel.cards.collectAsState()
    val profiles by viewModel.userProfiles.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Seleciona o primeiro cartão automaticamente se nenhum estiver selecionado
    LaunchedEffect(cards) {
        if (selectedCardId == null && cards.isNotEmpty()) {
            selectedCardId = cards.first().id
        }
    }
    
    LaunchedEffect(profiles) {
        if (selectedUserId == null && profiles.isNotEmpty()) {
            selectedUserId = profiles.first().id
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Novo Gasto", style = MaterialTheme.typography.headlineSmall)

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

            // Selector for Person (Who spent)
            ExposedDropdownMenuBox(
                expanded = userExpanded,
                onExpandedChange = { userExpanded = !userExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                val currentProfile = profiles.find { it.id == selectedUserId }
                OutlinedTextField(
                    value = currentProfile?.name ?: "Quem gastou?",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Responsável pelo Gasto") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = userExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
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

            Text("Tipo de Gasto")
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
                Text("Cartão")
                if (cards.isEmpty()) {
                    Text(
                        "Nenhum cartão cadastrado!",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    val filteredCards = cards.filter { it.ownerId == selectedUserId }
                    if (filteredCards.isEmpty()) {
                        Text(
                            "Este titular não possui cartões!",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        val selectedIndex = filteredCards.indexOfFirst { it.id == selectedCardId }.coerceAtLeast(0)
                        ScrollableTabRow(
                            selectedTabIndex = selectedIndex,
                            edgePadding = 0.dp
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
                }

                OutlinedTextField(
                    value = installments,
                    onValueChange = { installments = it },
                    label = { Text("Parcelas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )
            }

            Button(
                onClick = {
                    if (profiles.isEmpty()) {
                        scope.launch { snackbarHostState.showSnackbar("Cadastre uma pessoa primeiro.") }
                        return@Button
                    }
                    
                    if (selectedType == ExpenseType.CREDIT && (cards.isEmpty() || selectedCardId == null)) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = "Por favor, selecione um cartão válido.",
                                actionLabel = "OK"
                            )
                        }
                        return@Button
                    }

                    if (description.isBlank() || amount.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Preencha a descrição e o valor.")
                        }
                        return@Button
                    }

                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val inst = installments.toIntOrNull() ?: 1
                    viewModel.addExpense(description, amt, selectedType, selectedCardId, inst, selectedUserId)
                    
                    // Limpar campos
                    description = ""
                    amount = ""
                    scope.launch {
                        snackbarHostState.showSnackbar("Gasto salvo com sucesso!")
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Salvar Gasto")
            }
        }
    }
}
