#!/usr/bin/env bash
# Stop hook: this repo enforces detekt maxIssues: 0. If any .kt files under
# app/src/main have uncommitted changes when Claude finishes a turn, run
# detekt and hand failures back so Claude can fix them before ending.
set -euo pipefail

root="$(git rev-parse --show-toplevel 2>/dev/null || echo .)"
cd "$root"

changed_kt="$(git status --porcelain -- app/src/main/java 2>/dev/null | grep -E '\.kt$' || true)"
if [ -z "$changed_kt" ]; then
  exit 0
fi

if output="$(./gradlew detekt --console=plain 2>&1)"; then
  exit 0
fi

jq -n --arg out "$output" '{
  decision: "block",
  reason: ("detekt found issues in changed Kotlin files (this repo enforces maxIssues: 0). Fix them before finishing the turn:\n\n" + $out)
}'
