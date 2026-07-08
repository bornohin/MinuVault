#!/usr/bin/env bash
# PreToolUse guard for Edit/Write: blocks edits that would violate MinuVault's
# privacy invariant (README: "no cloud, no analytics, no accounts" -- the only
# permitted network call is the HTTPS model download in ModelManager.kt).
set -euo pipefail

input="$(cat)"
file_path="$(jq -r '.tool_input.file_path // empty' <<<"$input")"

[ -z "$file_path" ] && exit 0

case "$file_path" in
  *.kt|*.xml) ;;
  *) exit 0 ;;
esac

case "$file_path" in
  */test/*|*/androidTest/*|*Test.kt) exit 0 ;;
esac

new_text="$(jq -r '.tool_input.content // .tool_input.new_string // empty' <<<"$input")"
[ -z "$new_text" ] && exit 0

deny() {
  jq -n --arg reason "$1" '{
    hookSpecificOutput: {
      hookEventName: "PreToolUse",
      permissionDecision: "deny",
      permissionDecisionReason: $reason
    }
  }'
  exit 0
}

base="$(basename "$file_path")"

if [ "$base" != "ModelManager.kt" ]; then
  if grep -Eq 'Firebase|Crashlytics|Analytics' <<<"$new_text"; then
    deny "MinuVault is offline-only (README: no cloud, no analytics, no accounts). This edit references Firebase/Crashlytics/Analytics in $file_path. If this is intentional, make the change outside Claude Code and update the README's privacy claims to match."
  fi
  if grep -Eq 'http://[^"'"'"']+' <<<"$new_text" && ! grep -Eq 'http://(localhost|127\.0\.0\.1)' <<<"$new_text"; then
    deny "MinuVault only allows HTTPS network calls (the model download in ModelManager.kt). This edit introduces a plain http:// URL in $file_path."
  fi
fi

if [ "$base" == "AndroidManifest.xml" ]; then
  if grep -Eq 'android:allowBackup="true"' <<<"$new_text"; then
    deny "AndroidManifest.xml: allowBackup was deliberately set to false (see commit 5bea346 -- transaction data was reaching cloud backups). Flip this back only with explicit human review."
  fi

  existing_perms="$(grep -Eo 'uses-permission[^>]*android:name="[^"]+"' "$file_path" 2>/dev/null | grep -Eo 'android:name="[^"]+"' || true)"
  new_perms="$(grep -Eo 'uses-permission[^>]*android:name="[^"]+"' <<<"$new_text" | grep -Eo 'android:name="[^"]+"' || true)"

  if [ -n "$new_perms" ]; then
    while IFS= read -r perm; do
      [ -z "$perm" ] && continue
      if ! grep -Fq "$perm" <<<"$existing_perms"; then
        deny "AndroidManifest.xml: this adds a new permission ($perm) not already present in the manifest. MinuVault is offline-first -- confirm this is intended, then add it manually."
      fi
    done <<<"$new_perms"
  fi
fi

exit 0
