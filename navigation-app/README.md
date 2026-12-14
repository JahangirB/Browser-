# Waypoint: UK navigation with a game-minimap look

[![Download APK](https://img.shields.io/badge/Download-waypoint.apk-FF4FA3?style=for-the-badge&logo=android&logoColor=white&labelColor=0A0E1A)](https://github.com/JahangirB/Browser-/releases/latest/download/waypoint.apk)

Waypoint is a turn-by-turn navigation app for Android, focused on the UK. The map is real OpenStreetMap data, drawn in a neon night style or a bright day style. It has live incidents, driver reports like Waze, spoken directions and Android Auto.

The button above always downloads the newest build. A new build is published automatically each time the app's code changes.

## Install on your phone

1. Open the link above on your Android phone (Android 8 or newer) and download `waypoint.apk`.
2. Open the downloaded file. Android asks you to allow installs from your browser or file manager: allow it, then tap **Install**.
3. Open Waypoint and allow location access. Allow notifications too, so you can see that navigation is running while the screen is off.

Updating works the same way: download the new APK and install it over the old one.

## Use it in Android Auto

Android Auto only shows apps from the Play Store unless you turn on unknown sources. You only need to do this once:

1. On the phone, open **Settings → Apps → Android Auto → Additional settings in the app** (or open the Android Auto app).
2. Scroll to the bottom and tap **Version** about 10 times, until it asks to turn on developer settings. Accept.
3. Open the three-dot menu → **Developer settings** and tick **Unknown sources**.
4. Plug the phone into the car (or connect wirelessly). Waypoint appears in the car's app launcher.

On the car screen you get Home, Work and recent places, search (typing is blocked while the car moves), route choice, turn-by-turn directions with the map, a Report button, Mute, zoom and re-centre.

## What it does

- **Search** for UK places, postcodes and addresses (Photon, built on OpenStreetMap).
- **Routes**: up to 3 driving routes with time and distance. Tap one, then **Drive**.
- **Turn-by-turn** directions in yards and miles, spoken in a British English voice. If you leave the route it plans a new one.
- **Live incidents**:
  - TfL road disruptions in London: collisions, closures and serious delays.
  - Speed cameras from OpenStreetMap.
  - TomTom traffic incidents across the UK, if you add a free TomTom key (see below).
- **Driver reports**: tap the report button to mark police, a crash, a hazard, traffic, a camera, a closure, roadworks, fuel prices or a map problem. Other drivers see your report and can confirm it ("Still there") or clear it ("Gone").
- **Open in Waze**: hand any destination over to Waze with one tap.
- **Driving layouts**: full-screen map (the default) or a small corner minimap. Change it in Settings.

### About Waze data

Waze doesn't offer a public feed of its police, crash and hazard reports. Its partner programme (Waze for Cities) is only for road authorities, and copying data out of the Waze app breaks its terms. Waypoint uses open feeds instead, plus its own driver reports, and has the **Open in Waze** button for when you want Waze itself.

## Appearance

Waypoint has two looks, each designed for its own conditions rather than one being an inverted copy of the other:

- **Dark**: the neon night map, made for driving after dark.
- **Light**: a bright day map with deeper colours and darker labels, made to stay readable in sunlight and glare. Floating cards get a soft shadow so they stand off the map.

Choose in **Settings → Appearance**:

- **Auto** (the default): light from sunrise to sunset where you are, dark the rest of the time. It works out sunrise and sunset from your location, so it changes at the right time anywhere in the UK, from Cornwall to Shetland. It remembers roughly where you were last (to about 10 km, on the phone only), so it's right from the moment the app opens. The very first time, before it has your location, it follows your phone's dark-theme setting.
- **Light** or **Dark**: always that look.

Switching never interrupts a drive: the route, reports and your position stay on the map.

In the car, Android Auto uses the car's own day and night setting (usually tied to the headlights), whatever the phone is set to.

## Optional services

The app works without these. Without them, the related feature just doesn't appear.

### TomTom traffic incidents (UK-wide)

1. Create a free account at developer.tomtom.com and copy your API key.
2. In Waypoint, open **Settings → TomTom traffic key** and paste it.

To build the key into every APK instead, add it as the repository secret `WAYPOINT_TOMTOM_KEY`.

### Shared driver reports

Until this is set up, your reports are kept on your own phone. To share them between drivers, use a free Supabase project:

1. Create a project at supabase.com.
2. Open the SQL editor, paste [`supabase/reports.sql`](supabase/reports.sql) and run it. This creates the `reports` table, its access rules (anyone can read reports from the last 3 hours, new reports must be inside the UK) and the voting function.
3. In **Project settings → API**, copy the project URL and the `anon` public key.
4. Add them as repository secrets `WAYPOINT_SUPABASE_URL` and `WAYPOINT_SUPABASE_ANON_KEY`. The next build includes them.

## Signing

Builds are signed with the keystore committed at `app/waypoint-debug.keystore`. That's fine for personal use, but anyone could sign an update with it. For a build you share widely, create your own keystore and add these repository secrets:

- `WAYPOINT_KEYSTORE_BASE64`: run `base64 -w0 your.keystore` and paste the output.
- `WAYPOINT_KEYSTORE_PASSWORD`, `WAYPOINT_KEY_ALIAS`, `WAYPOINT_KEY_PASSWORD`.

Android won't install an update signed with a different key over the old app. After switching keys, uninstall the old app first.

## Build it yourself

You need JDK 17 or newer and the Android SDK (platform 36).

```bash
cd navigation-app
./gradlew :core:test :app:testDebugUnitTest :app:assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Project layout:

| Path | What it holds |
|---|---|
| `core/` | Plain Kotlin, unit tested: route parsing, UK units, voice prompts, route tracking and re-routing, incident feeds, report rules, map GeoJSON |
| `app/src/main/java/.../nav/` | Shared navigation session, GPS, voice, foreground service |
| `app/src/main/java/.../ui/` | Phone screens (Jetpack Compose) |
| `app/src/main/java/.../map/` | MapLibre map controller |
| `app/src/main/java/.../car/` | Android Auto screens and the car map |
| `app/src/main/assets/waypoint-style.json` | The neon map style |
| `supabase/reports.sql` | Database for shared reports |

## Data and credits

- Map data © OpenStreetMap contributors, available under the Open Database Licence.
- Map tiles: OpenFreeMap (OpenMapTiles schema).
- Search: Photon by komoot.
- Routing: OSRM, hosted by FOSSGIS (routing.openstreetmap.de).
- Powered by TfL Open Data. Contains OS data © Crown copyright and database rights.
- Traffic incidents (optional): TomTom.
- Map engine: MapLibre Native.
- Fonts: Barlow Condensed and Inter (SIL Open Font Licence).

The map style is an original design inspired by game minimaps. It contains no game assets, logos or fonts.

## Not in this version

- Speed limits for the road you're on (the free routing service doesn't provide them).
- Offline maps.
- Lane guidance.
- Accounts, friends and an iPhone version.
