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
import com.vinicius.controleleila.data.local.entity.ExpenseCategory
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import com.vinicius.controleleila.data.local.entity.CardType
import com.vinicius.controleleila.data.local.entity.ExpenseType
import androidx.navigation.NavController
import androidx.compose.foundation.clickable
@Composable
fun  DashboardScreen(viewModel: FinanceViewModel, navController: NavController) {
    val summary by viewModel.financialSummary.collectAsState()
    val chartData by viewModel.chartData.collectAsState()
    val tips by viewModel.financialTips.collectAsState()
    val investmentStats by viewModel.investmentStats.collectAsState()
    val monthlyExpenses by viewModel.monthlyExpenses.collectAsState()
    val cards by viewModel.cards.collectAsState()
    val bills by viewModel.bills.collectAsState()
    val billPayments by viewModel.billPayments.collectAsState()

    val paidBills = bills.filter { bill ->
        billPayments.any { payment ->
            payment.billId == bill.id && payment.isPaid
        }
    }

    val pendingBills = bills.filter { bill ->
        billPayments.none { payment ->
            payment.billId == bill.id && payment.isPaid
        }
    }

    val totalBillsAmount = bills.sumOf { it.amount }
    val paidBillsAmount = paidBills.sumOf { it.amount }
    val pendingBillsAmount = pendingBills.sumOf { it.amount }

    val billProgress = if (bills.isNotEmpty()) {
        paidBills.size.toFloat() / bills.size.toFloat()
    } else {
        0f
    }

    val categoryTotals = remember(monthlyExpenses, bills, billPayments) {
        val totals = mutableMapOf<ExpenseCategory, Double>()

        monthlyExpenses.forEach { expense ->
            totals[expense.category] = (totals[expense.category] ?: 0.0) + expense.amount
        }

        val paidBillsTotal = bills.sumOf { bill ->
            val payment = billPayments.find { it.billId == bill.id && it.isPaid }
            if (payment != null) bill.amount else 0.0
        }

        if (paidBillsTotal > 0) {
            totals[ExpenseCategory.CONTAS] =
                (totals[ExpenseCategory.CONTAS] ?: 0.0) + paidBillsTotal
        }

        totals.toList().sortedByDescending { it.second }
    }

    val cardTotals = remember(monthlyExpenses, cards) {
        monthlyExpenses
            .filter { expense ->
                val card = cards.find { it.id == expense.cardId }

                expense.cardId != null &&
                        expense.type == ExpenseType.CREDIT &&
                        card != null
            }
            .groupBy { it.cardId }
            .mapNotNull { entry ->
                val card = cards.find { it.id == entry.key }
                card?.let {
                    it to entry.value.sumOf { expense -> expense.amount }
                }
            }
            .sortedByDescending { it.second }
    }
    val maxCardAmount = cardTotals.maxOfOrNull { it.second } ?: 0.0

    val maxCategoryAmount = categoryTotals.maxOfOrNull { it.second } ?: 0.0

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
            if (bills.isNotEmpty()) {
                item {
                    BillsDashboardCard(
                        totalBills = bills.size,
                        paidBills = paidBills.size,
                        pendingBills = pendingBills.size,
                        totalAmount = totalBillsAmount,
                        paidAmount = paidBillsAmount,
                        pendingAmount = pendingBillsAmount,
                        progress = billProgress
                    )
                }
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
        if (categoryTotals.isNotEmpty()) {
            item {
                CategoryPieChartCard(categoryTotals)
            }
        }
        if (categoryTotals.isNotEmpty()) {
            item {
                Text(
                    text = "Gastos por Categoria",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(categoryTotals) { item ->
                CategorySpendingCard(
                    category = item.first,
                    amount = item.second,
                    maxAmount = maxCategoryAmount
                )
            }
        }
        if (cardTotals.isNotEmpty()) {
            item {
                Text(
                    text = "Gastos por Cartão",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(cardTotals) { item ->
                CardSpendingDashboardItem(
                    cardName = item.first.name,
                    bankName = item.first.bank,
                    amount = item.second,
                    maxAmount = maxCardAmount,
                    onClick = {
                        navController.navigate("card_expenses/${item.first.id}")
                    }
                )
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
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(tips) { tip ->
                        TipCardHorizontal(tip)
                    }
                }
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
@Composable
fun CategorySpendingCard(
    category: ExpenseCategory,
    amount: Double,
    maxAmount: Double
) {
    val progress = if (maxAmount > 0) {
        (amount / maxAmount).toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${categoryEmoji(category)} ${category.displayName}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "R$ ${"%.2f".format(amount)}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
        }
    }
}

fun categoryEmoji(category: ExpenseCategory): String {
    return when (category) {
        ExpenseCategory.MERCADO -> "🛒"
        ExpenseCategory.CONTAS -> "🧾"
        ExpenseCategory.ALIMENTACAO -> "🍽️"
        ExpenseCategory.TRANSPORTE -> "🚗"
        ExpenseCategory.FAST_FOOD -> "🍔"
        ExpenseCategory.FARMACIA -> "💊"
        ExpenseCategory.VESTUARIO -> "👕"
        ExpenseCategory.ELETRONICOS -> "💻"
        ExpenseCategory.LAZER -> "🎮"
        ExpenseCategory.OUTROS -> "📦"
    }
}
@Composable
fun TipCardHorizontal(tip: String) {
    Card(
        modifier = Modifier
            .width(280.dp)
            .height(110.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.CenterStart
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
fun CardSpendingDashboardItem(
    cardName: String,
    bankName: String,
    amount: Double,
    maxAmount: Double,
    onClick: () -> Unit
) {
    val progress = if (maxAmount > 0) {
        (amount / maxAmount).toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "💳 $cardName",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = bankName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                Text(
                    text = "R$ ${"%.2f".format(amount)}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
        }
    }
}
@Composable
fun BillsDashboardCard(
    totalBills: Int,
    paidBills: Int,
    pendingBills: Int,
    totalAmount: Double,
    paidAmount: Double,
    pendingAmount: Double,
    progress: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🧾 Contas do Mês",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BillDashboardInfo(
                    label = "Pagas",
                    value = "$paidBills/$totalBills"
                )

                BillDashboardInfo(
                    label = "Pendentes",
                    value = pendingBills.toString()
                )

                BillDashboardInfo(
                    label = "Total",
                    value = "R$ ${"%.2f".format(totalAmount)}"
                )
            }

            HorizontalDivider()

            SummaryItem("Valor pago", "R$ ${"%.2f".format(paidAmount)}")
            SummaryItem("Valor pendente", "R$ ${"%.2f".format(pendingAmount)}")
        }
    }
}

@Composable
fun BillDashboardInfo(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun CategoryPieChartCard(
    categoryTotals: List<Pair<ExpenseCategory, Double>>
) {
    val total = categoryTotals.sumOf { it.second }

    val colors = listOf(
        Color(0xFF81C784),
        Color(0xFF64B5F6),
        Color(0xFFFFB74D),
        Color(0xFFE57373),
        Color(0xFFBA68C8),
        Color(0xFF4DD0E1),
        Color(0xFFA1887F),
        Color(0xFFFF8A65),
        Color(0xFF90A4AE)
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Distribuição dos Gastos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                var startAngle = -90f

                categoryTotals.forEachIndexed { index, item ->
                    val sweepAngle = ((item.second / total) * 360f).toFloat()

                    drawArc(
                        color = colors[index % colors.size],
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true
                    )

                    startAngle += sweepAngle
                }
            }

            categoryTotals.forEachIndexed { index, item ->
                val percentage = if (total > 0) {
                    (item.second / total) * 100
                } else {
                    0.0
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(colors[index % colors.size], CircleShape)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${categoryEmoji(item.first)} ${item.first.displayName}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Text(
                        text = "${"%.1f".format(percentage)}%",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}