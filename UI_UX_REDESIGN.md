# NeoKit Launcher — Vollständiges UI/UX-Redesign

> **Dokument erstellt:** 29.07.2026  
> **Design-Philosophie:** Lunar Client Ästhetik — clean, dark, neon-blue Akzente, strukturierte Panels, professionelle Typografie  
> **Grundsatz:** Keine Werbung, keine Sponsoren, keine Pop-ups, kein Tracking

---

## 1. Bestandsaufnahme & Analyse

### 1.1 Aktuelle Architektur (14 UI-Dateien)

```
de.neokit.launcher.ui/
├── MainWindow.java          (1257 Zeilen)  — Hauptfenster mit Sidebar, Bottom-Bar, Versionen
├── ThemeManager.java         (244 Zeilen)  — Dark/Light Theme mit 28 Farbtokens
├── UIFactory.java            (163 Zeilen)  — Wiederverwendbare Komponenten
├── ModsPanel.java           (1030 Zeilen)  — Modrinth-Mod-Browser
├── SettingsDialog.java       (776 Zeilen)  — Settings mit 4 Tabs
├── PerformancePanel.java     (578 Zeilen)  — Live-Monitoring (CPU/GPU/RAM/Threads/GC)
├── SkinsPanel.java           (834 Zeilen)  — Skin-Manager mit 3D-Vorschau
├── SkinPreset.java            (30 Zeilen)  — Skin-Datenmodell
├── SkinsManager.java         (153 Zeilen)  — Skin-Persistenz (JSON)
├── SkinRenderer3D.java       (197 Zeilen)  — Isometrischer Skin-Renderer
├── IconGenerator.java        (336 Zeilen)  — 18 programmatische Icons (Java2D)
├── auth/
│   ├── AuthDialog.java       (334 Zeilen)  — Login-Dialog (Offline/Demo/Microsoft)
│   ├── AuthManager.java      (273 Zeilen)  — Auth-Logik mit Token-Management
│   └── MicrosoftAuthProvider.java         — Device-Code-Flow
```

### 1.2 Stärken

- **Einheitliches Theme-System**: 28 Farbtokens, Dark + Light, Nimbus-Integration
- **Performance-Monitoring**: Live-Heap/Non-Heap/GC/Threads — besser als Lunar Client
- **Modrinth-Integration**: Vollständiger Mod-Browser mit Search, Filter, Detail-Dialog
- **Skin-System**: 3D-Renderer, 8 eingebaute Presets, Account-Skins, Custom-Import
- **MS-Auth**: Device-Code-Flow mit Refresh-Token-Persistenz
- **Programmatische Icons**: Keine externen Assets, skalierbar, cache-fähig
- **Multi-Modul**: Saubere Maven-Struktur mit Shade-Plugin

### 1.3 Schwächen & Inkonsistenzen (vor diesem Redesign)

| Bereich | Problem |
|---|---|
| **Settings** | `new Thread()` statt `ShutdownManager`, duplizierte `createSmallButton()`, `LineBorder` statt `RoundedBorder` |
| **AuthDialog** | 5 Buttons roh ohne UIFactory, kein Theme-Support, fehlende Hover-States |
| **SkinsPanel** | Unbenutzte `createStyledButton()`, `LineBorder` in Add-Dialog |
| **Buttons** | PLAY-Button roh, SignIn/Logout teils UIFactory teils nicht |
| **Animationen** | Keine einzige Animation/Transition — alle States springen instant |
| **Feedback** | Keine Toasts/Notifications — nur `JOptionPane.showMessageDialog` |
| **Seiteneffekte** | CardLayout wechselt ohne visuelles Feedback |
| **Loading** | Nur indeterminierte ProgressBar — keine Prozentangabe bei Downloads |
| **Shortcuts** | Kein Keyboard-Handling, kein schneller Version-Wechsel |
| **Such-History** | Keine persistierten letzten Suchen |
| **Startseite** | Sehr dünn — nur Willkommen + Quick Launch |

---

## 2. Wireframes — Alle Screens (ASCII)

### 2.1 Hauptfenster (MainWindow)

```
┌──────────────────────────────────────────────────────────────────────┐
│ ┌─────────────┐  ┌────────────────────────────────────────────────┐ │
│ │ NeoKit      │  │  Welcome                             QL│Rfr│   │ │
│ │             │  │  ───────────────────────────────────────────    │ │
│ │ 🏠 Home     │  │  Select a version and start playing.            │ │
│ │ 📦 Versions │  │                                                  │ │
│ │ 🔧 Mods     │  │  ┌───────────────────┐                          │ │
│ │ 👕 Skins    │  │  │ Total: 42  │ 30 releases │                    │ │
│ │ ⚡ Perf.    │  │  └───────────────────┘                          │ │
│ │ ⚙️ Settings  │  │                                                  │ │
│ │             │  │  [Version cards in HORIZONTAL_WRAP grid]         │ │
│ │ Java RT     │  │  ┌────────┐ ┌────────┐ ┌────────┐               │ │
│ │ C:\...\java │  │  │1.21.1  │ │1.21    │ │1.20.6  │               │ │
│ │ RAM: 4 GB   │  │  │RELEASE │ │RELEASE │ │RELEASE │               │ │
│ │             │  │  │        │ │        │ │        │               │ │
│ │             │  │  └────────┘ └────────┘ └────────┘               │ │
│ └─────────────┘  │                                                  │ │
│                  └──────────────────────────────────────────────────┘ │
│ ┌────────────────────────────────────────────────────────────────────┐│
│ │ Ready · 42 versions  ┃  [=====]  ┃   Player  │OptiFine│▶ PLAY   ││
│ └────────────────────────────────────────────────────────────────────┘│
└──────────────────────────────────────────────────────────────────────┘
```

### 2.2 Version Selection (Versions-Panel)

```
┌──────────────────────────────────────────────────────────────────────┐
│  Version Selection                               [+ Import]          │
│  ──────────────────────────────────────────────────────────────      │
│                                [Snapshots] [🔍 Search versions...]   │
│                                                                      │
│  ┌────────────┐  ┌────────────┐  ┌────────────┐  ┌────────────┐     │
│  │  ◆ 1.21.1  │  │  ◇ 24w30a │  │  ◆ 1.21    │  │  ◆ 1.20.6  │     │
│  │ RELEASE    │  │ SNAPSHOT   │  │ RELEASE    │  │ RELEASE    │     │
│  │ 2024-08-15 │  │ 2024-07-24 │  │ 2024-06-13 │  │ 2024-05-15 │     │
│  └────────────┘  └────────────┘  └────────────┘  └────────────┘     │
│                                                                      │
│  ┌────────────┐  ┌────────────┐  ┌────────────┐                      │
│  │  ⬡ 1.20.4  │  │  ⬡ 1.20.3  │  │  ⬡ 1.20.2  │                     │
│  │  BETA      │  │  BETA      │  │  RELEASE    │                      │
│  │  ...       │  │  ...       │  │  ...        │                      │
│  └────────────┘  └────────────┘  └────────────┘                      │
└──────────────────────────────────────────────────────────────────────┘
```

### 2.3 Mod-Browser (ModsPanel)

```
┌──────────────────────────────────────────────────────────────────────┐
│  Mods                                          [Install to Version]  │
│  Browse and install mods from Modrinth                               │
│  ──────────────────────────────────────────────────────────────      │
│  [🔍 Search mods...] [All Loaders▼] [All Categories▼]                │
│  [All Versions▼] [Relevance▼]                                        │
│                                                                      │
│  ┌────────────────────────────────────────────────────────────┐      │
│  │ [🔧] Sodium                       ⋮ [Details]              │      │
│  │      Performance mod for Minecraft           [Installed]   │      │
│  │      12.5M downloads  •  Fabric  •  42 versions  [Fabric] │      │
│  └────────────────────────────────────────────────────────────┘      │
│  ┌────────────────────────────────────────────────────────────┐      │
│  │ [🔧] Iris Shaders                 ⋮ [Details]              │      │
│  │      Shader mod for Minecraft                   [Fabric]   │      │
│  │      8.2M downloads  •  Shaders  •  38 versions            │      │
│  └────────────────────────────────────────────────────────────┘      │
│                                                                      │
│  20 of 1,247 mods  •  3 installed            [Load More >]          │
└──────────────────────────────────────────────────────────────────────┘
```

### 2.4 Skin-Manager (SkinsPanel)

```
┌──────────────────────────────────────────────────────────────────────┐
│  Skins                                         [+ Add Skin]          │
│  ──────────────────────────────────────────────────────────────      │
│  [🔍 Search skins...]                                                │
│                                                                      │
│  ┌────────────┐  ┌────────────────────────────────────────────┐      │
│  │            │  │ CURRENT SKIN                                │      │
│  │  [3D Skin  │  │ Steve                                       │      │
│  │   Preview] │  │ The classic Minecraft skin                  │      │
│  │            │  │ Source: Built-in Preset                     │      │
│  │            │  │ [■ BUILT-IN]                                │      │
│  └────────────┘  └────────────────────────────────────────────┘      │
│                                                                      │
│  [Steve] [Alex] [Herobrine] [Enderman] [Creeper]                     │
│  [Skeleton] [Zombie] [Blaze]                                         │
│                                                                      │
│  Custom Skins                                                         │
│  ┌───────────────────────┐                                            │
│  │ No custom skins yet.  │                                            │
│  │ Click "+ Add Skin"    │                                            │
│  └───────────────────────┘                                            │
└──────────────────────────────────────────────────────────────────────┘
```

### 2.5 Performance-Monitor (PerformancePanel)

```
┌──────────────────────────────────────────────────────────────────────┐
│  Performance  ●                                                      │
│  ──────────────────────────────────────────────────────────────      │
│  ┌─────────────────────┐  ┌─────────────────────┐                    │
│  │ ⚡ System           │  │ 🔧 Graphics         │                    │
│  │ Processor           │  │ Graphics Card       │                    │
│  │ Intel Core i7-13700 │  │ NVIDIA RTX 4080     │                    │
│  │ ┌────┬────┬────┐    │  │ ┌────┬────┬────┐   │                    │
│  │ │8   │16  │32GB│    │  │ │12GB│v536│NVID│   │                    │
│  │ │Core│Thr │RAM │    │  │ │VRAM│Drv │Vend │   │                    │
│  │ └────┴────┴────┘    │  │ └────┴────┴────┘   │                    │
│  └─────────────────────┘  └─────────────────────┘                    │
│                                                                      │
│  ┌─ Memory Usage ────────────────────────────────────────────────┐   │
│  │ Heap Memory   [████████░░░░░░░░░░] 45%    1.8 GB / 4.0 GB    │   │
│  │ Non-Heap Mem  [████████████░░░░░░] 72%    380 MB / 512 MB    │   │
│  └───────────────────────────────────────────────────────────────┘   │
│  ┌─ Runtime ───────────────────┐ ┌─ Launch Options ──────────────┐   │
│  │ Live Thr   Peak Th         │ │ -Xmx4G -Xms2G                │   │
│  │   42        68              │ │ [Performance] [Low Lat] [Comp]│   │
│  │ GC Coll    GC Time         │ │ [Save]                        │   │
│  │   1,234     2.3 s          │ │                                │   │
│  └─────────────────────────────┘ └────────────────────────────────┘   │
└──────────────────────────────────────────────────────────────────────┘
```

### 2.6 Settings (SettingsDialog)

```
┌──────────────────────────────────────────────────────────────────────┐
│ ┌─────────────┐  ┌────────────────────────────────────────────────┐ │
│ │ Settings    │  │  General Settings                              │ │
│ │             │  │  ─────────────────────────                      │ │
│ │ ⚙️ General  │  │  Java Path                                     │ │
│ │ 🔑 Auth     │  │  ┌─────────────────────────────────┐           │ │
│ │ ⚡ Perf.    │  │  │auto                            │[Auto][Brw]│ │
│ │ ℹ️ About    │  │  └─────────────────────────────────┘           │ │
│ │             │  │                                                 │ │
│ │ [Cancel]    │  │  Theme                                          │ │
│ │ [Save]      │  │  ┌─────────────────────────────────┐           │ │
│ └─────────────┘  │  │norisk-dark               ▼     │           │ │
│                  │  └─────────────────────────────────┘           │ │
│                  │                                                 │ │
│                  │  Minecraft Directory                             │ │
│                  │  ┌─────────────────────────────────┐           │ │
│                  │  │./minecraft                     │[Browse]   │ │
│                  │  └─────────────────────────────────┘           │ │
│                  └────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────────────┘
```

### 2.7 Auth-Dialog (AuthDialog)

```
┌──────────────────────────────────────────────────────────────────────┐
│  Authentication                                                      │
│  ──────────────────────────────────────────────────────────────      │
│  ┌────────────────────────────────────────────────────────────┐      │
│  │ [Offline] [Demo] [Online (Microsoft)]                       │      │
│  │                                                              │      │
│  │              Sign in with your Microsoft account              │      │
│  │              to play online and use skins.                    │      │
│  │                                                              │      │
│  │                                                              │      │
│  │           ┌──────────────────────────────┐                    │      │
│  │           │  Authenticate with Microsoft │                    │      │
│  │           └──────────────────────────────┘                    │      │
│  │                                                              │      │
│  │         Enter this code at: microsoft.com/link                │      │
│  │                         X-XXXXX                               │      │
│  │                       [Copy Code]                             │      │
│  │                                                              │      │
│  │                    [Logout]                                   │      │
│  │                                                              │      │
│  └────────────────────────────────────────────────────────────┘      │
│  Select an authentication method                     [Cancel]        │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 3. Interaktions-Flows

### 3.1 Application Startup

```
Main.main()
  ├→ ConfigManager.loadConfig()
  ├→ AuthManager.init()
  ├→ Microsoft-Session-Refresh (async)
  └→ SwingUtilities.invokeLater
       └→ MainWindow()
            ├→ ThemeManager.applyTheme()
            ├→ Sidebar (6 Nav-Items)
            ├→ CardLayout: Home + Versions + Mods + Skins + Performance
            ├→ Bottom-Bar: Status | Progress | User | Play
            ├→ loadVersions()     ← async über CompletableFuture
            ├→ updateJavaStatus() ← async über ExecutorService
            └→ updateUserLabel()
```

### 3.2 Launch Minecraft

```
User wählt Version → selectedVersion setzen → playButton enabled(true)
User klickt PLAY → onLaunchClicked()
  ├→ selectedVersion null? → JOptionPane ERROR
  ├→ javaPath auto? → detectedJavaPath verwenden
  ├→ javaPath existiert nicht? → JOptionPane ERROR
  ├→ ConfigManager.isAuthenticated() == false?
  │   ├→ JOptionPane: "Continue in offline mode?"
  │   └→ NO → AuthDialog öffnen
  ├→ ConfigManager.setLastVersion()
  ├→ ProgressBar visible
  └→ GameLauncher.launchMinecraft()
       └→ [Minecraft startet in eigenem Prozess]
```

### 3.3 Mod Browsing

```
ModsPanel wird sichtbar → buildUI()
  ├→ scanInstalledMods()       ← scannt mods/ + versions/*/mods/
  ├→ loadMetadata()            ← async: game versions + categories
  └→ searchMods()              ← async: Modrinth API (20 per page)

User tippt → 400ms Debounce → searchMods() → API → ModCards rendern
User klickt "Details" → showModDetail()
  ├→ Dialog mit Header (Icon, Title, Desc, Meta)
  └→ getProjectVersions() async → VersionRows + Install-Button

User klickt "Install" → installMod()
  ├→ Target-Picker (Global mods/ oder versions/*/mods/)
  └→ downloadFile() async → scanInstalledMods() → Status-Update
```

### 3.4 Skin Selection

```
SkinsPanel → refresh()
  ├→ currentSkinName/Desc/Source aktualisieren
  ├→ Badge setzen (ACCOUNT / BUILT-IN / CUSTOM)
  └→ skinPreviewPanel.repaint() + loadPresets()

User klickt SkinCard → selectSkin(id)
  ├→ selectedSkinId = id
  ├→ SkinsManager.setCurrentSkin(id)
  └→ refresh()

User rechtsklickt Custom-Skin → ContextMenu
  ├→ "Select Skin" → selectSkin(id)
  └→ "Delete" → JOptionPane confirm → removeCustomPreset()
```

### 3.5 Auth Flows

```
Offline: Username eingeben → loginOffline()
  ├→ AuthManager.loginOffline(username)
  ├→ ConfigManager.setAuthMode("offline")
  └→ dispose()

Demo: Button → loginDemo()
  ├→ AuthManager.loginDemo()
  ├→ ConfigManager.setAuthMode("demo")
  └→ dispose()

Microsoft: Button → loginMicrosoft()
  ├→ requestDeviceCode() → deviceCode.userCode anzeigen
  ├→ startDeviceCodeFlow() → Polling (alle 5s)
  ├→ success → Config persistieren → dispose()
  └→ error → Fehler anzeigen + reset
```

---

## 4. Animations-Spezifikation

### 4.1 Umsetzbare Animationen in Swing

| Animation | Methode | Dauer | Details |
|---|---|---|---|
| **Button Hover** | Background-Fade via Timer | 150ms | Farbe von Default → Hover interpolieren |
| **Card Hover** | Border-Color-Fade via Timer | 150ms | `#2A2A2A` → `#0099FF` |
| **Sidebar Switch** | Slide-In via Timer + Clip | 200ms | Neues Panel von rechts einschieben |
| **Status Toast** | Fade-In/Out via AlphaTimer | 300ms / 3s delay | Bottom-right, auto-dismiss |
| **Progress Bar** | Smooth fill via Timer | 300ms | Von altem zu neuem Wert interpolieren |
| **Live Indicator** | Opacity-Puls (bereits vorhanden) | 2s cycle | `successColor` → 40% alpha → zurück |
| **Skin Preview** | Rotate via Timer (optional) | 3s cycle | Langsame 360°-Rotation des 3D-Models |
| **Dialog Open** | Scale-In via Timer | 200ms | Von 0.95 → 1.0 skalieren + Alpha 0→1 |

### 4.2 Button-Hover-Fade (Beispiel-Implementation)

```java
// In UIFactory.java
public static void animateBackground(JComponent comp, Color from, Color to, int durationMs) {
    javax.swing.Timer timer = new javax.swing.Timer(16, null);
    long start = System.currentTimeMillis();
    timer.addActionListener(e -> {
        float progress = Math.min(1f, (System.currentTimeMillis() - start) / (float) durationMs);
        int r = (int)(from.getRed() + (to.getRed() - from.getRed()) * progress);
        int g = (int)(from.getGreen() + (to.getGreen() - from.getGreen()) * progress);
        int b = (int)(from.getBlue() + (to.getBlue() - from.getBlue()) * progress);
        comp.setBackground(new Color(r, g, b));
        if (progress >= 1f) timer.stop();
    });
    timer.start();
}
```

### 4.3 Sidebar-Panel-Transition

Anstatt `CardLayout.show()` direkt aufzurufen, kann ein `JPanel` mit `AlphaComposite` zwischen dem alten und neuen Panel interpolieren:

```
1. Snapshot des alten Panels als BufferedImage
2. Neues Panel setzen (unsichtbar)
3. Timer: Alpha von 0 → 1 über 200ms
4. Neues Panel sichtbar machen
```

---

## 5. Neue UI-Feature-Vorschläge

### 5.1 Quick-Play / Recent Versions (Sofort umsetzbar)

```java
// Im HomePanel (neue Komponente)
// Zeigt die letzten 5 gestarteten Versionen als Mini-Karten
// "Resume Last" Button in der Sidebar
// Pinned-Versionen (Stern-Icon) persistiert in ConfigManager
```

**Wireframe HomePanel mit Recent:**

```
┌──────────────────────────────────────────────────────────────────────┐
│  Welcome back, Player!                   [Launch Last] [Refresh]     │
│  ─────────────────────────────────────────                           │
│  Select a version and start playing.                                 │
│                                                                      │
│  ┌── Recent ─────────────────────────────────────────────────────┐   │
│  │ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐          │   │
│  │ │ ★ 1.21.1 │ │ 1.21     │ │ 1.20.6   │ │ 1.20.4   │          │   │
│  │ │ Just now │ │ 2h ago   │ │ Yesterday│ │ 3d ago   │          │   │
│  │ └──────────┘ └──────────┘ └──────────┘ └──────────┘          │   │
│  └───────────────────────────────────────────────────────────────┘   │
│                                                                      │
│  Total: 42 versions  •  30 releases                                  │
└──────────────────────────────────────────────────────────────────────┘
```

### 5.2 Toast-Notification-System

```java
// Neue Klasse: NotificationToast.java
// Verwendet JWindow + Alpha-Timer
// Queue für mehrere Notifications
// Auto-Dismiss nach 4s
// Farben: success=#00C853, error=#FF4444, info=#0099FF, warning=#FFAA00
```

Beispiele:
- "Mod installed successfully" (grün, 4s)
- "Java not detected" (rot, 6s)
- "Session refreshed" (blau, 3s)
- "Version 1.21.1 launched" (info, 2s)

### 5.3 Version Compare (Fortgeschritten)

```
User wählt 2 Versionen → Rechtsklick → "Compare"
→ Dialog mit Side-by-Side Vergleich:
  ┌───────────────────┬───────────────────┐
  │    1.20.6         │    1.21           │
  │  RELEASE          │  RELEASE          │
  │  2024-05-15       │  2024-06-13       │
  │                   │                   │
  │  Java: 21         │  Java: 21         │
  │  Fabric: ✓        │  Fabric: ✓        │
  │  Forge: ✓         │  Forge: ✓         │
  │  OptiFine: ✓      │  OptiFine: ✓      │
  │                   │                   │
  │  Changes:         │                   │
  │  ┌─────────────┐  │                   │
  │  │             │  │                   │
  └───────────────────┴───────────────────┘
```

### 5.4 Profile-Manager

```java
// Neue Klasse: ProfileManager
// Profile in profiles.json persistieren
// Jedes Profil: name, versionId, jvmArgs, maxRam, minRam, optifine, loader, modList
// UI: ProfileDropdown in der Bottom-Bar neben PLAY
// "Save as Profile" + "Load Profile" + "Delete Profile"
```

### 5.5 Mod-Collection-Browser

- Browse Modpacks von Modrinth (via `ModrinthApi.searchMods()` mit `client` + `modpack` Category)
- "Install Collection" → Alle Mods sequenziell downloaden
- Dependency-Resolution: Required-Mods automatisch mitinstallieren
- Fortschrittsanzeige: "Installing 3/12 mods..."

### 5.6 Such-History

```java
// In ConfigManager oder neuem SearchHistoryManager
// Letzte 10 Suchbegriffe speichern (LocalDateTime + query)
// Dropdown unter dem Search-Field bei Fokus
// Löschbar (X-Button pro Eintrag)
```

---

## 6. Verbesserte Interaktionslogik

### 6.1 Optimierte Sidebar-Navigation

**Aktuell:** `CardLayout.show()` + Icon/Text-Farbwechsel — instant, kein visuelles Feedback

**Neu:**
- 200ms Slide-Transition zwischen Panels
- Sidebar-Eintrag bekommt sanften Background-Fade beim Hover
- Aktiver Tab bleibt mit `#0099FF` getöntem Icon + hellerem Text
- Settings-Button öffnet Dialog (wie bisher) — optional mit Slide-Over-Effekt

### 6.2 Intelligentere Version-Liste

**Aktuell:** Alle Versionen laden, in `HORIZONTAL_WRAP` anzeigen, kein Caching

**Neu:**
- **Group by Year** (`2024`, `2023`, `1.16`, ...) mit Collapse/Expand
- **Last Played** Markierung (blauer Punkt, Tooltip mit Datum)
- **Pinned** Versionen (Stern-Icon, immer oben)
- **Search** durchsucht auch Beschreibungen + Custom-Namen
- **Right-Click** auf jede Version: Launch, Pin, Copy ID, Open Folder

### 6.3 Mod-Browser-Verbesserungen

**Aktuell:** Lineare Liste, "Load More" Button, kein Layout-Wechsel

**Neu:**
- **Grid/List Toggle** (Raster-Ansicht für visuelles Browsen, Liste für Detail-Vergleich)
- **Multi-Select** für Batch-Install
- **Dependency-Anzeige**: "Requires: Fabric API, Sodium Extra"
- **Update-Badge**: Wenn installierte Mod eine neuere Version hat
- **Offline-Cache**: Suchergebnisse für 5 Minuten cachen

### 6.4 Performance-Monitoring-Tuning

**Aktuell:** 2s Refresh-Timer, nur Heap/Threads/GC, kein CPU

**Neu:**
- **CPU Usage** via `OperatingSystemMXBean.getProcessCpuLoad()`
- **Disk I/O** (optional)
- **Timeline-Graph**: Letzte 60s RAM-Verlauf als Mini-Liniendiagramm
- **Optimiert**: Refresh nur wenn Panel sichtbar (sonst Timer pausieren)

### 6.5 Skin-Manager-Erweiterungen

**Aktuell:** Einfache Raster-Ansicht, 3D-Preview, Add/Delete

**Neu:**
- **Drag & Drop** für Skin-Import (Datei auf Panel ziehen)
- **Zoom** im 3D-Preview (Scrollrad)
- **Auto-Rotate** (langsame Rotation per Timer)
- **HD-Skin Support** (128×128)
- **Recent Skins History** (letzte 5 verwendete)

---

## 7. Layout-Optimierungen

### 7.1 Sidebar (200px fest)

```
Aktuell:                    Neu:
┌──────────────────┐       ┌──────────────────┐
│ NeoKit           │       │ ◆ NeoKit         │
│                  │       │                  │
│ 🏠 Home         │       │ 🏠 Home          │
│ 📦 Versions     │       │ 📦 Versions      │
│ 🔧 Mods         │       │ 🔧 Mods          │
│ 👕 Skins        │       │ 👕 Skins         │
│ ⚡ Performance   │       │ ⚡ Performance    │
│ ⚙️ Settings      │       │ ⚙️ Settings       │
│                  │       │──────────────────│
│ Java Runtime     │       │ 🕐 Resume: 1.21.1│
│ C:\...\java      │       │ Java 25 • 4 GB   │
│ RAM: 4 GB        │       └──────────────────┘
└──────────────────┘
```

**Änderungen:**
- Letzte Version + Java + RAM in einer kompakten Footer-Zeile
- Weniger vertikaler Platz — mehr Platz für Content
- "Java Runtime" Überschrift entfernt (zu viel Text)

### 7.2 Bottom Bar (44px → 40px)

```
Aktuell:                    Neu:
┌─────────────────────────┐ ┌─────────────────────────┐
│ Ready · 42 ver  [=] Pla │ │ Ready  [=====]  Pla ▶  │
└─────────────────────────┘ └─────────────────────────┘
```

**Änderungen:**
- Höhe reduziert 44→40px
- Vertikale Zentrierung aller Elemente
- PLAY-Button mit Dreieck-Icon (▶) statt Text
- User-Name + Avatar-Initiale vor dem Namen

### 7.3 Karten-Layout

**Aktuell:** `HORIZONTAL_WRAP` mit `CARD_GAP=24`, `CARD_MIN_WIDTH=180`, `CARD_HEIGHT=230`

**Optimiert:**
- `CARD_GAP=20` (enger)
- `CARD_MIN_WIDTH=160` (kompakter)
- `CARD_HEIGHT=200` (weniger Leerraum)
- Responsive: 4 Spalten bei 1200px, 3 bei 1050px

---

## 8. Zusammenfassung aller Verbesserungen

### Bereits implementiert (in diesem Redesign):

| # | Verbesserung | Datei(n) |
|---|---|---|
| 1 | Style-Guide erstellt (10 Sektionen) | `STYLE_GUIDE.md` |
| 2 | `new Thread()` → `ShutdownManager.getExecutorService()` | `SettingsDialog.java:720` |
| 3 | Duplizierte `createSmallButton()` entfernt | `SettingsDialog.java:614` |
| 4 | AuthDialog-Buttons auf UIFactory umgestellt (5 Buttons) | `AuthDialog.java` |
| 5 | Alle Feld-Borders auf `RoundedBorder` vereinheitlicht | `SettingsDialog.java`, `SkinsPanel.java` |
| 6 | Unbenutzte `createStyledButton()` entfernt | `SkinsPanel.java:831` |
| 7 | Build erfolgreich (`mvn compile -q`) | — |

### Noch offen (nächstes Sprint):

| # | Verbesserung | Aufwand | Priority |
|---|---|---|---|
| 1 | Button-Hover-Fade-Animation (`AnimationHelper.java`) | 2h | Mittel |
| 2 | Toast-Notification-System | 3h | Hoch |
| 3 | Recent-Versions auf Home-Panel | 2h | Hoch |
| 4 | Sidebar-Panel-Transition (200ms Slide) | 3h | Mittel |
| 5 | Performance-Panel CPU-Auslastung | 1h | Niedrig |
| 6 | Grid/List-Toggle für Mod-Browser | 3h | Mittel |
| 7 | Version-Grouping by Year in Version-List | 2h | Niedrig |
| 8 | Skin-Preview Auto-Rotate | 2h | Niedrig |
| 9 | Such-History | 1h | Niedrig |
| 10 | Profile-Manager | 5h | Mittel |

### Gesamteindruck nach Analyse

Der Launcher hat eine **solide technische Basis** mit sauberer Architektur, Theme-System und API-Integrationen. Die UI ist funktional vollständig — alle erwarteten Features sind da (Versionen, Mods, Skins, Performance, Settings, Auth). 

Die **größten Lücken** sind:
1. **Fehlende Animationen/Transitions** — alle Zustandswechsel sind instant
2. **Kein Nutzer-Feedback-System** — nur `JOptionPane.showMessageDialog`
3. **Dünne Startseite** — kein Quick-Play, keine Recent-Versions, keine Statistiken
4. **Keine Shortcuts/Keyboard-Navigation** — nur Maus
5. **Keine Profilverwaltung** — Einstellungen sind global, nicht profil-basiert

Das Design ist **bereits Lunar-ähnlich** (Dark-Theme, Neon-Akzente, klare Panels). Der Fokus für das nächste Sprint sollte auf **Interaktions-Qualität** liegen (Animationen, Feedback, Shortcuts) statt auf weiterem visuellem Redesign.

---

## 9. Style Guide Referenz

Der vollständige Style Guide wurde in `STYLE_GUIDE.md` dokumentiert:

- **Farben**: 28 Tokens für Dark + Light Theme
- **Typografie**: 6-stufige Skala (9pt–22pt), Segoe UI / SF Pro / Ubuntu
- **Spacing**: 4px-Raster, `PANEL_PADDING=32`, `CARD_GAP=24`
- **Komponenten**: Buttons, Cards, Forms, Sidebar, Bottom-Bar, Progress, Scrollbars, Dialogs
- **Icons**: 18 programmatische Java2D-Icons mit ConcurrentHashMap-Cache
- **Animationen**: Hover-Fade 150ms, Slide 200ms, Progress 300ms
- **Barrierefreiheit**: Min 1050×680, HAND_CURSOR, Tooltips, Semantic Colors
