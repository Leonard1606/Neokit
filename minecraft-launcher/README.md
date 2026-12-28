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

### Linux

Installiere Java 25 oder höher und Maven. Für die native Ordnerauswahl kann zusätzlich
`zenity` oder `kdialog` installiert werden; ohne diese Programme kann der integrierte
Dateiauswahldialog verwendet werden.

```bash
cd minecraft-launcher
mvn clean package
bash ./start.sh
```

`start.sh` baut das Projekt beim ersten Start automatisch, falls das ausführbare JAR fehlt.
Alternativ kannst du es nach dem Build direkt mit `java -jar target/minecraft-launcher-1.0.0.jar`
starten. Für GPU-Namen ist `pciutils` (`lspci`) optional; NVIDIA-Speichererkennung nutzt
`nvidia-smi`, sofern der NVIDIA-Treiber installiert ist.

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
Alle Einstellungen werden in `config.json` gespeichert:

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
