package com.expensetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expensetracker.app.R
import com.expensetracker.app.data.BudgetEntity
import com.expensetracker.app.data.TransactionCategories
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType
import com.expensetracker.app.ui.theme.FintechColors

@Composable
fun BudgetsScreen(
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    contentPadding: PaddingValues,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    var showBudgetDialog by remember { mutableStateOf(false) }
    var dialogInitialCategory by remember { mutableStateOf<String?>(null) }
    var dialogExistingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

    val monthLabel = remember { currentMonthLabel() }
    val currentMonth = remember { currentMonthBounds() }

    val spendByCategory = remember(transactions, currentMonth) {
        transactions
            .filter {
                it.type == TransactionType.DEBIT &&
                    it.timestampMillis >= currentMonth.startMillis &&
                    it.timestampMillis < currentMonth.endMillis
            }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    val totalBudgeted = remember(budgets) { budgets.sumOf { it.monthlyLimit } }
    val totalSpentInBudgeted = remember(budgets, spendByCategory) {
        budgets.sumOf { spendByCategory[it.category] ?: 0.0 }
    }
    val budgetedCategories = remember(budgets) { budgets.map { it.category }.toSet() }
    val unbudgetedSpending = remember(spendByCategory, budgetedCategories) {
        spendByCategory.entries
            .filter { (cat, amt) -> cat !in budgetedCategories && amt > 0.0 }
            .sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Budgets",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FintechColors.TextPrimary
                    )
                    Text(
                        text = "Monthly category limits • $monthLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechColors.TextSecondary
                    )
                }
                Button(
                    onClick = {
                        dialogExistingBudget = null
                        dialogInitialCategory = null
                        showBudgetDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FintechColors.SurfaceLightest,
                        contentColor = FintechColors.IconOnLight
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        tint = FintechColors.IconOnLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Set Budget")
                }
            }
        }

        if (budgets.isNotEmpty()) {
            item {
                OverallBudgetSummaryCard(
                    totalBudgeted = totalBudgeted,
                    totalSpent = totalSpentInBudgeted
                )
            }
        }

        if (budgets.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(FintechColors.SurfaceElevated, FintechColors.SurfaceCard)
                            )
                        )
                        .border(
                            1.dp,
                            FintechColors.BorderAccent.copy(alpha = 0.65f),
                            RoundedCornerShape(22.dp)
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(FintechColors.SurfaceLightest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_budgets),
                                contentDescription = null,
                                tint = FintechColors.IconOnLight,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "No budgets set yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = FintechColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Set monthly limits for categories like Food, Travel, or Shopping to track real progress here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FintechColors.TextSecondary
                        )
                        Button(
                            onClick = {
                                dialogExistingBudget = null
                                dialogInitialCategory = "Food"
                                showBudgetDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FintechColors.SurfaceLightest,
                                contentColor = FintechColors.IconOnLight
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Create First Budget")
                        }
                    }
                }
            }
        } else {
            items(budgets, key = { it.category }) { budget ->
                val spent = spendByCategory[budget.category] ?: 0.0
                BudgetCategoryCard(
                    budget = budget,
                    spent = spent,
                    onClick = {
                        dialogExistingBudget = budget
                        dialogInitialCategory = budget.category
                        showBudgetDialog = true
                    }
                )
            }
        }

        if (unbudgetedSpending.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(FintechColors.SurfaceCard)
                        .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Spending without a budget",
                        style = MaterialTheme.typography.titleSmall,
                        color = FintechColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    unbudgetedSpending.forEachIndexed { idx, (cat, amt) ->
                        if (idx > 0) {
                            HorizontalDivider(color = FintechColors.BorderSubtle.copy(alpha = 0.6f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FintechColors.TextPrimary
                                )
                                Text(
                                    text = "${formatCurrency(amt)} spent this month",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FintechColors.TextSecondary
                                )
                            }
                            TextButton(
                                onClick = {
                                    dialogExistingBudget = null
                                    dialogInitialCategory = cat
                                    showBudgetDialog = true
                                }
                            ) {
                                Text("Set Limit", color = FintechColors.VioletBright)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        SetBudgetDialog(
            existing = dialogExistingBudget,
            initialCategory = dialogInitialCategory,
            existingCategories = budgets.map { it.category }.toSet(),
            onDismiss = { showBudgetDialog = false },
            onSave = { budget ->
                onSaveBudget(budget)
                showBudgetDialog = false
            },
            onDelete = { category ->
                onDeleteBudget(category)
                showBudgetDialog = false
            }
        )
    }
}

@Composable
private fun OverallBudgetSummaryCard(
    totalBudgeted: Double,
    totalSpent: Double
) {
    val progress = if (totalBudgeted > 0.0) {
        (totalSpent / totalBudgeted).toFloat().coerceIn(0f, 1f)
    } else 0f
    val remaining = totalBudgeted - totalSpent
    val isOver = remaining < 0.0
    val isNear = !isOver && progress >= 0.8f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(FintechColors.PurpleDeep.copy(alpha = 0.65f), FintechColors.SurfaceCard)
                )
            )
            .border(1.dp, FintechColors.BorderAccent.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Overall Budget",
                style = MaterialTheme.typography.titleMedium,
                color = FintechColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = when {
                    isOver -> FintechColors.NegativeBg
                    isNear -> Color(0xFF451A03)
                    else -> FintechColors.PositiveBg
                },
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (isOver) "Over by ${formatCurrency(-remaining)}"
                    else "${formatCurrency(remaining)} left",
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isOver -> FintechColors.Negative
                        isNear -> FintechColors.Warning
                        else -> FintechColors.Positive
                    },
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = formatCurrency(totalSpent),
                style = MaterialTheme.typography.headlineSmall,
                color = FintechColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "of ${formatCurrency(totalBudgeted)}",
                style = MaterialTheme.typography.bodyMedium,
                color = FintechColors.TextSecondary
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            color = when {
                isOver -> FintechColors.Negative
                isNear -> FintechColors.Warning
                else -> FintechColors.VioletBright
            },
            trackColor = FintechColors.SurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun BudgetCategoryCard(
    budget: BudgetEntity,
    spent: Double,
    onClick: () -> Unit
) {
    val progress = if (budget.monthlyLimit > 0.0) {
        (spent / budget.monthlyLimit).toFloat().coerceIn(0f, 1f)
    } else 0f
    val pct = if (budget.monthlyLimit > 0.0) ((spent / budget.monthlyLimit) * 100).toInt() else 0
    val remaining = budget.monthlyLimit - spent
    val isOver = remaining < 0.0
    val isNear = !isOver && progress >= 0.8f

    val (badgeBg, badgeFg, badgeText) = when {
        isOver -> Triple(FintechColors.NegativeBg, FintechColors.Negative, "Over budget")
        isNear -> Triple(Color(0xFF451A03), FintechColors.Warning, "Near limit")
        else -> Triple(FintechColors.PositiveBg, FintechColors.Positive, "On track")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FintechColors.SurfaceCard)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                        .background(ExpenseVisuals.categoryColor(budget.category))
                )
                Text(
                    text = budget.category,
                    style = MaterialTheme.typography.titleMedium,
                    color = FintechColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                Text(
                    text = "$badgeText • $pct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatCurrency(spent)} spent",
                style = MaterialTheme.typography.bodyMedium,
                color = FintechColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Limit ${formatCurrency(budget.monthlyLimit)}",
                style = MaterialTheme.typography.bodySmall,
                color = FintechColors.TextSecondary
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            color = badgeFg,
            trackColor = FintechColors.SurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
        )

        Text(
            text = if (isOver) {
                "Exceeded by ${formatCurrency(-remaining)} • Tap to adjust"
            } else {
                "${formatCurrency(remaining)} remaining • Tap to adjust"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isOver) FintechColors.Negative else FintechColors.TextSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetBudgetDialog(
    existing: BudgetEntity?,
    initialCategory: String?,
    existingCategories: Set<String>,
    onDismiss: () -> Unit,
    onSave: (BudgetEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    val isEditing = existing != null
    val defaultCategory = existing?.category
        ?: initialCategory
        ?: TransactionCategories.debit.firstOrNull { it !in existingCategories }
        ?: TransactionCategories.debit.first()

    var selectedCategory by remember(existing, initialCategory) { mutableStateOf(defaultCategory) }
    var limitText by remember(existing) {
        mutableStateOf(
            existing?.monthlyLimit?.let { lim ->
                if (lim % 1.0 == 0.0) lim.toLong().toString() else lim.toString()
            } ?: ""
        )
    }
    var limitError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FintechColors.SurfaceCard,
        title = {
            Text(
                text = if (isEditing) "Edit ${existing.category} Budget" else "Set Monthly Budget",
                fontWeight = FontWeight.Bold,
                color = FintechColors.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isEditing) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = FintechColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TransactionCategories.debit.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { input ->
                        if (input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            limitText = input
                            limitError = null
                        }
                    },
                    label = { Text("Monthly limit (₹)") },
                    placeholder = { Text("e.g. 5000") },
                    singleLine = true,
                    isError = limitError != null,
                    supportingText = limitError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isEditing) {
                    TextButton(onClick = { onDelete(existing.category) }) {
                        Text("Remove budget", color = FintechColors.Negative)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = FintechColors.SurfaceLightest,
                    contentColor = FintechColors.IconOnLight
                ),
                onClick = {
                    val limit = limitText.toDoubleOrNull()
                    if (limit == null || limit <= 0.0) {
                        limitError = "Enter a monthly limit greater than 0"
                        return@Button
                    }
                    onSave(
                        BudgetEntity(
                            category = selectedCategory,
                            monthlyLimit = limit
                        )
                    )
                }
            ) {
                Text(if (isEditing) "Update" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FintechColors.TextSecondary)
            }
        }
    )
}
