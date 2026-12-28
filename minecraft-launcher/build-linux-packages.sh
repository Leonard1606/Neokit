#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
MODULE_DIR="$SCRIPT_DIR"
TARGET_DIR="$MODULE_DIR/target"
WORK_DIR="$TARGET_DIR/linux-package"
DIST_DIR="$TARGET_DIR/installers"
LEGACY_DIST_DIR="$TARGET_DIR/installers/linux"
RESOURCES_DIR="$MODULE_DIR/src/main/resources"
APP_NAME="NeoKit Launcher"
APP_ID="neokit-launcher"
APP_VERSION="1.0.0"
JAR_NAME="minecraft-launcher-${APP_VERSION}.jar"

if [[ "${1:-}" == "--deb-only" ]]; then
    :
elif [[ $# -gt 0 ]]; then
    echo "Usage: $0 [--deb-only]" >&2
    exit 1
fi

if ! command -v jpackage >/dev/null 2>&1 || ! command -v mvn >/dev/null 2>&1; then
    echo "A JDK 25+ with jpackage and Maven are required." >&2
    exit 1
fi

rm -rf "$WORK_DIR" "$DIST_DIR" "$LEGACY_DIST_DIR"

echo "== Build launcher JAR and tests =="
mvn -f "$MODULE_DIR/pom.xml" clean package

JAR_PATH="$TARGET_DIR/$JAR_NAME"
if [[ ! -s "$JAR_PATH" ]]; then
    echo "Launcher JAR was not created: $JAR_PATH" >&2
    exit 1
fi

mkdir -p "$WORK_DIR/input" "$DIST_DIR"

# The package input is deliberately limited to the launcher JAR: no source tree,
# Windows installer files, caches, downloaded game data, or user configuration.
cp "$JAR_PATH" "$WORK_DIR/input/$JAR_NAME"

JPACKAGE_ARGS=(
    --name "$APP_NAME"
    --app-version "$APP_VERSION"
    --vendor "NeoKit"
    --main-class "de.neokit.launcher.Main"
    --main-jar "$JAR_NAME"
    --input "$WORK_DIR/input"
    --icon "$RESOURCES_DIR/icon.png"
    --java-options "-Dfile.encoding=UTF-8"
)

echo "== Build Debian package with a bundled Java runtime =="
jpackage --type deb "${JPACKAGE_ARGS[@]}" \
    --linux-package-name "$APP_ID" \
    --linux-app-category "Game" \
    --linux-menu-group "Games" \
    --linux-package-deps "libxrandr2,libxinerama1,libfontconfig1,libasound2" \
    --linux-shortcut \
    --dest "$DIST_DIR"

echo "Linux packages created in: $DIST_DIR"
