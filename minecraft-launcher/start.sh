#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
JAR="$SCRIPT_DIR/target/minecraft-launcher-1.0.0.jar"

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
    JAVA_BIN="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVA_BIN="$(command -v java)"
else
    echo "Java 25 or newer is required. Install a JDK and set JAVA_HOME or PATH." >&2
    exit 1
fi

JAVA_VERSION="$("$JAVA_BIN" -version 2>&1 | sed -n '1s/.*"\([0-9][0-9]*\).*/\1/p')"
if [[ ! "$JAVA_VERSION" =~ ^[0-9]+$ ]] || (( JAVA_VERSION < 25 )); then
    echo "Java 25 or newer is required; found version ${JAVA_VERSION:-unknown}." >&2
    exit 1
fi

if [[ ! -f "$JAR" ]]; then
    if ! command -v mvn >/dev/null 2>&1; then
        echo "Launcher JAR is missing and Maven is not installed. Install Maven or build with 'mvn clean package'." >&2
        exit 1
    fi
    mvn -f "$SCRIPT_DIR/pom.xml" clean package
fi

cd "$SCRIPT_DIR"
exec "$JAVA_BIN" -jar "$JAR" "$@"
