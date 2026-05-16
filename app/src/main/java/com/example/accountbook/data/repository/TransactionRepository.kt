package com.example.accountbook.data.repository

import com.example.accountbook.data.db.dao.CategorySummary
import com.example.accountbook.data.db.dao.TransactionDao
import com.example.accountbook.data.db.entity.Transaction
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val dao: TransactionDao) {

    fun getAllTransactions(): Flow<List<Transaction>> = dao.getAllTransactions()

    fun getTransactionsByMonth(
        startOfMonth: Long,
        startOfNextMonth: Long
    ): Flow<List<Transaction>> = dao.getTransactionsByMonth(startOfMonth, startOfNextMonth)

    fun getMonthlyExpense(startOfMonth: Long, startOfNextMonth: Long): Flow<Double> =
        dao.getMonthlyExpense(startOfMonth, startOfNextMonth)

    fun getMonthlyIncome(startOfMonth: Long, startOfNextMonth: Long): Flow<Double> =
        dao.getMonthlyIncome(startOfMonth, startOfNextMonth)

    fun getTotalExpense(): Flow<Double> = dao.getTotalExpense()

    fun getTotalIncome(): Flow<Double> = dao.getTotalIncome()

    fun getAccountTotal(type: String, account: String): Flow<Double> =
        dao.getAccountTotal(type, account)

    fun getCategorySummary(
        type: String,
        startOfMonth: Long,
        startOfNextMonth: Long
    ): Flow<List<CategorySummary>> =
        dao.getCategorySummary(type, startOfMonth, startOfNextMonth)

    fun getAccountSummary(
        type: String,
        startOfMonth: Long,
        startOfNextMonth: Long
    ): Flow<List<CategorySummary>> =
        dao.getAccountSummary(type, startOfMonth, startOfNextMonth)

    suspend fun getTransactionsSince(startDate: Long): List<Transaction> =
        dao.getTransactionsSince(startDate)

    suspend fun insert(transaction: Transaction) = dao.insert(transaction)

    suspend fun update(transaction: Transaction) = dao.update(transaction)

    suspend fun delete(transaction: Transaction) = dao.delete(transaction)
}
