package com.example.smartexpensetracker

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartexpensetracker.data.ExpenseDatabase
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class BudgetActivity : AppCompatActivity() {

    private lateinit var etBudget: EditText
    private lateinit var tvCurrentSpending: TextView
    private lateinit var tvRemaining: TextView

    private val formatter =
        NumberFormat.getCurrencyInstance(Locale.GERMANY)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget)

        etBudget = findViewById(R.id.etBudget)
        tvCurrentSpending = findViewById(R.id.tvCurrentSpending)
        tvRemaining = findViewById(R.id.tvRemaining)

        etBudget.setText(BudgetManager.getBudget(this).toString())

        findViewById<Button>(R.id.btnSaveBudget).setOnClickListener {
            saveBudget()
        }

        observeSpending()
    }

    private fun observeSpending() {
        lifecycleScope.launch {
            ExpenseDatabase.getDatabase(this@BudgetActivity)
                .expenseDao()
                .getAllExpenses()
                .collectLatest { expenses ->

                    val calendar = Calendar.getInstance()
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)

                    val start = calendar.timeInMillis
                    calendar.add(Calendar.MONTH, 1)
                    val end = calendar.timeInMillis

                    val spending = expenses
                        .filter { it.date >= start && it.date < end }
                        .sumOf { it.amount }

                    val budget = BudgetManager.getBudget(this@BudgetActivity)

                    tvCurrentSpending.text =
                        "Spent this month: ${formatter.format(spending)}"

                    val remaining = budget - spending

                    tvRemaining.text = if (remaining >= 0) {
                        "${formatter.format(remaining)} remaining"
                    } else {
                        "${formatter.format(-remaining)} over budget"
                    }
                }
        }
    }

    private fun saveBudget() {
        val amount = etBudget.text.toString()
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()

        if (amount == null || !amount.isFinite() || amount <= 0) {
            etBudget.error = "Enter a valid budget"
            return
        }

        BudgetManager.saveBudget(this, amount)

        Toast.makeText(
            this,
            "Monthly budget saved!",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }
}
