# Waypoint Light Mode Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A light theme designed for daylight (own map style, own UI palette), chosen by Settings → Appearance (Auto/Light/Dark). Android Auto follows the car's day/night signal.

**Architecture:**
- **Core (pure Kotlin, tested):** palettes as named roles with hex values, WCAG contrast maths, the solar day/night calculation and resolving the appearance setting into a theme. Tests also check the two map style files.
- **App:** a Compose `CompositionLocal` palette; `MapController` swaps the style while keeping its data; the car renderer follows `CarContext.isDarkMode`.

**Tech Stack:** as the main plan (Kotlin 2.3.21, Compose, MapLibre 13.8.0, androidx.car.app 1.7.0, JUnit 4, Robolectric 4.18.1).

**Spec:** `docs/superpowers/specs/2026-12-14-waypoint-light-mode-design.md`

## Global Constraints

- Light palette values exactly as in the spec table. Dark values unchanged from today's `W` object.
- Contrast minimums as in the spec. They are enforced by tests, not eyeballed.
- Both style files keep the sources `openmaptiles`, `routes`, `incidents`, `destination`, `car` and the image `car-arrow`.
- Theme switching never resets the trip, routes, incidents or camera.
- Auto switches at sunrise/sunset (sun elevation −0.833°). With no position it follows the system night mode.

## Review Focus

- Theme switch mid-drive: the map must show the route, incidents, destination and car again right after the style reload.
- Polar edge: Shetland in midsummer, where the sun barely sets. The solar maths must not throw or produce NaN, and must report day or night correctly.
- Car day/night change while driving: the car map style follows without a crash.
- The first launch has no position yet: the theme must not flicker between light and dark.
- Car template icons must stay visible on light host backgrounds (tint left to the host).

---

### Task 1: Palettes and contrast (core)

**Files:**
- Create `core/src/main/kotlin/com/waypoint/core/theme/Palette.kt`
- Test `core/src/test/kotlin/com/waypoint/core/theme/PaletteTest.kt`

**Interfaces:**
- Produces:
  - `data class Palette(surface, panel, panelDeep, line, lineSoft, text, soft, muted, translucent, onAccent, pink, teal, orange, yellow, blue, red, redText: Long /* ARGB */)`
  - `object Palettes { val DARK: Palette; val LIGHT: Palette }`
  - `object Contrast { fun ratio(fg: Long, bg: Long): Double }`, where a translucent foreground or background is composited over a given base: `fun over(top: Long, base: Long): Long`.
  - `object LightMap` holding the map colours named in the spec: `LAND`, `ROAD_FILL`, `ROUTE_CORE`, `ROAD_LABEL`.
- [ ] Tests:
  - `ratio(white, black) == 21.0` (±0.01).
  - Each light contrast minimum in the spec has its own test.
  - Dark values equal today's `W` values.
- [ ] Run to see them fail. Implement. Run to see them pass. Commit.

### Task 2: Day/night (core)

**Files:**
- Create `core/src/main/kotlin/com/waypoint/core/theme/Daylight.kt`
- Test `DaylightTest.kt`

**Interfaces:**
- Produces:
  - `fun sunElevationDegrees(pos: LatLng, epochMillis: Long): Double`
  - `fun isDaylight(pos: LatLng, epochMillis: Long): Boolean` (true when elevation > −0.833)
  - `enum class Appearance { AUTO, LIGHT, DARK }`
  - `fun resolveDark(appearance: Appearance, pos: LatLng?, epochMillis: Long, systemDark: Boolean): Boolean`
- [ ] Tests (UTC times):
  - London 2026-06-21 12:00 is day.
  - London 2026-12-21 16:30 is night (sunset about 15:54).
  - London 2026-12-21 08:30 is day (sunrise about 08:04).
  - Edinburgh 2026-12-21 08:30 is night (sunrise about 08:42).
  - Lerwick 2026-06-21 23:59: the elevation is finite.
  - AUTO with no position follows `systemDark`; LIGHT and DARK ignore everything else.
- [ ] Fail, implement, pass, commit.

### Task 3: Light map style (asset + core checks)

**Files:**
- Rename `app/src/main/assets/waypoint-style.json` to `waypoint-style-dark.json` (content unchanged).
- Create `waypoint-style-light.json`.
- Test `core/src/test/kotlin/com/waypoint/core/theme/MapStylesTest.kt`, which reads `../app/src/main/assets`.

The light style is written from the spec:
- road casing layers under each road fill;
- the route as casing + core, with no glow;
- incidents as white discs with coloured rings and glyphs;
- a navy car with a pink halo.

- [ ] Tests:
  - Both files parse.
  - Both have the required sources.
  - The light style's key paint colours equal the `LightMap` constants.
  - The light style has no `line-blur` layers.
- [ ] Validate with `gl-style-validate`. Render London at z13 and z16 with real tiles in headless Chromium and look at it. Commit.

### Task 4: Phone theme

**Files:**
- `app/.../ui/Theme.kt`: `LocalPalette`, a `W` accessor and `WaypointTheme(dark)`.
- Every UI file, moved onto the roles.
- `data/Settings.kt`: `appearance`.
- `nav/ThemeState.kt`: a `StateFlow<Boolean>` dark flag, re-resolved every minute and on location.
- `map/MapController.kt`: `setDark(dark)` reloads the style and re-pushes data, keeping the camera.
- `MainActivity.kt`: system bar style follows the theme.
- Screens: an Appearance row (Auto/Light/Dark) in Settings.

The car arrow bitmap is drawn per theme.
- [ ] Robolectric test that `ThemeState` resolution follows the setting.
- [ ] Build, run lint, commit.

### Task 5: Android Auto day/night

**Files:**
- `car/CarMapRenderer.kt`: theme from `carContext.isDarkMode`; reloads on `onCarConfigurationChanged`.
- `car/WaypointSession.kt`: forwards that.
- `car/CarIcons.kt`: `CarIcon` tint `CarColor.DEFAULT` for non-maneuver icons.
- [ ] Robolectric test that `CarIcons.icon` carries the DEFAULT tint.
- [ ] Commit.

### Task 6: Docs and release

- [ ] README: an Appearance section.
- [ ] Full test suite, `assembleRelease`, lint.
- [ ] Push. Check CI and the new release APK.
