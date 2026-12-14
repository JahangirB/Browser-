# Waypoint: UK navigation app with a game-minimap look

Date: 2026-12-14. Catalogue reviewed: https://claude.ai/artifact/Cmg5fowtbHwFqA5VvV2Wt4

## Intent

A real turn-by-turn navigation app for Android phones and Android Auto, for driving in the UK.
The map is drawn from open data (OpenStreetMap) and restyled to look like a game HUD minimap:
dark radar map, neon pink route, round "blips" for places and reports, thin bars for speed and
trip progress. Drivers see live incidents (crashes, police, hazards, closures, roadworks, cameras)
like in Waze. The user installs it by pressing a Download APK button.

## Goals

- Real navigation in the UK: search an address or place, pick a route, drive it with voice and
  on-screen turn instructions, automatic re-route when off route.
- Map style matches the catalogue: original art, no game logos, fonts or icons.
- Live incidents on the map and as alerts ahead on the route.
- Users can report police, crashes, hazards, cameras, closures, traffic, and vote "still there /
  gone".
- Works on the car screen through Android Auto.
- A Download APK button that always gives the latest build.

## Non-goals (v1)

- Waze data. Waze offers no feed to third-party apps; scraping its live map breaks its terms.
  The route screen has an "Open in Waze" hand-off instead.
- Speed limit sign and over-speed warning: the free routing service has no speed-limit data.
  The app shows current speed only. Planned for v2 (TomTom or OpenStreetMap maxspeed).
- Offline maps, walking/cycling/transit, iPhone, Google Play listing, ETA sharing links
  (needs a web service).

## Anti-goals

- Copying any game's art, logo, font or name.
- Any data source used against its terms.
- Crashing or blocking when an optional service (TomTom key, reports backend) is missing.

## Units and region

UK: distances in miles and yards, speed in mph, drive on the left. Search is biased to the UK.

## Data sources

| What | Source | Key needed |
|---|---|---|
| Map tiles (vector) | OpenFreeMap, OpenMapTiles schema, own style JSON | No |
| Search / addresses | Photon (komoot), OSM-based, biased to the user's position, UK only | No |
| Routing with turn steps | OSRM car profile on routing.openstreetmap.de (FOSSGIS), up to 3 alternatives | No |
| London disruptions | TfL Unified API, Road/all/Disruption | No (optional app key) |
| UK-wide incidents and jams | TomTom Incident Details API v5 | Yes, user enters in Settings |
| Speed cameras | OpenStreetMap `highway=speed_camera` via Overpass, along the route | No |
| Police, hazards, other user reports | Own backend on Supabase (free tier) | Project URL + public anon key, set at build time |

Every base URL lives in one config object so a service can be swapped for a self-hosted one when
usage grows. Public servers have fair-use limits; fine for a few users, not for a public launch.

If no Supabase project is configured, reports are kept on the device and the report screen says
so. If no TomTom key, TomTom incidents are skipped.

## Approaches considered

1. **Native Android (Kotlin, Compose, MapLibre, Car App Library)**. Picked. MapLibre renders
   OpenStreetMap vector tiles with a fully custom style, and the Car App Library is the only way
   to appear in Android Auto as a navigation app.
2. Cross-platform (Flutter or React Native). Android Auto support needs native code anyway and
   map plugins lag behind MapLibre Native. Rejected.
3. Web app wrapped in an APK. Cannot run in Android Auto, poor background location. Rejected.

## Design

### Modules

- `navigation-app/core`: plain Kotlin (JVM) library, no Android. Models, JSON parsing for every
  service, polyline decoding, geometry, route progress tracking, off-route detection, instruction
  text in UK English, incident merging and "ahead on route" filtering, report expiry. Unit tested.
- `navigation-app/app`: the Android app. Map, screens, location, voice, network clients, Android
  Auto session.

### Screens (phone), as in the catalogue

1. Map / driving, full-screen map (default). Turn card on top, incident alert card, buttons
   (mute, recenter, report), bottom HUD with speed (mph), arrival time, time and distance left,
   two bars (trip progress, and speed vs 70 mph as a stand-in until speed limits exist), End.
2. Corner-minimap layout: same data, rounded-square map bottom-left. Chosen in Settings.
3. Report wheel: 8 types, tap to send, Cancel.
4. Where to?: search box, Home / Work shortcuts, results with distance, recent destinations.
5. Route choice: up to 3 routes with time, distance, main road and incident counts; Drive,
   Open in Waze.
6. Settings: layout, voice on/off, TomTom key, Home and Work.

### Navigation logic

- Location from the fused location provider, 1 s updates while navigating, in a foreground
  service so it keeps running with the screen off or in Android Auto.
- Snap position to the route polyline; off route when more than 40 m away for 3 fixes in a row
  → re-route from the current position, at most once every 10 s.
- Step advances when the snapped position passes the maneuver point.
- Voice prompts at about 1 mile, 1/4 mile, and just before the turn (distances shortened at
  low speed).
- Arrival when within 30 m of the destination.

### Incidents and reports

- Fetched for the route's bounding box when a route starts and every 2 minutes while driving.
- Merged list shown as blips. An alert card shows the nearest one within 1 mile ahead and within
  50 m of the route; spoken once.
- User report: type, position, heading, time. Shown for 30 min (police) / 60 min (other); each
  "still there" vote resets the timer; three "gone" votes remove it.

### Android Auto

- `CarAppService`, navigation category. `NavigationTemplate` with maneuver, travel estimate,
  action strip (Report, Mute, End) and map action strip (zoom, recenter).
- The map surface is drawn by MapLibre in a `Presentation` on a `VirtualDisplay` backed by the
  car's surface, so the car shows the same neon map.
- Sideloaded apps need "Unknown sources" in Android Auto developer settings; documented on the
  download page/README.

### Build and download

- Gradle project in `navigation-app/`, min Android 8.0 (API 26), target API 35.
- GitHub Actions on every push touching `navigation-app/`: run core tests, build release APK,
  publish a GitHub release `waypoint-v0.1.<run>` with `waypoint.apk`.
- Signing: a keystore from repository secrets when present, else a fixed debug keystore
  committed in the repo so updates install over each other.
- Download button in the repository README and `navigation-app/README.md` linking to
  `https://github.com/JahangirB/Browser-/releases/latest/download/waypoint.apk`.

## Decided by the user

- UK first. Real app, open map data, map restyled like a game minimap. Android Auto. Download
  button.

## Calls made by the builder (Claude), open to change

- Name "Waypoint", fonts Barlow Condensed and Inter, colours from the catalogue.
- Full-map layout default, corner minimap as a setting.
- Supabase for reports, TomTom key optional.
- Speed limits deferred to v2.
