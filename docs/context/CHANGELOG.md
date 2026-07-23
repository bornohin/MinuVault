# MinuVault — Changelog

Generated from `git log`. Regenerate with:
```sh
git log --date=short --pretty=format:"%ad %h %s"
```

## Unreleased (branch `2026-08-07-gemini-nano`)

Uncommitted work wiring up the Gemini Nano (AICore) runtime:

- `gradle/libs.versions.toml`, `app/build.gradle.kts` — new `mlkit-genai-prompt`
  dependency (`com.google.mlkit:genai-prompt:1.0.0-beta2`)
- `AndroidManifest.xml` — `<uses-library android:name="com.google.android.aicore" android:required="false">`
- `InferenceEngine.kt` (+50), `ModelManager.kt` (+116/-), `ChatViewModel.kt`
  (+114/-), `TransactionRepository.kt` (+10/-), `app/src/main/cpp/minuvault-jni.cpp` (+11/-)

No new commits landed since the last `/update-context` run — same 14 commits
as before.

## 2026-07-08

- `fe5d73a` Add Claude Code automations: privacy/vendor guard hooks,
  detekt-on-stop, privacy-audit skill, release-checklist skill,
  privacy-reviewer subagent, context7 MCP
- `c8ae36c` Fix MediaPipe SIGSEGV: prompt exceeded maxTokens; ship Gemma 3 GPU
- `22bb8f7` Add MediaPipe GPU runtime with Qwen 1.5B INT8 LiteRT model option
- `5bea346` Disable Android Auto Backup — transaction data was reaching the cloud
- `9970fd3` Add month navigation and multi-model support (Qwen 1.5B/3B, Phi-3 Mini)

## 2026-07-07

- `7d1f013` Overhaul UI to match dark-mode design spec with Canvas charts
- `6b29c19` Add punctuation-insensitive fuzzy search and budget month breakdowns
- `aedcf7b` Fix dashboard month anchoring, LLM context starvation, and IME gap
- `53cf863` Parse credit-card statements with yearless dates and sign-aware amounts
- `b894fe6` Add offline OCR fallback for scanned bank statements
- `2397c4b` Add README and CI workflow (detekt + unit tests)
- `4a6a1a2` Complete FTUE, statement import, settings, and AI chat features
- `c5b8faa` Rename MinuValut -> MinuVault across package, native lib, gradle config, and project folder
- `c583bb0` Checkpoint: initial state before MinuValut -> MinuVault rename and cleanup
