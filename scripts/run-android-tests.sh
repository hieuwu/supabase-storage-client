#!/usr/bin/env bash
#
# Run the Android test suites against a real Supabase project.
#
#   scripts/run-android-tests.sh [all|unit|integration|ui|<class>[#<method>]]
#
# With no argument it runs everything: unit tests, the integration suite and the UI end-to-end
# flows. See README -> Testing for what each suite covers.
#
# The script takes care of the three things that otherwise make these tests fail for reasons that
# have nothing to do with the code: a Supabase project to talk to, an emulator that is actually
# booted and unlocked, and the test configuration reaching the build.

set -euo pipefail

readonly REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

readonly INTEGRATION_PACKAGE='com.hieuwu.supabasestorageclient.integration'
readonly UI_PACKAGE='com.hieuwu.supabasestorageclient.ui'
# Espresso 3.7 reflects on InputManager.getInstance, which newer platform images have removed, so
# the UI tests only work on Android 15/16.
readonly PREFERRED_AVD='supabuckt_e2e_api35'

# shellcheck source=scripts/lib/test-project.sh
source "$REPO_ROOT/scripts/lib/test-project.sh"

# ---------------------------------------------------------------------------- args

target="${1:-all}"
run_unit=false
run_instrumented=false
gradle_filter=()

case "$target" in
  all)
    run_unit=true
    run_instrumented=true
    ;;
  unit)
    run_unit=true
    ;;
  integration)
    run_instrumented=true
    gradle_filter=("-Pandroid.testInstrumentationRunnerArguments.package=$INTEGRATION_PACKAGE")
    ;;
  ui)
    run_instrumented=true
    gradle_filter=("-Pandroid.testInstrumentationRunnerArguments.package=$UI_PACKAGE")
    ;;
  -h|--help)
    # Print the header comment, whatever length it grows to.
    awk 'NR > 1 && /^#/ { sub(/^# ?/, ""); print; next } NR > 1 { exit }' "${BASH_SOURCE[0]}"
    exit 0
    ;;
  *)
    # Anything else is taken as a class, or a single test as Class#method.
    run_instrumented=true
    gradle_filter=("-Pandroid.testInstrumentationRunnerArguments.class=$target")
    ;;
esac

# ---------------------------------------------------------------------------- android sdk

find_sdk() {
  if [[ -n "${ANDROID_HOME:-}" ]]; then echo "$ANDROID_HOME"; return; fi
  if [[ -n "${ANDROID_SDK_ROOT:-}" ]]; then echo "$ANDROID_SDK_ROOT"; return; fi
  if [[ -f local.properties ]]; then
    local from_props
    from_props="$(sed -n 's/^sdk\.dir=//p' local.properties | head -1)"
    if [[ -n "$from_props" ]]; then echo "$from_props"; return; fi
  fi
  echo "$HOME/Library/Android/sdk"
}

readonly SDK="$(find_sdk)"
export PATH="$SDK/platform-tools:$SDK/emulator:$PATH"
command -v adb >/dev/null || die "adb not found. Looked in $SDK/platform-tools - set ANDROID_HOME."

# ---------------------------------------------------------------------------- emulator

device_count() { adb devices | awk '/\tdevice$/' | wc -l | tr -d ' '; }

boot_emulator() {
  local avd="$PREFERRED_AVD"
  if ! emulator -list-avds 2>/dev/null | grep -qx "$avd"; then
    avd="$(emulator -list-avds 2>/dev/null | grep -vi wear | head -1 || true)"
    [[ -n "$avd" ]] || die "No AVD to boot. Create one in Android Studio, ideally on API 35."
    warn "$PREFERRED_AVD not found, using '$avd'. The UI tests need Android 15/16."
  fi

  note "Booting emulator '$avd'..."
  nohup emulator -avd "$avd" -no-boot-anim >/tmp/supabuckt-emulator.log 2>&1 &
  adb wait-for-device
}

# A freshly booted emulator keeps working long after the launcher appears - on a software-rendered
# AVD the guest load average sits above 35 for several minutes. Instrumenting that early makes even
# system apps ANR and the test process is killed before a single test runs ("Process crashed"), or
# the UI flows time out waiting for views that are merely slow. Wait for the guest to go quiet.
wait_until_settled() {
  local deadline=$(( SECONDS + 600 )) load
  while (( SECONDS < deadline )); do
    load="$(adb shell cat /proc/loadavg 2>/dev/null | tr -d '\r' | awk '{print $1}')"
    [[ -z "$load" ]] && break
    if awk -v l="$load" 'BEGIN { exit !(l < 4.0) }'; then
      return
    fi
    note "Waiting for the device to settle (load $load)..."
    sleep 10
  done
}

# `sys.boot_completed` goes to 1 while the device may still be in Direct Boot, where the credential
# encrypted storage the app keeps its credentials in is not yet readable. The real launcher taking
# over is the signal that the user is unlocked.
wait_until_unlocked() {
  note "Waiting for the device to finish unlocking..."
  local deadline=$(( SECONDS + 300 )) resumed
  while (( SECONDS < deadline )); do
    if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then
      resumed="$(adb shell dumpsys activity activities 2>/dev/null | grep -o 'ResumedActivity: ActivityRecord{[^}]*' | head -1 || true)"
      if [[ -n "$resumed" && "$resumed" != *FallbackHome* ]]; then
        # The launcher being up is not enough: the package manager can still be unavailable, and
        # installing the test APK then fails with "Can't find service: package".
        if adb shell cmd package list packages >/dev/null 2>&1; then
          adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
          wait_until_settled
          note "Device ready."
          return
        fi
      fi
    fi
    sleep 3
  done
  die "Device never finished unlocking - it is probably stuck in Direct Boot.
  Wipe the AVD's data from Android Studio's Device Manager and try again."
}

ensure_device() {
  adb start-server >/dev/null 2>&1 || true
  if [[ "$(device_count)" == 0 ]]; then
    command -v emulator >/dev/null || die "No device connected and the emulator tool is not on PATH."
    boot_emulator
  else
    note "Using the connected device."
  fi
  wait_until_unlocked
}

# ---------------------------------------------------------------------------- run

if [[ "$run_unit" == true ]]; then
  note "Running unit tests..."
  ./gradlew :composeApp:testDebugUnitTest
  note "Unit test report: composeApp/build/reports/tests/testDebugUnitTest/index.html"
fi

if [[ "$run_instrumented" == true ]]; then
  resolve_project
  verify_project_reachable
  ensure_device

  note "Running instrumented tests ($target)..."
  # Guarded expansion: macOS still ships bash 3.2, where "${arr[@]}" on an empty array trips `set -u`.
  ./gradlew :composeApp:connectedDebugAndroidTest ${gradle_filter[@]+"${gradle_filter[@]}"}
  note "Instrumented test report: composeApp/build/reports/androidTests/connected/debug/index.html"
fi

note "Done."
