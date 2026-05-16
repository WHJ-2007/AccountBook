package com.example.accountbook.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.accountbook.data.db.entity.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(transaction: Transaction)

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("""
        SELECT * FROM transactions
        WHERE date >= :startOfMonth AND date < :startOfNextMonth
        ORDER BY date DESC
    """)
    fun getTransactionsByMonth(
        startOfMonth: Long,
        startOfNextMonth: Long
    ): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE date >= :startDate ORDER BY date ASC")
    suspend fun getTransactionsSince(startDate: Long): List<Transaction>

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE type = 'expense' AND date >= :startOfMonth AND date < :startOfNextMonth
    """)
    fun getMonthlyExpense(startOfMonth: Long, startOfNextMonth: Long): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE type = 'income' AND date >= :startOfMonth AND date < :startOfNextMonth
    """)
    fun getMonthlyIncome(startOfMonth: Long, startOfNextMonth: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'expense'")
    fun getTotalExpense(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'income'")
    fun getTotalIncome(): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE type = :type AND account = :account
    """)
    fun getAccountTotal(type: String, account: String): Flow<Double>

    @Query("""
        SELECT category AS category, SUM(amount) AS total
        FROM transactions
        WHERE type = :type AND date >= :startOfMonth AND date < :startOfNextMonth
        GROUP BY category ORDER BY total DESC
    """)
    fun getCategorySummary(
        type: String,
        startOfMonth: Long,
        startOfNextMonth: Long
    ): Flow<List<CategorySummary>>

    @Query("""
        SELECT account AS category, SUM(amount) AS total
        FROM transactions
        WHERE type = :type AND date >= :startOfMonth AND date < :startOfNextMonth
        GROUP BY account
    """)
    fun getAccountSummary(
        type: String,
        startOfMonth: Long,
        startOfNextMonth: Long
    ): Flow<List<CategorySummary>>
}

data class CategorySummary(
    val category: String,
    val total: Double
)
