package com.example.minuvault

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.flow.Flow

enum class BudgetType {
    Needs, Wants, Savings, Income
}

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["transaction_hash"], unique = true)],
)
data class Transaction(
    @PrimaryKey val id: String,
    val title: String,
    val merchant: String,
    val amount: Double,
    val date: Long,
    val category: String,
    val budgetType: BudgetType,
    val notes: String? = null,
    @ColumnInfo(name = "transaction_hash") val transactionHash: String,
    /** Normalized variants of title/merchant for fuzzy search; see [buildSearchBlob]. */
    @ColumnInfo(name = "search_blob", defaultValue = "") val searchBlob: String = "",
)

/**
 * Punctuation-insensitive search variants: each word with punctuation
 * stripped ("Wal-mart" → "walmart") plus punctuation-split tokens
 * ("TST*HESTIA" → "tst hestia"), so a query written either way matches.
 */
fun buildSearchBlob(title: String, merchant: String): String {
    val raw = "$title $merchant".lowercase(Locale.US)
    val splitTokens = raw.replace(Regex("[^a-z0-9]+"), " ").trim().split(" ")
    val joinedWords = raw.split(Regex("\\s+")).map { it.replace(Regex("[^a-z0-9]"), "") }
    return (splitTokens + joinedWords).filter { it.isNotBlank() }.distinct().joinToString(" ")
}

/**
 * Stable content hash used to automatically drop duplicate rows when the same
 * statement (or an overlapping one) is imported twice.
 */
fun transactionHash(date: Long, amount: Double, merchant: String, title: String): String {
    val amountText = String.format(Locale.US, "%.2f", amount)
    val raw = "$date|$amountText|${merchant.trim().lowercase()}|${title.trim().lowercase()}"
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
    return digest.joinToString("") { String.format(Locale.US, "%02x", it) }
}

/** A user-manageable spending category mapped onto a 50/30/20 bucket. */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey val name: String,
    val budgetType: BudgetType,
    val isDefault: Boolean = false,
)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllFlow(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAll(): List<Transaction>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(transactions: List<Transaction>): List<Long>

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    @RawQuery
    suspend fun searchRaw(query: SupportSQLiteQuery): List<Transaction>

    @Query(
        "SELECT * FROM transactions WHERE title LIKE :pattern OR merchant LIKE :pattern " +
            "OR category LIKE :pattern OR notes LIKE :pattern " +
            "OR search_blob LIKE :normPattern ORDER BY date DESC"
    )
    suspend fun searchLike(pattern: String, normPattern: String): List<Transaction>
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    fun getAllFlow(): Flow<List<Category>>

    @Query("SELECT * FROM categories")
    suspend fun getAll(): List<Category>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(category: Category)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<Category>)

    @Delete
    suspend fun delete(category: Category)
}
