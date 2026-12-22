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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expensetracker.app.R
import com.expensetracker.app.data.CardEntity
import com.expensetracker.app.data.CardTypes
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType
import com.expensetracker.app.data.shortLabel
import com.expensetracker.app.ui.theme.FintechColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class CardsViewFilter(val label: String) {
    ALL("All"),
    DEBIT("Debit"),
    CREDIT("Credit"),
    BILLS("Bills")
}

private data class NextDueInfo(
    val formattedDate: String,
    val daysUntilDue: Int
)

private fun computeNextBillDue(dueDay: Int): NextDueInfo {
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val candidate = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        val maxDayThisMonth = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, dueDay.coerceIn(1, maxDayThisMonth))
    }

    if (candidate.before(today)) {
        candidate.set(Calendar.DAY_OF_MONTH, 1)
        candidate.add(Calendar.MONTH, 1)
        val maxDayNextMonth = candidate.getActualMaximum(Calendar.DAY_OF_MONTH)
        candidate.set(Calendar.DAY_OF_MONTH, dueDay.coerceIn(1, maxDayNextMonth))
    }

    val diffMillis = (candidate.timeInMillis - today.timeInMillis).coerceAtLeast(0L)
    val daysLeft = TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
    val formatted = SimpleDateFormat("dd MMM", Locale.getDefault()).format(candidate.time)
    return NextDueInfo(formattedDate = formatted, daysUntilDue = daysLeft)
}

@Composable
fun CardsScreen(
    cards: List<CardEntity>,
    transactions: List<TransactionEntity>,
    initialFilter: CardsViewFilter,
    contentPadding: PaddingValues,
    onAddCard: () -> Unit,
    onEditCard: (CardEntity) -> Unit,
    onAddTransactionForCard: (CardEntity) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var inspectingCard by remember { mutableStateOf<CardEntity?>(null) }

    val currentMonth = remember { currentMonthBounds() }
    val thisMonthDebits = remember(transactions, currentMonth) {
        transactions.filter {
            it.type == TransactionType.DEBIT &&
                it.timestampMillis >= currentMonth.startMillis &&
                it.timestampMillis < currentMonth.endMillis
        }
    }

    val debitCardCount = remember(cards) { cards.count { it.cardType == CardTypes.DEBIT } }
    val upiCount = remember(cards) { cards.count { it.cardType == CardTypes.UPI } }
    val creditCards = remember(cards) { cards.filter { it.cardType == CardTypes.CREDIT } }
    val creditCardIds = remember(creditCards) { creditCards.map { it.id }.toSet() }
    val creditSpentThisMonth = remember(thisMonthDebits, creditCardIds) {
        thisMonthDebits.filter { it.cardId in creditCardIds }.sumOf { it.amount }
    }

    val filteredCards = remember(cards, activeFilter) {
        when (activeFilter) {
            CardsViewFilter.ALL -> cards
            CardsViewFilter.DEBIT -> cards.filter { it.cardType == TransactionType.DEBIT }
            CardsViewFilter.CREDIT -> cards.filter { it.cardType == TransactionType.CREDIT }
            CardsViewFilter.BILLS -> cards
                .filter { it.cardType == TransactionType.CREDIT }
                .sortedBy { card ->
                    card.billDueDay?.let { computeNextBillDue(it).daysUntilDue } ?: Int.MAX_VALUE
                }
        }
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
                        text = if (activeFilter == CardsViewFilter.BILLS) "Card Bills" else "Cards",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FintechColors.TextPrimary
                    )
                    Text(
                        text = if (activeFilter == CardsViewFilter.BILLS) {
                            "Credit card cycles & upcoming due dates"
                        } else {
                            buildString {
                                append("$debitCardCount Debit • ${creditCards.size} Credit")
                                if (upiCount > 0) append(" • $upiCount UPI")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechColors.TextSecondary
                    )
                }
                Button(
                    onClick = onAddCard,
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
                    Text("Add Card")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardsViewFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CardsMiniStat(
                    label = "Credit Spend (Mo)",
                    value = formatCurrency(creditSpentThisMonth),
                    modifier = Modifier.weight(1f)
                )
                val nextDueCard = creditCards
                    .mapNotNull { c -> c.billDueDay?.let { c to computeNextBillDue(it) } }
                    .minByOrNull { it.second.daysUntilDue }
                CardsMiniStat(
                    label = "Next Due",
                    value = nextDueCard?.let { "${it.second.formattedDate} (${it.second.daysUntilDue}d)" }
                        ?: "Not set",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (filteredCards.isEmpty()) {
            item {
                EmptyCardsState(
                    title = when (activeFilter) {
                        CardsViewFilter.BILLS -> "No credit cards for bills"
                        CardsViewFilter.DEBIT -> "No debit cards yet"
                        CardsViewFilter.CREDIT -> "No credit cards yet"
                        CardsViewFilter.ALL -> "No cards registered yet"
                    },
                    subtitle = when (activeFilter) {
                        CardsViewFilter.BILLS ->
                            "Add a Credit Card with a bill due day to track upcoming due dates here."
                        else ->
                            "Add your Debit or Credit card to track real spending and monthly limits."
                    },
                    onAddCard = onAddCard
                )
            }
        } else {
            items(filteredCards, key = { it.id }) { card ->
                val spent = thisMonthDebits.filter { it.cardId == card.id }.sumOf { it.amount }
                val linkedCount = transactions.count { it.cardId == card.id }
                CardManagementItem(
                    card = card,
                    spentThisMonth = spent,
                    linkedTxCount = linkedCount,
                    billsMode = activeFilter == CardsViewFilter.BILLS,
                    onEdit = { onEditCard(card) },
                    onViewTransactions = { inspectingCard = card },
                    onAddExpense = { onAddTransactionForCard(card) }
                )
            }
        }
    }

    val activeCard = inspectingCard
    if (activeCard != null) {
        val cardTransactions = remember(transactions, activeCard.id) {
            transactions.filter { it.cardId == activeCard.id }
        }
        CardTransactionsDialog(
            card = activeCard,
            transactions = cardTransactions,
            onDismiss = { inspectingCard = null },
            onAddExpense = {
                inspectingCard = null
                onAddTransactionForCard(activeCard)
            },
            onEditTransaction = { tx ->
                inspectingCard = null
                onEditTransaction(tx)
            }
        )
    }
}

@Composable
private fun CardsMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(FintechColors.PalePeach)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FintechColors.TextOnPeachMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = FintechColors.TextOnPeach,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CardManagementItem(
    card: CardEntity,
    spentThisMonth: Double,
    linkedTxCount: Int,
    billsMode: Boolean,
    onEdit: () -> Unit,
    onViewTransactions: () -> Unit,
    onAddExpense: () -> Unit
) {
    val palette = FintechColors.CardGradients[card.colorStyle.mod(FintechColors.CardGradients.size)]
    val isCredit = card.cardType == CardTypes.CREDIT
    val isUpi = card.cardType == CardTypes.UPI
    val limit = card.monthlyLimit
    val progress = if (limit != null && limit > 0.0) {
        (spentThisMonth / limit).toFloat().coerceIn(0f, 1f)
    } else 0f
    val overLimit = limit != null && limit > 0.0 && spentThisMonth > limit
    val dueInfo = card.billDueDay?.let { computeNextBillDue(it) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(FintechColors.PalePeach)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mini gradient header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(palette))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.bankName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (card.lastFour.isNotBlank()) "•••• ${card.lastFour} • ${card.network}"
                    else card.network,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Surface(
                color = Color.White.copy(alpha = 0.2f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = when {
                        isCredit -> "CREDIT"
                        isUpi -> "UPI"
                        else -> "DEBIT"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Spend + limit progress
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (billsMode) "Current month spend" else "Spent this month",
                        style = MaterialTheme.typography.labelSmall,
                        color = FintechColors.TextOnPeachMuted
                    )
                    Text(
                        text = formatCurrency(spentThisMonth),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (overLimit) Color(0xFF9F1239) else FintechColors.TextOnPeach,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (limit != null && limit > 0.0) {
                    Text(
                        text = if (overLimit) "Over limit (${formatCurrency(limit)})"
                        else "of ${formatCurrency(limit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overLimit) Color(0xFF9F1239) else FintechColors.TextOnPeachMuted
                    )
                } else {
                    Text(
                        text = "No limit set",
                        style = MaterialTheme.typography.bodySmall,
                        color = FintechColors.TextOnPeachMuted
                    )
                }
            }
            if (limit != null && limit > 0.0) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (overLimit) Color(0xFF9F1239) else FintechColors.BackgroundTop,
                    trackColor = FintechColors.PalePeachTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }

        // Bill cycle info for Credit Cards
        if (isCredit) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val cycleText = buildString {
                    card.statementDay?.let { append("Statement: Day $it") }
                    if (card.statementDay != null && card.billDueDay != null) append(" • ")
                    card.billDueDay?.let { append("Due: Day $it") }
                }.ifEmpty { "Bill cycle not set — tap Edit to add" }

                Text(
                    text = cycleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechColors.TextOnPeachMuted,
                    modifier = Modifier.weight(1f)
                )

                if (dueInfo != null) {
                    val (bg, fg) = when {
                        dueInfo.daysUntilDue == 0 -> FintechColors.NegativeBg to FintechColors.Negative
                        dueInfo.daysUntilDue <= 5 -> Color(0xFF451A03) to FintechColors.Warning
                        else -> FintechColors.PositiveBg to FintechColors.Positive
                    }
                    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = when (dueInfo.daysUntilDue) {
                                0 -> "Due today"
                                1 -> "Due tomorrow"
                                else -> "Due ${dueInfo.formattedDate} (${dueInfo.daysUntilDue}d)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = fg,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = FintechColors.TextOnPeach.copy(alpha = 0.18f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onViewTransactions,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "History ($linkedTxCount)",
                    color = FintechColors.TextOnPeach,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = onAddExpense,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "+ Expense",
                    color = FintechColors.TextOnPeach,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            TextButton(
                onClick = onEdit,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text("Edit", color = FintechColors.TextOnPeachMuted)
            }
        }
    }
}

@Composable
private fun CardTransactionsDialog(
    card: CardEntity,
    transactions: List<TransactionEntity>,
    onDismiss: () -> Unit,
    onAddExpense: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FintechColors.SurfaceCard,
        title = {
            Column {
                Text(
                    text = card.shortLabel(),
                    fontWeight = FontWeight.Bold,
                    color = FintechColors.TextPrimary
                )
                Text(
                    text = "${transactions.size} linked transaction(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechColors.TextSecondary
                )
            }
        },
        text = {
            if (transactions.isEmpty()) {
                Text(
                    text = "No transactions linked to this card yet. Tap + Add Expense to record one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FintechColors.TextSecondary
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        val isDebit = tx.type == TransactionType.DEBIT
                        val brand = ExpenseVisuals.detectBrand(tx.merchant, tx.sourceApp)
                        val categoryColor = ExpenseVisuals.categoryColor(tx.category)
                        val accentColor = brand?.accentColor ?: categoryColor
                        val rowBg = brand?.badgeBg ?: ExpenseVisuals.categorySurfaceColor(tx.category)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(rowBg)
                                .border(0.8.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .clickable { onEditTransaction(tx) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = tx.merchant,
                                        style = MaterialTheme.typography.bodyMedium,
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
                                    text = "${tx.category} • ${formatTimestamp(tx.timestampMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDebit) categoryColor else FintechColors.TextSecondary
                                )
                            }
                            Text(
                                text = "${if (isDebit) "-" else "+"}${formatCurrency(tx.amount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDebit) accentColor else FintechColors.Positive,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                onClick = onAddExpense
            ) {
                Text("+ Add Expense")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = FintechColors.TextSecondary)
            }
        }
    )
}
