# NeoKit Component Library v1.0

> **Framework:** Java 25+ Swing (Nimbus L&F)  
> **Basis:** `de.neokit.launcher.ui.UIFactory.java` + `ThemeManager.java`  
> **Stil:** Dark-Theme (#0D0D0D), Neon-Blau-Akzent (#0099FF), flaches Design  
> **Stand:** 29.07.2026

---

## Inhaltsverzeichnis

1. [Button-System](#1-button-system)
2. [Panels & Cards](#2-panels--cards)
3. [Navigation](#3-navigation)
4. [Form Elements](#4-form-elements)
5. [Status Elements](#5-status-elements)
6. [Mod-Menü-Komponenten](#6-mod-menü-komponenten)
7. [Dialoge & Popups](#7-dialoge--popups)
8. [Icon System](#8-icon-system)
9. [Micro-Animations](#9-micro-animations)
10. [Beispiel-Layouts](#10-beispiel-layouts)

---

## 1. Button-System

### 1.1 Design-Regeln (Alle Buttons)

```yaml
Cursor:   HAND_CURSOR
Focus:    focusPainted(false) — kein Nimbus-Fokusring
Font:     12pt Bold (Primary) / 12pt Plain (Secondary)
Padding:  8px 18px (Standard) / 5px 12px (Small)
Übergang: Background-Change instant (optional Timer-Fade, siehe §9)
Disabled: foreground #505050, background gemuted, kein Cursor
```

### 1.2 Primary Button (Accent)

```ascii
┌──────────────────────────────────┐
│  Play / Save / Login / Install   │
└──────────────────────────────────┘

Properties:
  background:    #0099FF
  foreground:    #FFFFFF
  font:          Segoe UI Bold 12pt
  border:        none (EmptyBorder 8,18,8,18)
  height:        32-44px (kontextabhängig)

States:
  Default:   BG #0099FF  ┃ FG #FFFFFF
  Hover:     BG #33ADFF  ┃ FG #FFFFFF   (↑20% heller)
  Pressed:   BG #0088EE  ┃ FG #FFFFFF   (↓10% dunkler)
  Disabled:  BG #004D80  ┃ FG #808080   (50% Opazität)
  Focus:     BG #0099FF  ┃ FG #FFFFFF   (kein extra Ring)

Sizes:
  Default:   padding 8,18,8,18  → ~34px hoch
  Large:     padding 10,24,10,24 → ~38px hoch (PLAY-Button)
  Small:     padding 6,14,6,14  → ~28px hoch (SignIn)

Code:
  UIFactory.createAccentButton(String text, Theme, String fontName)
```

### 1.3 Secondary Button

```ascii
┌──────────────────────────────────┐
│  Refresh / Cancel / Close        │
└──────────────────────────────────┘

Properties:
  background:    #2A2A2A
  foreground:    #E8E8E8
  font:          Segoe UI Plain 12pt
  border:        none (EmptyBorder 8,18,8,18)

States:
  Default:   BG #2A2A2A  ┃ FG #E8E8E8
  Hover:     BG #333333  ┃ FG #FFFFFF   (↑10% heller)
  Pressed:   BG #252525  ┃ FG #E8E8E8   (↓5% dunkler)
  Disabled:  BG #1A1A1A  ┃ FG #505050

Code:
  UIFactory.createSecondaryButton(String text, Theme, String fontName)
```

### 1.4 Small Button (Bordered)

```ascii
┌──────────────────────┐
│  Browse / Preset      │
└──────────────────────┘

Properties:
  background:    #2A2A2A
  foreground:    #E8E8E8
  font:          Segoe UI Plain 11pt
  border:        1px solid #2A2A2A, radius 6px
  padding:       5px 12px

States:
  Default:   BG #2A2A2A  ┃ Border #2A2A2A
  Hover:     BG #333333  ┃ Border #0099FF
  Pressed:   BG #252525  ┃ Border #0088EE

Code:
  UIFactory.createSmallButton(String text, Theme, String fontName, ActionListener)
```

### 1.5 Ghost Button (Text-Only)

```ascii
┌──────────────────────────────────┐
│  Cancel / Skip / Remove          │
└──────────────────────────────────┘

Properties:
  background:    transparent (nur über Text-Buttons)
  foreground:    #E8E8E8
  font:          Segoe UI Plain 12pt
  border:        none
  padding:       8px 16px

States:
  Default:   BG transparent        ┃ FG #E8E8E8
  Hover:     BG #2A2A2A            ┃ FG #FFFFFF
  Pressed:   BG #252525            ┃ FG #E8E8E8
  Disabled:  BG transparent        ┃ FG #505050

Verwendung: Cancel in Dialogen, "Remove" in Kontextmenüs

Code:
  // Aktuell als roher JButton in SettingsDialog (Zeile 140-151):
  // Kann in UIFactory ausgelagert werden:
  public static JButton createGhostButton(String text, Theme theme, String fontName)
```

### 1.6 Toggle Button (Snapshots)

```ascii
┌──────────────┐
│  Snapshots    │  ← unchecked: BG #2A2A2A, FG #E8E8E8
└──────────────┘
┌──────────────┐
│  Snapshots    │  ← checked:   BG #0099FF, FG #FFFFFF
└──────────────┘

Properties:
  font:          Segoe UI Plain 11pt
  border:        none (EmptyBorder 5,12,5,12)
  focusPainted:  false

Interaktion:
  hover (unchecked): BG #333333
  click: toggle (keine Animation)
  checked → hover:   BG #33ADFF

Code:
  JToggleButton hideSnapshotsBtn = new JToggleButton("Snapshots");
  // manuelles Styling in MainWindow.java
```

### 1.7 PLAY-Button (Spezial)

```ascii
┌──────────────────────────────┐
│           ▶ PLAY             │  ← Einziger Button mit Icon+Text
└──────────────────────────────┘

Properties:
  background:    #0099FF (enabled) / #2A2A2A (disabled)
  foreground:    #FFFFFF (enabled) / #808080 (disabled)
  font:          Segoe UI Bold 13pt
  padding:       7px 28px
  height:        ~34px

States:
  Enabled:  BG #0099FF, Hover #33ADFF
  Disabled: BG #2A2A2A, FG #808080, kein Hover

Besonderheit: Der PLAY-Button ist der wichtigste Button der App.
Er sitzt in der Bottom-Bar rechtsbündig und ist immer sichtbar.

Code:
  // MainWindow.java Zeile 877-893
  playButton = new JButton("PLAY");  // roh, nicht über UIFactory
```

---

## 2. Panels & Cards

### 2.1 Section Card (Container)

```ascii
┌──────────────────────────────────────────────┐
│  ⚡ Performance                               │  ← Icon 14px + Title 13pt Bold
│  ────────────────────────────────────────     │
│                                               │
│  [Inhalt — BoxLayout Y_AXIS]                  │
│                                               │
└──────────────────────────────────────────────┘

Properties:
  background:    #1A1A1A (cardBackground)
  border:        1px solid #2A2A2A, radius 8px
  padding:       16px 18px
  alignmentX:    LEFT_ALIGNMENT
  maxWidth:      Integer.MAX_VALUE

Inhalt-Struktur:
  - TitleRow: Icon + Label (FlowLayout)
  - VSpace(10)
  - Content (BoxLayout Y_AXIS)

Verwendung:
  PerformancePanel: System, Graphics, Memory, Runtime, Launch Options
  Settings: GPU Info Card, Performance Presets Card

Code:
  PerformancePanel.createSectionPanel(String title, Icon icon)
```

### 2.2 Version Card

```ascii
┌─────────────────────────┐
│                         │
│         ◆               │  ← Icon 48px (Release=Diamond, Snapshot=Outline)
│                         │
│     CUSTOM              │  ← Badge 9pt Bold (Farben siehe §5.1)
│     1.21.1-fabric       │  ← Name 13pt Bold
│                         │
│     Custom version      │  ← Type 10pt / Date 9pt
│     My modded setup     │  ← Beschreibung (bei Custom)
└─────────────────────────┘

Properties:
  width:      180-240px (berechnet: (viewport - (cols+1)*24) / cols)
  height:     230px (fixed)
  bg:         #1A1A1A (cardBackground)
  border:     1px #2A2A2A, radius 8px
  selected:   2px #0099FF Border + bg #1A1A1A (sidebarActive)

Layout:
  NORTH:     Icon zentriert (48px)
  CENTER:    Text (BoxLayout Y_AXIS)
              - Badge (◉ CUSTOM)
              - Name (bold 13pt)
              - VSpace(3)
              - Type (plain 10pt)
              - VSpace(2)
              - Date / Description (plain 9pt)

Verwendung: JList mit HORIZONTAL_WRAP + VersionCardRenderer

Code:
  MainWindow.VersionCardRenderer (Klasse 1121-1256)
```

### 2.3 Mod Card (Liste)

```ascii
┌──────────────────────────────────────────────────────────────────┐
│ ┌────┐                                                          │
│ │Icon│  Sodium                                    ┌──────────┐ │
│ │48px│  Performance mod for Minecraft              │ [Details]│ │
│ └────┘                                            └──────────┘ │
│        12.5M downloads  [Fabric] [Performance]  42 versions    │
└──────────────────────────────────────────────────────────────────┘

Properties:
  height:     80px (max)
  bg:         #1A1A1A
  border:     1px #2A2A2A, radius 8px
  layout:     BorderLayout(12,0)

Struktur:
  WEST:      Icon (48x48, von Modrinth geladen oder Fallback-Icon)
  CENTER:    Info (BoxLayout Y_AXIS)
              - TitleRow: Name 14pt Bold + [Installed] Badge + Loader Badge
              - Description: HTML-wrapped, max 120 Zeichen, 11pt
              - MetaRow: Downloads | Category Tags | Version Count
  EAST:      Action (BoxLayout Y_AXIS mit [Details] Button)

Hover:  BG → #121212, Border → #0099FF (via addCardHover)
Double-Click: öffnet ModDetail-Dialog

Code:
  ModsPanel.createModCard(ModrinthSearchResult.Hit hit)
```

### 2.4 Mod Detail Card (Version Row)

```ascii
┌──────────────────────────────────────────────────────────────────┐
│  1.21.1-14.1-beta                       42 downloads  4.2 MB    │
│  Fabric | 1.21.1, 1.21                                       ┌──┐│
│  Published: 2024-08-15                                        │I ││
│  "Bug fixes and performance improvements"                     │n ││
│                                                               │st││
│                                                               │al││
│                                                               │l ││
│                                                               └──┘│
└──────────────────────────────────────────────────────────────────┘

Properties:
  height:     ~110px
  bg:         #1A1A1A (cardBackground)
  border:     1px #2A2A2A, radius 6px

Struktur:
  CENTER:  Info (BoxLayout)
            - Name + Version (12pt Bold)
            - Loaders + GameVersions (10pt)
            - Date (10pt)
            - Changelog (10pt italic, max 100 Zeichen)
  EAST:    Action (BoxLayout)
            - Downloads + Size Meta (10pt)
            - [Install] Accent Button

Code:
  ModsPanel.createVersionRow(ModrinthVersion, Hit, JDialog)
```

### 2.5 Skin Card

```ascii
┌──────────────────┐
│  [3D Skin        │
│   Preview]       │  ← 160x90px, isometrischer Render
│                  │     Fallback: Farbbox + Initiale
└──────────────────┘
┌──────────────────┐
│  Steve        ✓  │  ← Name 11pt Bold + Checkmark wenn selected
│  The classic     │
│  Minecraft skin  │  ← Desc 9pt (HTML-wrapped)
└──────────────────┘

Properties:
  size:       160x170px (fixed)
  bg:         #1A1A1A (selected: #121212)
  border:     1px #2A2A2A (selected: 2px #0099FF)
  radius:     8px
  cursor:     HAND_CURSOR

Hover:  BG → #121212, Border → #0099FF
Right-Click (Custom only): Open ContextMenu (Select / Delete)
Left-Click: selectSkin(id)

Code:
  SkinsPanel.createSkinCard(SkinPreset preset)
```

### 2.6 Stat Card (Mini)

```ascii
┌──────────────────────┐
│  Versionen            │  ← Label 10pt (#808080)
│  42                   │  ← Value 20pt Bold (#FFFFFF)
│  30 releases          │  ← Sub-Label 10pt (#808080)
└──────────────────────┘

Properties:
  size:       ~140x60px
  bg:         #1A1A1A
  border:     1px #2A2A2A, radius 8px
  padding:    10px 16px

Verwendung: Home-Panel (Versions-Statistik)

Code:
  MainWindow.updateStats()  — erzeugt dynamisch ein Stat-Card
```

### 2.7 GPU / Performance Stat Card

```ascii
┌──────────────────┐
│ Cores            │  ← Label 9pt (#808080)
│ 8                │  ← Value 13pt Bold (#00C853)
└──────────────────┘

Properties:
  height:     ~52px
  bg:         #1A1A1A (panelBackgroundAlt)
  radius:     8px (custom paint via RoundRectangle2D)
  padding:    8px 10px

Verwendung: PerformancePanel Mini-Stats (Cores, Threads, RAM, VRAM, etc.)

Code:
  PerformancePanel.createMiniStat(String label, JLabel value, Color)
  PerformancePanel.createStatCard(String label, JLabel value, Color)
```

---

## 3. Navigation

### 3.1 Sidebar (Hauptnavigation)

```ascii
┌──────────────────────┐
│ ◆ NeoKit             │  ← Logo: 16pt Bold, FG #FFFFFF
│                      │     Icon: LOGO 20px in accentColor
│ 🏠 Home              │  ← 40px Höhe pro Item
│ 📦 Versions          │     Icon 16px + Text 12pt + 10px Gap
│ 🔧 Mods              │
│ 👕 Skins             │  Active:   BG #1A1A1A, Icon #0099FF, Text #FFFFFF
│ ⚡ Performance        │  Inactive: BG #121212, Icon #808080, Text #808080
│ ⚙️ Settings           │  Hover:    BG #1A1A1A (nur wenn inaktiv)
│                      │
│ Java 25 • 4 GB       │  ← Footer: 10pt, FG #808080
└──────────────────────┘

Properties:
  width:      200px (fest)
  bg:         #121212 (sidebarBackground)
  layout:     BoxLayout(Y_AXIS)

Items:
  - LogoPanel:    FlowLayout(LEFT, 14, 12), maxHeight 48px
  - VSpace(4)
  - 6x NavItem:   BorderLayout, maxSize 200x40, padding 0,14,0,14
  - VGlue
  - JavaPanel:    BoxLayout(Y_AXIS), padding 0,14,12,14

Interaktion:
  mouseEntered:  if (idx != activeIdx) → BG #1A1A1A
  mouseExited:   if (idx != activeIdx) → BG #121212
  mouseClicked:  setActiveSidebar(idx)
                  → altes Item: BG #121212, Icon/Text #808080
                  → neues Item: BG #1A1A1A, Icon #0099FF, Text #FFFFFF
                  → CardLayout.show() für Panels
                  → new SettingsDialog() für Settings (kein Panel)

Kein Accent-Balken (Lunar-Style): Nur Background-Change, kein farbiger Rand links.

Code:
  MainWindow.createSidebar(Theme, String fontName)
  MainWindow.setActiveSidebar(int idx)
```

### 3.2 Settings Sidebar (Sub-Navigation)

```ascii
┌──────────────────────┐
│  Settings             │  ← Title 20pt Bold, padding 5,10,18,10
│                      │
│  ⚙️ General          │  ← 48px Höhe pro Tab
│  🔑 Authentication   │     Icon 16px + Text 13pt
│  ⚡ Performance       │
│  ℹ️ About             │  Active:   BG #1A1A1A, Icon/Text #FFFFFF, Bold
│                      │  Inactive: BG #121212, Icon/Text #808080
│                      │  Hover:    BG #1A1A1A, Icon/Text #FFFFFF
│                      │
│  [Cancel]            │  ← Bottom-verankerte Buttons
│  [Save]              │
└──────────────────────┘

Properties:
  width:      200px
  bg:         #121212
  border:     right 1px #2A2A2A

Items: 4 Tabs, CardLayout-basierter Content-Wechsel

Interaktion (mit hoverCount-Schutz):
  mouseEntered: hoverCount++
    if (idx != activeIdx) → BG #1A1A1A, Icon/Text #FFFFFF
  mouseExited: hoverCount--
    if (hoverCount == 0) → reset zu aktiv/inaktiv State
  mouseClicked: showTab(idx)

Unterschied zur Haupt-Sidebar:
  - Höhere Items (48px vs 40px)
  - Bold/Plain Font-Wechsel für aktiv/inaktiv
  - hoverCount-Schutz gegen flackernde States bei Kindern

Code:
  SettingsDialog — sidebar + tabButtons + tabIconLabels + tabTextLabels
```

### 3.3 Bottom Bar (Status-Leiste)

```ascii
┌──────────────────────────────────────────────────────────────────────────┐
│  Ready · 42 versions    ┃  [⟳]    ┃    Player  │OptiFine│ ▶ PLAY      │
└──────────────────────────────────────────────────────────────────────────┘
  ↑ 16px padding                                                         ↑ 16px

Properties:
  height:     44px
  bg:         #121212 (toolbarBackground)
  border:     top 1px #2A2A2A (MatteBorder)
  layout:     BorderLayout()

Sektionen:
  WEST:      statusLabel (11pt, #808080) + padding 0,16,0,0
  CENTER:    progressPanel (FlowLayout, centered)
              - progressBar (indeterminate, 160x4px, unsichtbar wenn idle)
  EAST:      rightSide (FlowLayout, RIGHT, gap 8, padding 0,0,0,16)
              - userLabel (11pt, #808080 / #E8E8E8)
              - signInBtn (Accent, small) / logoutBtn (Secondary, small)
              - optifineCheckbox (11pt, #E8E8E8)
              - playButton (▶ PLAY, 13pt Bold #FFFFFF, BG #0099FF)

Play-Button Besonderheiten:
  - Nur Button mit festem BG-Wechsel zu #2A2A2A wenn disabled
  - Enabled: BG #0099FF, Hover #33ADFF
  - Disabled: BG #2A2A2A, FG #808080, Hover deaktiviert

Code:
  MainWindow.createBottomBar(Theme, String fontName)
```

---

## 4. Form Elements

### 4.1 Text Input

```ascii
┌────────────────────────────────────────────┐
│  Search versions...                         │  ← Placeholder via clientProperty
└────────────────────────────────────────────┘

Properties:
  background:    #1A1A1A (comboBoxBackground)
  foreground:    #E8E8E8 (comboBoxForeground)
  caretColor:    #E8E8E8
  font:          Segoe UI Plain 12-13pt
  border:        1px #2A2A2A, radius 6px (RoundedBorder)
  padding:       6-8px 10-12px
  height:        36px (max)

States:
  Default:  Border #2A2A2A
  Focus:    Border #0099FF (via Nimbus-Fokus-Ring)
  Disabled: BG #121212, FG #505050
  Placeholder: via putClientProperty("JTextField.placeholderText", "...")

Verwendung:
  - Versions-Suche (MainWindow)
  - Mod-Suche (ModsPanel)
  - Skin-Suche (SkinsPanel)
  - Version-Name/Description (Import-Dialog)
  - JSON/JAR-Path (Import-Dialog)
  - Skin-Name/URL (Add-Skin-Dialog)

Code:
  // Standard-Feld:
  JTextField field = new JTextField();
  field.putClientProperty("JTextField.placeholderText", "Search...");
  field.setBorder(BorderFactory.createCompoundBorder(
    new UIFactory.RoundedBorder(theme.borderColor, 1, 6),
    new EmptyBorder(8, 12, 8, 12)
  ));
```

### 4.2 Dropdown (ComboBox)

```ascii
┌────────────────────────────────────────────┐
│  All Loaders                          ▼    │
└────────────────────────────────────────────┘

Properties:
  background:    #1A1A1A
  foreground:    #E8E8E8
  selectionBackground: #0099FF
  selectionForeground: #FFFFFF
  font:          Segoe UI Plain 12pt
  border:        1px #2A2A2A, radius 6px

Items:
  - "All Loaders", "Fabric", "Forge", "Quilt", "NeoForge"
  - "All Categories", "All Versions", "Relevance", "Downloads", etc.

Verwendung:
  - Mod-Filter (ModsPanel): Loader, Category, Version, Sort
  - Settings: Theme, Auth Mode, RAM
  - Version Import: Type (Custom/Release/Snapshot)

Code:
  JComboBox<String> combo = new JComboBox<>(items);
  combo.addActionListener(e -> { /* filter/sort */ });
```

### 4.3 Checkbox (Toggle)

```ascii
☐ OptiFine         ← unchecked: FG #E8E8E8, 11pt
☑ Snapshots        ← checked:   FG #0099FF (via isSelected)

Properties:
  font:          Segoe UI Plain 11pt
  foreground:    #E8E8E8
  background:    #121212 (panelBackground)
  focusPainted:  false

Verwendung:
  - OptiFine-Toggle in Bottom-Bar (MainWindow)
  - Snapshots-Filter in Versions-Header (MainWindow)

Code:
  JCheckBox cb = new JCheckBox("OptiFine");
  cb.addActionListener(e -> ConfigManager.setOptifineEnabled(cb.isSelected()));
```

### 4.4 Slider (RAM — via ComboBox-Ersatz)

```ascii
┌────┐
│  4 │  ← JComboBox<Integer> 1..32
└────┘
  ↑ 4 GB ausgewählt
  "Recommended: 8 GB (System: 32 GB)"

Properties:
  font:          Segoe UI Plain 13pt
  bg:            #1A1A1A
  fg:            #E8E8E8
  items:         dynamisch 1..Math.min(32, totalSystemRamGb)

Verwendung:
  - Max RAM (SettingsDialog Performance)
  - Min RAM (SettingsDialog Performance)

Limitierungen: Swing hat keinen natives Slider mit Theme-Support.
Aktuelle Lösung: ComboBox als Platzhalter.
Zukunft: Custom JSlider mit Theme-Farben (siehe §9.5).

Code:
  JComboBox<Integer> maxRamBox = new JComboBox<>();
  for (int i = 1; i <= Math.min(32, totalGb); i++) maxRamBox.addItem(i);
```

### 4.5 TextArea / JVM Args (Monospace)

```ascii
┌────────────────────────────────────────────┐
│  -Xmx4G -Xms2G -XX:+UseG1GC                │
└────────────────────────────────────────────┘

Properties:
  font:          Consolas Plain 11pt (Monospace)
  background:    #1A1A1A (panelBackgroundAlt)
  foreground:    #E8E8E8
  border:        1px #2A2A2A, radius 6px
  padding:       8px 12px

Verwendung: JVM-Argumente in PerformancePanel mit Preset-Buttons

Code:
  jvmArgsField = new JTextField();
  jvmArgsField.setFont(new Font("Consolas", Font.PLAIN, 11));
```

---

## 5. Status Elements

### 5.1 Badges

```ascii
 ● RELEASE      #00C853 (grün)        → Version ist stabil
 ● SNAPSHOT     #FFAA00 (gelb)        → Experimentelle Version
 ● BETA         #FF4444 (rot)         → Legacy-Beta
 ● ALPHA        #FF4444 (rot)         → Legacy-Alpha
 ● CUSTOM       #0099FF (blau)        → Selbst importiert
 ● INSTALLED    #50C878 (hellgrün)    → Mod/Skin ist installiert
 ● ACCOUNT      #0099FF (blau)        → Account-Skin aktiv
 ● BUILT-IN     #00C853 (grün)        → Eingebautes Skin-Preset

Properties:
  font:          Segoe UI Bold 9pt
  border:        1px solid (gleiche Farbe wie Text), radius 4px
  padding:       2px 6px
  icon:          BADGE_DOT 8px in Badge-Farbe (optional)

Layout:   [Icon] [Text]  →  JLabel mit setIcon + setText
Position: Badge oben links in Cards, inline in Mod-Cards

Code:
  // MainWindow VersionCardRenderer:
  badgeLabel.setIcon(IconGenerator.getIcon(IconGenerator.Icon.BADGE_DOT, 8, badgeColor));
  badgeLabel.setForeground(badgeColor);
  badgeLabel.setText(" " + badgeText);
```

### 5.2 Tags / Loader-Attribute

```ascii
[Fabric]         #0099FF Border + FG
[Forge]          #0099FF Border + FG
[Quilt]          #0099FF Border + FG
[Performance]    #0099FF Border + FG
[Shaders]        #0099FF Border + FG

Properties:
  font:          Segoe UI Plain 9-10pt
  border:        1px solid #0099FF (accentColor), radius 4px
  padding:       2px 6px
  foreground:    #0099FF

Verwendung: Mod-Card MetaRow (Loader + Kategorien)

Code:
  JLabel tag = new JLabel(category);
  tag.setBorder(BorderFactory.createCompoundBorder(
    new UIFactory.RoundedBorder(theme.accentColor, 1, 4),
    new EmptyBorder(2, 6, 2, 6)
  ));
```

### 5.3 Loading Spinner (Indeterminate Progress)

```ascii
┌──────────────────────┐
│ ════════╲░░░░░░░░░░░░│  ← 4px Höhe, Pill-Shape
└──────────────────────┘

Properties:
  height:     4px
  track:      #1A1A1A (panelBackgroundAlt)
  fill:       #0099FF (accentColor)
  style:      Nimbus-native indeterminate animation

Verwendung:
  - Version-Liste laden
  - Mod-API-Aufrufe
  - Download-Fortschritt (unspezifisch)

Sichtbarkeit:
  progressBar.setVisible(true)  → bei Async-Start
  progressBar.setVisible(false) → bei Complete/Error

Code:
  JProgressBar bar = new JProgressBar();
  bar.setIndeterminate(true);
  bar.setPreferredSize(new Dimension(160, 4));
```

### 5.4 Determinate Progress (Memory Bars)

```ascii
Heap   ████████████████░░░░░░░░  45%  1.8 GB / 4.0 GB
Non-   ████████████████████░░░   72%  380 MB / 512 MB

Properties:
  height:     10px (dicker als Loading-Spinner)
  track:      #1A1A1A
  fill:       dynamisch je nach Auslastung:
                <65%:  #00C853 (grün)
                65-85%: #FFAA00 (gelb)
                >85%:  #FF4444 (rot)
  radius:     height/2 (Pill-Shape)
  style:      Custom paintComponent mit RoundRectangle2D

Update: Alle 2s via Timer (PerformancePanel.startRefreshTimer())

Code:
  PerformancePanel.createProgressBar(Color fillColor) → custom JProgressBar
```

### 5.5 Live Indicator

```ascii
●    ← 10pt, #00C853, pulsiert via Timer (3-Phasen: hell → dunkel → hell)

Properties:
  font:          Segoe UI Bold 10pt (Unicode ●)
  fg:            #00C853 (pulsiert zu 40% Alpha und zurück)
  tooltip:       "Live monitoring active"

Code:
  PerformancePanel.animateLiveIndicator()
  // dotPhase = (dotPhase + 1) % 3
  // Colors: {#00C853, rgba(0,200,83,100), #00C853}
```

---

## 6. Mod-Menü-Komponenten

### 6.1 Filter-Leiste

```ascii
┌──────────────────────────────────────────────────────────────────────┐
│ [🔍 Search mods...]  [All Loaders ▼]  [All Categories ▼]            │
│                      [All Versions ▼]  [Relevance ▼]                │
└──────────────────────────────────────────────────────────────────────┘

Properties:
  layout:     GridBagLayout, horizontale Anordnung
  background: transparent (theme.background)
  gap:        8px zwischen Elementen

Komponenten:
  - searchField:    TextInput (18 chars wide)
  - loaderFilter:   Dropdown "All Loaders", "Fabric", "Forge", "Quilt", "NeoForge"
  - categoryFilter: Dropdown (dynamisch von Modrinth-API)
  - versionFilter:  Dropdown (dynamisch, gefiltert nach installierten Versionen)
  - sortFilter:     Dropdown "Relevance", "Downloads", "Newest", "Updated"

Interaktionen:
  - Jede Änderung triggert searchMods() mit Reset (offset=0)
  - Search-Feld hat 400ms Debounce
  - Auto-select detected version from last launched

Code:
  ModsPanel.buildUI() — Filter-Leiste (Zeilen 137-244)
```

### 6.2 Mod-Ergebnis-Liste

```ascii
┌──────────────────────────────────────────────────────────────────┐
│ [Mod Card 1]                                                      │
│ ─── 8px gap ───                                                   │
│ [Mod Card 2]                                                      │
│ ─── 8px gap ───                                                   │
│ [Mod Card 3]                                                      │
│ ...                                                               │
└──────────────────────────────────────────────────────────────────┘

Properties:
  layout:     BoxLayout(Y_AXIS) innerhalb JScrollPane
  bg:         #0D0D0D

Footer:
  Status: "20 of 1,247 mods  •  3 installed"
  LoadMore: [Load More] Button (Secondary)

Verhalten:
  - Initial: 20 Ergebnisse von Modrinth
  - [Load More]: offset += 20, append results
  - Bei leerem Ergebnis: "No mods found" Status
  - Bei Fehler: "Error loading mods: ..." Status (rot)

Code:
  ModsPanel.searchMods(boolean append)
```

### 6.3 Mod-Detail-Dialog

```ascii
┌────────────────────────────────────────────────────────────────────┐
│ ┌────┐  Sodium                                         [Modrinth] │
│ │Icon│  Performance mod for Minecraft                   [Close]  │
│ │64px│                                                           │
│ └────┘  12.5M downloads  [Installed]  Fabric, Forge              │
│ ───────────────────────────────────────────────────────────────── │
│                                                                   │
│  Versions                                                         │
│  ┌──────────────────────────────────────────────────────────┐    │
│  │ 1.21.1-14.1-beta                         42 dl  4.2 MB  │    │
│  │ Fabric | 1.21.1, 1.21                         [Install] │    │
│  │ Published: 2024-08-15                                    │    │
│  │ "Bug fixes..."                                            │    │
│  └──────────────────────────────────────────────────────────┘    │
│  ┌──────────────────────────────────────────────────────────┐    │
│  │ 1.21-14.0-beta                           128 dl  4.1 MB │    │
│  │ Fabric | 1.21                                   [Install]│    │
│  │ Published: 2024-06-15                                    │    │
│  └──────────────────────────────────────────────────────────┘    │
└────────────────────────────────────────────────────────────────────┘

Properties:
  size:       720x600
  modal:      true
  layout:     BorderLayout()

Sektionen:
  NORTH:   Header (Icon 64px + Title 20pt + Description 12pt + Meta + Actions)
  CENTER:  Content (BoxLayout Y_AXIS im JScrollPane)
            - "Versions" Label (14pt Bold)
            - VersionRows (jede 110px)

Code:
  ModsPanel.showModDetail(ModrinthSearchResult.Hit hit)
```

### 6.4 Install-Target-Picker

```ascii
┌── Select Target ─────────────────────────────────┐
│                                                   │
│  Install Sodium 1.21.1-14.1-beta to:              │
│                                                   │
│  ○ 1.21.1                   ← RadioList           │
│  ○ 1.21                     ← installierte Versionen
│  ○ Global mods/              ← immer letzte Option
│                                                   │
│                     [Cancel]  [Install]            │
└───────────────────────────────────────────────────┘

Properties:
  modal:      true
  options:    installierte Versionen + "Global mods/"
  default:    erste Version

Verhalten:
  - Auswahl bestimmt Zielpfad: versions/<id>/mods/ oder mods/
  - Download startet async
  - scanInstalledMods() nach Download

Code:
  ModsPanel.installMod(ModrinthVersion, Hit, JDialog) — Zeilen 819-893
  // Aktuell als JOptionPane.showInputDialog — kein eigenes Dialog-Layout
```

---

## 7. Dialoge & Popups

### 7.1 Auth-Dialog

```ascii
┌────────────────────────────────────────────────────────────────────┐
│  Authentication                                                     │
│  ───────────────────────────────────────────────                    │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │ [Offline] [Demo] [Online (Microsoft)]                       │    │
│  │                                                              │    │
│  │  (Tab-Content je nach Auswahl)                               │    │
│  │                                                              │    │
│  │  Offline:                                                    │    │
│  │    Enter your Minecraft username for offline play.            │    │
│  │    Username: [_____________]                                 │    │
│  │                       [Login Offline]                        │    │
│  │                                                              │    │
│  │  Demo:                                                       │    │
│  │    Demo mode lets you try Minecraft...                        │    │
│  │                       [Start Demo Mode]                      │    │
│  │                                                              │    │
│  │  Online:                                                     │    │
│  │    Sign in with your Microsoft account...                     │    │
│  │              ┌──────────────────────────┐                    │    │
│  │              │ Authenticate with MS      │                    │    │
│  │              └──────────────────────────┘                    │    │
│  │              X-XXXXX  [Copy Code]                            │    │
│  │                                                              │    │
│  └────────────────────────────────────────────────────────────┘    │
│  Select an authentication method                    [Cancel]       │
└────────────────────────────────────────────────────────────────────┘

Properties:
  size:       520x440
  modal:      true
  resizable:  false
  layout:     BorderLayout(0,10) + JTabbedPane

Tabs:
  Offline:  TextField + Accent Button → loginOffline()
  Demo:     Accent Button → loginDemo()
  Online:   Accent Button → Device-Code-Flow → Polling → Login

Code:
  AuthDialog.java — createUI() + createOfflinePanel() + createDemoPanel() + createOnlinePanel()
```

### 7.2 Settings-Dialog

```ascii
┌──────────────────────────────────────────────────────────────────────┐
│ ┌─────────────┐  ┌─────────────────────────────────────────────────┐ │
│ │ Settings    │  │  General Settings                               │ │
│ │ ⚙️ General  │  │                                                 │ │
│ │ 🔑 Auth     │  │  Java Path          [auto                ] [Brw]│ │
│ │ ⚡ Perf.    │  │  Theme              [norisk-dark      ▼]       │ │
│ │ ℹ️ About    │  │  Minecraft Dir      [./minecraft       ] [Brw]│ │
│ │             │  │                                                 │ │
│ │ [Cancel]   │  └─────────────────────────────────────────────────┘ │
│ │ [Save]     │                                                       │
│ └─────────────┘                                                       │
└──────────────────────────────────────────────────────────────────────┘

Properties:
  size:       860x580
  modal:      true
  resizable:  false
  layout:     BorderLayout() + Sidebar + CardLayout-Content

Tabs: General, Authentication, Performance, About

Content-Struktur (pro Tab):
  - Section Title (20pt Bold)
  - VSpace(24)
  - FieldRows (Label + Description + Component)
  - VerticalGlue

Code:
  SettingsDialog.java — 4 create*Tab() Methoden
```

### 7.3 Version Import Dialog

```ascii
┌──────────────────────────────────────────────────────────────────────┐
│  Import Custom Version                                               │
│  ────────────────────────────────────────────                        │
│  Add a modded, legacy, or custom Minecraft version                   │
│                                                                      │
│  ┌────────────────────────────────────────────────────────────┐     │
│  │  Import from launcher_profiles.json                         │     │
│  └────────────────────────────────────────────────────────────┘     │
│                                                                      │
│  Or import manually:                                                 │
│  Version Name      [1.20.1-fabric                        ]          │
│  Description       [Fabric with Sodium                   ]          │
│  Version Type      [Custom ▼                                        │
│  Client JAR file   [C:\...\1.20.1.jar           ] [Browse]          │
│  Version JSON      [                                 ] [Browse]      │
│                                                                      │
│                                      [Cancel]  [Import Version]      │
└──────────────────────────────────────────────────────────────────────┘

Properties:
  size:       480x460
  modal:      true
  layout:     BoxLayout(Y_AXIS)

Code:
  MainWindow.showImportVersionDialog()
```

### 7.4 Add Skin Dialog

```ascii
┌──────────────────────────────────────────────────────────────────────┐
│  Add Custom Skin                                                     │
│  ────────────────────────────────────────────                        │
│  Import a skin from a URL or local file                              │
│                                                                      │
│  Skin Name        [My Skin                             ]             │
│  Description      [A cool custom skin                   ]             │
│  Texture URL      [https://example.com/skin.png        ]             │
│                                                                      │
│                   [Browse...]                                        │
│                                                                      │
│                                      [Cancel]  [Add Skin]            │
└──────────────────────────────────────────────────────────────────────┘

Properties:
  size:       440x420
  modal:      true
  layout:     BoxLayout(Y_AXIS)

Code:
  SkinsPanel.showAddSkinDialog()
```

### 7.5 Kontextmenü (Popup)

```ascii
┌────────────────────────────┐
│  Select                    │  ← FG #E8E8E8, BG #121212
├────────────────────────────┤
│  Remove                    │  ← FG #FF4444 (errorColor)
└────────────────────────────┘

Properties:
  bg:     #121212 (panelBackground)
  border: 1px solid #2A2A2A
  font:   Segoe UI Plain 12pt

Verwendung:
  - Version Right-Click: Select / Remove (Custom versions only)
  - Skin Right-Click: Select Skin / Delete (Custom skins only)

Code:
  MainWindow.showVersionContextMenu(MouseEvent, Version)
  SkinsPanel.showSkinContextMenu(MouseEvent, SkinPreset)
```

### 7.6 Confirm-Dialog (JOptionPane)

```ascii
┌─ Remove Version ─────────────────────────────┐
│                                               │
│  ⚠ Remove "1.20.1-fabric" from the          │
│    version list?                               │
│    This will not delete game files.            │
│                                               │
│               [No]  [Yes]                     │
└───────────────────────────────────────────────┘

Used for:
  - Version removal confirmation
  - Skin deletion confirmation
  - Logout confirmation
  - Launch without auth confirmation
  - Error messages (Java not found, etc.)

Style: Standard JOptionPane mit Nimbus-Theme (kein Custom-Styling nötig)

Code:
  int result = JOptionPane.showConfirmDialog(parent, message, title,
    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
```

---

## 8. Icon System

### 8.1 Übersicht aller 18 Icons

```ascii
ID                 VISUAL       SIZE  BESCHREIBUNG
─────────────────────────────────────────────────────
HOME               🏠           16px  Haus-Silhouette (Tür + Dach)
VERSIONS           📦           16px  3 Balken + Punkte
MODS               🔧           16px  6-Zahn Gear + Loch (clear)
SKINS              👕           16px  Kopf + Körper
PERFORMANCE        ⚡           16px  Blitz
SETTINGS           ⚙️           16px  8-Zahn Gear + Loch (clear)
USER               👤           16px  Kopf + Schultern
LOGO               ◆            20px  4-zackiger Stern (Brand)

VERSION_RELEASE    ◆            48px  Gefüllter Diamant
VERSION_SNAPSHOT   ◇            48px  Ungefüllter Diamant (stroke)
VERSION_BETA       ⬡            48px  Gefülltes Sechseck
VERSION_ALPHA      ▲            48px  Gefülltes Dreieck
VERSION_UNKNOWN    ■            48px  Gefülltes Quadrat

SETTINGS_GENERAL   ⚙️           16px  Gear (gleiche Geometrie wie SETTINGS)
SETTINGS_AUTH      🔑           16px  Kopf + Schlüsselloch
SETTINGS_INFO      ℹ️           16px  Kreis mit "i"

BADGE_DOT          ●             8px  Kleiner Kreis
```

### 8.2 Design-Regeln

```yaml
Rendering: Java2D Graphics2D mit Anti-Aliasing + Pure Stroke Control
Stroke:    1.5px bei 16px, skaliert mit Größe (sw = max(1.5, size * 0.09))
Padding:   12% vom Icon-Size (innen)
Ecken:     CAP_ROUND + JOIN_ROUND (abgerundete Linien)
Farbe:     Dynamisch via Parameter (Color), nie fest codiert
Cache:     ConcurrentHashMap<"iconName_size_rgb", ImageIcon>
```

### 8.3 Caching-Strategie

```java
private static final Map<String, ImageIcon> cache = new ConcurrentHashMap<>();

public static ImageIcon getIcon(Icon icon, int size, Color color) {
    String key = icon.name() + "_" + size + "_" + color.getRGB();
    return cache.computeIfAbsent(key, k -> generate(icon, size, color));
}
```

Vorteile:
- Kein Rendering-Overhead bei wiederholter Verwendung
- Gleiche Icon-Farbe-Größe-Kombination wird nur einmal generiert
- Thread-safe durch ConcurrentHashMap

### 8.4 Verwendungsmatrix

```ascii
KOMPONENTE                  ICONS                         GRÖSSE
───────────────────────────────────────────────────────────────
Sidebar                     HOME, VERSIONS, MODS,          16px
                            SKINS, PERFORMANCE, SETTINGS
Logo                        LOGO                           20px
Version Cards               VERSION_RELEASE/SNAPSHOT/      48px
                            BETA/ALPHA/UNKNOWN
Settings Sidebar            SETTINGS_GENERAL, SETTINGS_AUTH, 16px
                            SETTINGS_INFO
Section Cards (Perf)        PERFORMANCE, MODS, VERSIONS    14px
Bottom Bar User             USER                           14px
Badge                       BADGE_DOT                       8px
Mod Fallback Icon           MODS                          36-56px
App Icons                   LOGO                     16-128px (fest #7C3AED)
```

---

## 9. Micro-Animations

### 9.1 Button Background Fade

```java
// UIFactory.java — Erweiterung
public static void animateBackground(JComponent comp, Color from, Color to, int durationMs) {
    javax.swing.Timer timer = new javax.swing.Timer(16, null); // ~60fps
    long start = System.currentTimeMillis();
    timer.addActionListener(e -> {
        float t = Math.min(1f, (System.currentTimeMillis() - start) / (float) durationMs);
        float eased = 1 - (1 - t) * (1 - t); // ease-out quadratisch
        int r = (int)(from.getRed() + (to.getRed() - from.getRed()) * eased);
        int g = (int)(from.getGreen() + (to.getGreen() - from.getGreen()) * eased);
        int b = (int)(from.getBlue() + (to.getBlue() - from.getBlue()) * eased);
        comp.setBackground(new Color(r, g, b));
        if (t >= 1f) timer.stop();
    });
    timer.start();
}
```

**Verwendung:** Button-Hover (150ms Fade statt instant)

### 9.2 Card Hover Border Transition

```java
// UIFactory.java — addCardHover Erweiterung
// Aktuell: instant BG/Border-Change
// Optional: Timer-basierter Border-Color-Fade (150ms)
public static void addCardHoverSmooth(JPanel card, ThemeManager.Theme theme,
                                       Color normalBg, Color hoverBg,
                                       Color normalBorder, Color hoverBorder, int radius) {
    card.addMouseListener(new MouseAdapter() {
        @Override public void mouseEntered(MouseEvent e) {
            animateBackground(card, normalBg, hoverBg, 150);
            // Border-Fade via Timer (setBorder mit interpolierter Farbe)
        }
        @Override public void mouseExited(MouseEvent e) {
            animateBackground(card, hoverBg, normalBg, 150);
        }
    });
}
```

### 9.3 Panel Slide-Transition

```java
// MainWindow.java — setActiveSidebar Erweiterung
// Statt instant CardLayout.show():
// 1. Aktuelles Panel in BufferedImage rendern
// 2. Neues Panel setzen (unsichtbar)
// 3. Überlagerung mit fadeOut (200ms)
// 4. Überlagerung entfernen

public static void transitionPanel(JPanel container, JPanel oldPanel, JPanel newPanel, int durationMs) {
    BufferedImage snapshot = new BufferedImage(
        oldPanel.getWidth(), oldPanel.getHeight(), BufferedImage.TYPE_INT_ARGB);
    oldPanel.paint(snapshot.getGraphics());
    
    JLabel overlay = new JLabel(new ImageIcon(snapshot));
    overlay.setBounds(0, 0, snapshot.getWidth(), snapshot.getHeight());
    container.setLayout(null); // temporär
    container.add(newPanel);
    newPanel.setVisible(true);
    container.add(overlay);
    
    javax.swing.Timer timer = new javax.swing.Timer(16, null);
    long start = System.currentTimeMillis();
    timer.addActionListener(e -> {
        float t = Math.min(1f, (System.currentTimeMillis() - start) / (float) durationMs);
        overlay.setAlpha(1f - t); // via AlphaComposite
        if (t >= 1f) {
            timer.stop();
            container.remove(overlay);
            container.setLayout(new CardLayout()); // zurück zu CardLayout
        }
    });
    timer.start();
}
```

### 9.4 Live Indicator Pulse

```java
// PerformancePanel — bereits implementiert
private void animateLiveIndicator() {
    dotPhase = (dotPhase + 1) % 3;
    Color[] colors = {
        theme.successColor,
        new Color(theme.successColor.getRed(), theme.successColor.getGreen(),
                  theme.successColor.getBlue(), 100),
        theme.successColor
    };
    liveIndicator.setForeground(colors[dotPhase]);
}
// Timer: alle 2000ms (refreshTimer)
```

### 9.5 Memory Bar Smooth Update

```java
// PerformancePanel — Erweiterung für smooth fill
private int currentHeapPercent = 0;
private int targetHeapPercent = 0;

private void smoothProgress(JProgressBar bar, int target, int durationMs) {
    int start = bar.getValue();
    javax.swing.Timer timer = new javax.swing.Timer(16, null);
    long begin = System.currentTimeMillis();
    timer.addActionListener(e -> {
        float t = Math.min(1f, (System.currentTimeMillis() - begin) / (float) durationMs);
        int val = (int)(start + (target - start) * t);
        bar.setValue(val);
        if (t >= 1f) timer.stop();
    });
    timer.start();
}
```

### 9.6 Ease-Out Funktionen

```java
public class Easing {
    public static float linear(float t)       { return t; }
    public static float quadOut(float t)      { return -t * (t - 2); }
    public static float cubicOut(float t)     { return (t - 1) * (t - 1) * (t - 1) + 1; }
    public static float quartOut(float t)     { return 1 - (1 - t) * (1 - t) * (1 - t) * (1 - t); }
    public static float quintOut(float t)     { return 1 - (float)Math.pow(1 - t, 5); }
    public static float backOut(float t)      { float c = 1.7f; return (t - 1) * (t - 1) * ((c + 1) * (t - 1) + c) + 1; }
    
    // Empfohlen für UI: quadOut (weich, natürlich)
    // Verwendung: t = quadOut(t) vor der Interpolation
}
```

### 9.7 Animations-Matrix

```ascii
ANIMATION                DAUER  EASING      TRIGGER        STATUS
────────────────────────────────────────────────────────────────────
Button BG Fade           150ms  quadOut     mouseEnter/Exit ⚡ Geplant
Card Border Fade         150ms  quadOut     mouseEnter/Exit ⚡ Geplant
Panel Transition         200ms  quadOut     sidebarClick     ⚡ Geplant
Progress Smooth          300ms  quintOut    valueChange      ⚡ Geplant
Dialog Fade-In           200ms  quartOut    dialogOpen       ⚡ Geplant
Live Indicator Pulse     2000ms —           refreshTimer     ✅ Implementiert
Toast Fade-In/Out        300ms  quadOut     notification     ❌ Zukunft
```

---

## 10. Beispiel-Layouts

### 10.1 Dashboard (Home)

```ascii
┌──────────────────────────────────────────────────────────────────────────┐
│ ◆ NeoKit    Welcome, Player!                    [Launch Last] [Refresh]  │
│             Select a version and start playing.                          │
│ 🏠          ───────────────────────────────────────────────              │
│ 📦          ┌───────────────────┐                                       │
│ 🔧          │ 42          30    │                                       │
│ 👕          │ Versionen  Release│                                       │
│ ⚡          └───────────────────┘                                       │
│ ⚙️                                                                      │
│             [Recent Versions]                                            │
│ Java 25     ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐               │
│ 4 GB        │ ★ 1.21 │ │ 1.21.1 │ │ 1.20.6 │ │ 1.20.4 │               │
│             │ Now    │ │ 2h ago │ │ 1d ago │ │ 3d ago │               │
│             └────────┘ └────────┘ └────────┘ └────────┘               │
│                                                                          │
│             [Version Browser — grid, 4 columns]                          │
│             ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐                        │
│             │1.21.1│ │ 24w30│ │1.21  │ │1.20.6│                        │
│             │◉ REL │ │◉ SNP │ │◉ REL │ │◉ REL │                        │
│             └──────┘ └──────┘ └──────┘ └──────┘                        │
│                                                                          │
│ ─────────────────────────────────────────────────────────────────────── │
│ Ready · 42 versions         [══════]           Player  │OptiFine│▶ PLAY│
└──────────────────────────────────────────────────────────────────────────┘
```

### 10.2 Mod Browser

```ascii
┌──────────────────────────────────────────────────────────────────────────┐
│ ◆ NeoKit    Mods                                       [Install to V..] │
│             Browse and install mods from Modrinth                        │
│ 🏠          ───────────────────────────────────────────────              │
│ 📦          [🔍 Search mods...] [All Loaders▼] [All Categ..▼]           │
│ 🔧          [All Versions▼] [Relevance▼]                                │
│ 👕                                                                      │
│ ⚡          ┌──────────────────────────────────────────────────────┐    │
│ ⚙️          │[🔧]Sodium                        ┌──────────┐      │    │
│             │    Performance mod               │[Details] │      │    │
│ Java 25     │    12.5M  [Fabric] [Perf] 42 v  └──────────┘      │    │
│ 4 GB        ├──────────────────────────────────────────────────────┤    │
│             │[🔧]Iris Shaders                  ┌──────────┐      │    │
│             │    Shader mod                    │[Details] │      │    │
│             │    8.2M  [Fabric] 38 v           └──────────┘      │    │
│             └──────────────────────────────────────────────────────┘    │
│                                                                          │
│             [20 of 1,247 mods  •  3 installed]    [Load More >]         │
│                                                                          │
│ ─────────────────────────────────────────────────────────────────────── │
│ Ready                                       Player  │OptiFine│▶ PLAY  │
└──────────────────────────────────────────────────────────────────────────┘
```

### 10.3 Performance Monitor

```ascii
┌──────────────────────────────────────────────────────────────────────────┐
│ ◆ NeoKit    Performance  ●                                              │
│                                                                          │
│ 🏠          ┌──────────────────┐  ┌──────────────────┐                  │
│ 📦          │ ⚡ System        │  │ 🔧 Graphics      │                  │
│ 🔧          │ Processor        │  │ Graphics Card    │                  │
│ 👕          │ Intel Core i7    │  │ NVIDIA RTX 4080  │                  │
│ ⚡          │ ┌──┬──┬──┐      │  │ ┌──┬──┬──┐      │                  │
│ ⚙️          │ │8 │16│32│      │  │ │12│53│NVI│      │                  │
│             │ │Core│Th│GB│      │  │ │GB│6 │D  │      │                  │
│ Java 25     │ └──┴──┴──┘      │  │ └──┴──┴──┘      │                  │
│ 4 GB        └──────────────────┘  └──────────────────┘                  │
│                                                                          │
│             ┌─ Memory Usage ────────────────────────────────────────┐    │
│             │ Heap   [██████████░░░░░░] 45%    1.8 GB / 4.0 GB    │    │
│             │ Non-He [████████████░░░░] 72%    380 / 512 MB       │    │
│             └──────────────────────────────────────────────────────┘    │
│                                                                          │
│             ┌─ Runtime ───────────┐ ┌─ Launch Options ───────────────┐  │
│             │ Live 42 Peak 68    │ │ -Xmx4G -Xms2G                 │  │
│             │ GC 1,234 / 2.3s   │ │ [Perf] [LL] [Comp]  [Save]    │  │
│             └─────────────────────┘ └────────────────────────────────┘  │
│                                                                          │
│ ─────────────────────────────────────────────────────────────────────── │
│ Ready                                       Player  │OptiFine│▶ PLAY  │
└──────────────────────────────────────────────────────────────────────────┘
```

### 10.4 Skin Manager

```ascii
┌──────────────────────────────────────────────────────────────────────────┐
│ ◆ NeoKit    Skins                                     [+ Add Skin]      │
│                                                                          │
│ 🏠          [🔍 Search skins...]                                        │
│ 📦                                                                      │
│ 🔧          ┌──────────┐  ┌────────────────────────────────────────┐    │
│ 👕          │  [3D     │  │ CURRENT SKIN                           │    │
│ ⚡          │  Skin   │  │ Steve                                  │    │
│ ⚙️          │  Prev.] │  │ The classic Minecraft skin             │    │
│             │          │  │ Source: Built-in Preset                │    │
│ Java 25     └──────────┘  │ [● BUILT-IN]                          │    │
│ 4 GB                       └────────────────────────────────────────┘    │
│                                                                          │
│             ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐              │
│             │Steve✓│ │Alex  │ │Herobr│ │Enderm│ │Creepe│              │
│             └──────┘ └──────┘ └──────┘ └──────┘ └──────┘              │
│                                                                          │
│             Custom Skins                                                 │
│             ┌──────────────────────────────────────────────────────┐    │
│             │  No custom skins yet.  Click "+ Add Skin" to import  │    │
│             └──────────────────────────────────────────────────────┘    │
│                                                                          │
│ ─────────────────────────────────────────────────────────────────────── │
│ Ready                                       Player  │OptiFine│▶ PLAY  │
└──────────────────────────────────────────────────────────────────────────┘
```

---

## Anhang: Design-Entscheidungen

### D.1 Warum kein Shadow/Glow-Effekt?

Swing hat nativen Box-Shadow nur über Drittanbieter-Bibliotheken (z.B. JHLabs `DropShadowBorder`). Diese sind:
- **Langsam**: Jeder paintComponent-Aufruf rendert den Shadow neu
- **Uneinheitlich**: Anderes Aussehen als nativer Nimbus-Schatten
- **Swing-fremd**: Fühlt sich in einer Nimbus-App oft deplatziert an

**Alternative:** Flaches Design mit sauberen Border-Trennungen — wie Lunar Client.

### D.2 Warum CardLayout statt JTabbedPane?

`JTabbedPane` in Nimbus:
- Lässt sich schwer uniform stylen (Background, Border, Font)
- Sieht auf jeder Plattform anders aus
- Keine Kontrolle über Tab-Position/-Höhe

`CardLayout` + selbstgebaute Sidebar:
- 100% Design-Kontrolle
- Theme-konform über ThemeManager
- Ermöglicht Panel-Transitions (siehe §9.3)

### D.3 Warum drei Button-Varianten?

```yaml
Primary: #0099FF — für die wichtigste Aktion pro Screen (1-2 Stück)
Secondary: #2A2A2A — für alle normalen Aktionen (unbegrenzt)
Ghost: transparent — für destruktive oder unwichtige Aktionen

Kein Tertiary, kein Danger-Button (rot). 
Destruktive Aktionen (Löschen) nutzen Ghost mit errorColor-Text.
```

### D.4 Warum keine Icons in Buttons?

Bis auf den PLAY-Button haben alle Buttons nur Text.
- Buttons mit Icons brauchen mehr Platz
- Icons müssen extra generiert werden
- Lunar Client macht das genauso (Text-Only Buttons)
- PLAY ist die Ausnahme: ▶ ist universell verständlich

### D.5 Warum Badge als Label und nicht als separate Komponente?

Badges sind einfache `JLabel`s mit farbigem Text + Border:
- Keine extra Klasse nötig
- Einfach über `setText()` + `setForeground()` konfigurierbar
- Theme-konform über ThemeManager-Farben
- Leicht in Cards/Listen zu integrieren

---

*NeoKit Component Library v1.0 — 29.07.2026*  
*Basiert auf DESIGN_SYSTEM.md und STYLE_GUIDE.md*
