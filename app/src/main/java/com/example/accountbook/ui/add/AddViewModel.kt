package com.example.accountbook.ui.add

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.accountbook.AccountBookApp
import com.example.accountbook.data.db.entity.Transaction
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AddViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as AccountBookApp).repository

    private val _saveEvent = MutableSharedFlow<Boolean>()
    val saveEvent: SharedFlow<Boolean> = _saveEvent.asSharedFlow()

    fun saveTransaction(
        type: String,
        amount: Double,
        category: String,
        account: String,
        note: String,
        date: Long
    ) {
        viewModelScope.launch {
            try {
                val transaction = Transaction(
                    type = type,
                    amount = amount,
                    category = category,
                    account = account,
                    note = note,
                    date = date
                )
                repository.insert(transaction)
                _saveEvent.emit(true)
            } catch (e: Exception) {
                _saveEvent.emit(false)
            }
        }
    }
}
