# NeoKit Launcher — UI/UX Style Guide

> **Design Target:** Lunar Client aesthetic — clean, dark, neon-blue accents, structured panels, smooth micro-interactions.
> **Version:** 1.0.0 | **Last Updated:** 2026-07-29

---

## 1. Color System

### 1.1 Dark Theme (Primary)

| Token | Hex | Usage |
|---|---|---|
| `background` | `#0D0D0D` | Main window background |
| `panelBackground` | `#121212` | Sidebar, bottom bar, Nimbus base |
| `panelBackgroundAlt` | `#1A1A1A` | Hover states, selected cards |
| `cardBackground` | `#1A1A1A` | Version cards, mod cards, stat cards |
| `sidebarBackground` | `#121212` | Navigation sidebar |
| `sidebarHover` | `#1A1A1A` | Nav item hover |
| `sidebarActive` | `#1A1A1A` | Nav item selected (no accent bar — Lunar style) |
| `toolbarBackground` | `#121212` | Bottom action bar |

### 1.2 Accent (Neon Blue)

| Token | Hex | Usage |
|---|---|---|
| `accentColor` | `#0099FF` | Primary buttons, selection, focus rings, active icons |
| `accentColorHover` | `#33ADFF` | Primary button hover |
| `buttonPressed` | `#0088EE` | Button press state |

### 1.3 Text

| Token | Hex | Usage |
|---|---|---|
| `titleColor` | `#FFFFFF` | Headings, section titles, welcome text |
| `foreground` | `#E8E8E8` | Body text, labels |
| `subtleText` | `#808080` | Secondary info, descriptions, metadata |
| `selectionForeground` | `#FFFFFF` | Selected list item text |

### 1.4 Borders & Surfaces

| Token | Hex | Usage |
|---|---|---|
| `borderColor` | `#2A2A2A` | Card borders, dividers, input borders |
| `cardBorder` | `#2A2A2A` | Card outline (1px) |
| `buttonBackground` | `#2A2A2A` | Secondary buttons, toggle buttons |
| `buttonHover` | `#333333` | Secondary button hover |
| `buttonForeground` | `#E8E8E8` | Secondary button text |
| `comboBoxBackground` | `#1A1A1A` | Dropdowns, text fields |
| `comboBoxForeground` | `#E8E8E8` | Dropdown text |

### 1.5 Semantic Colors

| Token | Hex | Usage |
|---|---|---|
| `successColor` | `#00C853` | Status ready, installed badges, heap OK |
| `warningColor` | `#FFAA00` | Snapshots, medium heap, demo mode |
| `errorColor` | `#FF4444` | Errors, old versions, critical heap |
| `selectionBackground` | `#0099FF` | Selected list items |

### 1.6 Light Theme

All tokens mirror the dark theme with inverted luminance. Key values:
- `background`: `#F0F0F0`
- `foreground`: `#1F1F1F`
- `cardBackground`: `#FFFFFF`
- Accent remains `#0099FF` across both themes.

---

## 2. Typography

### 2.1 Font Stack

| Platform | Font |
|---|---|
| Windows | `Segoe UI` |
| macOS | `SF Pro Text` |
| Linux | `Ubuntu` |

Fallback to system `SansSerif`.

### 2.2 Type Scale

| Context | Size | Weight | Color |
|---|---|---|---|
| Window / Dialog title | 18pt | Bold | `titleColor` |
| Section heading | 22pt | Bold | `titleColor` |
| Card title | 13-14pt | Bold | `titleColor` / `foreground` |
| Body / Label | 12-13pt | Plain | `foreground` |
| Small / Metadata | 10-11pt | Plain | `subtleText` |
| Badge / Tag | 9pt | Bold | semantic |
| JVM args | 11pt | Plain (mono) | `foreground` (Consolas) |

### 2.3 Font Usage Map

```
Heading 1 (22pt Bold)     → Section titles: "Version Selection", "Mods", "Skins"
Heading 2 (18pt Bold)     → Dialog titles: "Import Custom Version", "Settings"
Heading 3 (14pt Bold)     → Sub-section titles, card titles
Body (12-13pt Plain)      → Buttons, labels, descriptions
Caption (10-11pt Plain)   → Stats, timestamps, "X releases"
Badge (9pt Bold)          → "CUSTOM", "RELEASE", "INSTALLED"
```

---

## 3. Spacing Grid

| Token | Pixels | Usage |
|---|---|---|
| `PANEL_PADDING` | 32 | Content padding from window edges |
| Card padding inner | 12-14 | Inner card content spacing |
| Card gap (versions) | 24 | Between version cards in grid |
| Section gap | 14-16 | Between vertical sections |
| Item gap | 8-12 | Between related controls |
| Small gap | 4-6 | Between label and value |
| Micro gap | 2-3 | Tight spacing within stat cards |

### 3.1 Layout Structure

```
┌─────────────────────────────────────────────────┐
│ Sidebar (200px) | Content Area (remaining)       │
│                                                   │
│   Header: 24-28px padding top                     │
│   Title row + optional action buttons              │
│   ─────────────────────────────────────             │
│   Content: scrollable                              │
│   Cards / lists / grids                            │
│                                                    │
│ Bottom Bar (44px): status | progress | user | play │
└─────────────────────────────────────────────────┘
```

---

## 4. Component Specs

### 4.1 Buttons

| Type | Height | Radius | BG | Text | Hover |
|---|---|---|---|---|---|
| **Primary (Accent)** | 32-44px | 0 (default) | `#0099FF` | White Bold | `#33ADFF` |
| **Secondary** | 32-40px | 0 | `#2A2A2A` | `#E8E8E8` | `#333333` |
| **Small** | 28-32px | Round 6 | `#2A2A2A` | `#E8E8E8` | `#333333` |
| **Text (Cancel)** | ~32px | 0 | transparent | `#E8E8E8` | `#2A2A2A` bg |

**States:** Default → Hover (bg shift) → Pressed → Disabled (greyed out, no hover)

**Cursor:** `HAND_CURSOR` on all interactive elements.

### 4.2 Cards

| Property | Value |
|---|---|
| Background | `cardBackground` (`#1A1A1A`) |
| Hover background | `panelBackgroundAlt` (`#1A1A1A`) — same as default |
| Border | 1px solid `#2A2A2A` (`RoundedBorder`) |
| Selected border | 2px solid `#0099FF` |
| Radius (`CARD_RADIUS`) | 8px |
| Shadow | None (flat design) |

**Card types:**
- Version cards (HORIZONTAL_WRAP grid, 180×230px min)
- Mod cards (full-width list, 80px height)
- Skin cards (160×170px fixed)
- Stat cards (compact, custom painted with `RoundRectangle2D`)
- Section cards (full-width, contains grouped content)

### 4.3 Form Fields

| Property | Value |
|---|---|
| Background | `comboBoxBackground` (`#1A1A1A`) |
| Text color | `comboBoxForeground` (`#E8E8E8`) |
| Border | 1px `#2A2A2A` (line or rounded) |
| Radius | 6px (rounded variant) |
| Padding | 8px 12px vertical/horizontal |
| Height | 36px |
| Placeholder | Via `JTextField.placeholderText` client property |

### 4.4 Sidebar Navigation

| Property | Value |
|---|---|
| Width | 200px fixed |
| Background | `sidebarBackground` (`#121212`) |
| Item height | 40px |
| Item padding | 0 0 0 14px (left) |
| Active state | `sidebarActive` bg + accent icon + white text |
| Hover state | `sidebarHover` bg (only inactive items) |
| Inactive state | `sidebarBackground` bg + `#808080` icon/text |
| No accent bar | Lunar style — clean background change only |

### 4.5 Bottom Bar

| Property | Value |
|---|---|
| Height | 44px |
| Background | `panelBackground` (`#121212`) |
| Top border | 1px `#2A2A2A` (MatteBorder) |
| Layout | Status (L) | Progress (C) | User/Actions/Play (R) |

### 4.6 Progress Bars

| Property | Value |
|---|---|
| Height | 4px (indeterminate), 10px (memory) |
| Track | `panelBackgroundAlt` |
| Fill | `accentColor` (indeterminate), semantic (memory) |
| Radius | `height/2` (pill shape) |
| Style | Custom painted with `RoundRectangle2D` |

### 4.7 Scrollbars

| Property | Value |
|---|---|
| Width | 8px |
| Track | `#0D0D0D` |
| Thumb | `#333333` |
| Thumb hover | `#444444` |
| Unit increment | 16px |

### 4.8 Dialogs

| Property | Value |
|---|---|
| Background | `background` (`#0D0D0D`) |
| Modal | `true` (most) |
| Title | 18pt Bold |
| Content padding | 24-28px |
| Button alignment | Right-aligned (Cancel | Save/Action) |
| Resizable | `false` (settings), `true` (future) |

---

## 5. Icon System

All icons are **programmatic Java2D** — no external assets.

| Icon | Description |
|---|---|
| `HOME` | House outline |
| `VERSIONS` | Three horizontal bars with dots |
| `MODS` | 6-tooth gear with center hole |
| `SKINS` | Head + body silhouette |
| `PERFORMANCE` | Lightning bolt |
| `SETTINGS` | 8-tooth gear with center hole |
| `USER` | User silhouette |
| `LOGO` | 4-point star (NeoKit brand mark) |
| `VERSION_RELEASE` | Filled diamond |
| `VERSION_SNAPSHOT` | Outlined diamond |
| `VERSION_BETA` | Filled hexagon |
| `VERSION_ALPHA` | Filled triangle |
| `VERSION_UNKNOWN` | Filled square |
| `SETTINGS_GENERAL` | Gear |
| `SETTINGS_AUTH` | Head + keyhole |
| `SETTINGS_INFO` | Circle with 'i' |
| `BADGE_DOT` | Small filled circle |

**Size usage:** 16px (nav, labels), 20px (logo), 36-56px (empty states), 48px (version cards)

**Caching:** All icons cached in `ConcurrentHashMap` keyed by `iconType_size_color`.

---

## 6. Animation & Interaction Specs

All times in milliseconds. Use `javax.swing.Timer` for animation loops.

### 6.1 Hover States

| Element | Effect | Duration |
|---|---|---|
| Button | Background color change | Instant (no fade in Swing) |
| Card | Background + border color change | Instant |
| Sidebar item | Background + icon/text color change | Instant |

> Swing's lack of GPU-accelerated transitions means all hover effects are instant. The `colorTo` approach uses `Timer`-based interpolation (see `AnimationHelper` proposal).

### 6.2 Page Transitions

| Transition | Effect | Duration |
|---|---|---|
| Tab switch | `CardLayout.show()` | Instant |
| Settings tab switch | `CardLayout.show()` | Instant |
| Dialog open | Modal appear | Instant |

### 6.3 Loading / Progress

| Element | Behavior |
|---|---|
| Indeterminate bar | Animated (native Nimbus) |
| Memory bars | Updated every 2s via `Timer` |
| Live indicator | Opacity pulse (dot phase) |
| Version loading | Indeterminate bar + status text |

### 6.4 Micro-Interactions (Future)

- Button press: brief scale-down illusion via border change
- Card selection: smooth border color transition
- Sidebar active state: subtle background fade
- Status notification: slide-in toast
- Search debounce: 400ms delay before API call

---

## 7. Interaction Flows

### 7.1 Launch Flow

```
User selects version card → Selected version highlighted (accent border)
User clicks PLAY → Java path validation → Auth check (offline/online)
→ Progress bar visible → GameLauncher launches → Window minimizes (optional)
```

### 7.2 Settings Flow

```
User clicks Settings (nav index 5) → SettingsDialog opens (modal)
→ User navigates sidebar tabs (General / Auth / Performance / About)
→ User modifies values → Clicks Save → ConfigManager persists → Theme refreshes → Dialog closes
```

### 7.3 Mod Browser Flow

```
ModsPanel loads → Auto-detects Minecraft version from last launched
→ Fetches Modrinth categories/versions metadata
→ Initial search with no query → Shows all mods (paginated 20)
→ User types search (400ms debounce) → API call → Renders mod cards
→ User clicks "Details" → Mod detail dialog → Version list from API
→ User clicks "Install" → Target picker → Download → Status update
```

### 7.4 Skin Selection Flow

```
SkinsPanel loads → Loads account skin (if authenticated) + presets
→ User sees current skin preview (3D render or color placeholder)
→ User clicks a skin card → selectedSkinId updates → Preview + info refresh
→ User right-clicks custom skin → Context menu (Select / Delete)
→ User clicks "+ Add Skin" → Add dialog → URL or file → Custom preset created
```

### 7.5 Auth Flow

```
Auth modes:
  Offline: Enter username → Generate offline UUID → Set config
  Demo: Click button → Set demo mode → Ready to launch
  Microsoft: Click auth → Device code request → Show code
    → User visits microsoft.com/link → Polls for token → Logged in
```

---

## 8. New Feature Proposals

### 8.1 Quick-Play Shortcuts
- "Resume Last" button on home panel
- Recent versions list (last 5 played)
- Pinned versions

### 8.2 Version Compare
- Side-by-side comparison of two versions
- Show differences in supported loaders, Java version, features

### 8.3 Profile Manager
- Named profiles (e.g., "Vanilla", "Modded SMP", "Performance")
- Each profile remembers: version, JVM args, RAM, OptiFine toggle, loader, mod list

### 8.4 Mod Collection Browser
- Browse curated modpacks from Modrinth
- Install entire mod collections with one click
- Dependency resolution

### 8.5 Notification System
- Toast-style notifications in bottom-right corner
- Auto-dismiss after 4s
- Queue management for multiple notifications

### 8.6 Search History
- Recent searches stored locally
- Quick access from search field dropdown

---

## 9. Accessibility

- Min window size: 1050×680
- All interactive elements have `HAND_CURSOR`
- Semantic colors used for status (not just position)
- Tooltip text on all icon buttons
- Font sizes never below 9pt
- Progress bars for all async operations

---

## 10. Implementation Notes

- All components in `de.neokit.launcher.ui` package
- Theme state accessed via `ThemeManager.getCurrentTheme()`
- Font resolved via `ThemeManager.getSystemFontName()`
- Icons generated via `IconGenerator.getIcon(Icon, size, color)`
- Cards use custom `paintComponent` with `RoundRectangle2D`
- Custom `RoundedBorder` in `UIFactory` for all rounded outlines
- Nimbus L&F base, overridden per-component via `UIManager.put()`
