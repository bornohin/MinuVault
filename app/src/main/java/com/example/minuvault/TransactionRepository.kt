package com.example.minuvault

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private const val MONTHS_PER_YEAR = 12

object TransactionRepository {
    private var db: AppDatabase? = null
    private var dao: TransactionDao? = null
    private var categoryDao: CategoryDao? = null

    val defaultCategories = listOf(
        Category("Housing", BudgetType.Needs, isDefault = true),
        Category("Groceries", BudgetType.Needs, isDefault = true),
        Category("Utilities", BudgetType.Needs, isDefault = true),
        Category("Transport", BudgetType.Needs, isDefault = true),
        Category("Health", BudgetType.Needs, isDefault = true),
        Category("Dining", BudgetType.Wants, isDefault = true),
        Category("Entertainment", BudgetType.Wants, isDefault = true),
        Category("Shopping", BudgetType.Wants, isDefault = true),
        Category("Subscriptions", BudgetType.Wants, isDefault = true),
        Category("Savings", BudgetType.Savings, isDefault = true),
        Category("Investments", BudgetType.Savings, isDefault = true),
        Category("Income", BudgetType.Income, isDefault = true),
    )

    fun init(context: Context) {
        if (db == null) {
            db = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "minu_vault_db",
            )
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(sqlite: SupportSQLiteDatabase) {
                        FtsSetup.install(sqlite)
                    }
                })
                .build()
            dao = db?.transactionDao()
            categoryDao = db?.categoryDao()
        }
    }

    suspend fun ensureDefaultCategories() {
        val catDao = categoryDao ?: return
        if (catDao.count() == 0) {
            catDao.insertAll(defaultCategories)
        }
    }

    // --- TRANSACTIONS ---

    fun getAllFlow(): Flow<List<Transaction>> = dao?.getAllFlow() ?: flowOf(emptyList())

    suspend fun getAll(): List<Transaction> = dao?.getAll() ?: emptyList()

    suspend fun hasData(): Boolean = (dao?.count() ?: 0) > 0

    /**
     * Inserts transactions, silently dropping rows whose transaction_hash
     * already exists. Returns the number of rows actually inserted.
     */
    suspend fun insertTransactions(list: List<Transaction>): Int {
        val rowIds = dao?.insertAll(list) ?: return 0
        return rowIds.count { it != -1L }
    }

    suspend fun wipeAllTransactions() {
        dao?.deleteAll()
    }

    // --- SEARCH ---

    /**
     * Fuzzy search: prefix-matched FTS5 when the device SQLite supports it,
     * otherwise a LIKE fallback over the same columns.
     */
    suspend fun search(query: String): List<Transaction> {
        val transactionDao = dao ?: return emptyList()
        if (query.isBlank()) return transactionDao.getAll()
        if (FtsSetup.available) {
            try {
                return transactionDao.searchRaw(buildFtsQuery(query))
            } catch (e: SQLiteException) {
                android.util.Log.w("TransactionRepository", "FTS query failed, using LIKE", e)
            }
        }
        val normalized = query.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
        return transactionDao.searchLike("%${query.trim()}%", "%$normalized%")
    }

    /**
     * Each term matches either as typed or with punctuation stripped, so
     * "walmart" finds "Wal-mart" (via search_blob) and "wal-mart" finds both.
     */
    private fun buildFtsQuery(query: String): SimpleSQLiteQuery {
        val match = query.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { term ->
                val clean = term.replace("\"", "")
                val norm = clean.lowercase().replace(Regex("[^a-z0-9]"), "")
                if (norm.isNotEmpty() && norm != clean.lowercase()) {
                    "(\"$clean\"* OR \"$norm\"*)"
                } else {
                    "\"$clean\"*"
                }
            }
        return SimpleSQLiteQuery(
            "SELECT t.* FROM transactions t " +
                "JOIN transactions_fts f ON t.rowid = f.rowid " +
                "WHERE transactions_fts MATCH ? ORDER BY t.date DESC",
            arrayOf(match),
        )
    }

    // --- CATEGORIES ---

    fun getCategoriesFlow(): Flow<List<Category>> = categoryDao?.getAllFlow() ?: flowOf(emptyList())

    suspend fun getCategories(): List<Category> = categoryDao?.getAll() ?: emptyList()

    suspend fun saveCategory(category: Category) {
        categoryDao?.upsert(category)
    }

    suspend fun deleteCategory(category: Category) {
        categoryDao?.delete(category)
    }

    // --- MONTHLY AGGREGATES ---

    private fun monthKey(timestamp: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR) * MONTHS_PER_YEAR + cal.get(Calendar.MONTH)
    }

    private fun currentMonthKey(): Int = monthKey(System.currentTimeMillis())

    /**
     * The span of months containing transactions, capped at the current
     * month. The upper bound is the default dashboard anchor: imported
     * statements always describe a past period, so anchoring to the calendar
     * month would show an empty dashboard right after a successful import.
     */
    suspend fun getDataMonthRange(): IntRange {
        val currentKey = currentMonthKey()
        val keys = getAll().map { monthKey(it.date) }
        val latest = keys.maxOrNull()?.coerceAtMost(currentKey) ?: currentKey
        val earliest = keys.minOrNull()?.coerceAtMost(latest) ?: latest
        return earliest..latest
    }

    /** Dashboard aggregates for [anchorKey] (defaults to the latest data month). */
    suspend fun getMonthlySummary(anchorKey: Int? = null): MonthlySummary {
        val all = getAll()
        val key = anchorKey ?: getDataMonthRange().last
        val anchorMonth = all.filter { monthKey(it.date) == key }
        val previousMonth = all.filter { monthKey(it.date) == key - 1 }
        return MonthlySummary(
            year = key / MONTHS_PER_YEAR,
            month = key % MONTHS_PER_YEAR,
            isCurrentMonth = key == currentMonthKey(),
            spend = spendOf(anchorMonth),
            previousSpend = spendOf(previousMonth),
            income = anchorMonth.filter { it.budgetType == BudgetType.Income }.sumOf { it.amount },
            breakdown = anchorMonth.filter { it.budgetType != BudgetType.Income }
                .groupBy { it.budgetType }
                .mapValues { entry -> entry.value.sumOf { it.amount } },
        )
    }

    private fun spendOf(transactions: List<Transaction>): Double =
        transactions.filter { it.budgetType != BudgetType.Income }.sumOf { it.amount }

    /**
     * Month-by-month totals and transactions, newest first. Pass a [type] to
     * scope to one budget bucket, or omit it for all non-income spending
     * combined (used for "what did I spend in <month>" questions).
     */
    suspend fun getBudgetTypeMonths(type: BudgetType? = null): List<MonthSpending> =
        getAll()
            .filter { if (type != null) it.budgetType == type else it.budgetType != BudgetType.Income }
            .groupBy { monthKey(it.date) }
            .entries
            .sortedByDescending { it.key }
            .map { (key, transactions) ->
                MonthSpending(
                    year = key / MONTHS_PER_YEAR,
                    month = key % MONTHS_PER_YEAR,
                    total = transactions.sumOf { it.amount },
                    transactions = transactions.sortedByDescending { it.date },
                )
            }
}

/** One month's activity within a budget bucket; [month] is 0-based ([Calendar.MONTH]). */
data class MonthSpending(
    val year: Int,
    val month: Int,
    val total: Double,
    val transactions: List<Transaction>,
)

/** Spending snapshot for the anchored month; [month] is 0-based ([Calendar.MONTH]). */
data class MonthlySummary(
    val year: Int,
    val month: Int,
    val isCurrentMonth: Boolean,
    val spend: Double,
    val previousSpend: Double,
    val income: Double,
    val breakdown: Map<BudgetType, Double>,
)
