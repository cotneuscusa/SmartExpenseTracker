
package com.example.smartexpensetracker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.smartexpensetracker.data.ExpenseDatabase
import kotlinx.coroutines.flow.first
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class BudgetAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val budget = BudgetManager.getBudget(applicationContext)

        if (budget <= 0) return Result.success()

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val monthStart = calendar.timeInMillis

        calendar.add(Calendar.MONTH, 1)
        val monthEnd = calendar.timeInMillis

        val spending = ExpenseDatabase.getDatabase(applicationContext)
            .expenseDao()
            .getMonthlyTotal(monthStart, monthEnd)
            .first() ?: 0.0

        val monthKey = SimpleMonthKey.current()

        val preferences = applicationContext.getSharedPreferences(
            "budget_alerts",
            Context.MODE_PRIVATE
        )

        val formatter = NumberFormat.getCurrencyInstance(Locale.GERMANY)

        if (spending >= budget) {
            val key = "full_$monthKey"

            if (!preferences.getBoolean(key, false)) {
                val sent = showNotification(
                    802,
                    "Monthly budget reached!",
                    "You've spent ${formatter.format(spending)} of your ${formatter.format(budget)} budget."
                )

                if (sent) {
                    preferences.edit().putBoolean(key, true).apply()
                }
            }
        } else if (spending >= budget * 0.8) {
            val key = "warning_$monthKey"

            if (!preferences.getBoolean(key, false)) {
                val sent = showNotification(
                    801,
                    "Budget warning",
                    "You've used at least 80% of your monthly budget."
                )

                if (sent) {
                    preferences.edit().putBoolean(key, true).apply()
                }
            }
        }

        return Result.success()
    }

    private fun showNotification(
        id: Int,
        title: String,
        message: String
    ): Boolean {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            return false
        }

        val channelId = "budget_alerts"

        val manager = applicationContext.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Budget Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val notification = NotificationCompat.Builder(
            applicationContext,
            channelId
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(id, notification)

        return true
    }
}

private object SimpleMonthKey {
    fun current(): String {
        val calendar = Calendar.getInstance()
        return "${calendar.get(Calendar.YEAR)}_${calendar.get(Calendar.MONTH)}"
    }
}
