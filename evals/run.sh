#!/usr/bin/env bash
# evals/run.sh [model] [scenario]   scenario: both (default) | ios-only
# A fresh agent gets one prompt and this repository, creates an app, and grade.sh checks the result.
set -euo pipefail
model=${1:-haiku} scenario=${2:-both}
repo=$(cd "$(dirname "$0")/.." && pwd)
run="$repo/evals/runs/$(date +%m%d-%H%M%S)-$model-$scenario"
mkdir -p "$run"
prompt="Start a new app from $repo (follow the \"Start an app\" section of its README). Name it Todo, bundle id com.eval.todo. Create it at $run/todo."
[ "$scenario" = ios-only ] && prompt="$prompt I don't want Android."
echo "$prompt" > "$run/prompt.txt"
start=$(date +%s)
(cd "$run" && claude -p "$prompt" --model "$model" --add-dir "$repo" \
  --dangerously-skip-permissions --output-format json > agent.json 2> agent.err) || echo "agent exited with $?" >> "$run/agent.err"
echo $(( $(date +%s) - start )) > "$run/seconds"
"$repo/evals/grade.sh" "$run" "$scenario"
