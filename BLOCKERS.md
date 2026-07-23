# MinuVault — Blockers

No active blockers tracked.

## Known documentation drift (not a code blocker)

`README.md` describes a single-model, llama.cpp-only setup (`qwen2.5-3b.gguf`)
but the code (`ModelManager.kt`, `InferenceEngine.kt`) now supports six
models across three runtimes (llama.cpp, MediaPipe/GPU, Gemini Nano/AICore).
Worth reconciling before the next release so onboarding docs match reality.

## Template for new blockers

```markdown
### Title
- **Status:** investigating / blocked / resolved
- **Impact:** low / medium / high
- **Found:** YYYY-MM-DD
- **Details:**
- **Workaround (if any):**
```
