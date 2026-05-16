package com.example.accountbook.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.accountbook.R
import com.example.accountbook.data.db.entity.Transaction
import com.example.accountbook.databinding.ItemTransactionBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionAdapter(
    private val onDeleteClick: (Transaction) -> Unit
) : ListAdapter<Transaction, TransactionAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemTransactionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MM/dd HH:mm", Locale.CHINA)

        fun bind(transaction: Transaction) {
            binding.tvCategory.text = transaction.category
            binding.tvCategoryIcon.text = getCategoryEmoji(transaction.category)
            binding.tvAccountTag.text = getAccountLabel(transaction.account)
            binding.tvNote.text = transaction.note.ifEmpty { transaction.category }
            binding.tvDate.text = dateFormat.format(Date(transaction.date))

            if (transaction.type == "income") {
                binding.tvAmount.text = String.format("+%.2f", transaction.amount)
                binding.tvAmount.setTextColor(
                    binding.root.context.getColor(R.color.income_color)
                )
            } else {
                binding.tvAmount.text = String.format("-%.2f", transaction.amount)
                binding.tvAmount.setTextColor(
                    binding.root.context.getColor(R.color.expense_color)
                )
            }

            binding.root.setOnLongClickListener {
                onDeleteClick(transaction)
                true
            }
        }

        private fun getAccountLabel(account: String): String = when (account) {
            "bank" -> "银行卡"
            "alipay" -> "支付宝"
            "wechat" -> "微信"
            else -> account
        }

        private fun getCategoryEmoji(category: String): String {
            return when (category) {
                "餐饮" -> "🍔"
                "交通" -> "🚌"
                "购物" -> "🛒"
                "娱乐" -> "🎮"
                "住房" -> "🏠"
                "通讯" -> "📱"
                "医疗" -> "🏥"
                "教育" -> "📚"
                "服饰" -> "👕"
                "日用" -> "🔪"
                "工资" -> "💰"
                "奖金" -> "🏆"
                "投资" -> "📈"
                "兼职" -> "💼"
                "红包" -> "🪙"
                "其他" -> "📋"
                else -> "📋"
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Transaction>() {
        override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction): Boolean =
            oldItem == newItem
    }
}
