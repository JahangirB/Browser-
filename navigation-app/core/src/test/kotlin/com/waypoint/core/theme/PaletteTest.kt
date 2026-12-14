package com.waypoint.core.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    private val light = Palettes.LIGHT
    private val white = 0xFFFFFFFFL

    private fun atLeast(min: Double, fg: Long, bg: Long, what: String) {
        val r = Contrast.ratio(fg, bg)
        assertTrue("$what: %.2f < $min".format(r), r >= min)
    }

    @Test fun whiteOnBlackIs21() = assertEquals(21.0, Contrast.ratio(white, 0xFF000000L), 0.01)

    @Test fun translucentIsCompositedOverItsBase() =
        assertEquals(0xFF808080L, Contrast.over(0x80FFFFFFL, 0xFF000000L))

    @Test fun darkPaletteIsTheExistingTheme() {
        val d = Palettes.DARK
        assertEquals(0xFF0A0E1AL, d.surface); assertEquals(0xFF141A2BL, d.panel); assertEquals(0xFF0F1422L, d.sheet)
        assertEquals(0xFF2E3954L, d.line); assertEquals(0xFF1C2438L, d.lineSoft); assertEquals(0xFF1C2438L, d.chip)
        assertEquals(0xFFEEF1F7L, d.text); assertEquals(0xFFC3CADBL, d.soft); assertEquals(0xFF9AA4BCL, d.muted)
        assertEquals(0xEB0A0E1AL, d.translucent); assertEquals(0xFF0A0E1AL, d.onAccent)
        assertEquals(0xFFFF4FA3L, d.pink); assertEquals(0xFF34E5D2L, d.teal); assertEquals(0xFFFFB347L, d.orange)
        assertEquals(0xFFFFD84DL, d.yellow); assertEquals(0xFF5B9BFFL, d.blue); assertEquals(0xFFFF4F5EL, d.red)
        assertEquals(0xFFFF8A94L, d.redText)
        assertEquals(0xFF1A1424L, d.selected); assertEquals(0xC705070EL, d.scrim)
    }

    @Test fun lightSheetsStandOffTheMap() =
        atLeast(1.12, light.sheet, LightMap.LAND, "bottom sheet vs land")

    @Test fun lightSelectedOptionsStayReadable() = atLeast(7.0, light.text, light.selected, "text on selected")

    @Test fun lightScrimDimsTheMapBehindModals() =
        atLeast(1.8, LightMap.LAND, Contrast.over(light.scrim, LightMap.LAND), "land vs dimmed land")

    @Test fun lightBodyTextIsHighContrast() {
        atLeast(7.0, light.text, light.panel, "text on panel")
        atLeast(7.0, light.soft, light.panel, "soft on panel")
        atLeast(4.5, light.muted, light.panel, "muted on panel")
        atLeast(4.5, light.muted, light.surface, "muted on surface")
    }

    @Test fun lightFloatingCardTextOverTheMap() =
        atLeast(7.0, light.text, Contrast.over(light.translucent, LightMap.LAND), "text on card over land")

    @Test fun lightAccentsAsIconsAndRings() {
        listOf("pink" to light.pink, "teal" to light.teal, "orange" to light.orange, "yellow" to light.yellow,
            "blue" to light.blue, "red" to light.red).forEach { (n, c) ->
            atLeast(3.0, c, light.panel, "$n on panel")
            atLeast(3.0, c, LightMap.LAND, "$n on land")
        }
    }

    @Test fun lightAccentsAsSmallText() {
        listOf("teal" to light.teal, "orange" to light.orange, "yellow" to light.yellow, "redText" to light.redText).forEach { (n, c) ->
            atLeast(4.5, c, light.panel, "$n on panel")
            atLeast(4.5, c, light.chip, "$n on chip")
        }
    }

    @Test fun lightOnAccentOnFilledTiles() {
        listOf("pink" to light.pink, "orange" to light.orange, "teal" to light.teal, "blue" to light.blue).forEach { (n, c) ->
            atLeast(3.0, light.onAccent, c, "onAccent on $n")
        }
    }

    @Test fun lightRouteStandsOutOnLandAndRoads() {
        atLeast(3.0, LightMap.ROUTE_CORE, LightMap.LAND, "route on land")
        atLeast(3.0, LightMap.ROUTE_CORE, LightMap.ROAD_FILL, "route on road")
    }

    @Test fun lightRoadLabelsReadOnLand() = atLeast(4.5, LightMap.ROAD_LABEL, LightMap.LAND, "road label on land")
}
