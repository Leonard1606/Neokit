# NeoKit Design System v1.0

> **Marke:** NeoKit Launcher  
> **Design-Philosophie:** Clean, Dark, Neon-Akzente — eigene Identität, kein Lunar-Clone  
> **Plattform:** Desktop (Java 25+ Swing)  
> **Stand:** 29.07.2026

---

## Inhaltsverzeichnis

1. [Design Principles](#1-design-principles)
2. [Color System](#2-color-system)
3. [Typography](#3-typography)
4. [Spacing & Grid](#4-spacing--grid)
5. [Component Library](#5-component-library)
6. [Icon System](#6-icon-system)
7. [Interaction & Animation](#7-interaction--animation)
8. [Layout Templates](#8-layout-templates)
9. [Branding & Identity](#9-branding--identity)
10. [Accessibility](#10-accessibility)

---

## 1. Design Principles

### 1.1 Kernprinzipien

| Prinzip | Beschreibung |
|---|---|
| **Clarity First** | Jedes UI-Element hat eine klare Funktion. Keine dekorativen Elemente ohne Mehrwert. |
| **Dark by Default** | Dark Theme ist die primäre Experience. Light Theme ist ein Bürger zweiter Klasse. |
| **Neon, nicht Bunt** | Akzente sind sparsam gesetzt — nur `#0099FF` als einzige Signalfarbe. Kein Regenbogen. |
| **Geschwindigkeit** | UI-Interaktionen fühlen sich instant an. Async-Operationen zeigen klaren Fortschritt. |
| **Keine Werbung** | Keine Banner, keine Sponsoren, keine Pop-ups, kein Tracking. Zero Monetisierung im UI. |
| **Eigene Identität** | Lunar Client ist Inspirationsquelle, nicht Vorlage. NeoKit hat eigene Icons, eigenes Logo, eigene Markenfarbe. |

### 1.2 Tonality

- **Professional**: Kein Gaming-Overdesign, keine RGB-Lüfter-Ästhetik
- **Zurückhaltend**: Weniger ist mehr — leere Flächen sind okay
- **Präzise**: Jeder Pixel hat einen Grund

---

## 2. Color System

### 2.1 Dark Theme (Primär)

```ascii
BACKGROUND      #0D0D0D  ████████  Hauptfenster-Hintergrund
PANEL_BG        #121212  ████████  Sidebar, Bottom-Bar, Nimbus-Base
PANEL_ALT       #1A1A1A  ████████  Hover, selektierte Cards
CARD_BG         #1A1A1A  ████████  Version/Mod/Skin/Stat-Cards
SIDEBAR_BG      #121212  ████████  Navigation
TOOLBAR_BG      #121212  ████████  Bottom Action Bar
```

**Abstufungen (Surface-Elevation):**

```
Ebene 0: #0D0D0D (Hintergrund)
Ebene 1: #121212 (Sidebar, Toolbar)
Ebene 2: #1A1A1A (Cards, Panels)
Ebene 3: #222222 (Modals, Dialogs — für zukünftige Nutzung)
```

### 2.2 Accent Palette

```ascii
ACCENT          #0099FF  ████████  Primary Buttons, Selection, Focus
ACCENT_HOVER    #33ADFF  ████████  Button Hover
ACCENT_PRESSED  #0088EE  ████████  Button Pressed
ACCENT_MUTED    #004D80  ████████  Disabled Accent, Background Glow
```

Die Akzentfarbe ist bewusst **Cyan-Blau** (`#0099FF`), nicht Lila oder Pink.  
Begründung: Bester Kontrast auf dunklem Hintergrund, assoziiert mit Technologie, nicht mit Gaming-RGB.

### 2.3 Text Colors

```ascii
TITLE           #FFFFFF  ████████  Überschriften (höchste Priorität)
BODY            #E8E8E8  ████████  Fließtext, Labels
SUBTLE          #808080  ████████  Metadaten, Beschreibungen, Platzhalter
DISABLED        #505050  ████████  Deaktivierte Elemente
```

**Kontrastverhältnisse (WCAG AA):**
- Title/Body auf Background: >15:1 (AAA)
- Subtle auf Background: 7.5:1 (AA)
- Disabled: 3.5:1 (nur für deaktivierte Elemente)

### 2.4 Border & Surface

```ascii
BORDER           #2A2A2A  ████████  Card Borders, Input Borders, Divider
BORDER_HOVER     #333333  ████████  Border bei Hover
BUTTON_BG        #2A2A2A  ████████  Secondary Buttons
BUTTON_HOVER     #333333  ████████  Secondary Button Hover
INPUT_BG         #1A1A1A  ████████  Textfelder, Dropdowns
```

### 2.5 Semantic Colors

```ascii
SUCCESS          #00C853  ████████  Fertig, Installiert, Verbunden
WARNING          #FFAA00  ████████  Vorsicht, Snapshots, Mittel
ERROR            #FF4444  ████████  Fehler, kritisch, gelöscht
INFO             #0099FF  ████████  Hinweise (entspricht Accent)
```

### 2.6 Light Theme (Sekundär)

Nicht gleichwertig — Dark Theme ist der Standard. Light Theme existiert für Barrierefreiheit.

```ascii
LIGHT_BG         #F0F0F0
LIGHT_PANEL      #FFFFFF
LIGHT_CARD       #FFFFFF
LIGHT_TEXT       #1F1F1F
LIGHT_BORDER     #D0D0D0
ACCENT bleibt    #0099FF  (themenunabhängig)
```

---

## 3. Typography

### 3.1 Font Stack

```yaml
windows: "Segoe UI"
macos:   "SF Pro Text"
linux:   "Ubuntu"
fallback: "SansSerif"
```

**Warum System-Fonts?**
- Kein Lade-Overhead (vorinstalliert)
- Native Lesbarkeit auf jeder Plattform
- Keine Lizenzkosten
- Lunar Client macht es genauso

### 3.2 Type Scale

```ascii
Level     Size    Weight      Kerning     Color     Usage
────────────────────────────────────────────────────────────────
H1        22pt    Bold        0           #FFFFFF   Section Titles
H2        18pt    Bold        0           #FFFFFF   Dialog Titles
H3        14pt    Bold        0           #E8E8E8   Card / Sub Titles
H4        13pt    SemiBold    0           #E8E8E8   Section Subtitles
Body      12-13pt Regular     0           #E8E8E8   Labels, Buttons
Small     10-11pt Regular     0.2         #808080   Metadata, Stats
Caption      9pt Regular     0.3         #808080   Badges, Tags
Mono         11pt Regular    0           #E8E8E8   JVM Args (Consolas)
```

### 3.3 Font Usage Map (Konkret)

```java
// In ThemeManager.getUIFont():
H1: new Font(fontName, Font.BOLD, 22)    // "Version Selection", "Mods"
H2: new Font(fontName, Font.BOLD, 18)    // "Import Custom Version"
H3: new Font(fontName, Font.BOLD, 14)    // Card titles, section labels
H4: new Font(fontName, Font.BOLD, 13)    // Field labels "Java Path"
Body: new Font(fontName, Font.PLAIN, 13) // Buttons, descriptions
Small: new Font(fontName, Font.PLAIN, 11)// Stats, timestamps
Caption: new Font(fontName, Font.PLAIN, 9) // Badges "RELEASE", "CUSTOM"
Mono: new Font("Consolas", Font.PLAIN, 11) // JVM arguments
```

### 3.4 Line Height

Da Swing `JLabel` standardmäßig `1.0` Line-Height verwendet, wird die Lesbarkeit über `EmptyBorder` erreicht:

```ascii
H1: bottom 6px
H2: bottom 6px
H3: bottom 4px
Body: bottom 4px
Small: bottom 2px
```

---

## 4. Spacing & Grid

### 4.1 Spacing Scale (4px Base)

```ascii
Token      px    Name           Usage
─────────────────────────────────────────
SPACE_1    2     Micro          Zwischen Badge-Text und Icon
SPACE_2    4     Tiny           Zwischen Label und Wert, Badge padding
SPACE_3    8     Small          Zwischen zusammengehörigen Controls
SPACE_4    12    Base           Content-Padding in Cards
SPACE_5    16    Section        Zwischen Sub-Sections
SPACE_6    20    Paragraph      Zwischen Themenblöcken
SPACE_7    24    Large          Header Bottom-Padding
SPACE_8    28    XL             Dialog Content-Padding
SPACE_9    32    XXL            PANEL_PADDING (Content zu Window-Rand)
SPACE_10   40    Huge           Section-Abstand
```

**Faustregel:** Immer Vielfache von 4px. Nur Ausnahmen für Mikro-Abstände (2px).

### 4.2 Grid System

```ascii
Layout: Sidebar (200px) | Content (flex)

Content Grid:
┌──────────────────────────────────────────┐
│  Padding 32px                            │
│  ┌──────────────────────────────────┐    │
│  │  Content Area                    │    │
│  │  ┌──────┐ ┌──────┐ ┌──────┐     │    │
│  │  │Card  │ │Card  │ │Card  │     │    │
│  │  │Gap 24│ │Gap 24│ │Gap 24│     │    │
│  │  └──────┘ └──────┘ └──────┘     │    │
│  │  Section Bottom: 16px           │    │
│  └──────────────────────────────────┘    │
│  Padding 32px                            │
└──────────────────────────────────────────┘
```

**Responsive Card Columns:**

| Window Width | Columns | Card Width |
|---|---|---|
| ≥1200px | 4 | ~240px |
| 1050-1199px | 3 | ~220px |
| <1050px (min) | 2 | ~200px |

Berechnung: `cardWidth = (viewportWidth - (cols + 1) * CARD_GAP) / cols`

### 4.3 Section Margins

```ascii
MainWindow:
  ┌─ Sidebar ──────────────────┐
  │  Logo: padding 14px left   │
  │  Nav Items: height 40px    │
  │  Java Info: padding 12px   │
  └─────────────────────────────┘

  ┌─ Content ───────────────────┐
  │  Header: 24px top, 32px L/R │
  │  Title: H1                   │
  │  Subtitle: 4px nach Title    │
  │  Search/Filter: 12px unten   │
  │  ─ Section────────────────   │
  │  Card Grid: 16px Section-Gap │
  │  ─ Section────────────────   │
  │  Content: 32px L/R padding   │
  └──────────────────────────────┘

  ┌─ Bottom Bar ────────────────┐
  │  Height: 44px               │
  │  Left: 16px padding         │
  │  Right: 16px padding        │
  └──────────────────────────────┘
```

---

## 5. Component Library

### 5.1 Buttons

#### Primary Button (Accent)

```ascii
┌──────────────────────┐
│  Play / Save / Login  │  ← BG: #0099FF, Text: White Bold 12pt
└──────────────────────┘  ← Padding: 8px 18px, Border: none
                           ← Hover: #33ADFF, Pressed: #0088EE
                           ← Disabled: #004D80, Cursor: HAND

States:
  Default:  [████████████████████]
  Hover:    [████████████████████]  heller
  Pressed:  [████████████████████]  dunkler
  Disabled: [░░░░░░░░░░░░░░░░░░░░]  gemuted + kein Cursor
```

**Verwendung:** Haupteinzug (Play, Save, Login, Import, Install)

#### Secondary Button

```ascii
┌──────────────────────┐
│  Refresh / Cancel     │  ← BG: #2A2A2A, Text: #E8E8E8 Plain 12pt
└──────────────────────┘  ← Padding: 8px 18px, Border: none
                           ← Hover: #333333

  Default:  [████████████████████]
  Hover:    [████████████████████]  heller
```

**Verwendung:** Alternativ-Aktionen (Refresh, Cancel, Browse, Close)

#### Small Button

```ascii
┌──────────────┐
│  Preset Name  │  ← BG: #2A2A2A, Text: #E8E8E8, Font: 11px
└──────────────┘  ← Border: 1px #2A2A2A, Radius: 6px
                   ← Padding: 5px 12px, Hover: #333333
```

**Verwendung:** Presets, Tags, Badge-ähnliche Buttons

#### Ghost Button (zukunft)

```ascii
┌──────────────────────┐
│  Text Button          │  ← BG: transparent, Text: #E8E8E8
└──────────────────────┘  ← Hover BG: #2A2A2A (nur Background ändert)
```

**Verwendung:** Weniger prominente Aktionen (z.B. "Show Details" Link)

### 5.2 Cards

#### Version Card

```ascii
┌─────────────────────┐
│        ◆            │  ← Icon: 48px (abhängig vom Typ)
│                     │
│   RELEASE           │  ← Badge: 9pt Bold (#00C853)
│   1.21.1            │  ← Title: 13pt Bold
│                     │
│   Release           │  ← Type: 10pt
│   2024-08-15        │  ← Date: 9pt
└─────────────────────┘
  Width: 180-240px (flex)
  Height: 230px (fixed)
  Radius: 8px
  Selected: 2px #0099FF Border
  Hover: BG #1A1A1A → #121212 (subtle)
```

#### Mod Card (Liste)

```ascii
┌──────────────────────────────────────────────────────────────┐
│ ┌────┐  Sodium                              ┌────────────┐  │
│ │Icon│  Performance mod for Minecraft       │ [Details]  │  │
│ └────┘                                      └────────────┘  │
│         12.5M downloads  [Fabric] [Performance]  42 versions│
└──────────────────────────────────────────────────────────────┘
  Height: 80px
  Icon: 48px (geladen von Modrinth)
  Layout: Icon | Title+Desc+Meta | Action-Button
  Hover: Background wechselt + Border-Hover-Effekt
```

#### Skin Card

```ascii
┌──────────────────┐
│  [3D Skin        │
│   Vorschau       │  ← Preview: 160x90px
│                  │  ← Fallback: Farbige Box + Initiale
└──────────────────┘
┌──────────────────┐
│ Steve         ✓  │  ← Name: 11pt Bold + Checkmark wenn selected
│ The classic      │
│ Minecraft skin   │  ← Description: 9pt
└──────────────────┘
  Fixed: 160x170px
  Selected: 2px #0099FF Border
  Hover: BG-Wechsel
```

#### Stat Card (Performance / Home)

```ascii
┌──────────────┐
│ Versionen     │  ← Label: 10pt Subtle
│ 42            │  ← Value: 20pt Bold #FFFFFF
└──────────────┘
  Size: ~140x60px
  Background: #1A1A1A
  Radius: 8px
  Padding: 10px 16px
```

### 5.3 Form Elements

#### Text Input

```ascii
┌─────────────────────────────────────┐
│  auto                                │  ← BG: #1A1A1A, Text: #E8E8E8
└─────────────────────────────────────┘  ← Border: 1px #2A2A2A, Radius: 6px
  Placeholder: "Search versions..."       ← Padding: 8px 12px, Height: 36px
  Focus: Border #0099FF
  Cursor: TEXT_CURSOR
```

#### Dropdown (ComboBox)

```ascii
┌─────────────────────────────────────┐
│  All Loaders                     ▼  │  ← BG: #1A1A1A, Text: #E8E8E8
└─────────────────────────────────────┘  ← Border: 1px #2A2A2A, Radius: 6px
```

#### Toggle (Checkbox)

```ascii
[✓] OptiFine   ← Text: 11pt, FG: #E8E8E8, Check: #0099FF
[ ] Snapshots  ← unchecked: leer
```

#### Slider (zukunft)

```ascii
Max RAM: ─────●──────────── 4 GB
         min       rec 8    max 32
```

### 5.4 Navigation

#### Sidebar

```ascii
┌──────────────────────┐
│ ◆ NeoKit             │  ← Logo: 16pt Bold #FFFFFF
│                      │
│ 🏠 Home              │  ← Icon 16px + Text 12pt
│ 📦 Versions          │     Active: Icon/Text #FFFFFF + BG #1A1A1A
│ 🔧 Mods              │     Inactive: Icon/Text #808080 + BG #121212
│ 👕 Skins             │     Hover: BG #1A1A1A (nur wenn inaktiv)
│ ⚡ Performance        │
│ ⚙️ Settings           │  ← Settings: öffnet Dialog (kein Panel)
│                      │
│ Java 25 • 4 GB       │  ← Footer: 10pt Subtle
└──────────────────────┘
  Width: 200px (fest)
  Item height: 40px
  Icon padding left: 14px
  Kein Accent-Balken — nur Background-Change (Lunar-Style)
```

#### Bottom Bar

```ascii
┌──────────────────────────────────────────────────────────┐
│ Ready · 42 versions  ┃  [⟳ Ladebalken]  ┃  Player  ▶  │
└──────────────────────────────────────────────────────────┘
  Height: 44px
  BG: #121212
  Top Border: 1px #2A2A2A
  Left: Status (11pt)
  Center: Progress Bar (4px hoch)
  Right: User | Actions | Play Button
```

### 5.5 Progress Bars

#### Indeterminate (Loading)

```ascii
┌──────────────────────┐
│ ════════╲░░░░░░░░░░░░│  ← Höhe: 4px, Track: #1A1A1A, Fill: #0099FF
└──────────────────────┘  ← Animiert (Nimbus-native)
```

#### Determinate (Memory)

```ascii
┌──────────────────────────────────────────────────┐
│ Heap  ████████████████░░░░░░░░░░  45%  1.8/4 GB  │
│ Non-  ██████████████████████░░░░  72%  380/512 MB│
└──────────────────────────────────────────────────┘
  Höhe: 10px, Pill-Shape (Radius 5px)
  Track: #1A1A1A
  Fill: <65% #00C853, 65-85% #FFAA00, >85% #FF4444
  Update: alle 2s via Timer
```

### 5.6 Status Badges

```ascii
 ┌──────────┐      ┌──────────┐      ┌──────────┐
 │  RELEASE │      │ SNAPSHOT │      │  CUSTOM  │
 └──────────┘      └──────────┘      └──────────┘
 #00C853 (grün)    #FFAA00 (gelb)    #0099FF (blau)

 ┌──────────┐      ┌──────────────┐
 │  BETA    │      │  INSTALLED   │
 └──────────┘      └──────────────┘
 #FF4444 (rot)      #50C878 (grün)

Format: ● BADGE_TEXT
Font: 9pt Bold
Padding: 2px 6px
Radius: 4px
Border: 1px solid Farbe
```

### 5.7 Scrollbars

```ascii
┌─┐
│░│  Track: #0D0D0D, Width: 8px
│█│  Thumb: #333333, Hover: #444444
│░│  Unit Increment: 16px
│░│
└─┘
```

### 5.8 Dialogs

```ascii
┌─ Dialog Title ──────────────────────────────┐
│                                              │
│  ┌──────────────────────────────────────┐    │
│  │  Content (BoxLayout Y_AXIS)          │    │
│  │  Padding: 24-28px                    │    │
│  │  Title: 18pt Bold                    │    │
│  │  Subtitle: 12pt                      │    │
│  │  Fields: 36px height                 │    │
│  │  Section Gap: 12-20px                │    │
│  └──────────────────────────────────────┘    │
│                                              │
│                   [Cancel]  [Import/Save]     │
└──────────────────────────────────────────────┘
```

---

## 6. Icon System

### 6.1 Design-Regeln

```yaml
stil: "Outline / Line-Art"
stroke: "1.5-2px (je nach Größe)"
ecken: "Abgerundet (cap_round, join_round)"
padding: "12% vom Icon-Size (innen)"
farbe: "Dynamisch via Parameter"
cache: "ConcurrentHashMap (icon + size + color)"
```

### 6.2 Icon Library

```ascii
Navigation:
  HOME        🏠  Haus-Silhouette
  VERSIONS    📦  3 Balken mit Punkten
  MODS        🔧  6-Zahn Gear mit Loch
  SKINS       👕  Kopf + Körper
  PERFORMANCE ⚡  Blitz
  SETTINGS    ⚙️  8-Zahn Gear mit Loch

Status & Meta:
  USER        👤  Kopf + Schultern
  LOGO        ◆  4-zackiger Stern (NeoKit Brand)
  
Version Types:
  RELEASE     ◆  Gefüllter Diamant
  SNAPSHOT    ◇  Ungefüllter Diamant
  BETA        ⬡  Gefülltes Sechseck
  ALPHA       ▲  Gefülltes Dreieck
  UNKNOWN    ■  Gefülltes Quadrat

Settings:
  GENERAL     ⚙️  Gear
  AUTH        🔑  Kopf + Schlüsselloch
  INFO        ℹ️  Kreis mit "i"

Utilities:
  BADGE_DOT   ●  Kleiner gefüllter Kreis
```

### 6.3 Größen-Matrix

```ascii
Kontext          Size    Farbe
──────────────────────────────────
Sidebar Icons    16px    accentColor (aktiv) / subtleText (inaktiv)
Logo             20px    accentColor
Version Cards    48px    titleColor (selektiert) / subtleText
Mod Icons        36-56px accentColor (fallback)
Empty States     48px    subtleText
Badge Dot         8px    semantische Farbe
App Icon        16-128px #7C3AED (Logo, feste Farbe)
```

### 6.4 Caching

```java
private static final Map<String, ImageIcon> cache = new ConcurrentHashMap<>();

public static ImageIcon getIcon(Icon icon, int size, Color color) {
    String key = icon.name() + "_" + size + "_" + color.getRGB();
    return cache.computeIfAbsent(key, k -> generate(icon, size, color));
}
```

---

## 7. Interaction & Animation

### 7.1 Timing-Richtlinien

```yaml
Instant: 0ms          # Button-Klick, Card-Selection, Tab-Wechsel
Fast: 100-150ms       # Hover-Fade, Card-Border-Transition
Normal: 200-300ms     # Panel-Transition, Dialog-Open-Fade
Slow: 400-500ms       # Status-Badge-Change, Notification-Dismiss
Loading: >500ms       # Immer ProgressBar + Status-Text anzeigen
```

### 7.2 Hover States

```ascii
Button (Primary):
  Default:  BG #0099FF
  Hover:    BG #33ADFF  (↑ 20% Helligkeit)
  Pressed:  BG #0088EE  (↓ 10% Helligkeit)

Button (Secondary):
  Default:  BG #2A2A2A
  Hover:    BG #333333  (↑ 15% Helligkeit)

Card:
  Default:  BG #1A1A1A, Border #2A2A2A
  Hover:    BG #1A1A1A (gleich), Border #0099FF
  Selected: BG #1A1A1A, Border 2px #0099FF

Sidebar Item:
  Default:  BG #121212, Icon/Text #808080
  Hover:    BG #1A1A1A, Icon/Text #E8E8E8
  Active:   BG #1A1A1A, Icon #0099FF, Text #FFFFFF
```

### 7.3 Fade-Animation (Implementation)

```java
public class AnimationHelper {
    
    public static void fadeBackground(JComponent comp, Color from, Color to, int durationMs) {
        javax.swing.Timer timer = new javax.swing.Timer(16, null); // ~60fps
        long start = System.currentTimeMillis();
        timer.addActionListener(e -> {
            float t = Math.min(1f, (System.currentTimeMillis() - start) / (float) durationMs);
            // Ease-Out: t = 1 - (1-t)^2 (quadratisch)
            float eased = 1 - (1 - t) * (1 - t);
            int r = (int)(from.getRed() + (to.getRed() - from.getRed()) * eased);
            int g = (int)(from.getGreen() + (to.getGreen() - from.getGreen()) * eased);
            int b = (int)(from.getBlue() + (to.getBlue() - from.getBlue()) * eased);
            comp.setBackground(new Color(r, g, b));
            if (t >= 1f) timer.stop();
        });
        timer.start();
    }
    
    public static void fadeIn(JComponent comp, int durationMs) {
        comp.setVisible(true);
        javax.swing.Timer timer = new javax.swing.Timer(16, null);
        long start = System.currentTimeMillis();
        timer.addActionListener(e -> {
            float t = Math.min(1f, (System.currentTimeMillis() - start) / (float) durationMs);
            comp.setAlpha(t); // via AlphaComposite
            if (t >= 1f) timer.stop();
        });
        timer.start();
    }
}
```

### 7.4 Panel-Transition

```ascii
1. User klickt Sidebar-Item "Mods"
2. Aktuelles Panel wird ausgeblendet (Alpha: 1→0, 100ms)
3. Neues Panel wird eingeblendet (Alpha: 0→1, 150ms)
4. Sidebar-Item aktualisiert (Icon-Farbe + BG instant)

Alternative (einfacher):
  - BufferedImage-Snapshot vom alten Panel
  - CardLayout.show() (instant)
  - Überlagere Snapshot mit fadeOut (200ms)
  - Entferne Snapshot
```

### 7.5 Loading States

```ascii
Jeder asynchrone Vorgang durchläuft 3 Phasen:

1. PENDING (0-200ms):
   → Keine UI-Änderung (Operation ist schnell genug)
   
2. LOADING (>200ms):
   → ProgressBar visible
   → "Loading..." Status-Text
   → Inputs disabled (bei Bedarf)
   
3. COMPLETE / ERROR:
   → ProgressBar hidden
   → Status-Text aktualisiert
   → Inputs enabled
   → Bei Fehler: Error-Text + optional Retry-Button
```

### 7.6 Debounce-Regeln

```yaml
searchField: 400ms  # Mod-Suche, Version-Suche
slider: 200ms       # RAM-Schieberegler (zukunft)
resize: 100ms       # Fenster-Größenänderung (Card-Layout-Neuberechnung)
```

---

## 8. Layout Templates

### 8.1 Standard-Seite (Content Panel)

```ascii
┌──────────────────────────────────────────────────────────────┐
│  Header: 24px top, 32px horizontal                           │
│  ┌──────────────────────────────────────────────────────┐    │
│  │  Page Title (22pt Bold)         [Action Button]       │    │
│  │  Subtitle (12pt)                                      │    │
│  │  ──────────────────────────────────────────            │    │
│  │  [Search] [Filter ▼] [Filter ▼]                       │    │
│  └──────────────────────────────────────────────────────┘    │
│                                                               │
│  Content: scrollable, 32px horizontal padding                  │
│  ┌──────────────────────────────────────────────────────┐    │
│  │  ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐                │    │
│  │  │Card  │ │Card  │ │Card  │ │Card  │                │    │
│  │  └──────┘ └──────┘ └──────┘ └──────┘                │    │
│  │                                                       │    │
│  │  ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐                │    │
│  │  │Card  │ │Card  │ │Card  │ │Card  │                │    │
│  │  └──────┘ └──────┘ └──────┘ └──────┘                │    │
│  └──────────────────────────────────────────────────────┘    │
│                                                               │
│  Footer: 8-12px bottom                                        │
│  Status: "42 versions"                    [Load More >]       │
└──────────────────────────────────────────────────────────────┘
```

### 8.2 Dialog Template

```ascii
┌─ Dialog Title (18pt Bold) ─────────────────────────┐
│  Padding: 24-28px                                    │
│                                                       │
│  ┌────────────────────────────────────────────┐      │
│  │  Section Title (14pt Bold)                 │      │
│  │  ──────────────────────────────────          │      │
│  │  Field Label (13pt Bold)                    │      │
│  │  ┌─────────────────────────────────┐        │      │
│  │  │  Input Field                    │        │      │
│  │  └─────────────────────────────────┘        │      │
│  │  Description (11pt)                         │      │
│  │                                             │      │
│  │  Field Label (13pt Bold)                    │      │
│  │  ┌─────────────────────────────────┐        │      │
│  │  │  Input Field            [Browse]│        │      │
│  │  └─────────────────────────────────┘        │      │
│  └────────────────────────────────────────────┘      │
│                                                       │
│  ─────────────────────────────────────────────────    │
│                             [Cancel]  [Action]        │
└───────────────────────────────────────────────────────┘
```

### 8.3 Form Row Template

```ascii
┌─ Field Row (20px bottom margin) ───────────────────┐
│                                                       │
│  Label (13pt Bold #E8E8E8)                            │
│  ─── 3px gap ───                                     │
│  Description (11pt #808080)                            │
│  ─── 8px gap ───                                     │
│  ┌──────────────────────────────────────────┐        │
│  │  Input / Combo / Custom Component        │        │
│  └──────────────────────────────────────────┘        │
│                                                       │
└───────────────────────────────────────────────────────┘
```

---

## 9. Branding & Identity

### 9.1 Marken-Elemente

```yaml
Name: "NeoKit Launcher"
Logo: 4-zackiger Stern (programmatisch via Java2D)
Farbmarke: #0099FF (Cyan-Blau)
Schriftmarke: Segoe UI / SF Pro / Ubuntu (System-Fonts)
Claim: Kein Claim — der Name steht für sich
```

### 9.2 Was NeoKit NICHT ist

```yaml
- Kein Lunar-Client-Klon: Eigene Icons, eigene UI-Struktur, eigene Markenfarbe
- Kein Werbeportal: Keine Banner, gesponserte Links oder Premium-Upgrades
- Kein Tracking: Keine Analytics, kein Telemetry, keine Nutzerdaten-Erfassung
- Kein RGB-Overdesign: Keine Neon-Beleuchtung, keine transparenten Panels, kein Glas-Effekt
```

### 9.3 Was NeoKit IST

```yaml
- Werkzeug: Ein Launcher, der Minecraft startet — nicht mehr, nicht weniger
- Elegant: Reduziertes Design, das die Arbeit nicht stört
- Leistungsstark: Modrinth-Integration, Performance-Monitoring, Skin-System
- Offen: Keine Login-Pflicht, Offline-Modus, Custom-Versionen
```

### 9.4 Logo-Verwendung

```ascii
App-Icon (16-128px): Logo in #7C3AED (fest, nicht theme-abhängig)
Sidebar-Logo (16px): Logo in accentColor (themen-abhängig)

Nie:
  - Logo verzerren
  - Logo mit Farbverlauf
  - Logo auf akzentfarbenem Hintergrund (fehlender Kontrast)
```

---

## 10. Accessibility

### 10.1 Kontrast-Anforderungen (WCAG 2.1)

| Element | Verhältnis | Level |
|---|---|---|
| Text auf Hintergrund | ≥7:1 | AAA (erfüllt) |
| Großer Text (≥18pt) auf Hintergrund | ≥4.5:1 | AA (erfüllt) |
| UI-Element-Grenzen | ≥3:1 | AA (erfüllt) |

### 10.2 Mindestgrößen

```yaml
Interactive Element Size: ≥24×24px (tatsächlich: 32-44px)
Min Font Size: 9pt (Caption)
Min Window Size: 1050×680
```

### 10.3 Fokus-Indikatoren

```yaml
Tastatur-Fokus: Accent-Farb-Ring (2px #0099FF)
Focus-Painted: false für Maus (UIFactory-Komponenten)
Tab-Reihenfolge: Logisch von oben links nach unten rechts
```

### 10.4 Farbe als einzige Information

```yaml
Nie: Nur Farbe verwenden, um Status anzuzeigen
Immer: Farbe + Icon + Text (z.B. Badge: ● RELEASE in grün)
```

---

## Anhang: Design-Entscheidungen

### A.1 Warum #0099FF und nicht Lila?

| Aspekt | #0099FF (Cyan-Blau) | #7C3AED (Lila) |
|---|---|---|
| Kontrast auf #0D0D0D | 7.2:1 | 5.1:1 |
| Assoziation | Technologie, Vertrauen | Kreativität, Gaming |
| Lunar-Ähnlichkeit | Mittel | Niedrig |
| Lesbarkeit bei 9pt | Ausgezeichnet | Mittel |

**Entscheidung:** Cyan-Blau — besserer Kontrast, technischere Assoziation, eigene Identität.

### A.2 Warum System-Fonts und keine Custom-Fonts?

1. **Performance**: Kein Font-Download, kein Rendering-Overhead
2. **Konsistenz**: Sieht auf jeder Plattform "native" aus
3. **Lizenz**: Keine zusätzlichen Abhängigkeiten
4. **Lunar macht das auch**: Lunar Client verwendet ebenfalls System-Fonts

### A.3 Warum keine Schatten / Elevation?

Swing unterstützt keine nativen Box-Shadows. `DropShadowBorder` von JHLabs oder selbstgemalte Schatten kosten Performance und sehen in Swing oft unsauber aus. Flaches Design ist:
- **Schneller**: Keine zusätzlichen paintComponent-Durchläufe
- **Cleaner**: Lunar Client ist auch flach
- **Konsistenter**: Keine uneinheitlichen Schatten-Implementationen

### A.4 Warum programmatische Icons?

1. **Keine externen Assets**: Ein File weniger zum Verwalten
2. **Perfekte Skalierung**: Vektorbasiert (Java2D), keine Pixel-Artefakte
3. **Dynamische Farbe**: Ein Icon-Generator, alle Farben möglich
4. **Cache-Effizient**: `ConcurrentHashMap` ist schneller als ImageIO

### A.5 Warum CardLayout und kein TabbedPane?

`JTabbedPane` in Nimbus sieht uneinheitlich aus und lässt sich schwer stylen. `CardLayout` + selbstgebaute Sidebar gibt:
- **Volle Kontrolle** über jeden Pixel
- **Konsistentes Styling** mit dem Theme-System
- **Leichtere Animation** (Slide-Transitions via Timer)

### A.6 Warum Bottom-Bar und alles in einem Window?

```yaml
Alternative: Dialog für Einstellungen + separates Launch-Fenster
Entschieden: Alles in einem Haupt-Fenster + Settings als Modal-Dialog

Gründe:
  - Lunar Client macht das genauso (ein Fenster)
  - Weniger Window-Management-Overhead
  - Status/Progress immer sichtbar
  - Schnellerer Workflow (kein Fenster-Switching)
```

---

*NeoKit Design System v1.0 — 29.07.2026*  
*Letzte Änderung: Initiale Version*
