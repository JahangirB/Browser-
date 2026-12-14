# Waypoint light mode

## Intent

The user wants a light theme alongside the dark neon one. It must be designed from scratch for daylight use, not made by inverting or recolouring the dark palette ("do it the proper way, without shortcuts").

## Goals

- A daytime map style of its own, written as a separate style file with layers designed for light backgrounds (road casings instead of glows, for example). It must still read as Waypoint: pink route, condensed HUD type, uppercase spaced place names, a flat graphic look.
- A light UI palette for every phone screen, built from named roles (surface, panel, text, accents, "on accent") rather than per-screen colours.
- A setting under **Settings → Appearance**: Auto (the default), Light or Dark.
  - Auto picks light between sunrise and sunset at the current position. With no position yet, it follows the phone's system dark setting.
- Android Auto follows the car's own day/night signal (`CarContext.isDarkMode`), not the phone setting.
- Switching theme never restarts a drive or loses the route, incidents or camera position.

## Non-goals

- Per-screen custom themes, user-picked accent colours, or a high-contrast mode.
- Changing the dark theme.

## Anti-goals

- Light mode made by swapping or inverting the dark colours.
- Low-contrast "pastel" text in sunlight: a light theme that is hard to read at 1 pm on a motorway has failed.

## Design (light palette, "Waypoint Day")

The reasoning behind it:
- In bright light, glare flattens subtle tones, so hierarchy comes from line weight and casings, not from glows.
- Accents are deeper than their neon counterparts so they keep contrast on white.
- The large areas (land) are a cool off-white rather than pure white, which reduces glare.

**Map:**
- **Land and buildings:**
  - Land `#ECEFF4`.
  - Buildings `#DCE1EA` with a `#C8CFDB` outline from z16.
- **Green and water:**
  - Parks `#CBE7D3`, woods and grass `#D9ECDF`.
  - Water `#9DD0E6` with a `#77B5D1` shoreline.
- **Roads:** white fills with grey casings (a darker edge line drawn under each road). Hierarchy is set by casing darkness and width:
  - minor `#D3D9E3`
  - secondary/tertiary `#BFC8D6`
  - primary/trunk `#9FAAC0`
- **Motorways:** pale blue `#BCD5F5` with a `#6E95D6` casing. This nods to the blue of UK motorway signs.
- **Rail:** `#AEB7C7`, dashed.
- **Route:**
  - The selected route has a deep pink core `#E0287D` over a darker casing `#8F1450`. There is no glow, which looks muddy on light ground.
  - Alternatives are slate `#8C98B0` over `#6F7B93`.
- **Labels:**
  - Road labels `#465066` with a white halo.
  - Place labels `#1B2233`, uppercase and spaced as in dark mode.
  - Road numbers dark teal `#0A7D73` with a white halo.
- **Incidents:** a white disc with a coloured ring and glyph:
  - police `#2563EB`
  - crash and closure `#D92D43`
  - camera `#0A7D73`
  - hazard, traffic and roadworks `#A9570A`
  - other `#687188`
- **Destination and car:**
  - Destination `#FFC21A` with a `#141A2B` stroke.
  - Car arrow: navy `#141A2B` fill with a white outline, and a pink halo.

**UI roles (light value / dark value):**

| Role | Light | Dark |
|---|---|---|
| surface | `#F3F5F9` | `#0A0E1A` |
| panel | `#FFFFFF` | `#141A2B` |
| sheet (bottom sheets over the map) | `#FFFFFF` | `#0F1422` |
| line | `#D3D9E3` | `#2E3954` |
| lineSoft | `#E5E9F0` | `#1C2438` |
| chip (small tags) | `#F3F5F9` | `#1C2438` |
| text | `#111726` | `#EEF1F7` |
| soft | `#384156` | `#C3CADB` |
| muted | `#5E6880` | `#9AA4BC` |
| translucent (floating cards) | `#F5FFFFFF` | `#EB0A0E1A` |
| onAccent | `#FFFFFF` | `#0A0E1A` |
| pink | `#E0287D` | `#FF4FA3` |
| teal | `#0A7D73` | `#34E5D2` |
| orange | `#A9570A` | `#FFB347` |
| yellow | `#976000` | `#FFD84D` |
| blue | `#2563EB` | `#5B9BFF` |
| red | `#D92D43` | `#FF4F5E` |
| redText | `#B81F33` | `#FF8A94` |
| selected (chosen option) | `#FCE9F2` | `#1A1424` |
| scrim (behind modals) | `#8C1B2233` | `#C705070E` |

The light theme also adds a soft shadow under floating cards. Over a light map, see-through white alone doesn't separate them enough.

Light teal, orange and yellow were first drafted as `#0E9F92`, `#D9730D` and `#F2B200`. The contrast checks below failed them on land and as small text, so they were deepened.

## Checks that make "readable" testable

These WCAG contrast checks run as unit tests on the light palette:

| What | Minimum |
|---|---|
| text on panel | 7:1 |
| muted on panel | 4.5:1 |
| text on translucent card over land | 7:1 |
| each accent used as an icon or ring on panel or land | 3:1 |
| each accent used as small text (teal, orange, yellow, redText) on panel and chip | 4.5:1 |
| onAccent on pink and orange (button and turn tiles) | 3:1 |
| route core on land and on white road | 3:1 |
| road labels on land | 4.5:1 |

The map style files are also checked: both styles must define the sources, layers and image names the app's code uses.

## Approaches considered

1. **Swap colours in the dark style as it loads.** One style file to maintain. Rejected by the user: it can't change layer structure (casings, no glow), and it yields a recoloured night map.
2. **Two handwritten style files and named palette roles (chosen).** More to maintain, but each theme is designed for its own conditions.

## Left to the builder

- How the sunrise/sunset calculation is done. The standard solar-position formula is fine, accurate to a few minutes for the UK.
- How often Auto is re-checked (every minute is enough).
- The exact shadow values.
