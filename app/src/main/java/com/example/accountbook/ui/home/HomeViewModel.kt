package com.example.accountbook.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.accountbook.AccountBookApp
import com.example.accountbook.data.db.entity.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as AccountBookApp).repository

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    private val _totalIncome = MutableStateFlow(0.0)
    val totalIncome: StateFlow<Double> = _totalIncome.asStateFlow()

    private val _totalExpense = MutableStateFlow(0.0)
    val totalExpense: StateFlow<Double> = _totalExpense.asStateFlow()

    val balance: StateFlow<Double> = combine(_totalIncome, _totalExpense) { income, expense ->
        income - expense
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val _accountBalances = MutableStateFlow<Map<String, Double>>(emptyMap())
    val accountBalances: StateFlow<Map<String, Double>> = _accountBalances.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllTransactions().collect { list ->
                _transactions.value = list
                recalculateAccountBalances(list)
            }
        }
        viewModelScope.launch {
            repository.getTotalIncome().collect { income ->
                _totalIncome.value = income
            }
        }
        viewModelScope.launch {
            repository.getTotalExpense().collect { expense ->
                _totalExpense.value = expense
            }
        }
    }

    private fun recalculateAccountBalances(list: List<Transaction>) {
        val balances = mutableMapOf("bank" to 0.0, "alipay" to 0.0, "wechat" to 0.0)
        list.forEach { t ->
            val current = balances.getOrDefault(t.account, 0.0)
            balances[t.account] = if (t.type == "income") current + t.amount else current - t.amount
        }
        _accountBalances.value = balances
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.delete(transaction)
        }
    }
}
