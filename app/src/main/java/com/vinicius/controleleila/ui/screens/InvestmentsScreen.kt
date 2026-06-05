package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.vinicius.controleleila.data.local.entity.Investment
import com.vinicius.controleleila.ui.FinanceViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestmentsScreen(viewModel: FinanceViewModel, navController: NavController) {
    val investments by viewModel.investments.collectAsState()
    val stats by viewModel.investmentStats.collectAsState()
    val profiles by viewModel.userProfiles.collectAsState()

    var amount by remember { mutableStateOf("") }
    var cdbPercentage by remember { mutableStateOf("100") }
    var selectedUserId by remember { mutableStateOf<Long?>(null) }
    var userExpanded by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(profiles) {
        if (selectedUserId == null && profiles.isNotEmpty()) {
            selectedUserId = profiles.first().id
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Rendimentos",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    // Corrigido: Botão agora volta para a tela anterior corretamente
                    TextButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Voltar ao Gasto")
                    }
                }
            }

            // Stats Card
            stats?.let { s ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Patrimônio Total", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "R$ ${"%.2f".format(s.currentBalance)}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Investido", style = MaterialTheme.typography.bodySmall)
                                    Text("R$ ${"%.2f".format(s.totalAmount)}", fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Rendimento Est.", style = MaterialTheme.typography.bodySmall)
                                    Text("R$ ${"%.2f".format(s.totalYield)}", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                                }
                            }
                        }
                    }
                }
            }

            // Add Investment Form
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Novo Aporte", style = MaterialTheme.typography.titleMedium)
                        
                        ExposedDropdownMenuBox(
                            expanded = userExpanded,
                            onExpandedChange = { userExpanded = !userExpanded }
                        ) {
                            val currentProfile = profiles.find { it.id == selectedUserId }
                            OutlinedTextField(
                                value = currentProfile?.name ?: "Selecione a pessoa",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Pessoa") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = userExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = userExpanded, onDismissRequest = { userExpanded = false }) {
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

                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = { Text("Quanto você guardou? (R$)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = cdbPercentage,
                            onValueChange = { cdbPercentage = it },
                            label = { Text("Rendimento (% do CDI)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (amount.isBlank() || selectedUserId == null) {
                                    scope.launch { snackbarHostState.showSnackbar("Preencha o valor e selecione a pessoa.") }
                                    return@Button
                                }
                                val amt = amount.toDoubleOrNull() ?: 0.0
                                val cdb = cdbPercentage.toDoubleOrNull() ?: 100.0
                                viewModel.addInvestment(amt, selectedUserId!!, cdb)
                                amount = ""
                                scope.launch { snackbarHostState.showSnackbar("Guardado com sucesso!") }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar Dinheiro")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Histórico de Aportes",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(investments) { inv ->
                val owner = profiles.find { it.id == inv.userId }
                val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(inv.date))
                
                // Cálculo de rendimento individual para exibição
                val baseMonthlyCDI = 0.0088 
                val monthlyRate = baseMonthlyCDI * (inv.cdbPercentage / 100.0)
                val months = ((System.currentTimeMillis() - inv.date) / (1000L * 60 * 60 * 24 * 30)).toDouble()
                val individualYield = if (months > 0) {
                    inv.amount * (Math.pow(1 + monthlyRate, months) - 1)
                } else 0.0

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "R$ ${"%.2f".format(inv.amount)}", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Badge(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                                    Text("${inv.cdbPercentage.toInt()}% CDI", fontSize = 10.sp)
                                }
                            }
                            Text(text = "${owner?.name ?: "Desconhecido"} • $dateStr", fontSize = 12.sp, color = Color.Gray)
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            if (individualYield > 0.01) {
                                Text(
                                    text = "+ R$ ${"%.2f".format(individualYield)}", 
                                    fontSize = 12.sp, 
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { viewModel.deleteInvestment(inv) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remover", tint = Color.Gray, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
