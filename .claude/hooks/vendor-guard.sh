#!/usr/bin/env bash
# PreToolUse guard for Edit/Write: blocks edits inside the vendored llama.cpp
# tree, which is never hand-edited in this project.
set -euo pipefail

input="$(cat)"
file_path="$(jq -r '.tool_input.file_path // empty' <<<"$input")"

case "$file_path" in
  *app/src/main/cpp/llama.cpp/*)
    jq -n '{
      hookSpecificOutput: {
        hookEventName: "PreToolUse",
        permissionDecision: "deny",
        permissionDecisionReason: "app/src/main/cpp/llama.cpp/ is vendored third-party source and is never hand-edited in this project. Edit the bridge/glue code in app/src/main/cpp/ (outside the llama.cpp/ subfolder) instead, or update the vendoring pin/process if the vendored source itself needs to change."
      }
    }'
    ;;
esac

exit 0
