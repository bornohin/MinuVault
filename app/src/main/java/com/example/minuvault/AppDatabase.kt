package com.example.minuvault

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private const val TAG = "AppDatabase"

@Database(entities = [Transaction::class, Category::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
}

/** Adds the normalized search_blob column and backfills it for existing rows. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN search_blob TEXT NOT NULL DEFAULT ''")
        db.query("SELECT id, title, merchant FROM transactions").use { cursor ->
            while (cursor.moveToNext()) {
                val blob = buildSearchBlob(title = cursor.getString(1), merchant = cursor.getString(2))
                db.execSQL(
                    "UPDATE transactions SET search_blob = ? WHERE id = ?",
                    arrayOf(blob, cursor.getString(0)),
                )
            }
        }
        // The FTS mirror's schema changed; drop it so FtsSetup recreates it.
        FtsSetup.dropAll(db)
    }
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

    private const val COLUMNS = "title, merchant, category, notes, search_blob"
    private const val NEW_VALUES =
        "new.rowid, new.title, new.merchant, new.category, new.notes, new.search_blob"
    private const val OLD_VALUES =
        "old.rowid, old.title, old.merchant, old.category, old.notes, old.search_blob"

    fun install(db: SupportSQLiteDatabase) {
        try {
            if (!schemaIsCurrent(db)) dropAll(db)
            db.execSQL(
                "CREATE VIRTUAL TABLE IF NOT EXISTS transactions_fts USING fts5(" +
                    "$COLUMNS, content='transactions', content_rowid='rowid', tokenize='unicode61')"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS transactions_fts_ai AFTER INSERT ON transactions BEGIN " +
                    "INSERT INTO transactions_fts(rowid, $COLUMNS) VALUES ($NEW_VALUES); END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS transactions_fts_ad AFTER DELETE ON transactions BEGIN " +
                    "INSERT INTO transactions_fts(transactions_fts, rowid, $COLUMNS) " +
                    "VALUES ('delete', $OLD_VALUES); END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS transactions_fts_au AFTER UPDATE ON transactions BEGIN " +
                    "INSERT INTO transactions_fts(transactions_fts, rowid, $COLUMNS) " +
                    "VALUES ('delete', $OLD_VALUES); " +
                    "INSERT INTO transactions_fts(rowid, $COLUMNS) VALUES ($NEW_VALUES); END;"
            )
            db.execSQL("INSERT INTO transactions_fts(transactions_fts) VALUES ('rebuild')")
            available = true
        } catch (e: SQLiteException) {
            Log.w(TAG, "FTS5 unavailable, falling back to LIKE search", e)
            available = false
        }
    }

    /** True when the FTS table is absent or already has the current column set. */
    private fun schemaIsCurrent(db: SupportSQLiteDatabase): Boolean {
        val exists = db.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name='transactions_fts'"
        ).use { it.moveToFirst() }
        if (!exists) return true
        return runCatching {
            db.query("SELECT search_blob FROM transactions_fts LIMIT 0").use { }
            true
        }.getOrDefault(false)
    }

    fun dropAll(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TRIGGER IF EXISTS transactions_fts_ai")
        db.execSQL("DROP TRIGGER IF EXISTS transactions_fts_ad")
        db.execSQL("DROP TRIGGER IF EXISTS transactions_fts_au")
        db.execSQL("DROP TABLE IF EXISTS transactions_fts")
    }
}
