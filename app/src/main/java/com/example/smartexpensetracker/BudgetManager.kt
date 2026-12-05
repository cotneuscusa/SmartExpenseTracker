package com.example.smartexpensetracker

import android.content.Context

object BudgetManager {

    private const val PREFS_NAME = "expense_tracker_settings"
    private const val BUDGET_KEY = "monthly_budget"

    fun getBudget(context: Context): Double {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        return preferences.getFloat(BUDGET_KEY, 1000f).toDouble()
    }

    fun saveBudget(context: Context, amount: Double) {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        preferences.edit()
            .putFloat(BUDGET_KEY, amount.toFloat())
            .apply()
    }
}
