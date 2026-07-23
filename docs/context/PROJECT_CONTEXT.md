# MinuVault — Project Context

**Repo:** https://github.com/bornohin/MinuVault (remote `origin`)

## What Is This?

A 100% offline, on-device personal finance Android app. It parses PDF/CSV
bank statements, categorizes spending with the 50/30/20 budgeting rule, and
answers questions about the user's money with a local LLM. No cloud, no
analytics, no accounts — transaction data never leaves the phone (the model
weights download is the sole network call).

## Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3 (ViewModel + StateFlow)
- **Storage:** Room over SQLite with an FTS5 virtual table (fuzzy search)
- **PDF parsing:** PdfBox-Android; OCR fallback for scanned statements via
  `PdfRenderer` + ML Kit Text Recognition (bundled, offline model)
- **AI inference:** three interchangeable runtimes behind `InferenceEngine`
  (`app/src/main/java/com/example/minuvault/InferenceEngine.kt`):
  - `LlamaCppEngine` — GGUF models via a C++/JNI bridge to vendored
    llama.cpp (`app/src/main/cpp/`)
  - `MediaPipeEngine` — LiteRT models on GPU (MediaPipe tasks-genai)
  - `GeminiNanoEngine` — Google's system on-device model via AICore
- **Static analysis:** detekt, `maxIssues: 0` (zero-findings policy)
- Min SDK 26, target SDK 35, `arm64-v8a` only (native llama.cpp requirement),
  JDK 21

## Current Status

**Phase:** Active development, on branch `2026-08-07-gemini-nano`
**Last updated:** 2026-07-22 (no new commits since prior generation; uncommitted diff re-verified)

Working tree has uncommitted changes wiring up the Gemini Nano runtime end
to end:
- `gradle/libs.versions.toml` / `app/build.gradle.kts` — adds the
  `mlkit-genai-prompt` dependency (`com.google.mlkit:genai-prompt:1.0.0-beta2`)
- `AndroidManifest.xml` — adds `<uses-library android:name="com.google.android.aicore" android:required="false">`
- `InferenceEngine.kt` (+50 lines), `ModelManager.kt` (+116/-), `ChatViewModel.kt`
  (+114/-), `TransactionRepository.kt` (+10/-), `minuvault-jni.cpp` (+11/-) —
  supporting engine/state/repository changes

None of this is committed yet.

## Available AI Models (`ModelManager.kt`)

| Model | Runtime | Notes |
| --- | --- | --- |
| Gemini Nano | GeminiNano (AICore) | No download through the app; device-dependent availability |
| Gemma 3 1B | MediaPipe (GPU) | Fastest option; requires accepting Gemma license on HF |
| Qwen 2.5 1.5B | LlamaCpp | GGUF |
| Qwen 2.5 3B | LlamaCpp | **Default model**, GGUF |
| Phi-3 Mini 3.8B | LlamaCpp | GGUF |
| Gemma 2 2B | LlamaCpp | GGUF |

## Privacy Model (do not regress these)

- `android:allowBackup="false"` — Auto Backup disabled so financial data
  can't reach cloud backups (see `AndroidManifest.xml` comment).
- Only network call: one-time HTTPS model weights download.
- Imported PDFs/CSVs are copied to app-private cache, parsed on-device, then
  securely shredded (`SecureShredder.kt` — overwrite, rename, delete).
- Duplicate-safe imports via content-hashed transactions
  (`transaction_hash`, unique-indexed).
- A `privacy-reviewer` subagent and `privacy-audit` skill exist in this repo
  (see `.claude/`) — run them before committing changes that touch
  networking, logging, backups, or third-party SDKs.

## Files to Read First (Priority Order)

1. `README.md` — canonical overview (note: may lag behind the multi-model /
   multi-runtime reality now in `ModelManager.kt` / `InferenceEngine.kt`)
2. `app/src/main/java/com/example/minuvault/InferenceEngine.kt` — runtime
   abstraction (LlamaCpp / MediaPipe / GeminiNano)
3. `app/src/main/java/com/example/minuvault/ModelManager.kt` — model
   catalog, download/verify/delete lifecycle
4. `app/src/main/java/com/example/minuvault/TransactionRepository.kt` /
   `AppDatabase.kt` — Room + FTS5 data layer
5. `app/src/main/java/com/example/minuvault/StatementImporter.kt` /
   `StatementParser.kt` — PDF/CSV ingestion
6. `app/src/main/AndroidManifest.xml` — privacy-relevant manifest flags

## Don't Read Unless Needed

- `app/src/main/cpp/llama.cpp/` — vendored upstream llama.cpp source tree
- `app/build/`, `.gradle/`, `.kotlin/` — build artifacts
- `app/src/main/assets/test_staements/` — sample statements for manual testing

## Open Threads / Likely Next Steps

- Reconcile `README.md` with the current multi-runtime architecture (it
  still describes a single Qwen 2.5 3B / llama.cpp-only setup).
- Land and commit the in-progress Gemini Nano branch changes.

## Questions to Ask Claude

- "Does the Gemini Nano runtime respect the same privacy invariants as the
  llama.cpp path?"
- "Should README.md be updated to reflect the multi-model catalog?"
- "Are there detekt/test regressions from the uncommitted changes?"
