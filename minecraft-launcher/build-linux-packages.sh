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
APPIMAGETOOL="${APPIMAGETOOL:-}"
BUILD_APPIMAGE=true
BUILD_DEB=true

if [[ "${1:-}" == "--deb-only" ]]; then
    BUILD_APPIMAGE=false
elif [[ "${1:-}" == "--appimage-only" ]]; then
    BUILD_DEB=false
elif [[ "${1:-}" == "--arch" ]]; then
    BUILD_DEB=false
elif [[ $# -gt 0 ]]; then
    echo "Usage: $0 [--deb-only|--appimage-only|--arch]" >&2
    exit 1
fi

if [[ "$BUILD_APPIMAGE" == true ]]; then
    if [[ -z "$APPIMAGETOOL" ]]; then
        APPIMAGETOOL="$(command -v appimagetool || true)"
    fi
    if [[ -z "$APPIMAGETOOL" || ! -x "$APPIMAGETOOL" ]]; then
        echo "appimagetool is required to build the AppImage. Install it or set APPIMAGETOOL to its executable path." >&2
        echo "To build only the .deb package, run: $0 --deb-only" >&2
        exit 1
    fi
fi
if ! command -v jpackage >/dev/null 2>&1 || ! command -v mvn >/dev/null 2>&1; then
    echo "A JDK 25+ with jpackage and Maven are required." >&2
    exit 1
fi

if [[ "$BUILD_APPIMAGE" == true ]]; then
    case "$(uname -m)" in
        x86_64) APPIMAGE_ARCH="x86_64" ;;
        aarch64|arm64) APPIMAGE_ARCH="aarch64" ;;
        *)
            echo "Unsupported AppImage architecture: $(uname -m). Build on x86_64 or aarch64." >&2
            exit 1
            ;;
    esac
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

if [[ "$BUILD_APPIMAGE" == true ]]; then
    echo "== Build Linux app-image with a bundled Java runtime =="
    jpackage --type app-image "${JPACKAGE_ARGS[@]}" --dest "$WORK_DIR/app-image"

    APP_DIR="$WORK_DIR/app-image/$APP_NAME"
    if [[ ! -x "$APP_DIR/$APP_NAME" ]]; then
        echo "jpackage app-image was not created as expected: $APP_DIR" >&2
        exit 1
    fi

    cp "$RESOURCES_DIR/icon.png" "$APP_DIR/neokit-launcher.png"
    cat > "$APP_DIR/neokit-launcher.desktop" <<'DESKTOP'
[Desktop Entry]
Name=NeoKit Launcher
Comment=Manage and launch Minecraft instances
Exec=AppRun
Icon=neokit-launcher
Type=Application
Categories=Game;
Terminal=false
DESKTOP

    cat > "$APP_DIR/AppRun" <<'APPRUN'
#!/bin/sh
set -eu
APPDIR="${APPDIR:-$(dirname -- "$(readlink -f -- "$0")")}"
exec "$APPDIR/NeoKit Launcher" "$@"
APPRUN
    chmod +x "$APP_DIR/AppRun"

    APPIMAGE_PATH="$DIST_DIR/NeoKit-Launcher-${APP_VERSION}-${APPIMAGE_ARCH}.AppImage"
    echo "== Build AppImage =="
    ARCH="$APPIMAGE_ARCH" APPIMAGE_EXTRACT_AND_RUN=1 \
        "$APPIMAGETOOL" "$APP_DIR" "$APPIMAGE_PATH"
    chmod +x "$APPIMAGE_PATH"
fi

if [[ "$BUILD_DEB" == true ]]; then
    echo "== Build Debian package with a bundled Java runtime =="
    jpackage --type deb "${JPACKAGE_ARGS[@]}" \
        --linux-package-name "$APP_ID" \
        --linux-app-category "Game" \
        --linux-menu-group "Games" \
        --linux-package-deps "libxrandr2,libxinerama1,libfontconfig1,libasound2" \
        --linux-shortcut \
        --dest "$DIST_DIR"
fi

echo "Linux packages created in: $DIST_DIR"
