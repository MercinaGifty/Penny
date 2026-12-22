package com.expensetracker.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.expensetracker.app.data.CardEntity
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType

@Composable
fun HomeDashboardScreen(
    cards: List<CardEntity>,
    transactions: List<TransactionEntity>,
    notificationAccessEnabled: Boolean,
    contentPadding: PaddingValues,
    onProfileClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onAddCard: () -> Unit,
    onEditCard: (CardEntity) -> Unit,
    onUpcomingFeature: (String) -> Unit
) {
    var cardFilter by remember { mutableStateOf(CardFilter.ALL) }

    val currentMonth = remember { currentMonthBounds() }
    val previousMonth = remember { previousMonthBounds() }
    val greeting = remember { timeOfDayGreeting() }
    val monthLabel = remember { currentMonthLabel() }

    val filteredCards = remember(cards, cardFilter) {
        when (cardFilter) {
            CardFilter.ALL -> cards
            CardFilter.DEBIT -> cards.filter { it.cardType == TransactionType.DEBIT }
            CardFilter.CREDIT -> cards.filter { it.cardType == TransactionType.CREDIT }
        }
    }

    val filteredCardIds = remember(filteredCards) { filteredCards.map { it.id }.toSet() }

    val thisMonthDebits = remember(transactions, currentMonth) {
        transactions.filter {
            it.type == TransactionType.DEBIT &&
                it.timestampMillis >= currentMonth.startMillis &&
                it.timestampMillis < currentMonth.endMillis
        }
    }

    val prevMonthDebits = remember(transactions, previousMonth) {
        transactions.filter {
            it.type == TransactionType.DEBIT &&
                it.timestampMillis >= previousMonth.startMillis &&
                it.timestampMillis < previousMonth.endMillis
        }
    }

    val cardSummaries = remember(filteredCards, thisMonthDebits) {
        filteredCards.map { card ->
            val spent = thisMonthDebits
                .filter { it.cardId == card.id }
                .sumOf { it.amount }
            CardSpendSummary(card = card, spentThisMonth = spent)
        }
    }

    // Real totals computed from Room based on active filter.
    val totalSpentThisMonth = remember(cardFilter, thisMonthDebits, filteredCardIds) {
        when (cardFilter) {
            CardFilter.ALL -> thisMonthDebits.sumOf { it.amount }
            CardFilter.DEBIT, CardFilter.CREDIT ->
                thisMonthDebits.filter { it.cardId in filteredCardIds }.sumOf { it.amount }
        }
    }

    val previousMonthSpent = remember(cardFilter, prevMonthDebits, filteredCardIds) {
        when (cardFilter) {
            CardFilter.ALL -> prevMonthDebits.sumOf { it.amount }
            CardFilter.DEBIT, CardFilter.CREDIT ->
                prevMonthDebits.filter { it.cardId in filteredCardIds }.sumOf { it.amount }
        }
    }

    val unassignedSpentThisMonth = remember(cardFilter, thisMonthDebits, cards) {
        if (cardFilter != CardFilter.ALL) {
            0.0
        } else {
            val knownCardIds = cards.map { it.id }.toSet()
            thisMonthDebits
                .filter { it.cardId == null || it.cardId !in knownCardIds }
                .sumOf { it.amount }
        }
    }

    val filterScopeLabel = when (cardFilter) {
        CardFilter.ALL -> "All debit spending • $monthLabel"
        CardFilter.DEBIT -> "Debit cards spending • $monthLabel"
        CardFilter.CREDIT -> "Credit cards spending • $monthLabel"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                DashboardHeader(
                    notificationAccessEnabled = notificationAccessEnabled,
                    onProfileClick = onProfileClick,
                    onNotificationClick = onNotificationClick
                )
                GreetingSection(
                    greeting = greeting,
                    monthLabel = monthLabel,
                    notificationAccessEnabled = notificationAccessEnabled
                )
                CardTypeFilterBar(
                    selectedFilter = cardFilter,
                    onFilterSelected = { cardFilter = it }
                )
            }
        }

        item {
            PaymentCardCarousel(
                summaries = cardSummaries,
                filterLabel = cardFilter.label.lowercase(),
                hasAnyCards = cards.isNotEmpty(),
                onAddCard = onAddCard,
                onCardClick = onEditCard
            )
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                QuickActionsRow(
                    onAddCard = onAddCard,
                    onBudgets = { onUpcomingFeature("Budgets") },
                    onAnalytics = { onUpcomingFeature("Analytics") },
                    onCardBills = { onUpcomingFeature("Card Bills") }
                )
                CardsOverviewSection(
                    totalSpentThisMonth = totalSpentThisMonth,
                    previousMonthSpent = previousMonthSpent,
                    filterScopeLabel = filterScopeLabel,
                    cardSummaries = cardSummaries,
                    unassignedSpentThisMonth = unassignedSpentThisMonth,
                    onAddCard = onAddCard,
                    onCardClick = onEditCard
                )
            }
        }
    }
}
