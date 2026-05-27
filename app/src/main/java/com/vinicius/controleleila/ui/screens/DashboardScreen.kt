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
import androidx.compose.ui.unit.sp
import com.vinicius.controleleila.ui.FinanceViewModel
import com.vinicius.controleleila.ui.theme.*
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottomAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModel

@Composable
fun DashboardScreen(viewModel: FinanceViewModel) {
    val summary by viewModel.financialSummary.collectAsState()
    val chartData by viewModel.chartData.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Resumo Financeiro",
                style = MaterialTheme.typography.titleLarge,
                color = TextDark
            )
        }

        summary?.let { s ->
            item {
                JointSummaryCard(s)
            }

            if (s.individualSummaries.size > 1) {
                item {
                    Text(
                        text = "Resumo Individual",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextDark,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(s.individualSummaries) { userSummary ->
                    UserSummaryCard(userSummary)
                }
            }
        } ?: item {
            Text("Cadastre um perfil para ver o resumo.", style = MaterialTheme.typography.bodyMedium)
        }

        item {
            Text(
                text = "Histórico de Gastos (6 meses)",
                style = MaterialTheme.typography.titleMedium,
                color = TextDark,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().height(250.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = MaterialTheme.shapes.large
            ) {
                Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                    if (chartData.isNotEmpty()) {
                        val chartModel = remember(chartData) {
                            CartesianChartModel(
                                LineCartesianLayerModel.build {
                                    series(chartData)
                                }
                            )
                        }
                        CartesianChartHost(
                            chart = rememberCartesianChart(
                                rememberLineCartesianLayer(),
                                startAxis = rememberStartAxis(),
                                bottomAxis = rememberBottomAxis(),
                            ),
                            model = chartModel,
                        )
                    } else {
                        Text("Sem dados de gastos para exibir no gráfico.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun JointSummaryCard(summary: FinanceViewModel.Summary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (summary.isOverBudget) SoftRed else SoftGreen
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (summary.isOverBudget) "Total: Limite Excedido!" else "Total: Gastando Seguro",
                color = if (summary.isOverBudget) DeepRed else DeepGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            SummaryItem("Gasto Conjunto", "R$ ${"%.2f".format(summary.totalSpent)}")
            SummaryItem("Renda Total", "R$ ${"%.2f".format(summary.totalIncome)}")
            SummaryItem("Guardar (20% total)", "R$ ${"%.2f".format(summary.recommendedSavings)}")
        }
    }
}

@Composable
fun UserSummaryCard(userSummary: FinanceViewModel.UserSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = userSummary.userName,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            SummaryItem("Gasto Individual", "R$ ${"%.2f".format(userSummary.totalSpent)}")
            SummaryItem("Limite Seguro", "R$ ${"%.2f".format(userSummary.safeToSpend)}")
            SummaryItem("Reserva (20%)", "R$ ${"%.2f".format(userSummary.recommendedSavings)}")
        }
    }
}

@Composable
fun SummaryItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextDark.copy(alpha = 0.7f), fontSize = 14.sp)
        Text(text = value, fontWeight = FontWeight.Bold, color = TextDark, fontSize = 14.sp)
    }
}
