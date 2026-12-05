
package com.example.smartexpensetracker

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.smartexpensetracker.data.Expense
import com.example.smartexpensetracker.data.ExpenseDatabase
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddExpenseActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etAmount: EditText
    private lateinit var spinnerCategory: Spinner
    private lateinit var spinnerPayment: Spinner
    private lateinit var btnSelectDate: Button
    private lateinit var btnSave: Button

    private var selectedDate = System.currentTimeMillis()
    private var editingExpenseId: Int? = null

    private val categories = listOf(
        "Food", "Travel", "Bills", "Shopping",
        "Entertainment", "Health", "Other"
    )

    private val paymentMethods = listOf(
        "Cash", "Card", "Bank Transfer", "Other"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_expense)

        etTitle = findViewById(R.id.etTitle)
        etAmount = findViewById(R.id.etAmount)
        spinnerCategory = findViewById(R.id.spinnerCategory)
        spinnerPayment = findViewById(R.id.spinnerPayment)
        btnSelectDate = findViewById(R.id.btnSelectDate)
        btnSave = findViewById(R.id.btnSaveExpense)

        spinnerCategory.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        spinnerPayment.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            paymentMethods
        )

        editingExpenseId = intent.getIntExtra("expense_id", -1)
            .takeIf { it != -1 }

        if (editingExpenseId != null) {
            btnSave.text = "Update Expense"
            loadExpense(editingExpenseId!!)
        } else {
            updateDateButton()
        }

        btnSelectDate.setOnClickListener {
            showDatePicker()
        }

        btnSave.setOnClickListener {
            saveExpense()
        }
    }

    private fun loadExpense(id: Int) {
        lifecycleScope.launch {
            val expense = ExpenseDatabase.getDatabase(this@AddExpenseActivity)
                .expenseDao()
                .getExpenseById(id)

            if (expense == null) {
                Toast.makeText(
                    this@AddExpenseActivity,
                    "Expense could not be found",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }

            etTitle.setText(expense.title)
            etAmount.setText(expense.amount.toString())
            selectedDate = expense.date

            val categoryIndex = categories.indexOf(expense.category)
            if (categoryIndex >= 0) {
                spinnerCategory.setSelection(categoryIndex)
            }

            val paymentIndex = paymentMethods.indexOf(expense.paymentMethod)
            if (paymentIndex >= 0) {
                spinnerPayment.setSelection(paymentIndex)
            }

            updateDateButton()
        }
    }

    private fun updateDateButton() {
        btnSelectDate.text = SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        ).format(Date(selectedDate))
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = selectedDate
        }

        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selected = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                selectedDate = selected.timeInMillis
                updateDateButton()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun saveExpense() {
        val title = etTitle.text.toString().trim()

        val amount = etAmount.text.toString()
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()

        if (title.isBlank()) {
            etTitle.error = "Enter an expense name"
            return
        }

        if (amount == null || !amount.isFinite() || amount <= 0) {
            etAmount.error = "Enter a valid amount"
            return
        }

        btnSave.isEnabled = false

        lifecycleScope.launch {
            try {
                val database = ExpenseDatabase.getDatabase(this@AddExpenseActivity)
                val dao = database.expenseDao()

                if (editingExpenseId != null) {
                    val existingExpense = dao.getExpenseById(editingExpenseId!!)

                    if (existingExpense == null) {
                        Toast.makeText(
                            this@AddExpenseActivity,
                            "Expense no longer exists",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                        return@launch
                    }

                    val updatedExpense = existingExpense.copy(
                        title = title,
                        amount = amount,
                        category = spinnerCategory.selectedItem.toString(),
                        date = selectedDate,
                        paymentMethod = spinnerPayment.selectedItem.toString()
                    )

                    dao.updateExpense(updatedExpense)

                } else {
                    val newExpense = Expense(
                        title = title,
                        amount = amount,
                        category = spinnerCategory.selectedItem.toString(),
                        date = selectedDate,
                        paymentMethod = spinnerPayment.selectedItem.toString()
                    )

                    dao.insertExpense(newExpense)
                }

                val request =
                    OneTimeWorkRequestBuilder<BudgetAlertWorker>().build()

                WorkManager.getInstance(this@AddExpenseActivity)
                    .enqueue(request)

                Toast.makeText(
                    this@AddExpenseActivity,
                    if (editingExpenseId != null) {
                        "Expense updated successfully!"
                    } else {
                        "Expense saved successfully!"
                    },
                    Toast.LENGTH_SHORT
                ).show()

                finish()

            } catch (exception: Exception) {
                btnSave.isEnabled = true

                Toast.makeText(
                    this@AddExpenseActivity,
                    "Could not save expense: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
