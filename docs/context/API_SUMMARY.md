# MinuVault — Internal API Summary

MinuVault has no network API surface (privacy model forbids it). "API" here
means the public interfaces between modules — what a ViewModel or UI screen
calls into.

## `InferenceEngine` (`InferenceEngine.kt`)

```kotlin
interface InferenceEngine {
    fun load(context: Context, modelPath: String): Boolean
    fun completion(prompt: String): String
    fun unload()
}
```

Implementations: `LlamaCppEngine` (JNI → llama.cpp, GGUF), `MediaPipeEngine`
(LiteRT/GPU), `GeminiNanoEngine` (AICore, `modelPath` unused — model isn't a
local file). `ChatViewModel` selects an implementation based on the active
`ModelSpec.runtime`.

## `ModelManager` (`ModelManager.kt`)

- `models: List<ModelSpec>` — static catalog of the 6 available models
  (id, displayName, runtime, url, promptTemplate, description)
- `ModelState` sealed class — `NotDownloaded`, `Checking`, `Downloading`,
  `Ready`, `Error`
- Download/verify/delete lifecycle per model id; drives HTTPS download for
  GGUF/LiteRT models, or AICore's own fetch flow for Gemini Nano
- `activeModelId: StateFlow<String>` — default `"qwen2.5-3b"`

## `TransactionRepository` (`TransactionRepository.kt`)

| Function | Purpose |
| --- | --- |
| `init(context)` | Opens/attaches the Room database |
| `ensureDefaultCategories()` | Seeds default budget categories on first run |
| `getAllFlow(): Flow<List<Transaction>>` | Reactive full transaction list |
| `getAll(): List<Transaction>` | One-shot full transaction list |
| `hasData(): Boolean` | Whether any transactions exist |
| `insertTransactions(list): Int` | Bulk insert, dedup via content hash |
| `wipeAllTransactions()` | Deletes all transaction rows |
| `search(query): List<Transaction>` | FTS5 fuzzy search with LIKE fallback |
| `getCategoriesFlow()` / `getCategories()` | Budget category access |
| `saveCategory(category)` / `deleteCategory(category)` | Category CRUD |
| `getDataMonthRange(): IntRange` | Earliest–latest month with data |
| `getMonthlySummary(anchorKey): MonthlySummary` | Spend + 50/30/20 breakdown for a month |
| `getBudgetTypeMonths(type): List<MonthSpending>` | Per-month spend by budget type |

Data classes: `MonthSpending`, `MonthlySummary` (defined at bottom of file).

## `AppDatabase` (`AppDatabase.kt`)

- Room database exposing `transactionDao()` and `categoryDao()`
- Manual FTS5 virtual table install/migration (`install`, `dropAll`,
  `schemaIsCurrent`) alongside Room's own migration path

## `StatementImporter` / `StatementParser`

Ingests a picked PDF/CSV file, extracts text (OCR fallback via
`OcrTextExtractor` for scanned pages), parses transactions (sign-aware
amounts, yearless dates resolved against statement period), and hands the
raw file to `SecureShredder` once parsing completes.

## `SecureShredder`

Single responsibility: overwrite a file's bytes with random data then zeros,
rename it, and delete it — used on imported statement files after parsing so
no readable copy of the original PDF/CSV remains on disk.
