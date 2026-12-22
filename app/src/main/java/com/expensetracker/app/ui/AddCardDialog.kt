package com.expensetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expensetracker.app.data.CardEntity
import com.expensetracker.app.data.CardNetworks
import com.expensetracker.app.data.CardTypes
import com.expensetracker.app.ui.theme.FintechColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditCardDialog(
    initial: CardEntity? = null,
    onDismiss: () -> Unit,
    onSave: (CardEntity) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val isEditing = initial != null

    var bankName by remember(initial) { mutableStateOf(initial?.bankName ?: "") }
    var cardType by remember(initial) { mutableStateOf(initial?.cardType ?: CardTypes.DEBIT) }
    val isUpi = cardType == CardTypes.UPI
    var network by remember(initial) {
        mutableStateOf(
            initial?.network?.takeIf { it != "UPI" } ?: CardNetworks.all.first()
        )
    }
    var lastFour by remember(initial) { mutableStateOf(initial?.lastFour ?: "") }
    var holderName by remember(initial) { mutableStateOf(initial?.holderName ?: "") }
    var limitText by remember(initial) {
        mutableStateOf(
            initial?.monthlyLimit?.let { lim ->
                if (lim % 1.0 == 0.0) lim.toLong().toString() else lim.toString()
            } ?: ""
        )
    }
    var colorStyle by remember(initial) { mutableIntStateOf(initial?.colorStyle ?: 0) }
    var userPickedColor by remember(initial) { mutableStateOf(initial != null) }
    var statementDayText by remember(initial) {
        mutableStateOf(initial?.statementDay?.toString() ?: "")
    }
    var billDueDayText by remember(initial) {
        mutableStateOf(initial?.billDueDay?.toString() ?: "")
    }

    var bankError by remember { mutableStateOf<String?>(null) }
    var lastFourError by remember { mutableStateOf<String?>(null) }
    var limitError by remember { mutableStateOf<String?>(null) }
    var billingError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FintechColors.SurfaceCard,
        title = {
            Text(
                text = when {
                    isEditing && isUpi -> "Edit UPI / Bank Account"
                    isEditing -> "Edit Card"
                    isUpi -> "Add UPI / Bank Account"
                    else -> "Add Card / Account"
                },
                fontWeight = FontWeight.Bold,
                color = FintechColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = {
                        bankName = it
                        bankError = null
                        if (!userPickedColor && it.isNotBlank()) {
                            colorStyle = FintechColors.suggestedColorForBank(it)
                        }
                    },
                    label = { Text(if (isUpi) "App / Bank name" else "Bank name") },
                    placeholder = { Text(if (isUpi) "e.g. Google Pay, PhonePe, SBI" else "e.g. HDFC Bank") },
                    singleLine = true,
                    isError = bankError != null,
                    supportingText = bankError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = cardType == CardTypes.DEBIT,
                        onClick = { cardType = CardTypes.DEBIT; lastFourError = null },
                        label = { Text("Debit") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = cardType == CardTypes.CREDIT,
                        onClick = { cardType = CardTypes.CREDIT; lastFourError = null },
                        label = { Text("Credit") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = cardType == CardTypes.UPI,
                        onClick = { cardType = CardTypes.UPI; lastFourError = null },
                        label = { Text("UPI / Bank") },
                        modifier = Modifier.weight(1.2f)
                    )
                }

                if (!isUpi) {
                    Text(
                        text = "Network",
                        style = MaterialTheme.typography.labelLarge,
                        color = FintechColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CardNetworks.all.forEach { item ->
                            FilterChip(
                                selected = network == item,
                                onClick = { network = item },
                                label = { Text(item) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = lastFour,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            lastFour = input
                            lastFourError = null
                        }
                    },
                    label = { Text(if (isUpi) "Last 4 digits (optional)" else "Last 4 digits") },
                    placeholder = { Text("1234") },
                    singleLine = true,
                    isError = lastFourError != null,
                    supportingText = lastFourError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    label = { Text("Cardholder name (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { input ->
                        if (input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            limitText = input
                            limitError = null
                        }
                    },
                    label = { Text("Monthly spend limit ₹ (optional)") },
                    singleLine = true,
                    isError = limitError != null,
                    supportingText = limitError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (cardType == CardTypes.CREDIT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = statementDayText,
                            onValueChange = { input ->
                                if (input.length <= 2 && input.all { it.isDigit() }) {
                                    statementDayText = input
                                    billingError = null
                                }
                            },
                            label = { Text("Statement day") },
                            placeholder = { Text("1-31") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = billDueDayText,
                            onValueChange = { input ->
                                if (input.length <= 2 && input.all { it.isDigit() }) {
                                    billDueDayText = input
                                    billingError = null
                                }
                            },
                            label = { Text("Bill due day") },
                            placeholder = { Text("1-31") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    billingError?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = FintechColors.Negative
                        )
                    }
                }

                val selectedName = FintechColors.CardGradientNames.getOrElse(
                    colorStyle.mod(FintechColors.CardGradientNames.size)
                ) { "Custom" }
                Text(
                    text = "Card color • $selectedName",
                    style = MaterialTheme.typography.labelLarge,
                    color = FintechColors.TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FintechColors.CardGradients.forEachIndexed { index, colors ->
                        val selected = colorStyle == index
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(colors))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else FintechColors.BorderSubtle,
                                    shape = CircleShape
                                )
                                .clickable {
                                    colorStyle = index
                                    userPickedColor = true
                                }
                        )
                    }
                }

                if (isEditing && onDelete != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(onClick = { onDelete(initial.id) }) {
                        Text("Remove card", color = FintechColors.Negative)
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
                    val trimmedBank = bankName.trim()
                    val parsedLimit = if (limitText.isBlank()) null else limitText.toDoubleOrNull()
                    val parsedStatement = if (cardType == CardTypes.CREDIT && statementDayText.isNotBlank()) {
                        statementDayText.toIntOrNull()
                    } else null
                    val parsedDue = if (cardType == CardTypes.CREDIT && billDueDayText.isNotBlank()) {
                        billDueDayText.toIntOrNull()
                    } else null
                    var valid = true

                    if (trimmedBank.isEmpty()) {
                        bankError = if (isUpi) "Enter an app or bank name" else "Enter a bank name"
                        valid = false
                    }
                    if (!isUpi && lastFour.length != 4) {
                        lastFourError = "Enter exactly 4 digits"
                        valid = false
                    }
                    if (isUpi && lastFour.isNotEmpty() && lastFour.length != 4) {
                        lastFourError = "Leave blank or enter 4 digits"
                        valid = false
                    }
                    if (limitText.isNotBlank() && (parsedLimit == null || parsedLimit <= 0.0)) {
                        limitError = "Enter a valid positive limit"
                        valid = false
                    }
                    if (cardType == CardTypes.CREDIT &&
                        ((statementDayText.isNotBlank() && (parsedStatement == null || parsedStatement !in 1..31)) ||
                            (billDueDayText.isNotBlank() && (parsedDue == null || parsedDue !in 1..31)))
                    ) {
                        billingError = "Statement and bill due days must be between 1 and 31"
                        valid = false
                    }
                    if (!valid) return@Button

                    val resolvedNetwork = if (isUpi) "UPI" else network
                    val entity = if (initial != null) {
                        initial.copy(
                            bankName = trimmedBank,
                            cardType = cardType,
                            network = resolvedNetwork,
                            lastFour = lastFour,
                            holderName = holderName.trim(),
                            monthlyLimit = parsedLimit,
                            colorStyle = colorStyle,
                            statementDay = parsedStatement,
                            billDueDay = parsedDue
                        )
                    } else {
                        CardEntity(
                            bankName = trimmedBank,
                            cardType = cardType,
                            network = resolvedNetwork,
                            lastFour = lastFour,
                            holderName = holderName.trim(),
                            monthlyLimit = parsedLimit,
                            colorStyle = colorStyle,
                            statementDay = parsedStatement,
                            billDueDay = parsedDue
                        )
                    }
                    onSave(entity)
                }
            ) {
                Text(if (isEditing) "Update" else if (isUpi) "Add Account" else "Add Card")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FintechColors.TextSecondary)
            }
        }
    )
}
