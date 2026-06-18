package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vinicius.controleleila.data.local.entity.Card
import com.vinicius.controleleila.data.local.entity.UserProfile
import com.vinicius.controleleila.ui.FinanceViewModel
import com.vinicius.controleleila.ui.theme.TextDark
import com.vinicius.controleleila.data.local.entity.CardType
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.Icons



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(viewModel: FinanceViewModel) {
    var name by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var paymentDay by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var selectedProfile by remember { mutableStateOf<UserProfile?>(null) }
    var cardToDelete by remember { mutableStateOf<Card?>(null) }
    
    val cards by viewModel.cards.collectAsState()
    val profiles by viewModel.userProfiles.collectAsState()

    var selectedCardType by remember { mutableStateOf(CardType.CREDIT) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { paddingValues ->
        cardToDelete?.let { card ->
            AlertDialog(
                onDismissRequest = {
                    cardToDelete = null
                },
                title = {
                    Text("Excluir cartão?")
                },
                text = {
                    Text("Deseja realmente excluir o cartão ${card.name}?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteCard(card)
                            cardToDelete = null
                        }
                    ) {
                        Text("Excluir")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            cardToDelete = null
                        }
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {


            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                if (profiles.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Não há pessoas cadastradas. Cadastre uma pessoa no perfil para adicionar um cartão.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Text("Cadastrar Cartão", style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome do Cartão") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = bank,
                        onValueChange = { bank = it },
                        label = { Text("Banco") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = paymentDay,
                        onValueChange = { paymentDay = it },
                        label = { Text("Dia de Pagamento") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Selector for Owner
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = selectedProfile?.name ?: "Selecionar Titular",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Titular do Cartão") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            profiles.forEach { profile ->
                                DropdownMenuItem(
                                    text = { Text(profile.name) },
                                    onClick = {
                                        selectedProfile = profile
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedCardType == CardType.CREDIT,
                            onClick = { selectedCardType = CardType.CREDIT },
                            label = { Text("Crédito") }
                        )

                        FilterChip(
                            selected = selectedCardType == CardType.DEBIT,
                            onClick = { selectedCardType = CardType.DEBIT },
                            label = { Text("Débito") }
                        )
                    }

                    Button(
                        onClick = {
                            val day = paymentDay.toIntOrNull() ?: 1
                            val ownerId = selectedProfile?.id ?: 0L

                            if (name.isNotBlank() && bank.isNotBlank() && ownerId != 0L) {
                                viewModel.addCard(
                                    name = name,
                                    bank = bank,
                                    paymentDay = day,
                                    ownerId = ownerId,
                                    type = selectedCardType
                                )

                                name = ""
                                bank = ""
                                paymentDay = ""
                                selectedProfile = null
                                selectedCardType = CardType.CREDIT

                                scope.launch {
                                    snackbarHostState.showSnackbar("Cartão adicionado com sucesso!")
                                }
                            }
                        }
                    ) {
                        Text("Salvar Cartão")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text("Meus Cartões", style = MaterialTheme.typography.titleMedium)

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cards) { card ->
                        val owner = profiles.find { it.id == card.ownerId }
                        CardItem(
                            card = card,
                            ownerName = owner?.name ?: "Desconhecido",
                            onDelete = {
                                cardToDelete = card
                            }
                        )
                    }
                }
            }
        }
    }
}



@Composable
fun CardItem(
    card: Card,
    ownerName: String,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)

    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = card.name,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    Text(
                        text = "Banco: ${card.bank}",
                        color = TextDark.copy(alpha = 0.6f)
                    )

                    Text(
                        text = "Dia ${card.paymentDay}",
                        color = TextDark.copy(alpha = 0.6f)
                    )

                    Text(
                        text = "Titular: $ownerName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row {

                    IconButton(
                        onClick = onDelete
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir cartão"
                        )
                    }
                }
            }
        }
    }
}
