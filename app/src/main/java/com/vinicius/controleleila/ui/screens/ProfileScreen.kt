package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vinicius.controleleila.data.local.entity.UserProfile
import com.vinicius.controleleila.ui.FinanceViewModel

@Composable
fun ProfileScreen(viewModel: FinanceViewModel) {
    val profiles by viewModel.userProfiles.collectAsState()
    
    var name by remember { mutableStateOf("") }
    var salary by remember { mutableStateOf("") }
    var editingProfile by remember { mutableStateOf<UserProfile?>(null) }

    // Update fields when entering edit mode
    LaunchedEffect(editingProfile) {
        editingProfile?.let {
            name = it.name
            salary = it.salary.toString().replace(".", ",")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Gerenciar Pessoas", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        if (editingProfile == null) "Adicionar Nova Pessoa" else "Editar Pessoa",
                        style = MaterialTheme.typography.titleMedium
                    )
                    
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )

                    OutlinedTextField(
                        value = salary,
                        onValueChange = { salary = it },
                        label = { Text("Salário Mensal (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        placeholder = { Text("0,00") }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (editingProfile != null) {
                            OutlinedButton(
                                onClick = {
                                    editingProfile = null
                                    name = ""
                                    salary = ""
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text("Cancelar")
                            }
                        }
                        
                        Button(
                            onClick = {
                                if (name.isNotBlank() && salary.isNotBlank()) {
                                    // Suporte a vírgula
                                    val sal = salary.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    val profileToSave = editingProfile?.copy(name = name, salary = sal)
                                        ?: UserProfile(name = name, salary = sal)
                                    
                                    if (editingProfile == null) {
                                        viewModel.addProfile(name, sal)
                                    } else {
                                        viewModel.updateProfile(profileToSave)
                                    }
                                    
                                    name = ""
                                    salary = ""
                                    editingProfile = null
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(if (editingProfile == null) "Adicionar" else "Salvar")
                        }
                    }
                }
            }
        }

        item {
            Text("Pessoas Cadastradas", style = MaterialTheme.typography.titleMedium)
        }

        items(profiles) { profile ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleSmall)
                        Text("R$ ${"%.2f".format(profile.salary)}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row {
                        IconButton(onClick = { editingProfile = profile }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = { viewModel.deleteProfile(profile) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Excluir")
                        }
                    }
                }
            }
        }

        if (profiles.isNotEmpty()) {
            item {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Mensal:", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text(
                        "R$ ${"%.2f".format(profiles.sumOf { it.salary })}",
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
