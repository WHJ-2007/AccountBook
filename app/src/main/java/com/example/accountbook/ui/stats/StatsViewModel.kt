package com.example.accountbook.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.accountbook.AccountBookApp
import com.example.accountbook.data.db.dao.CategorySummary
import com.example.accountbook.data.db.entity.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as AccountBookApp).repository

    private val calendar = Calendar.getInstance()
    private val _currentYear = MutableStateFlow(calendar.get(Calendar.YEAR))
    private val _currentMonth = MutableStateFlow(calendar.get(Calendar.MONTH))

    val currentYear: StateFlow<Int> = _currentYear.asStateFlow()
    val currentMonth: StateFlow<Int> = _currentMonth.asStateFlow()

    val headerText: StateFlow<String> = combine(_currentYear, _currentMonth) { year, month ->
        String.format("%d年%d月", year, month + 1)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _monthlyIncome = MutableStateFlow(0.0)
    val monthlyIncome: StateFlow<Double> = _monthlyIncome.asStateFlow()

    private val _monthlyExpense = MutableStateFlow(0.0)
    val monthlyExpense: StateFlow<Double> = _monthlyExpense.asStateFlow()

    val monthlyBalance: StateFlow<Double> = combine(_monthlyIncome, _monthlyExpense) { i, e ->
        i - e
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val _expenseBreakdown = MutableStateFlow<List<CategoryBreakdown>>(emptyList())
    val expenseBreakdown: StateFlow<List<CategoryBreakdown>> = _expenseBreakdown.asStateFlow()

    private val _incomeBreakdown = MutableStateFlow<List<CategoryBreakdown>>(emptyList())
    val incomeBreakdown: StateFlow<List<CategoryBreakdown>> = _incomeBreakdown.asStateFlow()

    // Monthly trend data (last 6 months)
    private val _monthlyTrend = MutableStateFlow<List<MonthlyTrend>>(emptyList())
    val monthlyTrend: StateFlow<List<MonthlyTrend>> = _monthlyTrend.asStateFlow()

    // Account breakdown for current month
    private val _accountBreakdown = MutableStateFlow<List<CategoryBreakdown>>(emptyList())
    val accountBreakdown: StateFlow<List<CategoryBreakdown>> = _accountBreakdown.asStateFlow()

    // Daily trend for current month
    private val _dailyTrend = MutableStateFlow<List<DailyTrend>>(emptyList())
    val dailyTrend: StateFlow<List<DailyTrend>> = _dailyTrend.asStateFlow()

    init {
        loadMonthData()
        loadTrendData()
    }

    fun previousMonth() {
        if (_currentMonth.value == 0) {
            _currentMonth.value = 11
            _currentYear.value -= 1
        } else {
            _currentMonth.value -= 1
        }
        loadMonthData()
        loadTrendData()
    }

    fun nextMonth() {
        if (_currentMonth.value == 11) {
            _currentMonth.value = 0
            _currentYear.value += 1
        } else {
            _currentMonth.value += 1
        }
        loadMonthData()
        loadTrendData()
    }

    private fun loadMonthData() {
        val (startOfMonth, startOfNextMonth) = getMonthRange()

        viewModelScope.launch {
            repository.getMonthlyIncome(startOfMonth, startOfNextMonth).collect { income ->
                _monthlyIncome.value = income
            }
        }
        viewModelScope.launch {
            repository.getMonthlyExpense(startOfMonth, startOfNextMonth).collect { expense ->
                _monthlyExpense.value = expense
            }
        }
        viewModelScope.launch {
            repository.getCategorySummary("expense", startOfMonth, startOfNextMonth).collect { list ->
                val total = list.sumOf { it.total }
                _expenseBreakdown.value = list.map {
                    CategoryBreakdown(
                        category = it.category,
                        total = it.total,
                        percentage = if (total > 0) (it.total / total * 100).toFloat() else 0f
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.getCategorySummary("income", startOfMonth, startOfNextMonth).collect { list ->
                val total = list.sumOf { it.total }
                _incomeBreakdown.value = list.map {
                    CategoryBreakdown(
                        category = it.category,
                        total = it.total,
                        percentage = if (total > 0) (it.total / total * 100).toFloat() else 0f
                    )
                }
            }
        }
        // Account breakdown (combine income & expense per account)
        viewModelScope.launch {
            repository.getAccountSummary("income", startOfMonth, startOfNextMonth).collect { incomeAccounts ->
                repository.getAccountSummary("expense", startOfMonth, startOfNextMonth).collect { expenseAccounts ->
                    val incomeMap = incomeAccounts.associate { it.category to it.total }
                    val expenseMap = expenseAccounts.associate { it.category to it.total }
                    val allAccounts = (incomeMap.keys + expenseMap.keys).toSet()
                    val maxTotal = maxOf(
                        allAccounts.maxOfOrNull { kotlin.math.abs((incomeMap[it] ?: 0.0) - (expenseMap[it] ?: 0.0)) } ?: 1.0,
                        1.0
                    )
                    _accountBreakdown.value = allAccounts.map { account ->
                        val net = (incomeMap[account] ?: 0.0) - (expenseMap[account] ?: 0.0)
                        CategoryBreakdown(
                            category = account,
                            total = net,
                            percentage = (kotlin.math.abs(net) / maxTotal * 100).toFloat().coerceAtLeast(0f)
                        )
                    }.sortedByDescending { kotlin.math.abs(it.total) }
                }
            }
        }
        // Daily trend
        viewModelScope.launch {
            repository.getTransactionsByMonth(startOfMonth, startOfNextMonth).collect { txns ->
                val dailyMap = txns.groupBy { t ->
                    val c = Calendar.getInstance().apply { timeInMillis = t.date }
                    c.get(Calendar.DAY_OF_MONTH)
                }
                val daysInMonth = Calendar.getInstance().apply {
                    set(_currentYear.value, _currentMonth.value, 1)
                }.getActualMaximum(Calendar.DAY_OF_MONTH)

                _dailyTrend.value = (1..daysInMonth).map { day ->
                    val dayTxns = dailyMap[day] ?: emptyList()
                    val income = dayTxns.filter { it.type == "income" }.sumOf { it.amount }
                    val expense = dayTxns.filter { it.type == "expense" }.sumOf { it.amount }
                    DailyTrend(day = day, income = income, expense = expense)
                }
            }
        }
    }

    private fun loadTrendData() {
        viewModelScope.launch {
            val months = 6
            val cal = Calendar.getInstance()
            cal.set(_currentYear.value, _currentMonth.value, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MONTH, -(months - 1))
            val startDate = cal.timeInMillis

            val allTransactions = repository.getTransactionsSince(startDate)

            // Group by year-month and type
            val grouped = allTransactions.groupBy { t ->
                val c = Calendar.getInstance().apply { timeInMillis = t.date }
                c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
            }

            val cal2 = Calendar.getInstance()
            cal2.set(_currentYear.value, _currentMonth.value, 1, 0, 0, 0)
            cal2.set(Calendar.MILLISECOND, 0)
            cal2.add(Calendar.MONTH, -(months - 1))

            val trendList = mutableListOf<MonthlyTrend>()
            for (i in 0 until months) {
                val year = cal2.get(Calendar.YEAR)
                val month = cal2.get(Calendar.MONTH)
                val key = year to month
                val txns = grouped[key] ?: emptyList()
                val income = txns.filter { it.type == "income" }.sumOf { it.amount }
                val expense = txns.filter { it.type == "expense" }.sumOf { it.amount }
                trendList.add(
                    MonthlyTrend(
                        year = year,
                        month = month,
                        income = income,
                        expense = expense
                    )
                )
                cal2.add(Calendar.MONTH, 1)
            }
            _monthlyTrend.value = trendList
        }
    }

    private fun getMonthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(_currentYear.value, _currentMonth.value, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfMonth = cal.timeInMillis

        cal.add(Calendar.MONTH, 1)
        val startOfNextMonth = cal.timeInMillis

        return startOfMonth to startOfNextMonth
    }

    data class CategoryBreakdown(
        val category: String,
        val total: Double,
        val percentage: Float
    )

    data class MonthlyTrend(
        val year: Int,
        val month: Int,
        val income: Double,
        val expense: Double
    ) {
        fun label(): String = String.format("%d月", month + 1)
    }

    data class DailyTrend(
        val day: Int,
        val income: Double,
        val expense: Double
    )
}
