#!/usr/bin/env bash
# Counts unit-test results per module and target from the JUnit XML that Gradle writes, and fails
# when an expected module/target is missing, ran 0 tests, has a different count than expected, or
# when any test anywhere failed. "BUILD SUCCESSFUL" alone is not evidence: a target with no test
# sources passes as NO-SOURCE, and Gradle's failOnNoDiscoveredTests does not cover iOS native tests.
#
# Usage:
#   scripts/test-counts.sh                      # check the default expectations below (exact counts = README table)
#   scripts/test-counts.sh shared:testAndroidHostTest core/data:jvmTest=38   # check these instead
#   ORATIO_EXPECTED_TESTS="core/data:jvmTest core/data:iosSimulatorArm64Test" scripts/test-counts.sh
#
# Expectation format: <module dir>:<test task dir>[=<exact test count>]
# Honest run (no stale results, no build cache):
#   rm -rf */build/test-results core/*/build/test-results && ./gradlew allTests --no-build-cache && scripts/test-counts.sh
set -euo pipefail

cd "$(dirname "$0")/.."

# Exact counts, kept equal to the README "예상 테스트 수" table: a test class that silently stops
# running (or a new one) shows up as COUNT. Update both together when tests are added or removed.
DEFAULT_EXPECTED="
core/liturgy:jvmTest=117
core/liturgy:iosSimulatorArm64Test=111
core/designsystem:testAndroidHostTest=69
core/designsystem:iosSimulatorArm64Test=96
core/data:jvmTest=113
core/data:iosSimulatorArm64Test=108
shared:testAndroidHostTest=165
shared:iosSimulatorArm64Test=162
"

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
  sed -n '2,15p' "$0" | sed 's/^# \{0,1\}//'
  exit 0
fi

if [[ $# -gt 0 ]]; then
  expected="$*"
else
  expected="${ORATIO_EXPECTED_TESTS:-$DEFAULT_EXPECTED}"
fi

# One line per XML file: <module> <target> <tests> <failures+errors> <skipped>
attribute() { sed -n "s/.* $1=\"\([0-9]*\)\".*/\1/p" <<<"$2"; }
rows=""
shopt -s nullglob
for file in */build/test-results/*/TEST-*.xml core/*/build/test-results/*/TEST-*.xml; do
  module="${file%%/build/test-results/*}"
  rest="${file#*/build/test-results/}"
  target="${rest%%/*}"
  suite="$(grep -m1 -o '<testsuite [^>]*' "$file" || true)"
  if [[ -z "$suite" ]]; then
    echo "error: no <testsuite> in $file" >&2
    exit 1
  fi
  tests="$(attribute tests "$suite")"
  failures="$(attribute failures "$suite")"
  errors="$(attribute errors "$suite")"
  skipped="$(attribute skipped "$suite")"
  rows+="$module $target ${tests:-0} $(( ${failures:-0} + ${errors:-0} )) ${skipped:-0}"$'\n'
done

summary="$(printf '%s' "$rows" | awk 'NF {
    key = $1 " " $2; files[key]++; tests[key] += $3; failed[key] += $4; skipped[key] += $5
  } END { for (key in tests) print key, files[key], tests[key], failed[key], skipped[key] }' | sort)"

printf '%-20s %-26s %6s %6s %8s %8s\n' module target files tests failures skipped
printf '%s\n' "$summary" | awk 'NF {
    printf "%-20s %-26s %6d %6d %8d %8d\n", $1, $2, $3, $4, $5, $6
    total += $4; failed += $5; skipped += $6
  } END { printf "%-20s %-26s %6s %6d %8d %8d\n", "TOTAL", "", "", total, failed, skipped }'

problems=0
for expectation in $expected; do
  spec="${expectation%%=*}"
  module="${spec%%:*}"
  target="${spec#*:}"
  count=""
  [[ "$expectation" == *=* ]] && count="${expectation#*=}"
  row="$(printf '%s\n' "$summary" | awk -v m="$module" -v t="$target" '$1 == m && $2 == t')"
  if [[ -z "$row" ]]; then
    echo "MISSING  $module:$target — no test results (did the task run?)" >&2
    problems=$((problems + 1))
    continue
  fi
  tests="$(awk '{print $4}' <<<"$row")"
  if [[ "$tests" -eq 0 ]]; then
    echo "EMPTY    $module:$target — 0 tests" >&2
    problems=$((problems + 1))
  elif [[ -n "$count" && "$tests" -ne "$count" ]]; then
    echo "COUNT    $module:$target — $tests tests, expected $count" >&2
    problems=$((problems + 1))
  fi
done

failed_rows="$(printf '%s\n' "$summary" | awk 'NF && $5 > 0 { print "FAILED   " $1 ":" $2 " — " $5 " failed" }')"
if [[ -n "$failed_rows" ]]; then
  printf '%s\n' "$failed_rows" >&2
  problems=$((problems + 1))
fi

if [[ $problems -gt 0 ]]; then
  echo "test-counts: $problems problem(s)" >&2
  exit 1
fi
echo "test-counts: OK"
