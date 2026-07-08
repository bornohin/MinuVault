---
name: privacy-audit
description: Audit changed or specified files against MinuVault's privacy invariant (offline-only, no analytics, no accounts, no cloud backup of transaction data). Use before committing changes that touch networking, logging, backups, or third-party SDKs, or whenever the user asks for a privacy review.
---

# Privacy audit

MinuVault's entire product promise (see README.md "Privacy model") is:

- **No cloud, no analytics, no accounts.** Transactions, chat history, and settings live only in app-private storage.
- **The single permitted network call** is the one-time, user-initiated HTTPS download of an AI model, performed only from `ModelManager.kt`.
- **`android:allowBackup="false"`** in `AndroidManifest.xml` — this was flipped off deliberately (commit `5bea346`) after transaction data was found reaching cloud backups. Never re-enable it without explicit user sign-off.
- **Imported statements are shredded** (`SecureShredder.kt`) — overwritten, renamed, then deleted after parsing.
- Logging (`Log.*`) must never include transaction amounts, merchant/description text, account numbers, or chat content — only structural/error info.

## What to check

Given a diff (default: `git diff` against the merge-base, or files the user names):

1. **Network calls** — any `http`/`https` URL, `HttpURLConnection`, `OkHttp`, `Retrofit`, `URL(...).openStream()`, etc. outside `ModelManager.kt`. Flag any new network client, any new remote endpoint, or plain `http://`.
2. **Analytics / crash reporting SDKs** — `Firebase`, `Crashlytics`, `Analytics`, `Mixpanel`, `Amplitude`, `Sentry`, or new Gradle dependencies that look like telemetry.
3. **Backup / cloud sync** — `android:allowBackup`, `android:fullBackupContent`, `android:dataExtractionRules`, `BackupAgent`, WorkManager jobs that sync to a server, `ContentResolver` sync adapters.
4. **Logging of sensitive data** — `Log.d/i/w/e/v` or `println` calls whose arguments include transaction fields (amount, description, merchant, category), full chat messages, or parsed PDF/CSV content. Structural logs (counts, error types, file names) are fine.
5. **New permissions** in `AndroidManifest.xml` — anything beyond what's already declared, especially `INTERNET`-adjacent or location/contacts permissions.
6. **Third-party dependency additions** in `app/build.gradle.kts` / `gradle/libs.versions.toml` — check what the library does before approving; offline-only libraries (parsing, UI, local DB) are fine, anything with a "send events to our servers" SDK is not.
7. **Model download path** — confirm `ModelManager.kt`'s `require(url.protocol == "https")` guard (or equivalent) is intact if that file changed.

## Output

Report findings as a short list: file, line, what was found, why it violates (or doesn't) the privacy invariant, and a suggested fix. If nothing is found, say so explicitly rather than staying silent — a clean audit is a useful signal too. Don't speculate about intent; just report what the code does.
