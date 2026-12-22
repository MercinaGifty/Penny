package com.expensetracker.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expensetracker.app.R
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType
import com.expensetracker.app.ui.theme.FintechColors

private enum class InsightsPeriod(val label: String) {
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    ALL_TIME("All Time")
}

private data class CategorySlice(
    val category: String,
    val amount: Double,
    val share: Float,
    val color: Color
)

private data class MerchantTotal(
    val merchant: String,
    val amount: Double,
    val count: Int
)

@Composable
fun InsightsScreen(
    transactions: List<TransactionEntity>,
    contentPadding: PaddingValues
) {
    var selectedPeriod by remember { mutableStateOf(InsightsPeriod.THIS_MONTH) }

    val currentBounds = remember { currentMonthBounds() }
    val previousBounds = remember { previousMonthBounds() }

    val periodTransactions = remember(transactions, selectedPeriod, currentBounds, previousBounds) {
        when (selectedPeriod) {
            InsightsPeriod.THIS_MONTH -> transactions.filter {
                it.timestampMillis >= currentBounds.startMillis &&
                    it.timestampMillis < currentBounds.endMillis
            }
            InsightsPeriod.LAST_MONTH -> transactions.filter {
                it.timestampMillis >= previousBounds.startMillis &&
                    it.timestampMillis < previousBounds.endMillis
            }
            InsightsPeriod.ALL_TIME -> transactions
        }
    }

    val totalSpent = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
    }
    val totalReceived = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
    }
    val net = totalReceived - totalSpent
    val savingsRatePct = if (totalReceived > 0.0) {
        ((net / totalReceived) * 100.0).toInt()
    } else null

    val categorySlices = remember(periodTransactions, totalSpent) {
        val grouped = periodTransactions
            .filter { it.type == TransactionType.DEBIT }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }

        grouped.map { (category, amount) ->
            CategorySlice(
                category = category,
                amount = amount,
                share = if (totalSpent > 0.0) (amount / totalSpent).toFloat().coerceIn(0f, 1f) else 0f,
                color = ExpenseVisuals.categoryColor(category)
            )
        }
    }

    val topMerchants = remember(periodTransactions) {
        periodTransactions
            .filter { it.type == TransactionType.DEBIT }
            .groupBy { it.merchant }
            .map { (merchant, list) ->
                MerchantTotal(
                    merchant = merchant,
                    amount = list.sumOf { it.amount },
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineMedium,
                    color = FintechColors.TextPrimary
                )
                Text(
                    text = "Real spending analytics from your encrypted data",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FintechColors.TextSecondary
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InsightsPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightStatCard(
                    label = "Spent",
                    value = formatCurrency(totalSpent),
                    accent = FintechColors.Negative,
                    modifier = Modifier.weight(1f)
                )
                InsightStatCard(
                    label = "Received",
                    value = formatCurrency(totalReceived),
                    accent = FintechColors.Positive,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            DebitCreditComparisonCard(
                spent = totalSpent,
                received = totalReceived,
                net = net,
                savingsRatePct = savingsRatePct
            )
        }

        if (categorySlices.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(FintechColors.SurfaceCard)
                        .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(22.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(FintechColors.SurfaceLightest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_insights),
                                contentDescription = null,
                                tint = FintechColors.IconOnLight,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "No spending data for ${selectedPeriod.label.lowercase()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = FintechColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Add or capture debit transactions to see category charts and top merchants.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FintechColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            item {
                CategoryBreakdownCard(
                    totalSpent = totalSpent,
                    slices = categorySlices
                )
            }

            item {
                TopMerchantsCard(
                    merchants = topMerchants,
                    maxAmount = topMerchants.firstOrNull()?.amount ?: 1.0
                )
            }
        }
    }
}

@Composable
private fun InsightStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(FintechColors.SurfaceCard)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = FintechColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DebitCreditComparisonCard(
    spent: Double,
    received: Double,
    net: Double,
    savingsRatePct: Int?
) {
    val maxVal = maxOf(spent, received, 1.0)
    val spentRatio = (spent / maxVal).toFloat().coerceIn(0f, 1f)
    val receivedRatio = (received / maxVal).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(FintechColors.SurfaceCard)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Cash Flow",
                style = MaterialTheme.typography.titleMedium,
                color = FintechColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            val subtitle = when {
                savingsRatePct != null && savingsRatePct >= 0 -> "$savingsRatePct% saved"
                savingsRatePct != null -> "Overspent by ${formatCurrency(-net)}"
                else -> "Net ${formatCurrency(net)}"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = if (net >= 0) FintechColors.Positive else FintechColors.Negative,
                fontWeight = FontWeight.SemiBold
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Income (Credit)", style = MaterialTheme.typography.bodySmall, color = FintechColors.TextSecondary)
                Text(formatCurrency(received), style = MaterialTheme.typography.labelLarge, color = FintechColors.Positive)
            }
            LinearProgressIndicator(
                progress = { receivedRatio },
                color = FintechColors.Positive,
                trackColor = FintechColors.SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Expenses (Debit)", style = MaterialTheme.typography.bodySmall, color = FintechColors.TextSecondary)
                Text(formatCurrency(spent), style = MaterialTheme.typography.labelLarge, color = FintechColors.Negative)
            }
            LinearProgressIndicator(
                progress = { spentRatio },
                color = FintechColors.Negative,
                trackColor = FintechColors.SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    totalSpent: Double,
    slices: List<CategorySlice>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(FintechColors.SurfaceCard)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Spending by Category",
            style = MaterialTheme.typography.titleMedium,
            color = FintechColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(156.dp)) {
                val strokeWidth = 22.dp.toPx()
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                var startAngle = -90f
                val gap = if (slices.size > 1) 2.5f else 0f

                slices.forEach { slice ->
                    val sweep = (slice.share * 360f - gap).coerceAtLeast(1f)
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                    startAngle += slice.share * 360f
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = FintechColors.TextSecondary
                )
                Text(
                    text = formatCurrency(totalSpent),
                    style = MaterialTheme.typography.titleMedium,
                    color = FintechColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${slices.size} categories",
                    style = MaterialTheme.typography.labelSmall,
                    color = FintechColors.TextMuted
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            slices.forEach { slice ->
                val pct = (slice.share * 100f).toInt()
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Text(
                                text = slice.category,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FintechColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${formatCurrency(slice.amount)} ($pct%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = FintechColors.TextPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { slice.share },
                        color = slice.color,
                        trackColor = FintechColors.SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun TopMerchantsCard(
    merchants: List<MerchantTotal>,
    maxAmount: Double
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(FintechColors.SurfaceCard)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Top Merchants",
            style = MaterialTheme.typography.titleMedium,
            color = FintechColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )

        merchants.forEachIndexed { idx, item ->
            if (idx > 0) {
                HorizontalDivider(color = FintechColors.BorderSubtle.copy(alpha = 0.6f))
            }
            val ratio = if (maxAmount > 0.0) (item.amount / maxAmount).toFloat().coerceIn(0f, 1f) else 0f
            val brand = ExpenseVisuals.detectBrand(item.merchant)
            val barColor = brand?.accentColor ?: FintechColors.VioletBright
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.merchant,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FintechColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (brand != null) {
                                BrandLogoBadge(brand = brand)
                            }
                        }
                        Text(
                            text = if (item.count == 1) "1 transaction" else "${item.count} transactions",
                            style = MaterialTheme.typography.labelSmall,
                            color = FintechColors.TextSecondary
                        )
                    }
                    Text(
                        text = formatCurrency(item.amount),
                        style = MaterialTheme.typography.labelLarge,
                        color = brand?.accentColor ?: FintechColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { ratio },
                    color = barColor,
                    trackColor = FintechColors.SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}
