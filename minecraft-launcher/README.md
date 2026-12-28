# NeoKit Launcher

A modern, cross-platform Minecraft launcher with Modrinth integration.

## Funktionen
- Download und Verwaltung von Minecraft-Versionen (Vanilla)
- Automatische Java-Erkennung mit manueller Überschreibungsmöglichkeit
- Modernes UI mit Hell-/Dunkelmodus
- Fortschrittsbalken für Downloads
- Offline-Modus (kein Login erforderlich)
- ausführliches Logging in `launcher.log`

## Voraussetzungen
- Java 25 oder höher
- Internetverbindung (nur für Downloads)
- ~2GB freier Speicher pro Minecraft-Version

## Installation

### Linux-Installer bauen

Linux-Pakete müssen auf Linux mit JDK 25+, Maven und dem offiziellen
[`appimagetool`](https://github.com/AppImage/AppImageKit/releases/tag/continuous) gebaut werden.
Das Tool muss ausführbar im `PATH` liegen; alternativ kannst du `APPIMAGETOOL=/pfad/zu/appimagetool`
setzen.
Der Build erzeugt ein `.AppImage` und ein `.deb` mit einer privaten Launcher-Java-Runtime:

```bash
cd minecraft-launcher
bash ./build-linux-packages.sh
```

Die Pakete liegen danach in `target/installers/`. Das `.deb` deklariert X11-, Fontconfig-
und Audio-Laufzeitbibliotheken als Paketabhängigkeiten. Ein AppImage enthält die
Launcher-Runtime, benötigt aber weiterhin die grundlegenden Grafikbibliotheken des Linux-Hosts.
Die Linux-Paketquelle enthält nur das Launcher-JAR und die Linux-Runtime; Minecraft-Dateien,
Caches und persönliche Einstellungen werden nicht mitinstalliert.
Falls `appimagetool` fehlt, kannst du das `.deb` separat mit
`bash ./build-linux-packages.sh --deb-only` bauen.

#### Arch Linux

Für Arch Linux wird das AppImage verwendet, da `.deb` dort nicht nativ unterstützt wird:

```bash
sudo pacman -S jdk-openjdk maven xdg-utils libxrandr libxinerama fontconfig alsa-lib
# appimagetool aus dem AUR installieren, falls es nicht bereits verfügbar ist
cd minecraft-launcher
bash ./build-linux-packages.sh --appimage-only
./target/installers/NeoKit-Launcher-1.0.0-*.AppImage
```

Alternativ kann `bash ./build-linux-packages.sh --arch` verwendet werden. Das Arch-Alias
erzeugt ausschließlich das AppImage und überspringt damit den Debian-Paketbau.
Eine Vorlage für ein natives Arch-Paket liegt in `minecraft-launcher/PKGBUILD`.

Für einen Quellstart kannst du weiterhin Java 25+ und Maven verwenden:

```bash
cd minecraft-launcher
mvn clean package
bash ./start.sh
```

Für GPU-Namen ist `pciutils` (`lspci`) optional; NVIDIA-Speichererkennung nutzt `nvidia-smi`,
sofern der NVIDIA-Treiber installiert ist.

### Windows-Installer bauen

Vom Repository-Root aus auf Windows mit JDK 25+, Maven und WiX Toolset 3.x im `PATH`:

```powershell
.\build-installer.ps1
```

Das Windows-Skript erzeugt das Setup im `minecraft-launcher\target\installer\`-Ordner.
Jeder Installer muss auf seinem Zielbetriebssystem gebaut werden; `jpackage` cross-kompiliert
keine Windows-Installer auf Linux oder umgekehrt. Der Windows-Build enthält keine Linux-Pakete
oder Linux-Runtimes.

### Windows / macOS

#### 1. Projekt bauen
```bash
cd minecraft-launcher
mvn clean package
```

#### 2. Ausführen
```bash
java -jar target/minecraft-launcher-1.0.0.jar
```

## Konfiguration
Die Konfiguration wird unter Linux gemäß XDG in
`$XDG_CONFIG_HOME/neokit/config.json` gespeichert (Standard: `~/.config/neokit/config.json`).
Minecraft-Dateien, installierte Loader, benutzerdefinierte Versionen, Skins und verwaltete
Java-Runtimes liegen unter `$XDG_DATA_HOME/neokit/` (Standard: `~/.local/share/neokit/`).
Loader-Caches liegen unter `$XDG_CACHE_HOME/neokit/loaders/cache/` (Standard:
`~/.cache/neokit/loaders/cache/`); Logs liegen unter `$XDG_STATE_HOME/neokit/logs/`
(Standard: `~/.local/state/neokit/logs/`).
Vorhandene `config.json`-Einstellungen im Arbeitsverzeichnis werden beim ersten Linux-Start
übernommen. Unter Windows bleiben die bisherigen relativen Pfade und der Installer unverändert.

Alle Einstellungen werden in der Konfigurationsdatei gespeichert:

```json
{
  "javaPath": "auto",
  "theme": "dark",
  "lastVersion": "1.20.4",
  "minecraftDirectory": "./minecraft"
}
```

### Manuelle Java-Pfad-Konfiguration
Die automatische Erkennung sucht nach installierten Java-Versionen und wählt für Minecraft
die neueste kompatible Installation aus. Mit „Java erkennen“ wird die Suche erneut ausgeführt.
Falls keine passende Installation gefunden wird:
1. Launcher starten
2. In den Einstellungen den Java-Pfad manuell angeben (z.B. `C:/Program Files/Java/jdk-17/bin/java.exe` oder `/usr/bin/java`)

## Ordnerstruktur
```
.
├── minecraft/
│   ├── versions/          # Heruntergeladene Versionen
│   ├── libraries/        # Bibliotheken
│   └── assets/           # Assets
├── config.json          # Konfiguration
└── launcher.log          # Log-Datei
```

Unter Linux sind die tatsächlichen Speicherorte die oben genannten XDG-Verzeichnisse.

## Fehlerbehebung

### "Java nicht gefunden"
- Stelle sicher, dass Java 25+ installiert ist
- Setze den Pfad manuell in `config.json` oder über die UI

### "Version beschädigt"
- Lösche den Ordner der Version in `minecraft/versions/` und lade sie erneut herunter

### Netzwerkfehler
- Prüfe deine Internetverbindung
- Stelle sicher, dass keine Firewall den Zugriff auf `launchermeta.mojang.com` blockiert

## Lizenz
MIT License
