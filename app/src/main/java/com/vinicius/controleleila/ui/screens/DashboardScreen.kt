package com.vinicius.controleleila.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.common.Fill

@Composable
fun DashboardScreen(viewModel: FinanceViewModel) {
    val summary by viewModel.financialSummary.collectAsState()
    val chartData by viewModel.chartData.collectAsState()
    val tips by viewModel.financialTips.collectAsState()
    val investmentStats by viewModel.investmentStats.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Resumo do Mês",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        summary?.let { s ->
            item {
                JointSummaryCard(s)
            }

            if (s.individualSummaries.size > 1) {
                item {
                    Text(
                        text = "Divisão por Pessoa",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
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

        // Card de Patrimônio na Home
        investmentStats?.let { stats ->
            item {
                Text(
                    text = "Patrimônio Acumulado",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total em Conta", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "R$ ${"%.2f".format(stats.currentBalance)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Rendimento", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "+ R$ ${"%.2f".format(stats.totalYield)}",
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        if (tips.isNotEmpty()) {
            item {
                Text(
                    text = "Dicas e Insights",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(tips) { tip ->
                TipCard(tip)
            }
        }

        item {
            Text(
                text = "Tendência de Gastos",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().height(220.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                                rememberLineCartesianLayer(
                                    LineCartesianLayer.LineProvider.series(
                                        rememberLine(
                                            fill = LineCartesianLayer.LineFill.single(
                                                remember(LightGreenPrimary) { Fill(LightGreenPrimary.toArgb()) }
                                            )
                                        )
                                    )
                                ),
                                startAxis = rememberStartAxis(
                                    label = null,
                                    tick = null,
                                    guideline = null
                                ),
                                bottomAxis = rememberBottomAxis(
                                    label = null,
                                    tick = null,
                                    guideline = null
                                ),
                            ),
                            model = chartModel,
                        )
                    } else {
                        Text("Aguardando dados...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun TipCard(tip: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tip,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun JointSummaryCard(summary: FinanceViewModel.Summary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (summary.isOverBudget) SoftRed else LightGreenTertiary.copy(alpha = 0.5f)
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (summary.isOverBudget) "Orçamento Excedido" else "Dentro do Limite",
                color = if (summary.isOverBudget) DeepRed else DeepGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            SummaryItem("Gasto Total", "R$ ${"%.2f".format(summary.totalSpent)}")
            SummaryItem("Renda Coletiva", "R$ ${"%.2f".format(summary.totalIncome)}")
            SummaryItem("Sugestão de Reserva", "R$ ${"%.2f".format(summary.recommendedSavings)}")
        }
    }
}

@Composable
fun UserSummaryCard(userSummary: FinanceViewModel.UserSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = userSummary.userName,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            SummaryItem("Gasto", "R$ ${"%.2f".format(userSummary.totalSpent)}")
            SummaryItem("Para Guardar", "R$ ${"%.2f".format(userSummary.recommendedSavings)}")
            SummaryItem("Disponível", "R$ ${"%.2f".format(userSummary.safeToSpend)}")
        }
    }
}

@Composable
fun SummaryItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 14.sp)
        Text(text = value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
    }
}
