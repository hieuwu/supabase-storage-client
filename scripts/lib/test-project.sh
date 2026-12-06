#!/usr/bin/env bash
#
# Shared by scripts/run-android-tests.sh and scripts/run-ios-tests.sh: finding a Supabase project
# for the tests to run against, and refusing to proceed without one.
#
# Source this from a script that has already set REPO_ROOT and cd'd into it.

note() { printf '\033[1;34m==>\033[0m %s\n' "$*"; }
warn() { printf '\033[1;33mwarning:\033[0m %s\n' "$*" >&2; }
die()  { printf '\033[1;31merror:\033[0m %s\n' "$*" >&2; exit 1; }

configured_in_local_properties() {
  [[ -f local.properties ]] &&
    grep -q '^supabase\.test\.url=..*' local.properties &&
    grep -q '^supabase\.test\.key=..*' local.properties
}

read_local_property() { sed -n "s/^$1=//p" local.properties | head -1; }

# Resolves SUPABASE_TEST_URL and SUPABASE_TEST_KEY, starting a local stack if that is the only way.
#
# The order matters and mirrors the build: `composeApp/build.gradle.kts` reads local.properties
# first and only then the environment, so when the file already names a project, exporting anything
# here would have no effect on what gets baked into BuildKonfig.
resolve_project() {
  if configured_in_local_properties; then
    SUPABASE_TEST_URL="$(read_local_property 'supabase\.test\.url')"
    SUPABASE_TEST_KEY="$(read_local_property 'supabase\.test\.key')"
    note "Using the project from local.properties: $SUPABASE_TEST_URL"
    return
  fi

  if [[ -n "${SUPABASE_TEST_URL:-}" && -n "${SUPABASE_TEST_KEY:-}" ]]; then
    export SUPABASE_TEST_URL SUPABASE_TEST_KEY
    note "Using the project from the environment: $SUPABASE_TEST_URL"
    return
  fi

  command -v supabase >/dev/null ||
    die "No test project configured and the Supabase CLI is not installed.
  Either set supabase.test.url and supabase.test.key in local.properties, or install the CLI so
  this script can start a local stack. See README -> Testing."

  if ! supabase status >/dev/null 2>&1; then
    note "Starting a local Supabase stack..."
    docker info >/dev/null 2>&1 ||
      die "Docker is not reachable, so a local Supabase stack cannot start. Start Docker, or point
  supabase.test.url and supabase.test.key at a throwaway project instead."
    supabase start -x studio,imgproxy,inbucket,edge-runtime,logflare,vector,pgbouncer,realtime,supavisor
  fi

  # API_URL and SERVICE_ROLE_KEY come from the CLI rather than being hardcoded, so this keeps
  # working if the local demo keys ever change.
  eval "$(supabase status -o env)"
  export SUPABASE_TEST_URL="$API_URL"
  export SUPABASE_TEST_KEY="$SERVICE_ROLE_KEY"
  note "Using the local stack: $SUPABASE_TEST_URL"
}

# An unconfigured or unreachable project makes every test skip itself, so the run would look like a
# pass having verified nothing. This is the same guard the CI workflows apply.
verify_project_reachable() {
  [[ -n "${SUPABASE_TEST_URL:-}" && -n "${SUPABASE_TEST_KEY:-}" ]] ||
    die "No Supabase test project configured - every test would skip itself."

  if [[ "$SUPABASE_TEST_URL" != *127.0.0.1* && "$SUPABASE_TEST_URL" != *localhost* ]]; then
    note "Project is not on loopback, skipping the reachability check."
    return
  fi

  local status
  status="$(curl -s -o /dev/null -w '%{http_code}' -m 10 \
    -H "apikey: $SUPABASE_TEST_KEY" \
    -H "Authorization: Bearer $SUPABASE_TEST_KEY" \
    "${SUPABASE_TEST_URL%/}/storage/v1/bucket" || true)"
  [[ "$status" == 200 ]] ||
    die "Storage API at $SUPABASE_TEST_URL answered '$status', not 200.
  Is the stack running, and is the key a service role key? Try: supabase status"
  note "Storage API reachable."
}
