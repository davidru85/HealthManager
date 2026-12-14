#!/usr/bin/env bash
# Runs, locally and in the same order, every job the GitHub workflow runs.
# Mandatory before committing a task: a red job here is a red job on GitHub.
#
# Usage: tools/ci-local.sh [--keep-going]
set -uo pipefail

cd "$(dirname "$0")/.." || exit 1

KEEP_GOING=0
[ "${1:-}" = "--keep-going" ] && KEEP_GOING=1

# name|gradle command — mirrors .github/workflows/ci.yml. `test (…)` is the matrix.
JOBS=(
  "warm caches|:app:assembleDebug :app:testDebugUnitTest :core:database:testDebugUnitTest :core:healthconnect:testDebugUnitTest :core:designsystem:testDebugUnitTest :core:data:testDebugUnitTest :core:model:test :core:domain:test :core:testing:test :feature:onboarding:testDebugUnitTest :feature:dashboard:testDebugUnitTest :feature:metrics:testDebugUnitTest :feature:settings:testDebugUnitTest :feature:steps:testDebugUnitTest :feature:heartrate:testDebugUnitTest :feature:sleep:testDebugUnitTest :feature:weight:testDebugUnitTest :feature:calories:testDebugUnitTest :feature:exercise:testDebugUnitTest detekt"
  "rules|verifyProjectRules"
  "format|spotlessCheck"
  "detekt|detekt"
  "lint|lintDebug"
  "test (jvm)|:core:model:test :core:domain:test :core:testing:test"
  "test (core-android)|:core:database:testDebugUnitTest :core:healthconnect:testDebugUnitTest :core:designsystem:testDebugUnitTest"
  "test (data)|:core:data:testDebugUnitTest"
  "test (features)|:feature:onboarding:testDebugUnitTest :feature:dashboard:testDebugUnitTest :feature:metrics:testDebugUnitTest :feature:settings:testDebugUnitTest :feature:steps:testDebugUnitTest :feature:heartrate:testDebugUnitTest :feature:sleep:testDebugUnitTest :feature:weight:testDebugUnitTest :feature:calories:testDebugUnitTest :feature:exercise:testDebugUnitTest"
  "test (app)|:app:testDebugUnitTest"
  "coverage|koverVerify koverHtmlReport"
  "build|:app:assembleDebug :app:assembleRelease"
)

fail=0
for entry in "${JOBS[@]}"; do
  name="${entry%%|*}"
  cmd="${entry#*|}"
  printf '== %-22s ' "$name"
  if ./gradlew --quiet $cmd > "/tmp/ci-local-${name// /_}.log" 2>&1; then
    echo "PASS"
  else
    echo "FAIL   (log: /tmp/ci-local-${name// /_}.log)"
    fail=$((fail+1))
    [ "$KEEP_GOING" -eq 0 ] && { echo; echo "Stopped at '$name'. Re-run with --keep-going to see every failure."; exit 1; }
  fi
done

echo
if [ "$fail" -eq 0 ]; then
  git rev-parse HEAD > /tmp/ci-local.result
  echo "All ${#JOBS[@]} jobs PASS — safe to commit."
else
  rm -f /tmp/ci-local.result
  echo "$fail job(s) FAILED."
fi
exit $(( fail > 0 ))
