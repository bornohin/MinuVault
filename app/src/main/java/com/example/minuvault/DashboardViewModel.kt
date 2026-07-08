package com.example.minuvault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

private const val FLOW_STOP_TIMEOUT_MS = 5000L
private const val MONTHS_PER_YEAR = 12
private const val TREND_MONTHS = 6

/** One month on the spending trend chart; [month] is 0-based ([Calendar.MONTH]). */
data class TrendPoint(val year: Int, val month: Int, val total: Double)

data class DashboardUiState(
    val transactions: List<Transaction> = emptyList(),
    val summary: MonthlySummary? = null,
    val trend: List<TrendPoint> = emptyList(),
    /** Anchored month's spend per category, for budget-limit tracking. */
    val categorySpend: Map<String, Double> = emptyMap(),
    val monthlyBudget: Double? = null,
    val categoryLimits: Map<String, Double> = emptyMap(),
    /** Whether older/newer months with data exist relative to the anchor. */
    val canGoPrevious: Boolean = false,
    val canGoNext: Boolean = false,
)

class DashboardViewModel : ViewModel() {

    /** User-chosen anchor month; null follows the latest month with data. */
    private val selectedMonthKey = MutableStateFlow<Int?>(null)

    val state: StateFlow<DashboardUiState> = combine(
        TransactionRepository.getAllFlow(),
        SettingsRepository.monthlyBudget,
        SettingsRepository.categoryLimits,
        selectedMonthKey,
    ) { transactions, monthlyBudget, categoryLimits, selectedKey ->
        buildState(transactions, monthlyBudget, categoryLimits, selectedKey)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(FLOW_STOP_TIMEOUT_MS), DashboardUiState())

    fun previousMonth() {
        val summary = state.value.summary ?: return
        if (state.value.canGoPrevious) {
            selectedMonthKey.value = summary.year * MONTHS_PER_YEAR + summary.month - 1
        }
    }

    fun nextMonth() {
        val summary = state.value.summary ?: return
        if (state.value.canGoNext) {
            selectedMonthKey.value = summary.year * MONTHS_PER_YEAR + summary.month + 1
        }
    }

    private suspend fun buildState(
        transactions: List<Transaction>,
        monthlyBudget: Double?,
        categoryLimits: Map<String, Double>,
        selectedKey: Int?,
    ): DashboardUiState {
        val monthRange = TransactionRepository.getDataMonthRange()
        val anchorKey = selectedKey?.coerceIn(monthRange.first, monthRange.last) ?: monthRange.last
        val summary = TransactionRepository.getMonthlySummary(anchorKey)
        val expenses = transactions.filter { it.budgetType != BudgetType.Income }
        val byMonth = expenses.groupBy { monthKey(it.date) }

        val trend = ((anchorKey - TREND_MONTHS + 1)..anchorKey).map { key ->
            TrendPoint(
                year = key / MONTHS_PER_YEAR,
                month = key % MONTHS_PER_YEAR,
                total = byMonth[key]?.sumOf { it.amount } ?: 0.0,
            )
        }
        val categorySpend = expenses
            .filter { monthKey(it.date) == anchorKey }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        return DashboardUiState(
            transactions = transactions,
            summary = summary,
            trend = trend,
            categorySpend = categorySpend,
            monthlyBudget = monthlyBudget,
            categoryLimits = categoryLimits,
            canGoPrevious = anchorKey > monthRange.first,
            canGoNext = anchorKey < monthRange.last,
        )
    }

    private fun monthKey(timestamp: Long): Int {
        val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
        return calendar.get(Calendar.YEAR) * MONTHS_PER_YEAR + calendar.get(Calendar.MONTH)
    }
}
