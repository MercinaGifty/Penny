package com.expensetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expensetracker.app.data.CardEntity
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType
import com.expensetracker.app.data.shortLabel
import com.expensetracker.app.ui.theme.FintechColors

private enum class TypeFilter(val label: String) {
    ALL("All"),
    DEBIT("Debit"),
    CREDIT("Credit")
}

@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    cards: List<CardEntity>,
    totalSpent: Double,
    totalReceived: Double,
    notificationAccessEnabled: Boolean,
    allowedAppsCount: Int,
    contentPadding: PaddingValues,
    onOpenNotificationSettings: () -> Unit,
    onOpenAllowlist: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onInsertSample: () -> Unit
) {
    var activeFilter by remember { mutableStateOf(TypeFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    val cardsById = remember(cards) { cards.associateBy { it.id } }
    val netBalance = totalReceived - totalSpent

    val filteredTransactions = remember(transactions, activeFilter, searchQuery, cardsById) {
        val trimmedQuery = searchQuery.trim().lowercase()
        transactions.filter { tx ->
            val matchesType = when (activeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.DEBIT -> tx.type == TransactionType.DEBIT
                TypeFilter.CREDIT -> tx.type == TransactionType.CREDIT
            }
            if (!matchesType) return@filter false
            if (trimmedQuery.isEmpty()) return@filter true

            val linkedCard = tx.cardId?.let { cardsById[it] }
            val amountStr = String.format(java.util.Locale.US, "%.2f", tx.amount)
            tx.merchant.lowercase().contains(trimmedQuery) ||
                tx.category.lowercase().contains(trimmedQuery) ||
                tx.note.lowercase().contains(trimmedQuery) ||
                amountStr.contains(trimmedQuery) ||
                (linkedCard?.bankName?.lowercase()?.contains(trimmedQuery) == true) ||
                (linkedCard?.lastFour?.contains(trimmedQuery) == true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Transactions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = FintechColors.TextPrimary
                )
                Text(
                    text = "Local-first • Tap any item to edit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FintechColors.TextSecondary
                )
            }
        }

        item {
            NotificationAccessCard(
                enabled = notificationAccessEnabled,
                allowedAppsCount = allowedAppsCount,
                onOpenSettings = onOpenNotificationSettings,
                onOpenAllowlist = onOpenAllowlist
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(FintechColors.SurfaceCard)
                    .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Net Balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = FintechColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatCurrency(netBalance),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (netBalance >= 0) FintechColors.Positive else FintechColors.Negative
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryMetricCard(
                    label = "Total Spent",
                    amount = totalSpent,
                    accent = FintechColors.Negative,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    label = "Total Received",
                    amount = totalReceived,
                    accent = FintechColors.Positive,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search merchant, category, note, or amount") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        TextButton(onClick = { searchQuery = "" }) {
                            Text("Clear", color = FintechColors.VioletBright)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TypeFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        item {
            Text(
                text = "History (${filteredTransactions.size})",
                style = MaterialTheme.typography.titleMedium,
                color = FintechColors.TextPrimary
            )
        }

        if (filteredTransactions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(FintechColors.SurfaceCard)
                        .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when {
                            transactions.isEmpty() ->
                                "No transactions yet. Tap + Add to record one manually, or enable Notification Access to capture supported alerts automatically."
                            searchQuery.isNotBlank() ->
                                "No transactions match \"${searchQuery.trim()}\"."
                            else ->
                                "No ${activeFilter.label.lowercase()} transactions found."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechColors.TextSecondary
                    )
                    if (transactions.isEmpty()) {
                        TextButton(
                            onClick = onInsertSample,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Insert a sample transaction", color = FintechColors.VioletBright)
                        }
                    }
                }
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                TransactionRow(
                    transaction = tx,
                    linkedCard = tx.cardId?.let { cardsById[it] },
                    onClick = { onEditTransaction(tx) },
                    onDelete = { onDeleteTransaction(tx.id) }
                )
            }
        }
    }
}

@Composable
private fun NotificationAccessCard(
    enabled: Boolean,
    allowedAppsCount: Int,
    onOpenSettings: () -> Unit,
    onOpenAllowlist: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FintechColors.SurfaceCard)
            .border(
                width = 1.dp,
                color = if (enabled) FintechColors.Positive.copy(alpha = 0.45f) else FintechColors.BorderSubtle,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = if (enabled) "Notification Access: Enabled" else "Notification Access: Disabled",
            style = MaterialTheme.typography.titleSmall,
            color = if (enabled) FintechColors.Positive else FintechColors.Warning,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (enabled) {
                "Listening only to $allowedAppsCount allowed app(s). Raw text and OTP/PIN alerts are never stored."
            } else {
                "Grant Notification Access and choose allowed bank/UPI apps to capture supported alerts safely."
            },
            style = MaterialTheme.typography.bodySmall,
            color = FintechColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenSettings) {
                Text(
                    text = if (enabled) "Manage Access" else "Enable Access",
                    color = FintechColors.VioletBright
                )
            }
            OutlinedButton(onClick = onOpenAllowlist) {
                Text(
                    text = "Allowed Apps ($allowedAppsCount)",
                    color = FintechColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    amount: Double,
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
            text = formatCurrency(amount),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun TransactionRow(
    transaction: TransactionEntity,
    linkedCard: CardEntity?,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isDebit = transaction.type == TransactionType.DEBIT
    val sign = if (isDebit) "-" else "+"
    val brand = ExpenseVisuals.detectBrand(transaction.merchant, transaction.sourceApp)
    val categoryColor = ExpenseVisuals.categoryColor(transaction.category)
    val accentColor = brand?.accentColor ?: categoryColor
    val rowBackground = brand?.badgeBg ?: ExpenseVisuals.categorySurfaceColor(transaction.category)
    val amountColor = if (isDebit) accentColor else FintechColors.Positive
    val origin = if (transaction.sourceApp.startsWith("manual")) "Manual" else "Auto"
    val cardLabel = linkedCard?.let { " • ${it.shortLabel()}" }.orEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(rowBackground)
            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(categoryColor)
                )
                Text(
                    text = transaction.merchant,
                    style = MaterialTheme.typography.titleSmall,
                    color = FintechColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (brand != null) {
                    BrandLogoBadge(brand = brand)
                }
            }
            Text(
                text = "${transaction.category} • $origin$cardLabel • ${formatTimestamp(transaction.timestampMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = if (isDebit) categoryColor else FintechColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (transaction.note.isNotBlank()) {
                Text(
                    text = transaction.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "$sign${formatCurrency(transaction.amount)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
            TextButton(
                onClick = onDelete,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text(
                    text = "Delete",
                    style = MaterialTheme.typography.labelSmall,
                    color = FintechColors.TextSecondary
                )
            }
        }
    }
}
