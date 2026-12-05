package com.example.smartexpensetracker.data

import kotlinx.coroutines.flow.Flow

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
) {

    fun getAllExpenses(): Flow<List<Expense>> {
        return expenseDao.getAllExpenses()
    }

    suspend fun insertExpense(expense: Expense) {
        expenseDao.insertExpense(expense)
    }

    suspend fun updateExpense(expense: Expense) {
        expenseDao.updateExpense(expense)
    }

    suspend fun deleteExpense(expense: Expense) {
        expenseDao.deleteExpense(expense)
    }

    suspend fun getExpenseById(id: Int): Expense? {
        return expenseDao.getExpenseById(id)
    }

    fun getMonthlyTotal(
        startDate: Long,
        endDate: Long,
    ): Flow<Double?> {
        return expenseDao.getMonthlyTotal(startDate, endDate)
    }

    fun getCategoryTotals(
        startDate: Long,
        endDate: Long,
    ): Flow<List<CategoryTotal>> {
        return expenseDao.getCategoryTotals(startDate, endDate)
    }
}
