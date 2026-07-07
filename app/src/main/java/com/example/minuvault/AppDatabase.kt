package com.example.minuvault

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

private const val TAG = "AppDatabase"

@Database(entities = [Transaction::class, Category::class], version = 2, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
}

/**
 * Creates an FTS5 virtual table mirroring the transactions table for fuzzy
 * full-text search, kept in sync via triggers. FTS5 availability varies by
 * device SQLite build, so creation failures are tolerated and search falls
 * back to LIKE queries (see [TransactionRepository.search]).
 */
object FtsSetup {
    var available: Boolean = false
        private set

    fun install(db: SupportSQLiteDatabase) {
        try {
            db.execSQL(
                "CREATE VIRTUAL TABLE IF NOT EXISTS transactions_fts USING fts5(" +
                    "title, merchant, category, notes, " +
                    "content='transactions', content_rowid='rowid', tokenize='unicode61')"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS transactions_fts_ai AFTER INSERT ON transactions BEGIN " +
                    "INSERT INTO transactions_fts(rowid, title, merchant, category, notes) " +
                    "VALUES (new.rowid, new.title, new.merchant, new.category, new.notes); END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS transactions_fts_ad AFTER DELETE ON transactions BEGIN " +
                    "INSERT INTO transactions_fts(transactions_fts, rowid, title, merchant, category, notes) " +
                    "VALUES ('delete', old.rowid, old.title, old.merchant, old.category, old.notes); END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS transactions_fts_au AFTER UPDATE ON transactions BEGIN " +
                    "INSERT INTO transactions_fts(transactions_fts, rowid, title, merchant, category, notes) " +
                    "VALUES ('delete', old.rowid, old.title, old.merchant, old.category, old.notes); " +
                    "INSERT INTO transactions_fts(rowid, title, merchant, category, notes) " +
                    "VALUES (new.rowid, new.title, new.merchant, new.category, new.notes); END;"
            )
            db.execSQL("INSERT INTO transactions_fts(transactions_fts) VALUES ('rebuild')")
            available = true
        } catch (e: SQLiteException) {
            Log.w(TAG, "FTS5 unavailable, falling back to LIKE search", e)
            available = false
        }
    }
}
