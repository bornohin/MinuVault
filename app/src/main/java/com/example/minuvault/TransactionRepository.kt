package com.example.minuvault

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import java.util.Calendar
import kotlinx.coroutines.flow.Flow

enum class BudgetType {
    Needs, Wants, Savings, Income
}

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey val id: String,
    val title: String,
    val merchant: String,
    val amount: Double,
    val date: Long,
    val category: String,
    val budgetType: BudgetType,
    val notes: String? = null,
)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllFlow(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAll(): List<Transaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<Transaction>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

private const val DAY_IN_MS = 86400000L
private const val SALARY_AMOUNT = 4500.0
private const val RENT_AMOUNT = 1200.0
private const val GROCERIES_AMOUNT = 145.20
private const val GROCERIES_PREV_AMOUNT = 132.0
private const val ELECTRICITY_AMOUNT = 85.0
private const val STARBUCKS_AMOUNT = 5.45
private const val NETFLIX_AMOUNT = 15.99
private const val CINEMA_AMOUNT = 24.50
private const val SAVINGS_AMOUNT = 500.0
private const val SUSHI_AMOUNT = 85.45
private const val DAYS_AGO_2 = 2L
private const val DAYS_AGO_3 = 3L
private const val DAYS_AGO_4 = 4L
private const val DAYS_AGO_5 = 5L
private const val DAYS_AGO_10 = 10L

object TransactionRepository {
    private var db: AppDatabase? = null
    private var dao: TransactionDao? = null

    fun init(context: Context) {
        if (db == null) {
            db = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java, 
                "minu_vault_db"
            ).fallbackToDestructiveMigration().build()
            dao = db?.transactionDao()
        }
    }

    suspend fun ensureSampleData() {
        val current = dao?.getAll() ?: emptyList()
        if (current.isEmpty()) {
            val calendar = Calendar.getInstance()
            val now = calendar.timeInMillis
            val samples = mutableListOf<Transaction>()
            
            samples.addAll(createCurrentMonthSamples(now))
            calendar.add(Calendar.MONTH, -1)
            samples.addAll(createPreviousMonthSamples(calendar.timeInMillis))
            
            dao?.insertAll(samples)
        }
    }

    private fun createCurrentMonthSamples(now: Long): List<Transaction> {
        val s1 = Transaction("1", "Salary", "Employer Corp", SALARY_AMOUNT, now, "Salary", BudgetType.Income)
        val s2 = Transaction("2", "Rent", "PropMgmt", RENT_AMOUNT, now, "Housing", BudgetType.Needs)
        val s3 = Transaction(
            "3", "Groceries", "Whole Foods", GROCERIES_AMOUNT, 
            now - (DAY_IN_MS * DAYS_AGO_2), "Food", BudgetType.Needs, "Weekly"
        )
        val s4 = Transaction(
            "4", "Electricity", "Utility Co", ELECTRICITY_AMOUNT, 
            now - (DAY_IN_MS * DAYS_AGO_5), "Bills", BudgetType.Needs
        )
        val s5 = Transaction("5", "Dining", "Starbucks", STARBUCKS_AMOUNT, now - DAY_IN_MS, "Dining", BudgetType.Wants)
        val s6 = Transaction(
            "6", "Streaming", "Netflix", NETFLIX_AMOUNT, 
            now - (DAY_IN_MS * DAYS_AGO_10), "TV", BudgetType.Wants
        )
        val s7 = Transaction(
            "7", "Cinema", "AMC", CINEMA_AMOUNT, 
            now - (DAY_IN_MS * DAYS_AGO_3), "Movies", BudgetType.Wants, "Night"
        )
        val s8 = Transaction("8", "Savings", "Chase", SAVINGS_AMOUNT, now, "Invest", BudgetType.Savings)
        
        return listOf(s1, s2, s3, s4, s5, s6, s7, s8)
    }

    private fun createPreviousMonthSamples(prevTime: Long): List<Transaction> {
        val s1 = Transaction("101", "Salary", "Employer Corp", SALARY_AMOUNT, prevTime, "Salary", BudgetType.Income)
        val s2 = Transaction("102", "Rent", "PropMgmt", RENT_AMOUNT, prevTime, "Housing", BudgetType.Needs)
        val s3 = Transaction(
            "103", "Groceries", "Whole Foods", GROCERIES_PREV_AMOUNT, 
            prevTime - (DAY_IN_MS * DAYS_AGO_2), "Food", BudgetType.Needs
        )
        val s4 = Transaction(
            "105", "Dining", "Sushi Zen", SUSHI_AMOUNT, 
            prevTime - (DAY_IN_MS * DAYS_AGO_4), "Dining", BudgetType.Wants
        )
        return listOf(s1, s2, s3, s4)
    }

    fun getAllFlow(): Flow<List<Transaction>> = dao?.getAllFlow() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    
    suspend fun getAll(): List<Transaction> = dao?.getAll() ?: emptyList()

    suspend fun insertTransactions(list: List<Transaction>) {
        dao?.insertAll(list)
    }

    suspend fun getThisMonthSpend(): Double {
        val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
        val all = getAll()
        return all.filter { 
            isSameMonth(it.date, currentMonth) && it.budgetType != BudgetType.Income
        }.sumOf { it.amount }
    }

    suspend fun getLastMonthSpend(): Double {
        val calPrev = Calendar.getInstance()
        calPrev.add(Calendar.MONTH, -1)
        val prevMonth = calPrev.get(Calendar.MONTH)
        val all = getAll()
        return all.filter { 
            isSameMonth(it.date, prevMonth) && it.budgetType != BudgetType.Income
        }.sumOf { it.amount }
    }

    private fun isSameMonth(timestamp: Long, targetMonth: Int): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.MONTH) == targetMonth
    }

    suspend fun getBudgetTypeBreakdown(): Map<BudgetType, Double> {
        val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
        val all = getAll()
        val res = all.filter { isSameMonth(it.date, currentMonth) && it.budgetType != BudgetType.Income }
        return res.groupBy { it.budgetType }.mapValues { it.value.sumOf { tx -> tx.amount } }
    }
}
