package com.example.accountbook.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String,
    val amount: Double,
    val category: String,
    val account: String = "bank",
    val note: String = "",
    val date: Long,
    val createdAt: Long = System.currentTimeMillis()
)
