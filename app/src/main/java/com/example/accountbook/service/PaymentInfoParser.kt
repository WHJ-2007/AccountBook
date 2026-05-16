package com.example.accountbook.service

import com.example.accountbook.data.model.PaymentInfo

object PaymentInfoParser {

    fun parse(packageName: String, title: String, text: String): PaymentInfo? {
        return when {
            packageName.contains("alipay") -> parseAlipay(title, text)
            packageName.contains("tencent.mm") -> parseWeChat(title, text)
            else -> null
        }
    }

    private fun parseAlipay(title: String, text: String): PaymentInfo? {
        val combined = "$title $text"

        val expensePatterns = listOf(
            Regex("支出[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("付款[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("消费[\\s]?([0-9]+(\\.[0-9]+)?)元?")
        )
        for (pattern in expensePatterns) {
            val match = pattern.find(combined) ?: continue
            val amount = match.groupValues[1].toDoubleOrNull() ?: continue
            return PaymentInfo(
                amount = amount, type = "expense",
                merchant = extractMerchant(combined), source = "alipay"
            )
        }

        val incomePatterns = listOf(
            Regex("到账[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("收款[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("成功收款[\\s]?([0-9]+(\\.[0-9]+)?)元?")
        )
        for (pattern in incomePatterns) {
            val match = pattern.find(combined) ?: continue
            val amount = match.groupValues[1].toDoubleOrNull() ?: continue
            return PaymentInfo(
                amount = amount, type = "income",
                merchant = extractMerchant(combined), source = "alipay"
            )
        }

        return null
    }

    private fun parseWeChat(title: String, text: String): PaymentInfo? {
        val combined = "$title $text"

        val expensePatterns = listOf(
            Regex("支出[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("付款[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("消费[\\s]?([0-9]+(\\.[0-9]+)?)元?")
        )
        for (pattern in expensePatterns) {
            val match = pattern.find(combined) ?: continue
            val amount = match.groupValues[1].toDoubleOrNull() ?: continue
            return PaymentInfo(
                amount = amount, type = "expense",
                merchant = extractMerchant(combined), source = "wechat"
            )
        }

        val incomePatterns = listOf(
            Regex("收款[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("到账[\\s]?([0-9]+(\\.[0-9]+)?)元?"),
            Regex("收入[\\s]?([0-9]+(\\.[0-9]+)?)元?")
        )
        for (pattern in incomePatterns) {
            val match = pattern.find(combined) ?: continue
            val amount = match.groupValues[1].toDoubleOrNull() ?: continue
            return PaymentInfo(
                amount = amount, type = "income",
                merchant = extractMerchant(combined), source = "wechat"
            )
        }

        return null
    }

    private fun extractMerchant(text: String): String {
        val patterns = listOf(
            Regex("[向给][\\s]?([\\u4e00-\\u9fa5\\w]+)[\\s]?(付款|转账|支付)"),
            Regex("[到收][\\s]?([\\u4e00-\\u9fa5\\w]+)")
        )
        for (pattern in patterns) {
            val match = pattern.find(text) ?: continue
            val name = match.groupValues[1]
            if (name.length <= 20) return name
        }
        return ""
    }
}
