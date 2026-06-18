package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vinicius.controleleila.data.local.entity.Expense
import com.vinicius.controleleila.data.local.entity.ExpenseType
import com.vinicius.controleleila.ui.FinanceViewModel
import kotlinx.coroutines.launch
import java.util.*
import com.vinicius.controleleila.data.local.entity.ExpenseCategory

import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Category
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Receipt
import com.vinicius.controleleila.data.local.entity.CardType
data class CategoryItem(
    val category: ExpenseCategory,
    val icon: ImageVector
)

val categoryList = listOf(
    CategoryItem(ExpenseCategory.MERCADO, Icons.Default.ShoppingCart),
    CategoryItem(ExpenseCategory.ALIMENTACAO, Icons.Default.Restaurant),
    CategoryItem(ExpenseCategory.TRANSPORTE, Icons.Default.DirectionsCar),
    CategoryItem(ExpenseCategory.FAST_FOOD, Icons.Default.Fastfood),
    CategoryItem(ExpenseCategory.FARMACIA, Icons.Default.LocalPharmacy),
    CategoryItem(ExpenseCategory.VESTUARIO, Icons.Default.Checkroom),
    CategoryItem(ExpenseCategory.ELETRONICOS, Icons.Default.Devices),
    CategoryItem(ExpenseCategory.LAZER, Icons.Default.SportsEsports),
    CategoryItem(ExpenseCategory.OUTROS, Icons.Default.Category)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(viewModel: FinanceViewModel, navController: NavController, expenseId: Long? = null) {
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ExpenseType.DEBIT) }
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.OUTROS) }
    var installments by remember { mutableStateOf("1") }
    var startNextMonth by remember { mutableStateOf(false) }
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
            selectedCategory = it.category
            description = it.description
            amount = it.amount.toString().replace(".", ",")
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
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
                shape = MaterialTheme.shapes.medium,
                placeholder = { Text("0,00") }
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
                        label = {
                            Text(
                                text = when(type) {
                                    ExpenseType.FIXED -> "Fixo"
                                    ExpenseType.DEBIT -> "Débito"
                                    ExpenseType.CREDIT -> "Crédito"
                                    ExpenseType.PIX -> "Pix"
                                    ExpenseType.CASH -> "Dinheiro"
                                },
                                maxLines = 1
                            )
                        }
                    )
                }
            }
            Text(
                "Categoria",
                style = MaterialTheme.typography.titleMedium
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                categoryList.chunked(2).forEach { row ->

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        row.forEach { item ->

                            ElevatedCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(90.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor =
                                        if (selectedCategory == item.category)
                                            MaterialTheme.colorScheme.primaryContainer
                                        else
                                            MaterialTheme.colorScheme.surface
                                ),
                                onClick = {
                                    selectedCategory = item.category
                                }
                            ) {

                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {

                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint =
                                            if (selectedCategory == item.category)
                                                MaterialTheme.colorScheme.primary
                                            else
                                                MaterialTheme.colorScheme.onSurface
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = item.category.displayName,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (selectedType == ExpenseType.CREDIT) {
                val filteredCards = cards.filter {
                    it.ownerId == selectedUserId &&
                            it.type == CardType.CREDIT
                }

                LaunchedEffect(selectedUserId, selectedType, cards) {
                    val currentCardIsValid = filteredCards.any { it.id == selectedCardId }

                    if (!currentCardIsValid) {
                        selectedCardId = filteredCards.firstOrNull()?.id
                    }
                }

                if (filteredCards.isNotEmpty()) {
                    Text("Cartão", style = MaterialTheme.typography.titleSmall)

                    val selectedIndex = filteredCards
                        .indexOfFirst { it.id == selectedCardId }
                        .coerceAtLeast(0)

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

                    // Nova opção para compra à vista no crédito cair no mês seguinte
                    if (installments == "1") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            Checkbox(
                                checked = startNextMonth,
                                onCheckedChange = { startNextMonth = it }
                            )
                            Text(
                                text = "Cobrar apenas no próximo mês",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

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

                    val amt = amount.replace(",", ".").toDoubleOrNull() ?: 0.0
                    
                    if (editingExpense == null) {
                        val inst = installments.toIntOrNull() ?: 1
                        viewModel.addExpense(
                            description = description,
                            amount = amt,
                            type = selectedType,
                            category = selectedCategory,
                            cardId = if (selectedType == ExpenseType.CREDIT) selectedCardId else null,
                            installments = inst,
                            userId = selectedUserId,
                            startNextMonth = startNextMonth
                        )
                    } else {
                        viewModel.updateExpense(editingExpense.copy(
                            category = selectedCategory,
                            description = description,
                            amount = amt,
                            type = selectedType,
                            cardId = if (selectedType == ExpenseType.CREDIT) selectedCardId else null,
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
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

}