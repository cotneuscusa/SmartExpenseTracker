
package com.example.smartexpensetracker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object BudgetAlertScheduler {

    private const val PERIODIC_WORK_NAME = "monthly_budget_alerts"
    private const val INITIAL_WORK_NAME = "initial_budget_check"

    fun schedule(context: Context) {
        val workManager = WorkManager.getInstance(context)

        // Check the budget shortly after the app starts.
        val initialRequest =
            OneTimeWorkRequestBuilder<BudgetAlertWorker>().build()

        workManager.enqueueUniqueWork(
            INITIAL_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            initialRequest
        )

        // Continue checking periodically.
        val periodicRequest =
            PeriodicWorkRequestBuilder<BudgetAlertWorker>(
                15,
                TimeUnit.MINUTES
            ).build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }
}
