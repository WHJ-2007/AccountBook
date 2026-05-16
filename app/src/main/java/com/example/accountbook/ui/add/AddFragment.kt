package com.example.accountbook.ui.add

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.accountbook.R
import com.example.accountbook.databinding.FragmentAddBinding
import com.example.accountbook.service.PendingPaymentStore
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddFragment : Fragment() {

    private var _binding: FragmentAddBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AddViewModel by viewModels()

    private var currentType = "expense"
    private var selectedCategory = ""
    private var selectedAccount = "bank"
    private var selectedDate = System.currentTimeMillis()

    private val expenseCategories = listOf(
        "餐饮", "交通", "购物", "娱乐", "住房",
        "通讯", "医疗", "教育", "服饰", "日用", "其他"
    )

    private val incomeCategories = listOf(
        "工资", "奖金", "投资", "兼职", "红包", "其他"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTypeToggle()
        buildCategoryGrid()
        setupAccountChips()
        setupDatePicker()
        setupSaveButton()
        observeSaveEvent()
        checkPendingPayment()
    }

    private fun checkPendingPayment() {
        val payment = PendingPaymentStore.pendingPayment ?: return
        PendingPaymentStore.pendingPayment = null

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("检测到支付")
            .setMessage("检测到${if (payment.source == "alipay") "支付宝" else "微信"}${if (payment.type == "income") "收款" else "付款"}：${payment.amount}元${if (payment.merchant.isNotEmpty()) "\n商户：${payment.merchant}" else ""}\n是否自动填入记账？")
            .setPositiveButton("填入") { _, _ ->
                currentType = payment.type
                if (payment.type == "expense") {
                    binding.chipExpense.isChecked = true
                    binding.chipIncome.isChecked = false
                } else {
                    binding.chipIncome.isChecked = true
                    binding.chipExpense.isChecked = false
                }
                buildCategoryGrid()
                binding.etAmount.setText(String.format("%.2f", payment.amount))
                if (payment.merchant.isNotEmpty()) {
                    binding.etNote.setText(payment.merchant)
                }
                Toast.makeText(requireContext(), "已填入支付信息，请确认后保存", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("忽略", null)
            .show()
    }

    private fun setupTypeToggle() {
        binding.chipExpense.setOnClickListener {
            currentType = "expense"
            buildCategoryGrid()
        }
        binding.chipIncome.setOnClickListener {
            currentType = "income"
            buildCategoryGrid()
        }
    }

    private fun buildCategoryGrid() {
        binding.categoryGroup.removeAllViews()
        val categories = if (currentType == "expense") expenseCategories else incomeCategories

        if (selectedCategory.isEmpty() || selectedCategory !in categories) {
            selectedCategory = categories.first()
        }

        categories.forEach { category ->
            val chip = Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle).apply {
                text = category
                isCheckable = true
                isCheckedIconVisible = true
                isChecked = category == selectedCategory
                setOnClickListener {
                    selectedCategory = category
                }
            }
            binding.categoryGroup.addView(chip)
        }
    }

    private fun setupAccountChips() {
        binding.chipBank.setOnClickListener { selectedAccount = "bank" }
        binding.chipAlipay.setOnClickListener { selectedAccount = "alipay" }
        binding.chipWechat.setOnClickListener { selectedAccount = "wechat" }
    }

    private fun setupDatePicker() {
        updateDateText()
        binding.layoutDate.setOnClickListener {
            val cal = Calendar.getInstance()
            cal.timeInMillis = selectedDate
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val newCal = Calendar.getInstance()
                    newCal.set(year, month, dayOfMonth, 0, 0, 0)
                    newCal.set(Calendar.MILLISECOND, 0)
                    selectedDate = newCal.timeInMillis
                    updateDateText()
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun updateDateText() {
        val sdf = SimpleDateFormat("yyyy年MM月dd日", Locale.CHINA)
        binding.tvDate.text = sdf.format(Date(selectedDate))
    }

    private fun setupSaveButton() {
        binding.btnSave.setOnClickListener {
            val amountStr = binding.etAmount.text.toString().trim()
            if (amountStr.isEmpty()) {
                Toast.makeText(requireContext(), "请输入金额", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedCategory.isEmpty()) {
                Toast.makeText(requireContext(), "请选择分类", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountStr.toDoubleOrNull()
            if (amount == null || amount <= 0) {
                Toast.makeText(requireContext(), "请输入有效金额", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val note = binding.etNote.text.toString().trim()

            binding.btnSave.isEnabled = false
            viewModel.saveTransaction(
                type = currentType,
                amount = amount,
                category = selectedCategory,
                account = selectedAccount,
                note = note,
                date = selectedDate
            )
        }
    }

    private fun observeSaveEvent() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.saveEvent.collect { success ->
                    binding.btnSave.isEnabled = true
                    if (success) {
                        Toast.makeText(requireContext(), R.string.save_success, Toast.LENGTH_SHORT).show()
                        resetForm()
                    } else {
                        Toast.makeText(requireContext(), "保存失败", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun resetForm() {
        binding.etAmount.text?.clear()
        binding.etNote.text?.clear()
        selectedDate = System.currentTimeMillis()
        updateDateText()
        currentType = "expense"
        binding.chipExpense.isChecked = true
        binding.chipIncome.isChecked = false
        selectedCategory = ""
        selectedAccount = "bank"
        binding.chipBank.isChecked = true
        binding.chipAlipay.isChecked = false
        binding.chipWechat.isChecked = false
        buildCategoryGrid()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
