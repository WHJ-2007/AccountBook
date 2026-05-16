package com.example.accountbook.ui.stats

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.accountbook.R
import com.example.accountbook.databinding.FragmentStatsBinding
import com.example.accountbook.ui.stats.StatsViewModel.CategoryBreakdown
import com.example.accountbook.ui.stats.StatsViewModel.DailyTrend
import com.example.accountbook.ui.stats.StatsViewModel.MonthlyTrend
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import kotlinx.coroutines.launch

class StatsFragment : Fragment() {

    private var _binding: FragmentStatsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: StatsViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupMonthNavigation()
        setupCharts()
        observeData()
    }

    private fun setupMonthNavigation() {
        binding.btnPrevMonth.setOnClickListener { viewModel.previousMonth() }
        binding.btnNextMonth.setOnClickListener { viewModel.nextMonth() }
    }

    private fun setupCharts() {
        setupBarChart(binding.barChart, false)
        setupBarChart(binding.trendChart, true)
        setupBarChart(binding.dailyChart, false)
        setupPieChart(binding.pieChartExpense)
        setupPieChart(binding.pieChartIncome)
    }

    private fun setupBarChart(chart: BarChart, hasLegend: Boolean) {
        chart.description.isEnabled = false
        chart.setFitBars(true)
        chart.setPinchZoom(false)
        chart.setScaleEnabled(false)
        chart.setDrawValueAboveBar(true)
        chart.legend.isEnabled = hasLegend
        chart.axisRight.isEnabled = false

        val xAxis = chart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.granularity = 1f
        xAxis.textColor = ContextCompat.getColor(requireContext(), R.color.md_theme_on_surface_variant)
        xAxis.textSize = 11f

        val yAxis = chart.axisLeft
        yAxis.setDrawGridLines(true)
        yAxis.gridColor = ContextCompat.getColor(requireContext(), R.color.md_theme_outline)
        yAxis.textColor = ContextCompat.getColor(requireContext(), R.color.md_theme_on_surface_variant)
        yAxis.textSize = 10f
        yAxis.setDrawZeroLine(true)
    }

    private fun setupPieChart(chart: PieChart) {
        chart.description.isEnabled = false
        chart.setUsePercentValues(true)
        chart.setDrawEntryLabels(true)
        chart.setEntryLabelTextSize(11f)
        chart.setEntryLabelColor(
            ContextCompat.getColor(requireContext(), R.color.md_theme_on_surface)
        )
        chart.isDrawHoleEnabled = true
        chart.holeRadius = 40f
        chart.transparentCircleRadius = 45f
        chart.setHoleColor(
            ContextCompat.getColor(requireContext(), R.color.md_theme_surface)
        )
        chart.legend.isEnabled = false
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.headerText.collect { text ->
                        binding.tvMonth.text = text
                    }
                }
                launch {
                    viewModel.monthlyIncome.collect { income ->
                        binding.tvMonthlyIncome.text = formatAmount(income)
                        updateBarChart()
                    }
                }
                launch {
                    viewModel.monthlyExpense.collect { expense ->
                        binding.tvMonthlyExpense.text = formatAmount(expense)
                        updateBarChart()
                    }
                }
                launch {
                    viewModel.monthlyBalance.collect { balance ->
                        binding.tvMonthlyBalance.text = formatAmount(balance)
                    }
                }
                launch {
                    viewModel.expenseBreakdown.collect { list ->
                        updatePieChart(binding.pieChartExpense, binding.cardExpensePie, list)
                        updateBreakdown(list, binding.layoutExpenseBreakdown, binding.tvExpenseTitle, R.color.expense_color)
                        updateVisibility()
                    }
                }
                launch {
                    viewModel.incomeBreakdown.collect { list ->
                        updatePieChart(binding.pieChartIncome, binding.cardIncomePie, list)
                        updateBreakdown(list, binding.layoutIncomeBreakdown, binding.tvIncomeTitle, R.color.income_color)
                        updateVisibility()
                    }
                }
                launch {
                    viewModel.monthlyTrend.collect { list ->
                        updateTrendChart(list)
                    }
                }
                launch {
                    viewModel.accountBreakdown.collect { list ->
                        updateAccountBreakdown(list)
                    }
                }
                launch {
                    viewModel.dailyTrend.collect { list ->
                        updateDailyChart(list)
                    }
                }
            }
        }
    }

    private fun updateBarChart() {
        val income = viewModel.monthlyIncome.value
        val expense = viewModel.monthlyExpense.value
        val maxVal = maxOf(income, expense, 1.0)

        val entries = listOf(
            BarEntry(0f, income.toFloat()),
            BarEntry(1f, expense.toFloat())
        )

        val colors = listOf(
            ContextCompat.getColor(requireContext(), R.color.income_color),
            ContextCompat.getColor(requireContext(), R.color.expense_color)
        )

        val dataSet = BarDataSet(entries, "").apply {
            this.colors = colors
            valueTextSize = 12f
            valueTypeface = Typeface.DEFAULT_BOLD
            setDrawValues(true)
            valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                override fun getFormattedValue(value: Float): String = String.format("%.0f", value)
            }
        }

        binding.barChart.data = BarData(dataSet).apply { barWidth = 0.5f }
        binding.barChart.xAxis.valueFormatter = IndexAxisValueFormatter(listOf("收入", "支出"))
        binding.barChart.axisLeft.axisMaximum = (maxVal * 1.3).toFloat()
        binding.barChart.invalidate()

        binding.cardBarChart.visibility = if (income > 0 || expense > 0) View.VISIBLE else View.GONE
    }

    private fun updateTrendChart(trends: List<MonthlyTrend>) {
        if (trends.isEmpty()) return

        val labels = trends.map { it.label() }
        val incomeEntries = trends.mapIndexed { i, t -> BarEntry(i.toFloat(), t.income.toFloat()) }
        val expenseEntries = trends.mapIndexed { i, t -> BarEntry(i.toFloat(), t.expense.toFloat()) }

        val incomeSet = BarDataSet(incomeEntries, "收入").apply {
            color = ContextCompat.getColor(requireContext(), R.color.income_color)
            valueTextSize = 9f
            setDrawValues(false)
        }
        val expenseSet = BarDataSet(expenseEntries, "支出").apply {
            color = ContextCompat.getColor(requireContext(), R.color.expense_color)
            valueTextSize = 9f
            setDrawValues(false)
        }

        val barData = BarData(incomeSet, expenseSet)
        barData.barWidth = 0.35f
        barData.groupBars(0f, 0.3f, 0.05f)
        binding.trendChart.data = barData
        binding.trendChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)

        val maxVal = trends.maxOf { maxOf(it.income, it.expense, 1.0) }
        binding.trendChart.axisLeft.axisMaximum = (maxVal * 1.3).toFloat()
        binding.trendChart.invalidate()
    }

    private fun updateDailyChart(dailyData: List<DailyTrend>) {
        val hasData = dailyData.any { it.income > 0 || it.expense > 0 }
        if (!hasData) {
            binding.cardDailyChart.visibility = View.GONE
            return
        }
        binding.cardDailyChart.visibility = View.VISIBLE

        val labels = dailyData.map { "${it.day}日" }
        val incomeEntries = dailyData.mapIndexed { i, d -> BarEntry(i.toFloat(), d.income.toFloat()) }
        val expenseEntries = dailyData.mapIndexed { i, d -> BarEntry(i.toFloat(), d.expense.toFloat()) }

        val incomeSet = BarDataSet(incomeEntries, "收入").apply {
            color = ContextCompat.getColor(requireContext(), R.color.income_color)
            valueTextSize = 8f
            setDrawValues(false)
        }
        val expenseSet = BarDataSet(expenseEntries, "支出").apply {
            color = ContextCompat.getColor(requireContext(), R.color.expense_color)
            valueTextSize = 8f
            setDrawValues(false)
        }

        val barData = BarData(incomeSet, expenseSet)
        barData.barWidth = 0.35f
        barData.groupBars(0f, 0.3f, 0.05f)
        binding.dailyChart.data = barData
        binding.dailyChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)

        val maxVal = dailyData.maxOf { maxOf(it.income, it.expense, 1.0) }
        binding.dailyChart.axisLeft.axisMaximum = (maxVal * 1.3).toFloat()
        binding.dailyChart.invalidate()
    }

    private fun updatePieChart(chart: PieChart, card: View, list: List<CategoryBreakdown>) {
        if (list.isEmpty()) {
            card.visibility = View.GONE
            return
        }
        card.visibility = View.VISIBLE

        val pieEntries = list.map { PieEntry(it.percentage, it.category) }
        val colors = list.mapIndexed { index, _ ->
            ContextCompat.getColor(requireContext(), PIE_COLORS[index % PIE_COLORS.size])
        }

        val dataSet = PieDataSet(pieEntries, "").apply {
            this.colors = colors
            valueTextSize = 12f
            valueTypeface = Typeface.DEFAULT_BOLD
            valueFormatter = PercentFormatter(chart)
            setDrawValues(true)
            sliceSpace = 2f
        }

        chart.data = PieData(dataSet)
        chart.highlightValues(null)
        chart.invalidate()
    }

    private fun updateAccountBreakdown(list: List<CategoryBreakdown>) {
        val container = binding.layoutAccountBreakdown
        container.removeAllViews()

        if (list.isEmpty()) {
            binding.cardAccountChart.visibility = View.GONE
            return
        }
        binding.cardAccountChart.visibility = View.VISIBLE

        list.forEach { item ->
            val row = layoutInflater.inflate(R.layout.item_category_breakdown, container, false)

            val accountLabel = when (item.category) {
                "bank" -> "银行卡"
                "alipay" -> "支付宝"
                "wechat" -> "微信"
                else -> item.category
            }
            row.findViewById<TextView>(R.id.tv_cat_name).text = accountLabel
            row.findViewById<TextView>(R.id.tv_cat_amount).text = formatAmount(item.total)

            val barFill = row.findViewById<View>(R.id.view_bar)
            val barBg = row.findViewById<View>(R.id.view_bar_bg)
            barFill.setBackgroundColor(
                ContextCompat.getColor(requireContext(),
                    if (item.total >= 0) R.color.income_color else R.color.expense_color)
            )
            barBg.post {
                val maxWidth = barBg.width
                if (maxWidth > 0) {
                    val fillWidth = (maxWidth * item.percentage / 100).toInt()
                    barFill.layoutParams.width = fillWidth.coerceAtLeast(1)
                    barFill.requestLayout()
                }
            }

            row.findViewById<TextView>(R.id.tv_cat_percent).text =
                String.format("%.0f%%", item.percentage)

            container.addView(row)
        }
    }

    private fun updateBreakdown(
        list: List<CategoryBreakdown>,
        container: LinearLayout,
        titleView: TextView,
        barColorRes: Int
    ) {
        container.removeAllViews()
        if (list.isEmpty()) {
            titleView.visibility = View.GONE
            return
        }
        titleView.visibility = View.VISIBLE

        list.forEach { item ->
            val row = layoutInflater.inflate(R.layout.item_category_breakdown, container, false)
            row.findViewById<TextView>(R.id.tv_cat_name).text = item.category
            row.findViewById<TextView>(R.id.tv_cat_amount).text = formatAmount(item.total)

            val barFill = row.findViewById<View>(R.id.view_bar)
            val barBg = row.findViewById<View>(R.id.view_bar_bg)
            barFill.setBackgroundColor(requireContext().getColor(barColorRes))
            barBg.post {
                val maxWidth = barBg.width
                if (maxWidth > 0) {
                    val fillWidth = (maxWidth * item.percentage / 100).toInt()
                    barFill.layoutParams.width = fillWidth.coerceAtLeast(1)
                    barFill.requestLayout()
                }
            }
            row.findViewById<TextView>(R.id.tv_cat_percent).text =
                String.format("%.0f%%", item.percentage)
            container.addView(row)
        }
    }

    private fun updateVisibility() {
        val hasExpense = binding.layoutExpenseBreakdown.childCount > 0
        val hasIncome = binding.layoutIncomeBreakdown.childCount > 0
        binding.tvNoData.visibility = if (!hasExpense && !hasIncome) View.VISIBLE else View.GONE
    }

    private fun formatAmount(amount: Double): String = String.format("%.2f", amount)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private val PIE_COLORS = listOf(
            R.color.md_theme_primary,
            R.color.md_theme_secondary,
            R.color.income_color,
            R.color.expense_color,
            R.color.md_theme_primary_container,
            R.color.md_theme_secondary_container,
            R.color.md_theme_surface_variant,
            R.color.md_theme_on_surface_variant,
            R.color.md_theme_outline,
            R.color.md_theme_error,
            R.color.md_theme_on_primary_container
        )
    }
}
