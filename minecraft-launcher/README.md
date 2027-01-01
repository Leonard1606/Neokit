# NeoKit Launcher

A modern, cross-platform Minecraft launcher with Modrinth integration.

## Funktionen
- Download und Verwaltung von Minecraft-Versionen (Vanilla)
- Automatische Java-Erkennung mit manueller Überschreibungsmöglichkeit
- Modernes UI mit Hell-/Dunkelmodus
- Fortschrittsbalken für Downloads
- Eigene Minecraft-Skins importieren, in 3D ansehen und nach Bestätigung zum Microsoft-Konto hochladen
- Offline-Skins für unterstützte Minecraft-Versionen per CustomSkinLoader mit separatem Forge-/Fabric-Profil
- Status-Tab mit GitHub-Updateprüfung, direkten Update-Downloads und Prüfung der benötigten Java-/Linux-Abhängigkeiten
- Offline-Modus (kein Login erforderlich)
- ausführliches Logging in `launcher.log`

## Voraussetzungen
- Java 25 oder höher
- Internetverbindung (nur für Downloads)
- ~2GB freier Speicher pro Minecraft-Version

## Installation

### Linux-Installer bauen

Linux-Pakete müssen auf Linux mit JDK 25+, Maven und den Werkzeugen für `jpackage`
gebaut werden. Der Build erzeugt ein `.deb` mit einer privaten Launcher-Java-Runtime:

```bash
cd minecraft-launcher
bash ./build-linux-packages.sh
```

Das Paket liegt danach in `target/installers/`. Das `.deb` deklariert X11-, Fontconfig-
und Audio-Laufzeitbibliotheken als Paketabhängigkeiten.
Die Linux-Paketquelle enthält nur das Launcher-JAR und die Linux-Runtime; Minecraft-Dateien,
Caches und persönliche Einstellungen werden nicht mitinstalliert.

#### Arch Linux

Für Arch Linux wird ein natives PKGBUILD-Paket verwendet:

```bash
sudo pacman -S jdk25-openjdk maven xdg-utils libxrandr libxinerama fontconfig alsa-lib base-devel
archlinux-java status
sudo archlinux-java set java-25-openjdk
unset JAVA_HOME
java -version
mvn -version
cd minecraft-launcher
makepkg -si
```

Maven muss hier Java 25 oder höher anzeigen. Falls `mvn -version` weiterhin Java 21
anzeigt, zeigt `JAVA_HOME` möglicherweise noch auf das alte JDK. Entferne oder korrigiere
diese Umgebungsvariable, bevor du den Paketbau startest. Falls `archlinux-java set` den
Eintrag nicht kennt, prüfe mit `archlinux-java status`, ob `jdk25-openjdk` installiert ist
und `java-27-openjdk` dort als verfügbare Umgebung aufgeführt wird.

Das native Arch-Paket installiert das Launcher-JAR unter `/usr/share/neokit-launcher/`
und einen Startbefehl unter `/usr/bin/neokit-launcher`.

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
Eigene Skins werden dort lokal unter `skins/` gespeichert. Importiert werden PNG-Dateien mit
64x64 oder 64x32 Pixeln. Der Upload zum Minecraft-Konto erfordert eine Microsoft-Anmeldung und
ersetzt nach einer zusätzlichen Bestätigung den dort aktiven Skin.
Loader-Caches liegen unter `$XDG_CACHE_HOME/neokit/loaders/cache/` (Standard:
`~/.cache/neokit/loaders/cache/`); Logs liegen unter `$XDG_STATE_HOME/neokit/logs/`
(Standard: `~/.local/state/neokit/logs/`).
Vorhandene `config.json`-Einstellungen im Arbeitsverzeichnis werden beim ersten Linux-Start
übernommen. Unter Windows bleiben die bisherigen relativen Pfade und der Installer unverändert.

Mit einem Offline-Profil wird ein ausgewählter importierter Skin beim Spielstart in den lokalen
CustomSkinLoader-Ordner kopiert. Falls nötig, legt NeoKit einen separaten Forge-/Fabric-/Quilt-Start an;
die originale Vanilla-Version bleibt unverändert. Dafür wird CustomSkinLoader zur Laufzeit von
Modrinth geladen und per SHA-1 geprüft. Der erste Download braucht Internet; die installierte Mod
und der lokale Skin funktionieren danach ohne Skin-Server. Der Offline-Spielername muss 1–16
Zeichen aus Buchstaben, Ziffern oder `_` enthalten. Standalone-OptiFine-Profile werden nicht
automatisch verändert. Die Offline-Skin-Unterstützung lässt sich in den
Authentifizierungseinstellungen ein- und ausschalten.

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

### Updates und fehlende Abhängigkeiten
Der Tab „System Status“ prüft beim Start, ob der neueste GitHub-Commit bzw. das neueste GitHub-Release
neuer als der installierte Launcher-Build ist, und zeigt fehlende Java-/Linux-Laufzeitabhängigkeiten an.
Ein Push eines Versions-Tags wie `v1.0.1` startet den Release-Workflow. Er veröffentlicht einen
Windows-Setup-Installer, ein Debian-Paket und ein portables Linux-AppImage, jeweils mit SHA-256-Prüfsumme.
Der Update-Button lädt das passende Paket für Betriebssystem und Linux-Distribution nach
`~/.cache/neokit/updates/` (Linux) bzw. `./updates/` (Windows), prüft die Prüfsumme und öffnet
anschließend den nativen Installer. Die Installation muss dort noch bestätigt werden.

Unter Linux richtet sich die Asset-Auswahl nach `/etc/os-release`:
- Arch / Manjaro / EndeavourOS: `.AppImage`
- Debian / Ubuntu / Mint: `.deb`, danach `.AppImage`
- Fedora / RHEL / openSUSE und sonstige Distributionen: `.AppImage` (ein `.rpm` wird bevorzugt, falls ein Release es enthält)

`xdg-utils` (`xdg-open`) wird zum Öffnen benötigt; schlägt das Öffnen fehl, zeigt der Tab den
den heruntergeladenen Pfad und einen Installationshinweis an. Ein AppImage wird als portable
Anwendung gestartet; es ersetzt keine Installation, die über einen Paketmanager verwaltet wird.
Ist für die installierte Plattform noch kein Release-Paket verfügbar, zeigt „Update instructions“
weiterhin den Quelltext-Build und das Repository an. Für den ersten Release-Workflow muss ein neuer
Versions-Tag größer als die installierte Version veröffentlicht werden.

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
