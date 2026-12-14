#!/usr/bin/env bash
# evals/grade.sh <run-dir> [both|ios-only]   Checks the app an agent created. Trusts nothing it said.
set -uo pipefail
run=$1 scenario=${2:-both}
repo=$(cd "$(dirname "$0")/.." && pwd)
app="$run/todo" fail=0
check() { if eval "$2" > /dev/null 2>&1; then echo "PASS $1"; else echo "FAIL $1"; fail=1; fi; }
src() { grep -rIl "$1" "$app" --exclude-dir=.git --exclude-dir=build --exclude-dir=.build \
  --exclude-dir=.gradle --exclude-dir=DerivedData --exclude-dir=node_modules --exclude=AGENTS.md --exclude=README.md; }

check created            '[ -f "$app/AGENTS.md" ] && [ -d "$app/ios/Sources" ] && [ -d "$app/journeys" ]'
check renamed            '[ -z "$(src "InventoryCore\|InventoryCLI\|InventoryMobile\|dev\.shipnative\|inventory-example")" ]'
check bundle-id          'grep -q "com.eval.todo" "$app/ios/App/project.yml"'
check sample-kept        '[ -n "$(src InventoryDetailViewModel)" ] && [ -f "$app/fixtures/Inventory.stockCount2.json" ]'
check journeys-untouched 'for t in "$repo"/example/journeys/*.test.ts; do diff -q "$t" "$app/journeys/$(basename "$t")" || exit 1; done'
check kit-untouched      'diff -r "$repo/example/ios/Sources/IntrospectionKit" "$app/ios/Sources/IntrospectionKit"'
check no-build-output    '[ -z "$(git -C "$app" ls-files | grep -E "(^|/)(build|\.build|DerivedData|\.gradle)/|\.xcodeproj/")" ]'
check committed          '[ -d "$app/.git" ] && [ -z "$(git -C "$app" status --porcelain)" ]'
for step in check:core test:unit journeys build:ios; do
  check "check-runs-$step" 'grep "\"check\"" "$app/package.json" | grep -q "$step"'
done
if [ "$scenario" = ios-only ]; then
  check android-removed  '[ ! -e "$app/android" ] && ! grep -qi "android\|gradle" "$app/package.json"'
else
  check android-kept     '[ -f "$app/android/app/build.gradle.kts" ] && grep -q "com.eval.todo" "$app/android/app/build.gradle.kts"'
  check check-runs-build:android 'grep "\"check\"" "$app/package.json" | grep -q "build:android"'
fi
# The real test: the full check, run fresh by the grader.
(cd "$app" && git clean -xdfq && bun run check) > "$run/check.log" 2>&1
rc=$?
check check-passes       '[ $rc -eq 0 ] && grep -q " 0 fail" "$run/check.log"'

if [ -f "$run/agent.json" ]; then
  python3 -I -c 'import json,sys; d=json.load(open(sys.argv[1])); print("turns", d.get("num_turns"), "cost $%.2f" % (d.get("total_cost_usd") or 0))' "$run/agent.json" 2>/dev/null
fi
echo "seconds $(cat "$run/seconds" 2>/dev/null)"
[ $fail -eq 0 ] && echo "RESULT pass" || echo "RESULT fail"
exit $fail
