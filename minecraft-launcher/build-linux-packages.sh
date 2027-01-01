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
APP_VERSION="${NEOKIT_VERSION:-1.0.0}"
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
mvn -f "$MODULE_DIR/pom.xml" -Drevision="$APP_VERSION" clean package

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

APPIMAGETOOL_BIN="$(command -v appimagetool || true)"
if [[ -n "$APPIMAGETOOL_BIN" ]]; then
    echo "== Build portable AppImage with a bundled Java runtime =="
    APP_IMAGE_DEST="$WORK_DIR/app-image"
    jpackage --type app-image "${JPACKAGE_ARGS[@]}" --dest "$APP_IMAGE_DEST"

    APP_DIR="$WORK_DIR/AppDir"
    mkdir -p "$APP_DIR"
    cp -a "$APP_IMAGE_DEST/$APP_NAME" "$APP_DIR/"
    cp "$RESOURCES_DIR/icon.png" "$APP_DIR/neokit-launcher.png"
    APP_LAUNCHER="$(find "$APP_DIR/$APP_NAME/bin" -maxdepth 1 -type f -executable -print -quit)"
    if [[ -z "$APP_LAUNCHER" ]]; then
        echo "Could not find the jpackage launcher executable." >&2
        exit 1
    fi
    APP_LAUNCHER_RELATIVE="${APP_LAUNCHER#"$APP_DIR"/}"
    cat > "$APP_DIR/AppRun" <<EOF
#!/bin/sh
HERE="\$(dirname "\$(readlink -f "\$0")")"
exec "\$HERE/$APP_LAUNCHER_RELATIVE" "\$@"
EOF
    chmod +x "$APP_DIR/AppRun"
    cat > "$APP_DIR/neokit-launcher.desktop" <<'EOF'
[Desktop Entry]
Name=NeoKit Launcher
Exec=AppRun
Icon=neokit-launcher
Type=Application
Categories=Game;
Terminal=false
EOF
    APPIMAGE_PATH="$DIST_DIR/NeoKit-${APP_VERSION}-x86_64.AppImage"
    APPIMAGE_EXTRACT_AND_RUN=1 "$APPIMAGETOOL_BIN" "$APP_DIR" "$APPIMAGE_PATH"
else
    echo "appimagetool not found; skipping AppImage (Debian package is still available)."
fi

echo "Linux packages created in: $DIST_DIR"
