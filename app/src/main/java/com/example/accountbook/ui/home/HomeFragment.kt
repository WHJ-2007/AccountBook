package com.example.accountbook.ui.home

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.accountbook.R
import com.example.accountbook.databinding.FragmentHomeBinding
import com.example.accountbook.data.db.entity.Transaction
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()
    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeData()
        setupNotificationCard()
    }

    override fun onResume() {
        super.onResume()
        updateNotificationCardVisibility()
    }

    private fun setupNotificationCard() {
        binding.cardNotificationSetup.setOnClickListener {
            openNotificationListenerSettings()
        }
        updateNotificationCardVisibility()
    }

    private fun updateNotificationCardVisibility() {
        binding.cardNotificationSetup.visibility =
            if (isNotificationListenerEnabled()) View.GONE else View.VISIBLE
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            requireContext().contentResolver,
            "enabled_notification_listeners"
        )
        return enabledListeners?.contains(requireContext().packageName) == true
    }

    private fun openNotificationListenerSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(
            onDeleteClick = { transaction -> showDeleteDialog(transaction) }
        )
        binding.recyclerViewTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewTransactions.adapter = adapter
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.transactions.collect { list ->
                        adapter.submitList(list)
                        binding.emptyView.visibility =
                            if (list.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    viewModel.totalIncome.collect { income ->
                        binding.tvTotalIncome.text = formatAmount(income)
                    }
                }
                launch {
                    viewModel.totalExpense.collect { expense ->
                        binding.tvTotalExpense.text = formatAmount(expense)
                    }
                }
                launch {
                    viewModel.balance.collect { balance ->
                        binding.tvBalance.text = formatAmount(balance)
                    }
                }
                launch {
                    viewModel.accountBalances.collect { accounts ->
                        binding.tvBankBalance.text = formatAmount(accounts["bank"] ?: 0.0)
                        binding.tvAlipayBalance.text = formatAmount(accounts["alipay"] ?: 0.0)
                        binding.tvWechatBalance.text = formatAmount(accounts["wechat"] ?: 0.0)
                    }
                }
}
        }
    }

    private fun showDeleteDialog(transaction: Transaction) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.confirm_delete)
            .setMessage(R.string.delete_message)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteTransaction(transaction) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun formatAmount(amount: Double): String = String.format("%.2f", amount)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
