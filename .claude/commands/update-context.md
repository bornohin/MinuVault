---
description: Regenerate MinuVault's docs/context/* onboarding docs from the current repo state
---

Regenerate MinuVault's project-context documentation so it reflects the
repo's *current* state. This is the `project-context-generator` pattern
(originally from `claude-skills/project-context-generator/`), scoped to
this project.

## Files to update

- `docs/context/PROJECT_CONTEXT.md` — single-page overview
- `.project-state.json` — machine-readable file index and metadata
- `docs/context/ARCHITECTURE.md` — system design / data-flow diagram
- `docs/context/API_SUMMARY.md` — public interfaces between modules
- `docs/context/CHANGELOG.md` — generated from `git log`
- `BLOCKERS.md` — current known issues/drift

Do NOT touch `docs/context/SESSION_NOTES_TEMPLATE.md` — that's a static
template, not generated content.

## Steps

1. **Gather current facts, don't assume yesterday's still true:**
   - `git remote -v` for the repo URL
   - `git branch --show-current` and `git status --short` for branch/dirty state
   - `git log --date=short --pretty=format:"%ad %h %s" -30` for the changelog
   - `gradle/libs.versions.toml` and `app/build.gradle.kts` for dependency/version changes
   - `app/src/main/AndroidManifest.xml` for permissions/privacy flags
   - `app/src/main/java/com/example/minuvault/ModelManager.kt` for the current
     model catalog (`ModelSpec` list) — this has changed before and will again
   - `app/src/main/java/com/example/minuvault/InferenceEngine.kt` for the set
     of `InferenceEngine` implementations
   - `find app/src/main/java -name "*.kt"` for the current file/module list
   - `README.md` for any user-facing description that the generated docs
     should stay consistent with (flag drift, don't silently "fix" README)

2. **Rewrite each file above in place** using the same structure as the
   existing versions (read them first) — same section headings, same
   level of detail — but with facts re-verified against step 1, not copied
   from the old file. Prefer editing over full rewrites where only a few
   facts changed (e.g. new commits, new model entries, new source files).

3. **Update `.project-state.json`** — `lastUpdated`, `currentBranch`,
   `fileIndex.recent_changes` (from `git status --short`), and
   `fileIndex.critical`/`architecture`/`ui` if new files were added.

4. **Note drift, don't silently fix it elsewhere.** If `README.md` or other
   docs outside `docs/context/` have fallen out of sync with the code (e.g.
   a model list, a feature description), record it in `BLOCKERS.md` under
   "Known documentation drift" rather than editing those files yourself
   unless asked.

5. **Report a short summary** of what changed since the last generation
   (new commits, new/removed models, new source files, resolved or new
   drift) — don't just say "done."
