package com.expensetracker.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.expensetracker.app.R
import com.expensetracker.app.data.CardEntity
import com.expensetracker.app.data.CardTypes
import com.expensetracker.app.data.shortLabel
import com.expensetracker.app.ui.theme.FintechColors
import kotlin.math.abs

enum class CardFilter(val label: String) {
    ALL("All Cards"),
    DEBIT("Debit"),
    CREDIT("Credit")
}

enum class BottomNavTab(val label: String, @param:DrawableRes val iconRes: Int) {
    HOME("Home", R.drawable.ic_home),
    TRANSACTIONS("Transactions", R.drawable.ic_transactions),
    CARDS("Cards", R.drawable.ic_cards),
    BUDGETS("Budgets", R.drawable.ic_budgets),
    INSIGHTS("Insights", R.drawable.ic_insights)
}

data class CardSpendSummary(
    val card: CardEntity,
    val spentThisMonth: Double
)

@Composable
fun DashboardHeader(
    notificationAccessEnabled: Boolean,
    onProfileClick: () -> Unit,
    onNotificationClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(FintechColors.VioletPrimary, FintechColors.IndigoAccent)
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_person),
                    contentDescription = "Profile",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "Expense Tracker",
                    style = MaterialTheme.typography.titleLarge,
                    color = FintechColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Local-first • Private",
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechColors.TextSecondary
                )
            }
        }

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(FintechColors.SurfaceCard)
                .border(1.dp, FintechColors.BorderSubtle, CircleShape)
                .clickable(onClick = onNotificationClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_notifications),
                contentDescription = "Notification Access",
                tint = FintechColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
            // Reflects actual NotificationListenerService access status.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 9.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (notificationAccessEnabled) FintechColors.Positive
                        else FintechColors.Warning
                    )
            )
        }
    }
}

@Composable
fun GreetingSection(
    greeting: String,
    monthLabel: String,
    notificationAccessEnabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = FintechColors.TextPrimary
        )
        Text(
            text = if (notificationAccessEnabled) {
                "$monthLabel • Auto-capture active"
            } else {
                "$monthLabel • Tap bell icon to enable auto-capture"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = FintechColors.TextSecondary
        )
    }
}

@Composable
fun CardTypeFilterBar(
    selectedFilter: CardFilter,
    onFilterSelected: (CardFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FintechColors.SurfaceCard)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CardFilter.entries.forEach { filter ->
            val selected = filter == selectedFilter
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(
                                listOf(FintechColors.VioletPrimary, FintechColors.IndigoAccent)
                            )
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onFilterSelected(filter) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else FintechColors.TextSecondary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun PaymentCardCarousel(
    summaries: List<CardSpendSummary>,
    filterLabel: String,
    hasAnyCards: Boolean,
    onAddCard: () -> Unit,
    onCardClick: (CardEntity) -> Unit
) {
    if (summaries.isEmpty()) {
        EmptyCardsState(
            title = if (hasAnyCards) "No $filterLabel cards yet" else "No cards registered yet",
            subtitle = if (hasAnyCards) {
                "Add a $filterLabel card to track its spending here."
            } else {
                "Add your Debit or Credit cards to see real monthly spending and progress here."
            },
            onAddCard = onAddCard
        )
        return
    }

    val pagerState = rememberPagerState(pageCount = { summaries.size })

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 28.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = summaries[page]
            val pageOffset = abs(
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            ).coerceIn(0f, 1f)
            val scale = lerp(start = 1f, stop = 0.91f, fraction = pageOffset)
            val alpha = lerp(start = 1f, stop = 0.68f, fraction = pageOffset)

            PaymentCardView(
                card = item.card,
                spentThisMonth = item.spentThisMonth,
                onClick = { onCardClick(item.card) },
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
            )
        }

        if (summaries.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(summaries.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) FintechColors.VioletBright
                                else FintechColors.BorderSubtle
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentCardView(
    card: CardEntity,
    spentThisMonth: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FintechColors.CardGradients[card.colorStyle.mod(FintechColors.CardGradients.size)]
    val typeLabel = when (card.cardType) {
        CardTypes.CREDIT -> "CREDIT"
        CardTypes.UPI -> "UPI"
        else -> "DEBIT"
    }
    val bankInitials = card.bankName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "BK" }

    Box(
        modifier = modifier
            .height(206.dp)
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = palette.first().copy(alpha = 0.55f),
                spotColor = palette.first().copy(alpha = 0.65f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(palette))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.05f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // Subtle translucent glass orbs for depth.
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.height * 0.58f,
                center = Offset(size.width * 0.90f, size.height * 0.15f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.height * 0.42f,
                center = Offset(size.width * 0.08f, size.height * 0.98f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: bank logo + name + Debit/Credit badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bankInitials,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = card.bankName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Middle row: EMV chip + contactless indicator + masked card number / UPI label
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (card.cardType != CardTypes.UPI) {
                        CardChipGraphic()
                    }
                    ContactlessGraphic()
                }
                Text(
                    text = when {
                        card.lastFour.length == 4 -> "••••   ••••   ••••   ${card.lastFour}"
                        card.holderName.isNotBlank() -> card.holderName
                        else -> "UPI / Bank Account"
                    },
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (card.lastFour.length == 4) 1.6.sp else 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom row: spent this month + network badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Spent this month",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = formatCurrency(spentThisMonth),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                NetworkMark(network = card.network)
            }
        }
    }
}

@Composable
private fun CardChipGraphic() {
    Canvas(modifier = Modifier.size(width = 34.dp, height = 24.dp)) {
        drawRoundRect(
            color = Color(0xFFE9D5FF).copy(alpha = 0.85f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        drawLine(
            color = Color(0xFF4C1D95).copy(alpha = 0.45f),
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color(0xFF4C1D95).copy(alpha = 0.45f),
            start = Offset(size.width * 0.35f, 0f),
            end = Offset(size.width * 0.35f, size.height),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color(0xFF4C1D95).copy(alpha = 0.45f),
            start = Offset(size.width * 0.65f, 0f),
            end = Offset(size.width * 0.65f, size.height),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
private fun ContactlessGraphic() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        listOf(0.35f, 0.65f, 0.95f).forEach { factor ->
            val r = size.minDimension * 0.5f * factor
            drawArc(
                color = Color.White.copy(alpha = 0.72f),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(size.width * 0.1f - r, size.height * 0.5f - r),
                size = Size(r * 2f, r * 2f),
                style = stroke
            )
        }
    }
}

@Composable
private fun NetworkMark(network: String) {
    if (network.equals("Mastercard", ignoreCase = true)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Canvas(modifier = Modifier.size(width = 28.dp, height = 18.dp)) {
                drawCircle(
                    color = Color(0xFFEB001B).copy(alpha = 0.9f),
                    radius = 8.dp.toPx(),
                    center = Offset(9.dp.toPx(), size.height / 2f)
                )
                drawCircle(
                    color = Color(0xFFF79E1B).copy(alpha = 0.9f),
                    radius = 8.dp.toPx(),
                    center = Offset(19.dp.toPx(), size.height / 2f)
                )
            }
            Text(
                text = "Mastercard",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        Text(
            text = network.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
fun EmptyCardsState(
    title: String,
    subtitle: String,
    onAddCard: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        FintechColors.SurfaceElevated,
                        FintechColors.SurfaceCard
                    )
                )
            )
            .border(1.dp, FintechColors.BorderAccent.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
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
                    .background(FintechColors.VioletPrimary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add_card),
                    contentDescription = null,
                    tint = FintechColors.VioletBright,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = FintechColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = FintechColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onAddCard,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FintechColors.VioletPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Card")
            }
        }
    }
}

@Composable
fun QuickActionsRow(
    onAddCard: () -> Unit,
    onBudgets: () -> Unit,
    onAnalytics: () -> Unit,
    onCardBills: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionTile(
            label = "Add Card",
            iconRes = R.drawable.ic_add_card,
            highlighted = true,
            onClick = onAddCard,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "Budgets",
            iconRes = R.drawable.ic_budgets,
            onClick = onBudgets,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "Analytics",
            iconRes = R.drawable.ic_analytics,
            onClick = onAnalytics,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "Card Bills",
            iconRes = R.drawable.ic_bills,
            onClick = onCardBills,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(FintechColors.SurfaceCard)
            .border(
                width = 1.dp,
                color = if (highlighted) FintechColors.BorderAccent else FintechColors.BorderSubtle,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (highlighted) {
                        Brush.linearGradient(
                            listOf(FintechColors.VioletPrimary, FintechColors.IndigoAccent)
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(FintechColors.SurfaceElevated, FintechColors.SurfaceElevated)
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = if (highlighted) Color.White else FintechColors.VioletBright,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FintechColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CardsOverviewSection(
    totalSpentThisMonth: Double,
    previousMonthSpent: Double,
    filterScopeLabel: String,
    cardSummaries: List<CardSpendSummary>,
    unassignedSpentThisMonth: Double,
    onAddCard: () -> Unit,
    onCardClick: (CardEntity) -> Unit
) {
    val percentChange: Double? = if (previousMonthSpent > 0.0) {
        ((totalSpentThisMonth - previousMonthSpent) / previousMonthSpent) * 100.0
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(FintechColors.SurfaceCard)
            .border(1.dp, FintechColors.BorderSubtle, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Cards Overview",
                    style = MaterialTheme.typography.titleMedium,
                    color = FintechColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = filterScopeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechColors.TextSecondary
                )
            }

            if (percentChange != null) {
                val isIncrease = percentChange > 0.0
                val isFlat = percentChange == 0.0
                val badgeBg = when {
                    isFlat -> FintechColors.SurfaceElevated
                    isIncrease -> FintechColors.NegativeBg
                    else -> FintechColors.PositiveBg
                }
                val badgeFg = when {
                    isFlat -> FintechColors.TextSecondary
                    isIncrease -> FintechColors.Negative
                    else -> FintechColors.Positive
                }
                val prefix = if (isIncrease) "+" else ""
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "$prefix${"%.1f".format(percentChange)}% vs last mo",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                Surface(
                    color = FintechColors.SurfaceElevated,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "No prior mo data",
                        style = MaterialTheme.typography.labelSmall,
                        color = FintechColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Total Spent this month",
                style = MaterialTheme.typography.bodySmall,
                color = FintechColors.TextSecondary
            )
            Text(
                text = formatCurrency(totalSpentThisMonth),
                style = MaterialTheme.typography.headlineSmall,
                color = FintechColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        HorizontalDivider(color = FintechColors.BorderSubtle)

        if (cardSummaries.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Register a card to track per-card progress.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelLarge,
                    color = FintechColors.VioletBright,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAddCard)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        } else {
            val totalLinkedSpend = cardSummaries.sumOf { it.spentThisMonth }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                cardSummaries.forEach { summary ->
                    CardSpendingProgressRow(
                        summary = summary,
                        totalSpendReference = totalLinkedSpend.coerceAtLeast(totalSpentThisMonth),
                        onClick = { onCardClick(summary.card) }
                    )
                }
            }
        }

        if (unassignedSpentThisMonth > 0.0) {
            HorizontalDivider(color = FintechColors.BorderSubtle.copy(alpha = 0.7f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Unlinked / general debits",
                    style = MaterialTheme.typography.bodySmall,
                    color = FintechColors.TextSecondary
                )
                Text(
                    text = formatCurrency(unassignedSpentThisMonth),
                    style = MaterialTheme.typography.labelLarge,
                    color = FintechColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun CardSpendingProgressRow(
    summary: CardSpendSummary,
    totalSpendReference: Double,
    onClick: () -> Unit
) {
    val card = summary.card
    val limit = card.monthlyLimit
    val progress = when {
        limit != null && limit > 0.0 -> (summary.spentThisMonth / limit).toFloat().coerceIn(0f, 1f)
        totalSpendReference > 0.0 -> (summary.spentThisMonth / totalSpendReference).toFloat().coerceIn(0f, 1f)
        else -> 0f
    }
    val subLabel = when {
        limit != null && limit > 0.0 -> "Limit ${formatCurrency(limit)}"
        totalSpendReference > 0.0 -> "${(progress * 100).toInt()}% of spend"
        else -> "No spend yet"
    }
    val accent = FintechColors.CardGradients[card.colorStyle.mod(FintechColors.CardGradients.size)].first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        .background(accent)
                )
                Column {
                    val typeText = when (card.cardType) {
                        CardTypes.CREDIT -> "Credit"
                        CardTypes.UPI -> "UPI"
                        else -> "Debit"
                    }
                    Text(
                        text = card.shortLabel(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechColors.TextPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$typeText • $subLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = FintechColors.TextSecondary
                    )
                }
            }
            Text(
                text = formatCurrency(summary.spentThisMonth),
                style = MaterialTheme.typography.labelLarge,
                color = FintechColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            color = if (limit != null && summary.spentThisMonth > limit) {
                FintechColors.Negative
            } else {
                FintechColors.VioletBright
            },
            trackColor = FintechColors.SurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
fun FintechBottomNavBar(
    selectedTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit
) {
    Surface(
        color = FintechColors.SurfaceNav,
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = FintechColors.BorderSubtle.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onTabSelected(tab) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) FintechColors.VioletPrimary.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = tab.label,
                                tint = if (selected) FintechColors.VioletBright else FintechColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) FintechColors.TextPrimary else FintechColors.TextMuted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
