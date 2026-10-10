#!/usr/bin/env bash
# Gradle이 쓰는 JUnit XML에서 모듈·타깃별 단위 테스트 결과를 세고, 기대한 모듈/타깃이 없거나
# 테스트가 0개 실행되었거나 기대한 개수와 다르거나, 어디서든 테스트가 하나라도 실패하면
# 실패 처리한다. "BUILD SUCCESSFUL"만으로는 증거가 아니다. 테스트 소스가 없는 타깃은
# NO-SOURCE로 통과하고, Gradle의 failOnNoDiscoveredTests는 iOS 네이티브 테스트를 다루지 않는다.
#
# 사용법:
#   scripts/test-counts.sh                      # 아래의 기본 기대값을 검사(정확한 개수 = README 표)
#   scripts/test-counts.sh shared:testAndroidHostTest core/data:jvmTest=38   # 대신 이것들을 검사
#   ORATIO_EXPECTED_TESTS="core/data:jvmTest core/data:iosSimulatorArm64Test" scripts/test-counts.sh
#
# 기대값 형식: <모듈 디렉터리>:<테스트 작업 디렉터리>[=<정확한 테스트 개수>]
# 정직한 실행(오래된 결과 없이, 빌드 캐시 없이):
#   rm -rf */build/test-results core/*/build/test-results && ./gradlew allTests --no-build-cache && scripts/test-counts.sh
set -euo pipefail

cd "$(dirname "$0")/.."

# 정확한 개수. README의 "예상 테스트 수" 표와 같게 유지한다. 조용히 실행되지 않게 된(또는 새로 생긴) 테스트
# 클래스는 COUNT에서 드러난다. 테스트를 추가하거나 지울 때 둘을 함께 고친다.
DEFAULT_EXPECTED="
core/liturgy:jvmTest=117
core/liturgy:iosSimulatorArm64Test=111
core/designsystem:testAndroidHostTest=69
core/designsystem:iosSimulatorArm64Test=103
core/data:jvmTest=113
core/data:iosSimulatorArm64Test=108
shared:testAndroidHostTest=212
shared:iosSimulatorArm64Test=207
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

# XML 파일당 한 줄: <모듈> <타깃> <테스트> <실패+오류> <건너뜀>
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
