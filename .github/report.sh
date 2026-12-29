#!/bin/bash
# Runs a command and shows its errors as annotations on the workflow run.
set -uo pipefail
log=$(mktemp)
"$@" 2>&1 | tee "$log"
code=${PIPESTATUS[0]}
if [ "$code" != 0 ]; then
  grep -E '^e: |error:|went wrong|FAILED$|AssertionError' -A2 "$log" | sort -u | head -25 |
    while IFS= read -r line; do echo "::error::$line"; done
fi
exit "$code"
