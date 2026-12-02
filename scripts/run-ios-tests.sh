#!/usr/bin/env bash
#
# Run the iOS integration suite on a simulator against a real Supabase project.
#
# The iOS UI flows live elsewhere: they are XCUITest, driving the real app bundle, and run through
# scripts/run-ios-ui-tests.sh. Nothing here appears on the simulator's screen - these tests are a
# bare Kotlin/Native binary.
#
#   scripts/run-ios-tests.sh [all|link|<pattern>]
#
#   all        the whole integration suite (the default)
#   link       only link the test binaries for both iOS architectures, running nothing
#   <pattern>  a class or test name, e.g. 'FileLifecycleIntegrationTest' or 'uploadsLists*'
#
# The suite runs by invoking the test binary directly rather than through
# `./gradlew iosSimulatorArm64Test`. Gradle records every Kotlin/Native test duration as 0.0, so
# its report cannot tell a real run from one that skipped itself; the binary prints real per-test
# timings and a pass count, which is what makes the result worth trusting.

set -euo pipefail

readonly REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

# shellcheck source=scripts/lib/test-project.sh
source "$REPO_ROOT/scripts/lib/test-project.sh"

readonly TEST_BINARY='composeApp/build/bin/iosSimulatorArm64/debugTest/test.kexe'

# ---------------------------------------------------------------------------- args

target="${1:-all}"
filter=''

case "$target" in
  all)  ;;
  link) ;;
  -h|--help)
    # Print the header comment, whatever length it grows to.
    awk 'NR > 1 && /^#/ { sub(/^# ?/, ""); print; next } NR > 1 { exit }' "${BASH_SOURCE[0]}"
    exit 0
    ;;
  *)
    filter="$target"
    # The binary matches a pattern against the *fully qualified* class or test name, so a bare
    # class name matches nothing. Wrapping it makes the obvious thing work; a pattern that already
    # has a '*' is taken as written.
    [[ "$filter" == *'*'* ]] || filter="*${filter}*"
    ;;
esac

[[ "$(uname -s)" == Darwin ]] || die "iOS tests need macOS."
command -v xcrun >/dev/null || die "xcrun not found - install Xcode and its command line tools."

# ---------------------------------------------------------------------------- simulator

booted_simulator=''   # the UDID we are running against
started_simulator=''  # set only when this script booted it, so it only shuts down what it started

shutdown_simulator_if_started() {
  if [[ -n "$started_simulator" ]]; then
    note "Shutting down the simulator this script booted."
    xcrun simctl shutdown "$started_simulator" >/dev/null 2>&1 || true
  fi
}
trap shutdown_simulator_if_started EXIT

ensure_simulator() {
  local existing
  existing="$(xcrun simctl list devices booted | sed -n 's/.*(\([0-9A-F-]\{36\}\)) (Booted).*/\1/p' | head -1)"
  if [[ -n "$existing" ]]; then
    booted_simulator="$existing"
    note "Using the already-booted simulator."
    return
  fi

  local candidate
  candidate="$(xcrun simctl list devices available \
    | sed -n 's/^ *iPhone[^(]*(\([0-9A-F-]\{36\}\)) (Shutdown).*/\1/p' | head -1)"
  [[ -n "$candidate" ]] ||
    die "No available iPhone simulator found. Add one in Xcode under Settings -> Components."

  note "Booting a simulator..."
  xcrun simctl boot "$candidate"
  xcrun simctl bootstatus "$candidate" -b >/dev/null
  booted_simulator="$candidate"
  started_simulator="$candidate"
  note "Simulator ready."
}

# ---------------------------------------------------------------------------- run
#
# The project has to be resolved before linking, not after: the URL and key are baked into the
# binary through BuildKonfig at build time, because Kotlin/Native can read neither local.properties
# nor the process environment when the tests run.

if [[ "$target" == link ]]; then
  note "Linking the test binaries for both iOS architectures..."
  ./gradlew :composeApp:linkDebugTestIosSimulatorArm64 :composeApp:linkDebugTestIosArm64
  note "Both architectures link."
  exit 0
fi

resolve_project
verify_project_reachable

note "Linking the simulator test binary..."
./gradlew :composeApp:linkDebugTestIosSimulatorArm64
[[ -x "$TEST_BINARY" ]] || die "Expected a test binary at $TEST_BINARY but it is not there."

ensure_simulator

# A filter that matches nothing makes the binary report "PASSED 0 tests" and exit 0, so a typo
# would look like a clean run. Treat an empty run as a failure.
run_and_require_tests() {
  local output status
  output="$(mktemp)"
  # shellcheck disable=SC2064
  trap "rm -f '$output'; shutdown_simulator_if_started" EXIT

  set +e
  "$@" 2>&1 | tee "$output"
  status=${PIPESTATUS[0]}
  set -e

  if grep -q '^\[==========\] 0 tests from 0 test cases ran' "$output"; then
    die "No test matched '${filter:-<none>}'.
  Patterns are matched against the fully qualified name. Try a wider one, or list what is there:
    xcrun simctl spawn booted $TEST_BINARY --ktest_list_tests"
  fi
  return "$status"
}

if [[ -n "$filter" ]]; then
  note "Running tests matching '$filter'..."
  run_and_require_tests xcrun simctl spawn "$booted_simulator" "$REPO_ROOT/$TEST_BINARY" \
    --ktest_gradle_filter="$filter"
else
  note "Running the integration suite..."
  run_and_require_tests xcrun simctl spawn "$booted_simulator" "$REPO_ROOT/$TEST_BINARY"
fi

note "Done."
