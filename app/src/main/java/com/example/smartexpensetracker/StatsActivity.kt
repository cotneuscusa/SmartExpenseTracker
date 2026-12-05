package com.example.smartexpensetracker

import android.graphics.Color
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.smartexpensetracker.data.ExpenseDatabase
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StatsActivity : AppCompatActivity() {

    private lateinit var tvMonthlyTotal: TextView
    private lateinit var tvStatsEmpty: TextView
    private lateinit var pieChart: PieChart
    private lateinit var barChart: BarChart

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale.GERMANY)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)

        tvMonthlyTotal = findViewById(R.id.tvStatsMonthlyTotal)
        tvStatsEmpty = findViewById(R.id.tvStatsEmpty)
        pieChart = findViewById(R.id.pieChart)
        barChart = findViewById(R.id.barChart)

        lifecycleScope.launch {
            ExpenseDatabase.getDatabase(this@StatsActivity)
                .expenseDao()
                .getAllExpenses()
                .collectLatest { expenses ->
                    updateCharts(expenses)
                }
        }
    }

    private fun updateCharts(
        expenses: List<com.example.smartexpensetracker.data.Expense>
    ) {
        val now = Calendar.getInstance()
        val currentMonth = now.clone() as Calendar
        currentMonth.set(Calendar.DAY_OF_MONTH, 1)
        currentMonth.set(Calendar.HOUR_OF_DAY, 0)
        currentMonth.set(Calendar.MINUTE, 0)
        currentMonth.set(Calendar.SECOND, 0)
        currentMonth.set(Calendar.MILLISECOND, 0)

        val monthStart = currentMonth.timeInMillis

        val nextMonth = currentMonth.clone() as Calendar
        nextMonth.add(Calendar.MONTH, 1)
        val monthEnd = nextMonth.timeInMillis

        val thisMonthExpenses = expenses.filter {
            it.date >= monthStart && it.date < monthEnd
        }

        val monthlyTotal = thisMonthExpenses.sumOf { it.amount }
        tvMonthlyTotal.text = currencyFormat.format(monthlyTotal)

        if (expenses.isEmpty()) {
            tvStatsEmpty.visibility = TextView.VISIBLE
            pieChart.clear()
            barChart.clear()
            return
        }

        tvStatsEmpty.visibility =
            if (thisMonthExpenses.isEmpty()) TextView.VISIBLE else TextView.GONE

        updatePieChart(thisMonthExpenses)
        updateBarChart(expenses)
    }

    private fun updatePieChart(
        expenses: List<com.example.smartexpensetracker.data.Expense>
    ) {
        val categoryTotals = expenses
            .groupBy { it.category }
            .mapValues { (_, items) -> items.sumOf { it.amount } }

        val entries = categoryTotals.map { (category, total) ->
            PieEntry(total.toFloat(), category)
        }

        if (entries.isEmpty()) {
            pieChart.clear()
            return
        }

        val dataSet = PieDataSet(entries, "Categories").apply {
            colors = listOf(
                Color.rgb(22, 134, 90),
                Color.rgb(66, 133, 244),
                Color.rgb(255, 167, 38),
                Color.rgb(171, 71, 188),
                Color.rgb(239, 83, 80),
                Color.rgb(38, 166, 154),
                Color.rgb(120, 144, 156)
            )
            valueTextSize = 12f
            sliceSpace = 3f
        }

        pieChart.apply {
            data = PieData(dataSet)
            description.isEnabled = false
            centerText = "This month"
            setUsePercentValues(true)
            setEntryLabelColor(Color.DKGRAY)
            setEntryLabelTextSize(11f)
            legend.isEnabled = true
            animateY(600)
            invalidate()
        }
    }

    private fun updateBarChart(
        expenses: List<com.example.smartexpensetracker.data.Expense>
    ) {
        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()
        val monthFormat = SimpleDateFormat("MMM", Locale.ENGLISH)

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        calendar.add(Calendar.MONTH, -5)

        for (index in 0 until 6) {
            val start = calendar.timeInMillis
            val endCalendar = calendar.clone() as Calendar
            endCalendar.add(Calendar.MONTH, 1)
            val end = endCalendar.timeInMillis

            val total = expenses
                .filter { it.date >= start && it.date < end }
                .sumOf { it.amount }

            entries.add(BarEntry(index.toFloat(), total.toFloat()))
            labels.add(monthFormat.format(calendar.time))
            calendar.add(Calendar.MONTH, 1)
        }

        val dataSet = BarDataSet(entries, "Monthly spending (€)").apply {
            color = Color.rgb(22, 134, 90)
            valueTextSize = 10f
        }

        barChart.apply {
            data = BarData(dataSet).apply {
                barWidth = 0.5f
            }
            description.isEnabled = false
            legend.isEnabled = false
            axisRight.isEnabled = false
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.position =
                com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            xAxis.setDrawGridLines(false)
            axisLeft.axisMinimum = 0f
            setFitBars(true)
            animateY(600)
            invalidate()
        }
    }
}
