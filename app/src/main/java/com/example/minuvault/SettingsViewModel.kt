package com.example.minuvault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.minuvault.ui.theme.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val FLOW_STOP_TIMEOUT_MS = 5000L

class SettingsViewModel : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = SettingsRepository.themeMode
    val modelStates: StateFlow<Map<String, ModelState>> = ModelManager.states
    val activeModelId: StateFlow<String> = ModelManager.activeModelId
    val monthlyBudget: StateFlow<Double?> = SettingsRepository.monthlyBudget
    val categoryLimits: StateFlow<Map<String, Double>> = SettingsRepository.categoryLimits

    val categories: StateFlow<List<Category>> = TransactionRepository.getCategoriesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(FLOW_STOP_TIMEOUT_MS), emptyList())

    val transactionCount: StateFlow<Int> = TransactionRepository.getAllFlow()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(FLOW_STOP_TIMEOUT_MS), 0)

    fun setThemeMode(mode: ThemeMode) = SettingsRepository.setThemeMode(mode)

    fun setMonthlyBudget(amount: Double?) = SettingsRepository.setMonthlyBudget(amount)

    fun setCategoryLimit(category: String, cap: Double?) = SettingsRepository.setCategoryLimit(category, cap)

    fun downloadModel(id: String) = ModelManager.startDownload(id)

    fun deleteModel(id: String) = ModelManager.deleteModel(id)

    fun setActiveModel(id: String) = ModelManager.setActiveModel(id)

    fun saveCategory(name: String, budgetType: BudgetType) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            // Preserve isDefault when re-bucketing an existing category.
            val isDefault = TransactionRepository.getCategories()
                .find { it.name == trimmed }?.isDefault ?: false
            TransactionRepository.saveCategory(Category(trimmed, budgetType, isDefault))
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch { TransactionRepository.deleteCategory(category) }
    }

    fun wipeAllTransactions() {
        viewModelScope.launch { TransactionRepository.wipeAllTransactions() }
    }

    fun loadDemoData() {
        viewModelScope.launch { DemoDataSeeder.seed() }
    }
}
