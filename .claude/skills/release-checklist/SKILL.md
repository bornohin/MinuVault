---
name: release-checklist
description: Cut a MinuVault release build - bump version, run detekt and unit tests, build the release APK, and summarize what changed. User-invoked only.
disable-model-invocation: true
---

# Release checklist

Run these steps in order, stopping to report if any step fails. Ask the user before each irreversible step (version bump commit, tag, push).

1. **Confirm clean tree.** `git status` — if there are uncommitted changes, ask the user whether to include them or stash first.
2. **Bump version.** In `app/build.gradle.kts`, increment `versionCode` (integer bump) and update `versionName` (semver). Ask the user for the new version if not specified.
3. **Static analysis.** Run `./gradlew detekt --console=plain` — this repo enforces `maxIssues: 0`. Fix or report any findings before continuing.
4. **Unit tests.** Run `./gradlew :app:testDebugUnitTest --console=plain`.
5. **Release build.** Run `./gradlew :app:assembleRelease --console=plain`. Note: `isMinifyEnabled = false` and the release build type currently reuses the debug signing config (see `app/build.gradle.kts`) — flag this to the user if they're planning to distribute outside their own devices, since a release intended for others typically needs a dedicated release signing key.
6. **Changelog.** Summarize commits since the last version bump (`git log <last-tag>..HEAD --oneline`) into a short changelog, grouped by feature/fix.
7. **Handoff.** Report the APK path (`app/build/outputs/apk/release/`), the changelog, and ask whether to commit the version bump and tag the release — do not commit or tag without explicit confirmation.
