# Waypoint Navigation App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A sideloadable Android navigation app for the UK with a game-minimap map style, live incidents, user reports, Android Auto, and a Download APK button.

**Architecture:** Gradle project in `navigation-app/` with two modules. `core` is plain Kotlin (JVM): models, service JSON parsing, geometry, route tracking, alert logic; fully unit tested. `app` is the Android app: MapLibre map with an own style JSON, Compose screens, location foreground service, TTS, HTTP clients, Car App Library session.

**Tech Stack:** Kotlin 2.3.21, AGP 8.13.2, Gradle 8.14.3, compileSdk 36 / minSdk 26, Jetpack Compose (BOM 2026.12.00), MapLibre Android 13.8.0, androidx.car.app 1.7.0, play-services-location 21.4.0, OkHttp 4.12.0, kotlinx-serialization-json 1.13.0, kotlinx-coroutines 1.11.0, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-14-waypoint-navigation-design.md`

## Global Constraints

- UK units: distances in miles and yards (`< 0.1 mi` → yards rounded to 10; else miles to 1 decimal below 10, whole miles above), speed in mph.
- Search restricted to the UK (Photon `bbox=-8.75,49.8,1.85,60.95`), biased to current position.
- Routing: `https://routing.openstreetmap.de/routed-car/route/v1/driving/{lon,lat;lon,lat}?overview=full&steps=true&geometries=polyline6&alternatives=3`.
- Tiles: OpenFreeMap vector source `https://tiles.openfreemap.org/planet`, glyphs `https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf`.
- Colours: night `#0A0E1A`, road `#2E3954`, minor road `#1C2438`, route `#FF4FA3`, coast/water `#0C2633`, teal `#34E5D2`, alert `#FFB347`, police blue `#5B9BFF`, red `#FF4F5E`, text `#EEF1F7`.
- No game logos, fonts or names. App name "Waypoint", package `com.waypoint.nav`.
- Optional services (TomTom key, Supabase) missing → feature silently skipped, never a crash.
- Off-route: > 40 m from route for 3 consecutive fixes; re-route at most every 10 s. Arrival: within 30 m.
- Alerts: incident within 1 mile ahead along the route and within 50 m of it. Report lifetime 30 min police / 60 min others, "still there" resets, 3 "gone" removes.
- Download URL: `https://github.com/JahangirB/Browser-/releases/latest/download/waypoint.apk`.

## Review Focus

- GPS jitter at standstill (traffic lights) must not trigger re-routes or step skips → tracker test with noisy fixes within 15 m.
- A route whose first step is "depart" and last is "arrive" with zero distance → instruction list never shows an empty/"0 yards" banner.
- Service responses with missing optional fields (Photon result without street/city, TfL disruption without `point`) → parsed, skipped, never thrown.
- Network failure or HTTP error while driving → navigation continues on the current route; incidents keep last known list.
- Location permission denied → map still opens (centred on London) with a message, no crash.

---

### Task 1: Project scaffold

**Files:** `navigation-app/{settings.gradle.kts,build.gradle.kts,gradle.properties,gradle/libs.versions.toml,gradlew*}`, `core/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/waypoint/nav/MainActivity.kt`

- [ ] Version catalog with the versions above; `core` uses `kotlin("jvm")` + serialization plugin; `app` uses AGP + kotlin-android + compose plugin, depends on `:core`.
- [ ] `./gradlew :core:test :app:assembleDebug` → BUILD SUCCESSFUL.
- [ ] Commit.

### Task 2: Geometry (core)

**Files:** `core/src/main/kotlin/com/waypoint/core/geo/{LatLng.kt,Polyline.kt,Geo.kt}`, test `core/src/test/kotlin/com/waypoint/core/geo/GeoTest.kt`

**Produces:**
- `data class LatLng(val lat: Double, val lon: Double)`
- `fun decodePolyline(encoded: String, precision: Int = 6): List<LatLng>`
- `fun distanceMeters(a: LatLng, b: LatLng): Double` (haversine, R = 6 371 008.8)
- `fun bearingDegrees(a: LatLng, b: LatLng): Double`
- `data class Projection(val point: LatLng, val distanceFromLine: Double, val alongMeters: Double, val segmentIndex: Int)`; `fun projectOnto(line: List<LatLng>, p: LatLng): Projection`
- `fun cumulativeDistances(line: List<LatLng>): DoubleArray`
- `data class BBox(...)`, `fun bboxOf(line, paddingMeters)`

- [ ] Tests: polyline6 sample `"_izlhA~rlgdF_{geC~ywl@_kwzCn`{nI"` decodes to (38.5,-120.2),(40.7,-120.95),(43.252,-126.453); London–Paris distance ≈ 343.5 km ±1; projection of a point 20 m off a straight segment gives distanceFromLine ≈ 20 and correct along.
- [ ] Implement, pass, commit.

### Task 3: Routes and instructions (core)

**Files:** `core/.../route/{Route.kt,OsrmParser.kt,Instructions.kt}`, `core/.../units/UkUnits.kt`, tests with fixture `core/src/test/resources/osrm_route.json` (captured real response).

**Produces:**
- `enum class ManeuverKind { DEPART, TURN, NEW_NAME, MERGE, ON_RAMP, OFF_RAMP, FORK, END_OF_ROAD, CONTINUE, ROUNDABOUT, ARRIVE, OTHER }`
- `data class Step(val kind: ManeuverKind, val modifier: String?, val roadName: String, val ref: String?, val exit: Int?, val location: LatLng, val distanceMeters: Double, val durationSeconds: Double, val geometry: List<LatLng>)`
- `data class Route(val geometry: List<LatLng>, val steps: List<Step>, val distanceMeters: Double, val durationSeconds: Double, val summary: String)`
- `fun parseOsrm(json: String): List<Route>` (throws `RouteError(message)` on code != "Ok")
- `fun instructionText(step: Step): String` e.g. "Turn right onto Ocean Drive", "At the roundabout, take the 3rd exit onto A4", "Arrive at your destination"
- `object UkUnits { fun distance(m: Double): String; fun mph(mps: Double): Int }`

- [ ] Tests: fixture parses to ≥1 route, step count matches, roundabout step text includes "3rd exit"; `distance(50.0)` = "50 yd" (rounded to 10), `distance(1609.344*2.34)` = "2.3 mi", `distance(1609.344*12.6)` = "13 mi"; `mph(13.4112)` = 30.
- [ ] Implement, pass, commit.

### Task 4: Route tracker (core)

**Files:** `core/.../nav/RouteTracker.kt`, test `RouteTrackerTest.kt`

**Produces:**
- `data class Fix(val pos: LatLng, val speedMps: Double, val timeMillis: Long, val accuracy: Double)`
- `sealed interface NavEvent { Progress(...); OffRoute; Arrived; Speak(text: String) }`
- `data class NavState(val stepIndex: Int, val distanceToManeuver: Double, val distanceRemaining: Double, val durationRemaining: Double, val snapped: LatLng, val progressFraction: Double)`
- `class RouteTracker(route: Route) { fun update(fix: Fix): List<NavEvent>; val state: NavState }`
- Voice thresholds: announce at ≤ 1609 m ("In 1 mile, …"), ≤ 402 m ("In a quarter of a mile, …"), ≤ max(60, speed×6) m (instruction only); each once per step; skip a threshold if the step is shorter than it.

- [ ] Tests: driving along fixture geometry advances steps monotonically and ends with Arrived; 3 fixes 60 m off → exactly one OffRoute; 2 fixes off then back on → none; noisy fixes within 15 m at standstill → no OffRoute and stepIndex unchanged; each Speak emitted once.
- [ ] Implement, pass, commit.

### Task 5: Search, incidents, reports (core)

**Files:** `core/.../search/PhotonParser.kt`, `core/.../incidents/{Incident.kt,TflParser.kt,TomTomParser.kt,OverpassParser.kt,AlertFilter.kt}`, `core/.../reports/{Report.kt,ReportRules.kt}`; tests + fixtures (`tfl_disruptions.json` real capture, Photon/TomTom/Overpass hand-written to documented shape).

**Produces:**
- `data class Place(val name: String, val detail: String, val pos: LatLng)`; `fun parsePhoton(json: String): List<Place>`
- `enum class IncidentType { POLICE, CRASH, HAZARD, CAMERA, CLOSURE, TRAFFIC, ROADWORKS, FUEL, MAP_ISSUE }`
- `data class Incident(val id: String, val type: IncidentType, val pos: LatLng, val title: String, val detail: String, val source: String, val reportedAtMillis: Long?)`
- `fun parseTfl(json: String): List<Incident>`; `fun parseTomTom(json: String): List<Incident>` (iconCategory 1→CRASH, 6→TRAFFIC, 7/8→CLOSURE, 9→ROADWORKS, else HAZARD); `fun parseOverpassCameras(json: String): List<Incident>`
- `data class Alert(val incident: Incident, val distanceAhead: Double)`; `fun nextAlert(route: List<LatLng>, cum: DoubleArray, alongNow: Double, incidents: List<Incident>): Alert?`
- `data class Report(val id: String, val type: IncidentType, val pos: LatLng, val createdAt: Long, val confirmedAt: Long, val goneVotes: Int)`; `object ReportRules { fun isActive(r: Report, now: Long): Boolean; fun toIncident(r: Report): Incident }`

- [ ] Tests: each parser on its fixture; TfL item without point skipped; Photon item without street → detail from city/postcode; nextAlert ignores incidents behind, > 1 mile ahead, or > 50 m off route; police report inactive after 31 min, active after a confirm at 25 min; 3 gone votes inactive.
- [ ] Implement, pass, commit.

### Task 6: Map style and map view (app)

**Files:** `app/src/main/assets/waypoint-style.json`, `app/.../map/{MapController.kt,WaypointMap.kt}`, fonts `res/font/barlow_condensed_*.ttf`, `inter_*.ttf` (OFL, from Google Fonts GitHub)

**Produces:** `@Composable fun WaypointMap(controller: MapController, modifier)`; `class MapController { fun showRoutes(routes: List<Route>, selected: Int); fun showIncidents(list: List<Incident>); fun follow(pos: LatLng, bearing: Double, navigating: Boolean); fun showDestination(pos: LatLng?) }`

- [ ] Style: OpenMapTiles layers water, landcover park, transportation (motorway/trunk/primary as road colour, minor as minor colour), building fill at 8 % alpha, place and road labels in Noto Sans (OpenFreeMap glyphs) light grey. Route as two line layers (glow 22 px at 28 % + core 8 px). Incidents as circle layers coloured by type with white outline; puck as symbol drawn from a bitmap arrow.
- [ ] `assembleDebug` passes; commit.

### Task 7: Network clients and settings (app)

**Files:** `app/.../data/{Http.kt,RoutingClient.kt,SearchClient.kt,IncidentClient.kt,ReportClient.kt,Settings.kt,Config.kt}`

**Produces:** suspend functions `route(from, to): List<Route>`, `search(q, near): List<Place>`, `incidents(bbox): List<Incident>` (TfL + TomTom if key + Overpass cameras, each failure-isolated), `ReportClient { suspend fun nearby(bbox): List<Report>; suspend fun send(type, pos); suspend fun vote(id, stillThere) }` with Supabase REST when `BuildConfig.SUPABASE_URL` non-empty else in-memory; `Settings` (SharedPreferences): layout, voice, tomtomKey, home, work, recents.

- [ ] Compile; commit.

### Task 8: Phone screens and navigation (app)

**Files:** `app/.../ui/{theme/*,DriveScreen.kt,CompactDriveScreen.kt,SearchScreen.kt,RouteChoiceScreen.kt,ReportWheel.kt,SettingsScreen.kt}`, `app/.../nav/{NavigationService.kt,NavigationSession.kt,Voice.kt,LocationSource.kt}`, `MainActivity.kt`

- [ ] `NavigationSession` (singleton, StateFlow<UiNav>) owns RouteTracker, routes, incidents refresh every 120 s, alert computation, reroute; shared by phone UI and Android Auto.
- [ ] Foreground service type `location` runs while navigating; TTS speaks `NavEvent.Speak` and new alerts.
- [ ] Screens match catalogue boards 1–5; Open in Waze = `https://waze.com/ul?ll=lat,lon&navigate=yes`.
- [ ] `assembleDebug` passes; commit.

### Task 9: Android Auto (app)

**Files:** `app/.../car/{WaypointCarService.kt,WaypointSession.kt,NavScreen.kt,CarMapRenderer.kt}`, `res/xml/automotive_app_desc.xml`, manifest entries.

- [ ] NavigationTemplate with RoutingInfo from NavigationSession, action strip Report/Mute/End, map action strip zoom/recenter; when not navigating, a PlaceListNavigationTemplate of Home/Work/recents to start a route.
- [ ] CarMapRenderer: VirtualDisplay on the car surface + Presentation hosting a MapView with the same style.
- [ ] `assembleRelease` passes; commit.

### Task 10: Release pipeline and download button

**Files:** `.github/workflows/waypoint-apk.yml`, `navigation-app/app/waypoint-debug.keystore`, `navigation-app/README.md`, root `README.md` (button at top), `navigation-app/supabase/reports.sql`

- [ ] Workflow: on push with `navigation-app/**` or the workflow file changed, and manual dispatch: JDK 21, `:core:test :app:assembleRelease`, rename to `waypoint.apk`, create release `waypoint-v0.1.${run_number}` (not prerelease, marked latest) with the APK.
- [ ] Signing from secrets `WAYPOINT_KEYSTORE_BASE64`, `WAYPOINT_KEYSTORE_PASSWORD`, `WAYPOINT_KEY_ALIAS`, `WAYPOINT_KEY_PASSWORD` when set, else the committed keystore.
- [ ] Push, watch the run, confirm the download URL serves the APK.
