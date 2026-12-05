
package com.example.smartexpensetracker

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartexpensetracker.data.Expense
import com.example.smartexpensetracker.data.ExpenseDatabase
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseHistoryActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout

    private val formatter =
        NumberFormat.getCurrencyInstance(Locale.GERMANY)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(245, 247, 246))
            setPadding(20, 24, 20, 16)
        }

        val heading = TextView(this).apply {
            text = "Expense History"
            textSize = 26f
            setTextColor(Color.rgb(23, 77, 56))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 20)
        }

        val description = TextView(this).apply {
            text = "Your saved transactions"
            textSize = 14f
            setTextColor(Color.GRAY)
            setPadding(0, 0, 0, 16)
        }

        val scrollView = ScrollView(this)

        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scrollView.addView(container)

        root.addView(heading)
        root.addView(description)
        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)

        observeExpenses()
    }

    private fun observeExpenses() {
        lifecycleScope.launch {
            ExpenseDatabase.getDatabase(this@ExpenseHistoryActivity)
                .expenseDao()
                .getAllExpenses()
                .collectLatest { expenses ->
                    displayExpenses(expenses)
                }
        }
    }

    private fun displayExpenses(expenses: List<Expense>) {
        container.removeAllViews()

        if (expenses.isEmpty()) {
            val empty = TextView(this).apply {
                text = "No expenses yet.\nAdd an expense to see it here."
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(Color.GRAY)
                setPadding(20, 60, 20, 60)
            }

            container.addView(empty)
            return
        }

        expenses.forEach { expense ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(18, 16, 18, 16)
                isClickable = true
                isFocusable = true
                elevation = 2f
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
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
                textSize = 17f
                setTextColor(Color.rgb(23, 43, 35))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val category = TextView(this).apply {
                text = "${expense.category} • ${expense.paymentMethod}"
                textSize = 13f
                setTextColor(Color.GRAY)
                setPadding(0, 5, 0, 0)
            }

            val date = TextView(this).apply {
                text = SimpleDateFormat(
                    "dd MMM yyyy",
                    Locale.getDefault()
                ).format(Date(expense.date))
                textSize = 12f
                setTextColor(Color.GRAY)
                setPadding(0, 5, 0, 0)
            }

            val amount = TextView(this).apply {
                text = formatter.format(expense.amount)
                textSize = 17f
                setTextColor(Color.rgb(22, 134, 90))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            details.addView(title)
            details.addView(category)
            details.addView(date)

            topRow.addView(details)
            topRow.addView(amount)

            card.addView(topRow)

            card.setOnClickListener {
                showExpenseOptions(expense)
            }

            container.addView(
                card,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 12
                }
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
                        val intent = android.content.Intent(
                            this,
                            AddExpenseActivity::class.java
                        )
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
                        ExpenseDatabase.getDatabase(this@ExpenseHistoryActivity)
                            .expenseDao()
                            .deleteExpense(expense)

                        Toast.makeText(
                            this@ExpenseHistoryActivity,
                            "Expense deleted",
                            Toast.LENGTH_SHORT
                        ).show()

                    } catch (exception: Exception) {
                        Toast.makeText(
                            this@ExpenseHistoryActivity,
                            "Could not delete expense",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .show()
    }
}
