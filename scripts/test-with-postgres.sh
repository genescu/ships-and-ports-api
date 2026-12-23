#!/usr/bin/env bash
# Runs `./mvnw verify` once against a throwaway PostgreSQL cluster, without Docker:
#
#   bash scripts/test-with-postgres.sh            # extra arguments go to Maven, e.g. -o for offline
#   PG_BIN=/usr/lib/postgresql/17/bin bash scripts/test-with-postgres.sh
#
# Needs the PostgreSQL server programs initdb, pg_ctl and createdb (on PATH or in PG_BIN). The cluster lives in a
# temporary folder on 127.0.0.1:${PG_PORT:-55432} and is stopped and removed at the end; its password exists only
# in memory. Docker users can use docker-compose.yml instead (see README.md, Testing).
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
bin="${PG_BIN:+${PG_BIN%/}/}"
port="${PG_PORT:-55432}"

for tool in initdb pg_ctl createdb; do
    if ! command -v "${bin}${tool}" > /dev/null; then
        echo "error: ${bin}${tool} not found: install the PostgreSQL server or set PG_BIN" >&2
        exit 2
    fi
done

work="$(mktemp -d)"
password="$(od -An -N16 -tx1 /dev/urandom | tr -d ' \n')"

cleanup() {
    "${bin}pg_ctl" -D "$work/data" -m fast stop > /dev/null 2>&1 || true
    rm -rf "$work"
}
trap cleanup EXIT

"${bin}initdb" -D "$work/data" -U demo_user -A scram-sha-256 --pwfile=<(printf '%s\n' "$password") -E UTF8 > /dev/null
"${bin}pg_ctl" -D "$work/data" -o "-p $port -k $work -c listen_addresses=127.0.0.1" -l "$work/postgres.log" -w start \
    > /dev/null
PGPASSWORD="$password" "${bin}createdb" -h 127.0.0.1 -p "$port" -U demo_user ships_test

cd "$root"
TEST_POSTGRES_URL="jdbc:postgresql://127.0.0.1:$port/ships_test" \
    TEST_POSTGRES_USERNAME=demo_user \
    TEST_POSTGRES_PASSWORD="$password" \
    ./mvnw -B verify "$@"
