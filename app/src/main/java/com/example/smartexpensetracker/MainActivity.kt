
package com.example.smartexpensetracker

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartexpensetracker.data.Expense
import com.example.smartexpensetracker.data.ExpenseDatabase
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var database: ExpenseDatabase

    private val euroFormatter: NumberFormat =
        NumberFormat.getCurrencyInstance(Locale.GERMANY).apply {
            currency = Currency.getInstance("EUR")
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        requestNotificationPermission()

        database = ExpenseDatabase.getDatabase(this)
        BudgetAlertScheduler.schedule(this)

        findViewById<TextView>(R.id.tvMonth).text =
            SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(Date())

        findViewById<View>(R.id.btnAddExpense).setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        findViewById<View>(R.id.btnScanReceipt).setOnClickListener {
            startActivity(Intent(this, ReceiptScannerActivity::class.java))
        }

        findViewById<View>(R.id.navHome).setOnClickListener {
            // Already on the home screen.
        }

        findViewById<View>(R.id.navExpenses).setOnClickListener {
            startActivity(Intent(this, ExpenseHistoryActivity::class.java))
        }

        findViewById<View>(R.id.navStats).setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
        }

        findViewById<View>(R.id.navBudget).setOnClickListener {
            startActivity(Intent(this, BudgetActivity::class.java))
        }

        observeExpenses()
    }

    private fun requestNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    private fun observeExpenses() {
        lifecycleScope.launch {
            database.expenseDao().getAllExpenses().collectLatest { expenses ->
                updateDashboard(expenses)
            }
        }
    }

    private fun updateDashboard(expenses: List<Expense>) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val monthStart = calendar.timeInMillis
        calendar.add(Calendar.MONTH, 1)
        val nextMonthStart = calendar.timeInMillis

        val monthlyExpenses = expenses.filter {
            it.date >= monthStart && it.date < nextMonthStart
        }

        val total = monthlyExpenses.sumOf { it.amount }
        val budget = BudgetManager.getBudget(this)
        val remaining = budget - total

        findViewById<TextView>(R.id.tvMonthlyTotal).text =
            euroFormatter.format(total)

        findViewById<TextView>(R.id.tvBudget).text =
            euroFormatter.format(budget)

        findViewById<TextView>(R.id.tvBudgetRemaining).text =
            if (remaining >= 0) {
                "${euroFormatter.format(remaining)} remaining"
            } else {
                "${euroFormatter.format(-remaining)} over budget"
            }

        findViewById<android.widget.ProgressBar>(R.id.budgetProgress).progress =
            if (budget > 0) {
                ((total / budget) * 100).toInt().coerceIn(0, 100)
            } else {
                0
            }

        displayTransactions(monthlyExpenses)
    }

    private fun displayTransactions(expenses: List<Expense>) {
        val container = findViewById<LinearLayout>(R.id.transactionsContainer)
        container.removeAllViews()

        if (expenses.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = "No expenses yet.\nAdd your first expense!"
                gravity = Gravity.CENTER
                setPadding(20, 40, 20, 40)
                textSize = 14f
                setTextColor(android.graphics.Color.GRAY)
            }

            container.addView(emptyText)
            return
        }

        expenses.take(5).forEach { expense ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(12, 16, 12, 16)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    showExpenseOptions(expense)
                }
            }

            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val title = TextView(this).apply {
                text = expense.title
                textSize = 15f
                setTextColor(android.graphics.Color.rgb(23, 43, 35))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val category = TextView(this).apply {
                text = expense.category
                textSize = 12f
                setTextColor(android.graphics.Color.GRAY)
            }

            val amount = TextView(this).apply {
                text = euroFormatter.format(expense.amount)
                textSize = 15f
                setTextColor(android.graphics.Color.rgb(22, 134, 90))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            details.addView(title)
            details.addView(category)
            row.addView(details)
            row.addView(amount)
            container.addView(row)

            val divider = View(this).apply {
                setBackgroundColor(android.graphics.Color.rgb(230, 237, 232))
            }

            container.addView(
                divider,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1
                )
            )
        }
    }

    private fun showExpenseOptions(expense: Expense) {
        val options = arrayOf("Edit expense", "Delete expense")

        AlertDialog.Builder(this)
            .setTitle(expense.title)
            .setItems(options) { _, position ->
                when (position) {
                    0 -> {
                        val intent = Intent(this, AddExpenseActivity::class.java)
                        intent.putExtra("expense_id", expense.id)
                        startActivity(intent)
                    }

                    1 -> confirmDelete(expense)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(expense: Expense) {
        AlertDialog.Builder(this)
            .setTitle("Delete expense?")
            .setMessage("Are you sure you want to delete '${expense.title}'?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        database.expenseDao().deleteExpense(expense)

                        Toast.makeText(
                            this@MainActivity,
                            "Expense deleted",
                            Toast.LENGTH_SHORT
                        ).show()

                    } catch (exception: Exception) {
                        Toast.makeText(
                            this@MainActivity,
                            "Could not delete expense",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .show()
    }
}
