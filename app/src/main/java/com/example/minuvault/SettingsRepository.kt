package com.example.minuvault

import android.content.Context
import android.content.SharedPreferences
import com.example.minuvault.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Local-only app preferences. Everything stays in app-private storage,
 * consistent with MinuVault's offline privacy guarantee.
 */
object SettingsRepository {
    private const val PREFS_NAME = "minuvault_settings"
    private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_MONTHLY_BUDGET = "monthly_budget"
    private const val KEY_CATEGORY_LIMITS = "category_limits"
    private const val KEY_LIMITS_SEEDED = "category_limits_seeded"
    private const val KEY_ACTIVE_MODEL = "active_model_id"

    private val DEFAULT_LIMITS = mapOf("Groceries" to 500.0, "Dining" to 200.0, "Transport" to 150.0)

    private lateinit var prefs: SharedPreferences

    private val _themeMode = MutableStateFlow(ThemeMode.System)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _onboardingComplete = MutableStateFlow(false)
    val onboardingComplete: StateFlow<Boolean> = _onboardingComplete.asStateFlow()

    /** Optional whole-month spending budget shown on the hero card; null = unset. */
    private val _monthlyBudget = MutableStateFlow<Double?>(null)
    val monthlyBudget: StateFlow<Double?> = _monthlyBudget.asStateFlow()

    /** Per-category monthly tracking limits (category name -> cap). */
    private val _categoryLimits = MutableStateFlow<Map<String, Double>>(emptyMap())
    val categoryLimits: StateFlow<Map<String, Double>> = _categoryLimits.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _onboardingComplete.value = prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false)
        _themeMode.value = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.System.name) ?: ThemeMode.System.name)
        }.getOrDefault(ThemeMode.System)
        _monthlyBudget.value = prefs.getFloat(KEY_MONTHLY_BUDGET, 0f)
            .toDouble()
            .takeIf { it > 0 }
        if (!prefs.getBoolean(KEY_LIMITS_SEEDED, false)) {
            saveCategoryLimits(DEFAULT_LIMITS)
            prefs.edit().putBoolean(KEY_LIMITS_SEEDED, true).apply()
        } else {
            _categoryLimits.value = readCategoryLimits()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setOnboardingComplete() {
        _onboardingComplete.value = true
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETE, true).apply()
    }

    fun setMonthlyBudget(amount: Double?) {
        _monthlyBudget.value = amount?.takeIf { it > 0 }
        prefs.edit().putFloat(KEY_MONTHLY_BUDGET, (amount ?: 0.0).toFloat()).apply()
    }

    fun setCategoryLimit(category: String, cap: Double?) {
        val updated = _categoryLimits.value.toMutableMap()
        if (cap == null || cap <= 0) updated.remove(category) else updated[category] = cap
        saveCategoryLimits(updated)
    }

    private fun saveCategoryLimits(limits: Map<String, Double>) {
        _categoryLimits.value = limits
        val json = JSONObject()
        limits.forEach { (category, cap) -> json.put(category, cap) }
        prefs.edit().putString(KEY_CATEGORY_LIMITS, json.toString()).apply()
    }

    // Owned by ModelManager; plain read/write so init order doesn't matter.
    fun readActiveModelId(): String? = prefs.getString(KEY_ACTIVE_MODEL, null)

    fun saveActiveModelId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_MODEL, id).apply()
    }

    private fun readCategoryLimits(): Map<String, Double> = runCatching {
        val json = JSONObject(prefs.getString(KEY_CATEGORY_LIMITS, "{}") ?: "{}")
        json.keys().asSequence().associateWith { json.getDouble(it) }
    }.getOrDefault(emptyMap())
}
