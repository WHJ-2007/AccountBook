package com.example.accountbook

import android.app.Application
import com.example.accountbook.data.db.AppDatabase
import com.example.accountbook.data.repository.TransactionRepository

class AccountBookApp : Application() {

    val database by lazy { AppDatabase.getInstance(this) }
    val repository by lazy { TransactionRepository(database.transactionDao()) }
}
