package com.expensetracker.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

data class AppOption(
    val packageName: String,
    val label: String,
    val isSuggested: Boolean = false
)

/**
 * Local-only opt-in allowlist controlling which apps TransactionNotificationListener
 * is permitted to inspect. By default, no app is allowed until the user enables it.
 */
object NotificationAllowlist {
    private const val PREFS_NAME = "notification_allowlist_prefs"
    private const val KEY_ALLOWED_PACKAGES = "allowed_packages"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAllowedPackages(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_ALLOWED_PACKAGES, emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun isAllowed(context: Context, packageName: String): Boolean {
        return packageName in getAllowedPackages(context)
    }

    fun setAllowedPackages(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_ALLOWED_PACKAGES, packages).apply()
    }

    /**
     * Lists user-installed, updated-system, and finance/UPI/SMS launchable apps
     * using minimal `<queries>` visibility (no QUERY_ALL_PACKAGES needed).
     *
     * Important: Pass flag `0` (NOT MATCH_DEFAULT_ONLY) because CATEGORY_LAUNCHER
     * activities rarely declare CATEGORY_DEFAULT.
     */
    fun getSelectableApps(context: Context): List<AppOption> {
        val pm = context.packageManager
        val ownPkg = context.packageName
        val currentlyAllowed = getAllowedPackages(context)

        val candidates = mutableMapOf<String, AppOption>()

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val launchable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        for (resolve in launchable) {
            val appInfo = resolve.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName ?: continue
            if (pkg == ownPkg) continue

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val label = resolve.loadLabel(pm).toString()
            val suggested = looksLikeFinanceOrSms(pkg, label)

            if (!isSystem || isUpdatedSystem || suggested || pkg in currentlyAllowed) {
                val existing = candidates[pkg]
                if (existing == null) {
                    candidates[pkg] = AppOption(
                        packageName = pkg,
                        label = label,
                        isSuggested = suggested
                    )
                }
            }
        }

        // Ensure already-allowed packages remain visible even if not currently launchable.
        for (pkg in currentlyAllowed) {
            if (pkg !in candidates && pkg != ownPkg) {
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
                candidates[pkg] = AppOption(
                    packageName = pkg,
                    label = label,
                    isSuggested = true
                )
            }
        }

        return candidates.values.sortedWith(
            compareByDescending<AppOption> { it.packageName in currentlyAllowed }
                .thenByDescending { it.isSuggested }
                .thenBy { it.label.lowercase() }
        )
    }

    private fun looksLikeFinanceOrSms(pkg: String, label: String): Boolean {
        val text = "$pkg $label".lowercase()
        return listOf(
            "paisa", "gpay", "google pay", "phonepe", "paytm", "bhim", "cred",
            "upi", "bank", "pay", "wallet", "hdfc", "icici", "sbi", "axis",
            "kotak", "bob", "pnb", "canara", "indusind", "idfc", "yesbank",
            "sms", "messages", "messaging", "mms"
        ).any { text.contains(it) }
    }
}
