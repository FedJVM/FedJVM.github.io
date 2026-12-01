#!/usr/bin/env bash
set -uo pipefail
cd "$(dirname "$0")"

readonly POLL_SECONDS="${POLL_SECONDS:-1}"
readonly APP_PORT="${PORT:-8080}"
readonly COMPILE_FLAGS=(-q -Dmaven.javadoc.skip=true)
APP_GROUP_ID=""

describe_files() {
    if stat -f '%m' . >/dev/null 2>&1; then
        xargs -0 stat -f '%m %z %N'
    else
        xargs -0 stat -c '%Y %s %n'
    fi
}

source_fingerprint() {
    find src/main -type f \( -name '*.java' -o -name '*.yml' -o -name '*.yaml' -o -name '*.properties' \
        -o -name '*.xml' -o -name '*.json' -o -name '*.sql' -o -path '*/resources/*' \) -print0 \
        | describe_files 2>/dev/null | sort | shasum | cut -d' ' -f1
}

build_fingerprint() {
    printf '%s\0' pom.xml | describe_files | shasum | cut -d' ' -f1
}

start_app() {
    echo "[dev] starting Keystone on port ${APP_PORT} (DevTools restarts it after each recompile)"
    set -m
    mvn -q spring-boot:run \
        -Dspring-boot.run.arguments="--server.port=${APP_PORT} --spring.devtools.livereload.enabled=false" &
    APP_GROUP_ID=$!
    set +m
}

stop_app() {
    if [[ -n "${APP_GROUP_ID}" ]]; then
        kill -- "-${APP_GROUP_ID}" 2>/dev/null
        wait "${APP_GROUP_ID}" 2>/dev/null
        APP_GROUP_ID=""
    fi
}

recompile() {
    echo "[dev] change detected, recompiling..."
    if mvn "${COMPILE_FLAGS[@]}" compile; then
        echo "[dev] compiled; DevTools is restarting the app"
    else
        echo "[dev] compilation failed; the app keeps running the last good build"
    fi
}

trap 'stop_app; exit 0' INT TERM
trap stop_app EXIT

start_app
last_sources="$(source_fingerprint)"
last_build="$(build_fingerprint)"

while true; do
    sleep "${POLL_SECONDS}"
    current_build="$(build_fingerprint)"
    if [[ "${current_build}" != "${last_build}" ]]; then
        echo "[dev] pom.xml changed, restarting with fresh dependencies"
        stop_app
        start_app
        last_build="${current_build}"
        last_sources="$(source_fingerprint)"
        continue
    fi
    current_sources="$(source_fingerprint)"
    if [[ "${current_sources}" != "${last_sources}" ]]; then
        recompile
        last_sources="$(source_fingerprint)"
    fi
done
