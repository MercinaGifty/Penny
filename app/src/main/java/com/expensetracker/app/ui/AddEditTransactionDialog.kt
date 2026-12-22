package com.expensetracker.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expensetracker.app.data.CardEntity
import com.expensetracker.app.data.TransactionCategories
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType
import com.expensetracker.app.data.shortLabel
import com.expensetracker.app.ui.theme.FintechColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionDialog(
    initial: TransactionEntity?,
    cards: List<CardEntity>,
    defaultCardId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val isEditing = initial != null

    var type by remember(initial) { mutableStateOf(initial?.type ?: TransactionType.DEBIT) }
    var amountText by remember(initial) {
        mutableStateOf(
            initial?.amount?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            } ?: ""
        )
    }
    var merchant by remember(initial) { mutableStateOf(initial?.merchant ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Food") }
    var note by remember(initial) { mutableStateOf(initial?.note ?: "") }
    var selectedCardId by remember(initial, defaultCardId) {
        mutableStateOf(initial?.cardId ?: defaultCardId)
    }
    var selectedTimestampMillis by remember(initial) {
        mutableStateOf(initial?.timestampMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var merchantError by remember { mutableStateOf<String?>(null) }

    val availableCategories = TransactionCategories.forType(type)

    // Keep selected category valid when switching between Debit and Credit.
    if (category !in availableCategories) {
        category = availableCategories.first()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FintechColors.SurfaceCard,
        title = {
            Text(
                text = if (isEditing) "Edit Transaction" else "Add Transaction",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = type == TransactionType.DEBIT,
                        onClick = { type = TransactionType.DEBIT },
                        label = { Text("Debit (Spent)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == TransactionType.CREDIT,
                        onClick = { type = TransactionType.CREDIT },
                        label = { Text("Credit (Received)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        // Allow digits and at most one decimal point.
                        if (input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            amountText = input
                            amountError = null
                        }
                    },
                    label = { Text("Amount (₹)") },
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = merchant,
                    onValueChange = {
                        merchant = it
                        merchantError = null
                    },
                    label = { Text("Merchant / Title") },
                    singleLine = true,
                    isError = merchantError != null,
                    supportingText = merchantError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                val dateLabel = remember(selectedTimestampMillis) {
                    SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                        .format(Date(selectedTimestampMillis))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Date: $dateLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FintechColors.TextPrimary
                    )
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text("Change Date", color = FintechColors.VioletBright)
                    }
                }

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = FintechColors.TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableCategories.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) }
                        )
                    }
                }

                if (cards.isNotEmpty()) {
                    Text(
                        text = "Card (optional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = FintechColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedCardId == null,
                            onClick = { selectedCardId = null },
                            label = { Text("None") }
                        )
                        cards.forEach { card ->
                            FilterChip(
                                selected = selectedCardId == card.id,
                                onClick = { selectedCardId = card.id },
                                label = { Text(card.shortLabel()) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isEditing && onDelete != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(onClick = { onDelete(initial.id) }) {
                        Text(
                            text = "Delete transaction",
                            color = FintechColors.Negative
                        )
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
                    val amount = amountText.toDoubleOrNull()
                    val trimmedMerchant = merchant.trim()
                    var valid = true

                    if (amount == null || amount <= 0.0) {
                        amountError = "Enter an amount greater than 0"
                        valid = false
                    }
                    if (trimmedMerchant.isEmpty()) {
                        merchantError = "Enter a merchant or title"
                        valid = false
                    }

                    if (!valid || amount == null) return@Button

                    val entity = if (initial != null) {
                        initial.copy(
                            amount = amount,
                            type = type,
                            merchant = trimmedMerchant,
                            category = category,
                            note = note.trim(),
                            cardId = selectedCardId,
                            timestampMillis = selectedTimestampMillis
                        )
                    } else {
                        TransactionEntity(
                            amount = amount,
                            type = type,
                            merchant = trimmedMerchant,
                            sourceApp = "manual",
                            rawText = note.trim().ifEmpty { "Manual entry" },
                            category = category,
                            note = note.trim(),
                            cardId = selectedCardId,
                            timestampMillis = selectedTimestampMillis
                        )
                    }
                    onSave(entity)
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

    if (showDatePicker) {
        val localCal = remember(selectedTimestampMillis) {
            Calendar.getInstance().apply { timeInMillis = selectedTimestampMillis }
        }
        val initialUtcMillis = remember(selectedTimestampMillis) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCal.get(Calendar.YEAR),
                    localCal.get(Calendar.MONTH),
                    localCal.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = pickerState.selectedDateMillis
                        if (pickedUtc != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = pickedUtc
                            }
                            val merged = Calendar.getInstance().apply {
                                timeInMillis = selectedTimestampMillis
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            }
                            selectedTimestampMillis = merged.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = FintechColors.VioletBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = FintechColors.TextSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
