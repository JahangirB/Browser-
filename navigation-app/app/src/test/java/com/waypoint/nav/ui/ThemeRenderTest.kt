package com.waypoint.nav.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.waypoint.core.geo.LatLng
import com.waypoint.core.incidents.Alert
import com.waypoint.core.incidents.Incident
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.nav.NavState
import com.waypoint.core.route.parseOsrm
import com.waypoint.core.search.Place
import com.waypoint.core.theme.LightMap
import com.waypoint.core.theme.Palettes
import com.waypoint.nav.nav.Mode
import com.waypoint.nav.nav.NavigationSession
import com.waypoint.nav.nav.UiState
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws real screens in both themes (Robolectric native graphics), saves them to
 * app/build/theme-renders for review, and checks each theme actually reads as light or dark.
 * The map itself is native code, so drive screens sit on the theme's land colour instead.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class ThemeRenderTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val route = parseOsrm(javaClass.getResource("/osrm_route.json")!!.readText()).first()
    private val dest = Place("British Museum", "Great Russell Street, London", LatLng(51.5194, -0.1270))
    private val drive = UiState(
        position = route.geometry[8], speedMps = 11.0, mode = Mode.DRIVE, destination = dest, routes = listOf(route),
        nav = NavState(2, 180.0, 2100.0, 380.0, route.geometry[8], 600.0, 0.25),
        alert = Alert(Incident("t1", IncidentType.POLICE, LatLng(51.5115, -0.118), "Police reported", "", "Waypoint drivers", 0L), 320.0),
    )

    @Before fun session() = NavigationSession.init(RuntimeEnvironment.getApplication())

    private fun render(name: String, dark: Boolean, content: @Composable () -> Unit): Double {
        compose.setContent { WaypointTheme(dark) { content() } }
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val dir = File("build/theme-renders").apply { mkdirs() }
        File(dir, "$name-${if (dark) "dark" else "light"}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return meanLuminance(bmp)
    }

    private fun meanLuminance(b: Bitmap): Double {
        var sum = 0.0
        var n = 0
        for (y in 0 until b.height step 4) for (x in 0 until b.width step 4) {
            val c = b.getPixel(x, y)
            sum += (0.2126 * ((c shr 16) and 0xFF) + 0.7152 * ((c shr 8) and 0xFF) + 0.0722 * (c and 0xFF)) / 255
            n++
        }
        return sum / n
    }

    private fun land(dark: Boolean) = Color(if (dark) Palettes.DARK.surface else LightMap.LAND)

    @Composable private fun DriveScene(dark: Boolean) =
        Box(Modifier.fillMaxSize().background(land(dark))) { DriveHud(drive, {}, {}) }

    @Composable private fun RouteScene(dark: Boolean) =
        Box(Modifier.fillMaxSize().background(land(dark))) {
            RouteChoice(drive.copy(mode = Mode.CHOOSE, routes = listOf(route, route.copy(summary = "Fleet Street")), nav = null, alert = null))
        }

    @Test fun settingsLight() = assertTrue(render("settings", false) { SettingsScreen({}, {}) } > 0.75)
    @Test fun settingsDark() = assertTrue(render("settings", true) { SettingsScreen({}, {}) } < 0.2)
    @Test fun searchLight() = assertTrue(render("search", false) { SearchScreen(drive, SearchTarget.DESTINATION, {}, {}) } > 0.75)
    @Test fun searchDark() = assertTrue(render("search", true) { SearchScreen(drive, SearchTarget.DESTINATION, {}, {}) } < 0.2)
    @Test fun driveLight() = assertTrue(render("drive", false) { DriveScene(false) } > 0.7)
    @Test fun driveDark() = assertTrue(render("drive", true) { DriveScene(true) } < 0.25)
    @Test fun routeChoiceLight() = assertTrue(render("route", false) { RouteScene(false) } > 0.7)
    @Test fun routeChoiceDark() = assertTrue(render("route", true) { RouteScene(true) } < 0.25)
}
