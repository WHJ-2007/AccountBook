package com.example.accountbook.data.model

data class PaymentInfo(
    val amount: Double,
    val type: String,      // "income" or "expense"
    val merchant: String,  // merchant name extracted from notification
    val source: String     // "alipay", "wechat", etc.
)
