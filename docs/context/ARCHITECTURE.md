# MinuVault — Architecture

## System Overview

```
                     ┌─────────────────────────┐
                     │   PDF / CSV statement    │
                     │  (system file picker)    │
                     └────────────┬─────────────┘
                                  ▼
                     ┌─────────────────────────┐
                     │   StatementImporter.kt   │
                     │  copy to private cache    │
                     └────────────┬─────────────┘
                                  ▼
                ┌──────────────────────────────────┐
                │        StatementParser.kt          │
                │  PdfBox-Android text extraction    │
                │  ── image-only pages? ──►          │
                │     PdfRenderer + ML Kit OCR        │
                │     (OcrTextExtractor.kt, offline)  │
                └────────────────┬───────────────────┘
                                  ▼
                     ┌─────────────────────────┐
                     │     SecureShredder.kt     │
                     │ overwrite → rename → del  │
                     │  (raw statement destroyed) │
                     └────────────┬─────────────┘
                                  ▼
        ┌───────────────────────────────────────────────┐
        │      TransactionRepository.kt / AppDatabase.kt   │
        │   Room + SQLite, FTS5 virtual table for search    │
        │   content-hash unique index → duplicate-safe       │
        └───────────────────────┬───────────────────────┘
                                  ▼
      ┌──────────────┬──────────────────┬────────────────────┐
      ▼              ▼                  ▼                     ▼
DashboardScreen  LedgerScreen      ChatScreen            SettingsScreen
(DashboardVM)    (LedgerVM)        (ChatVM)              (SettingsVM)
                                        │
                                        ▼
                          ┌───────────────────────────┐
                          │      InferenceEngine        │
                          │  (interface, 3 impls)        │
                          ├───────────────┬─────────────┤
                          │ LlamaCppEngine │  MediaPipeEngine │ GeminiNanoEngine
                          │ JNI → llama.cpp │  LiteRT (GPU)    │ AICore (system)
                          │ GGUF models     │  Gemma 3 1B      │ no local file
                          └───────────────┴─────────────┴──────┘
                                        ▲
                                        │
                          ┌───────────────────────────┐
                          │       ModelManager.kt        │
                          │  model catalog, HTTPS         │
                          │  download/verify/delete        │
                          │  (except GeminiNano → AICore)  │
                          └───────────────────────────┘
```

## Module Responsibilities

| File | Responsibility |
| --- | --- |
| `MainActivity.kt` | Compose host, navigation |
| `ui/screens/` | Onboarding, ModelSetup, Dashboard, Ledger, Chat, Settings screens |
| `ui/components/` | Shared composables (`Charts.kt` — Canvas-based, `Common.kt`) |
| `ui/theme/` | Material 3 theme (slate blue / sage green palette) |
| `DashboardViewModel.kt` | Monthly spend, MoM trend, 50/30/20 allocation |
| `LedgerViewModel.kt` | Transaction list, FTS5 fuzzy search, import trigger |
| `ChatViewModel.kt` | Drives `InferenceEngine` with recent-transaction context |
| `SettingsViewModel.kt` / `SettingsRepository.kt` | Theme, model management, custom budget categories, wipe data |
| `InferenceEngine.kt` | Runtime abstraction: `LlamaCppEngine`, `MediaPipeEngine`, `GeminiNanoEngine` |
| `ModelManager.kt` | Model catalog (`ModelSpec` list), `ModelState` machine, download/verify/delete |
| `LlamaEngine.kt` | Kotlin surface over the JNI bridge |
| `app/src/main/cpp/minuvault-jni.cpp` + `app/src/main/cpp/llama.cpp/` | Native inference (vendored llama.cpp) |
| `StatementImporter.kt` / `StatementParser.kt` | PDF/CSV ingestion, sign-aware amount + yearless-date parsing |
| `OcrTextExtractor.kt` | ML Kit-based OCR fallback for scanned statements |
| `SecureShredder.kt` | Overwrite-then-delete for imported statement files |
| `TransactionRepository.kt` / `AppDatabase.kt` / `TransactionModels.kt` | Room persistence, FTS5 search |
| `DemoDataSeeder.kt` | Populates demo transactions for onboarding/testing |

## Key Design Decisions

- **Three inference runtimes behind one interface** so the app can offer a
  fast GPU option (MediaPipe), a broad-compatibility CPU option (llama.cpp
  GGUF), and a zero-download system option (Gemini Nano/AICore) — user picks
  in `SettingsScreen` / `ModelSetupScreen`.
- **Shred-after-parse**: the imported PDF/CSV itself is never retained;
  only structured `Transaction` rows survive, keyed by a content hash so
  re-imports don't duplicate rows.
- **`allowBackup=false`** is a deliberate, commented invariant in the
  manifest — Auto Backup was previously leaking transaction data to the
  cloud (see commit `5bea346`).
- **`arm64-v8a`-only** build because llama.cpp is compiled natively via
  NDK/CMake; this bounds device compatibility but avoids multi-ABI native
  binary bloat.
