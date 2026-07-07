# MinuVault

[![CI](https://github.com/bornohin/MinuVault/actions/workflows/ci.yml/badge.svg)](https://github.com/bornohin/MinuVault/actions/workflows/ci.yml)

**100% offline, on-device personal finance.** MinuVault parses your PDF bank
statements, sorts your spending with the 50/30/20 budgeting rule, and answers
questions about your money with a local LLM — and none of it ever leaves your
phone.

## Privacy model

- **No cloud, no analytics, no accounts.** Transactions, chat history, and
  settings live only in app-private storage.
- **The single network call** the app can make is the one-time, user-initiated
  download of the AI model (`qwen2.5-3b.gguf`) over HTTPS. After that, the app
  is fully functional offline.
- **Imported statements are shredded.** A picked PDF/CSV is copied into
  app-private cache, parsed on-device, then overwritten with random data and
  zeros, renamed, and deleted. Only the parsed transactions survive.
- **Scanned statements stay private too.** Image-only PDFs are OCRed with ML
  Kit's bundled on-device model — the text never leaves the phone.
- **Duplicate-safe imports.** Every transaction carries a content hash
  (`transaction_hash`, unique-indexed), so re-importing an overlapping
  statement never creates duplicates.

## Features

- **Onboarding** explaining the privacy model, statement import, and the
  50/30/20 rule
- **Dashboard** with monthly spend, month-over-month trend, and
  Needs/Wants/Savings allocation
- **Ledger** with fuzzy full-text search (SQLite FTS5, LIKE fallback) and
  PDF/CSV statement import via the system file picker
- **Ask** — a chat assistant powered by Qwen 2.5 3B running on-device through
  llama.cpp, with your recent transactions as context
- **Settings** — light/dark/system theme, AI model management
  (download/delete/redownload), custom budget categories mapped onto the
  50/30/20 buckets, demo data, and wipe-all-transactions

## Tech stack

| Layer | Choice |
| --- | --- |
| UI | Kotlin, Jetpack Compose, Material 3 |
| State | ViewModel + StateFlow |
| Storage | Room over SQLite with an FTS5 virtual table |
| PDF parsing | PdfBox-Android (fully offline) |
| OCR for scanned PDFs | `PdfRenderer` page bitmaps + ML Kit Text Recognition (bundled model, offline) |
| AI inference | llama.cpp via a C++/JNI bridge, GGUF models |
| Static analysis | detekt (`maxIssues: 0`) |

Min SDK 26, target SDK 35, `arm64-v8a` only (required by the native llama.cpp
build). JDK 21.

## Building

```sh
./gradlew :app:assembleDebug
```

The first build compiles llama.cpp with the Android NDK/CMake and takes a
while; subsequent builds are incremental.

To use the AI assistant, launch the app and follow the model setup screen —
it downloads `qwen2.5-3b.gguf` (~2 GB) into the app's private files directory.
Everything except the Ask tab works without the model.

## Checks

```sh
./gradlew detekt                 # static analysis, zero-findings policy
./gradlew :app:testDebugUnitTest # unit tests
```

Both run in CI on every push and pull request.

## Project layout

```
app/src/main/java/com/example/minuvault/
├── ui/screens/        Onboarding, ModelSetup, Dashboard, Ledger, Chat, Settings
├── ui/components/     Shared composables
├── ui/theme/          Material 3 theme (slate blue / sage green palette)
├── ModelManager.kt    GGUF model lifecycle: check, download, verify, delete
├── StatementImporter.kt / StatementParser.kt   PDF/CSV ingestion
├── SecureShredder.kt  Overwrite-then-delete for imported statements
├── TransactionRepository.kt / AppDatabase.kt   Room + FTS5
├── LlamaEngine.kt     JNI surface for llama.cpp
└── app/src/main/cpp/  Native bridge + vendored llama.cpp
```
