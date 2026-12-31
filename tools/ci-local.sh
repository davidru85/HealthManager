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
  "warm caches|:app:assembleDebug :app:testDebugUnitTest :core:database:testDebugUnitTest :core:healthconnect:testDebugUnitTest :core:designsystem:testDebugUnitTest :core:ai:testDebugUnitTest :core:ui:testDebugUnitTest :core:data:testDebugUnitTest :core:model:test :core:domain:test :core:testing:test :feature:onboarding:testDebugUnitTest :feature:dashboard:testDebugUnitTest :feature:settings:testDebugUnitTest :feature:steps:testDebugUnitTest :feature:heartrate:testDebugUnitTest :feature:sleep:testDebugUnitTest :feature:weight:testDebugUnitTest :feature:calories:testDebugUnitTest :feature:exercise:testDebugUnitTest :feature:insights:testDebugUnitTest :baselineprofile:compileBenchmarkReleaseKotlin detekt"
  "rules|verifyProjectRules"
  "format|spotlessCheck"
  "detekt|detekt"
  "lint|lintDebug"
  "test (jvm)|:core:model:test :core:domain:test :core:testing:test"
  "test (core-android)|:core:database:testDebugUnitTest :core:healthconnect:testDebugUnitTest :core:designsystem:testDebugUnitTest :core:ai:testDebugUnitTest"
  "test (data)|:core:data:testDebugUnitTest"
  "test (features)|:core:ui:testDebugUnitTest :feature:onboarding:testDebugUnitTest :feature:dashboard:testDebugUnitTest :feature:settings:testDebugUnitTest :feature:steps:testDebugUnitTest :feature:heartrate:testDebugUnitTest :feature:sleep:testDebugUnitTest :feature:weight:testDebugUnitTest :feature:calories:testDebugUnitTest :feature:exercise:testDebugUnitTest :feature:insights:testDebugUnitTest"
  # The instrumentation sources never run here (no device), so they are compiled in this same job:
  # a test that stops compiling would otherwise stay invisible until someone attaches a phone. It
  # rides on an existing job because a new job name is not a required status check on main.
  "test (app)|:app:testDebugUnitTest :core:database:compileDebugAndroidTestKotlin :app:compileDebugAndroidTestKotlin :baselineprofile:compileBenchmarkReleaseKotlin"
  # Rerun the tests, not just the verify: koverVerify reads a per-module binary that survives
  # both `clean` and a test run whose inputs look unchanged, and then reports a percentage that
  # has nothing to do with the current tree (74.7 % for code that measures 92.3 %).
  "coverage|:core:data:testDebugUnitTest :core:domain:test :core:data:koverVerify :core:domain:koverVerify"
  "build|:app:assembleDebug :app:assembleRelease"
)

# A stale KSP snapshot makes unrelated jobs fail at random right after a source change; the snapshot
# lives in the configuration cache and survives `clean`, so drop it before the first job.
# KSP writes a snapshot per compilation; running twelve jobs back to back against one shared
# transform cache makes unrelated jobs fail with "Number of loaded files in snapshots differs".
# A private Gradle user home per run keeps the CI simulation deterministic.
# Reuse the real Gradle home by default: a private one re-downloads every artifact, and Maven
# Central answers shared IPs with HTTP 429, which is not a code failure. `CI_LOCAL_GRADLE_HOME`
# still allows an isolated home when a clean cache is what is being tested.
export GRADLE_USER_HOME="${CI_LOCAL_GRADLE_HOME:-$HOME/.gradle}"
mkdir -p "$GRADLE_USER_HOME"
# The poisoned KSP snapshot lives inside the transform cache and survives `clean`. Purge it only on
# first use of this Gradle home: purging on every run invalidates a half-written APK and makes
# `packageDebug` fail with an apksig error instead of a real problem.
# KSP writes a snapshot that is invalidated by source changes; an interrupted run leaves it
# inconsistent and every following job fails with "Number of loaded files in snapshots differs".
# Stopping the daemons first (so nothing is mid-write) and dropping the transforms makes each run
# start from a cache that matches the tree it is about to compile.
./gradlew --stop >/dev/null 2>&1
rm -rf "$GRADLE_USER_HOME"/caches/*/transforms
# The per-project incremental state (build/ and .gradle/) carries the same KSP snapshot.
rm -rf .gradle/configuration-cache build-logic/*/build build-logic/build

# The warm-up job writes the transform cache the other jobs then read; running it once, alone and
# to completion first removes the write/read race that made single jobs fail at random.
warm="${JOBS[0]}"; warm_name="${warm%%|*}"; warm_cmd="${warm#*|}"
run_warm() { ./gradlew --quiet $warm_cmd > "/tmp/ci-local-warm-up.log" 2>&1; }
printf '== %-22s ' "$warm_name (warm-up)"
if ! run_warm; then
  # KSP snapshot corruption is not a code failure and cannot be fixed by reading the log: the only
  # reliable recovery is a from-scratch build. Retried once, then reported honestly.
  if grep -q "Number of loaded files in snapshots differs" /tmp/ci-local-warm-up.log; then
    echo "RETRY (stale KSP snapshot, rebuilding from scratch)"
    ./gradlew --stop >/dev/null 2>&1
    rm -rf .gradle "$GRADLE_USER_HOME"/caches/*/transforms build-logic/*/build 2>/dev/null || true
    rm -rf core/*/build feature/*/build app/build 2>/dev/null || true
    rm -rf build-logic/convention/build 2>/dev/null || true
    run_warm || { echo "FAIL after retry (log: /tmp/ci-local-warm-up.log)"; exit 1; }
  else
    echo "FAIL   (log: /tmp/ci-local-warm-up.log)"
    exit 1
  fi
fi
echo "PASS"

fail=0
for entry in "${JOBS[@]:1}"; do
  name="${entry%%|*}"
  cmd="${entry#*|}"
  printf '== %-22s ' "$name"
  # Kover reuses a per-module aggregate binary whenever its inputs look unchanged, and that binary
  # survives `clean`. It then reports a percentage that has nothing to do with the current tests,
  # which is worse than no gate because the number looks authoritative. Clear it right before the
  # job that reads it, not once at startup.
  if [ "$name" = "coverage" ]; then
    find . -path '*/build/kover' -o -path '*/tmp/koverCachedVerify' 2>/dev/null |
      grep -v '/.gradle/' | xargs rm -rf 2>/dev/null || true
  fi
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
