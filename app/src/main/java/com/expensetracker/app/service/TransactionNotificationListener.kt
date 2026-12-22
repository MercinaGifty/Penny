package com.expensetracker.app.service

import android.app.Notification
import android.content.pm.ApplicationInfo
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.expensetracker.app.data.AppDatabase
import com.expensetracker.app.data.NotificationAllowlist
import com.expensetracker.app.data.NotificationParser
import com.expensetracker.app.data.TransactionCategories
import com.expensetracker.app.data.TransactionEntity
import com.expensetracker.app.data.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Privacy-hardened listener that:
 * 1. Only inspects packages explicitly approved in NotificationAllowlist.
 * 2. Drops notifications containing OTP/PIN/CVV/password indicators.
 * 3. Does NOT persist raw notification messages in Room.
 * 4. Skips near-identical duplicates posted within a 2-minute window.
 */
class TransactionNotificationListener : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val pkg = statusBarNotification.packageName ?: return

        // Ignore our own notifications and any app not explicitly allowed by the user.
        if (pkg == applicationContext.packageName) return
        if (!NotificationAllowlist.isAllowed(applicationContext, pkg)) return

        val notification = statusBarNotification.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val body = bigText.ifBlank { text }

        val parsed = NotificationParser.parse(
            title = title,
            body = body,
            fallbackSource = pkg.substringAfterLast('.')
        ) ?: return

        // Infer category transiently in memory, then discard raw notification text.
        val guessedCategory = TransactionCategories.guess(
            merchant = parsed.merchant,
            rawText = "$title $body",
            type = parsed.type
        )

        val timestamp = statusBarNotification.postTime
        val entity = TransactionEntity(
            amount = parsed.amount,
            type = parsed.type,
            merchant = parsed.merchant,
            sourceApp = pkg,
            rawText = "", // Never persist raw notification text
            timestampMillis = timestamp,
            category = guessedCategory
        )

        serviceScope.launch {
            runCatching {
                val db = AppDatabase.getInstance(applicationContext)
                val dao = db.transactionDao()
                val duplicateCount = dao.countRecentDuplicate(
                    sourceApp = pkg,
                    type = parsed.type,
                    amount = parsed.amount,
                    merchant = parsed.merchant,
                    windowStart = timestamp - DUPLICATE_WINDOW_MS,
                    windowEnd = timestamp + DUPLICATE_WINDOW_MS
                )
                if (duplicateCount == 0) {
                    val matchedCardId = if (parsed.cardLastFour != null) {
                        val candidates = db.cardDao().findByLastFour(parsed.cardLastFour)
                        // Prefer matching card type if both Debit/Credit share last 4 digits.
                        val isCreditAlert = parsed.type == TransactionType.CREDIT
                        candidates.firstOrNull {
                            (it.cardType == TransactionType.CREDIT) == isCreditAlert
                        }?.id ?: candidates.firstOrNull()?.id
                    } else {
                        // Fallback: auto-link UPI alerts (e.g. Google Pay, PhonePe, Paytm)
                        // to a matching registered UPI/Bank account.
                        val pkgLower = pkg.lowercase()
                        val upiAccounts = db.cardDao().findUpiAccounts()
                        upiAccounts.firstOrNull { acct ->
                            val name = acct.bankName.lowercase()
                            when {
                                pkgLower.contains("paisa") || pkgLower.contains("gpay") ->
                                    name.contains("gpay") || name.contains("google pay") || name.contains("googlepay")
                                pkgLower.contains("phonepe") ->
                                    name.contains("phonepe") || name.contains("phone pe")
                                pkgLower.contains("paytm") ->
                                    name.contains("paytm")
                                pkgLower.contains("bhim") ->
                                    name.contains("bhim")
                                pkgLower.contains("cred") ->
                                    name.contains("cred")
                                else -> false
                            }
                        }?.id
                    }
                    dao.insert(entity.copy(cardId = matchedCardId))
                }
            }.onFailure {
                val isDebuggable =
                    (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
                if (isDebuggable) {
                    Log.e(TAG, "Failed to save transaction from notification")
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "TxNotifListener"
        private const val DUPLICATE_WINDOW_MS = 2 * 60 * 1000L
    }
}
