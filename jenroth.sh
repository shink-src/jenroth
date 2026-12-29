#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
JAR="$SCRIPT_DIR/app/target/jenroth-app-0.1.0-SNAPSHOT.jar"

if [[ ! -f "$JAR" ]]; then
    echo "Error: '$JAR' not found." >&2
    echo "Build the project first with: mvn package" >&2
    exit 1
fi

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
    JAVA_BIN="$JAVA_HOME/bin/java"
else
    JAVA_BIN="java"
fi

JVM_OPTS=(-ea --enable-native-access=ALL-UNNAMED)
if [[ "$(uname -s)" == "Darwin" ]]; then
    JVM_OPTS+=(-XstartOnFirstThread)
fi

exec "$JAVA_BIN" "${JVM_OPTS[@]}" -jar "$JAR" "$@"
