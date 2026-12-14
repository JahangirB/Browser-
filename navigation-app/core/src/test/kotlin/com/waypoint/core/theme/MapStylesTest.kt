package com.waypoint.core.theme

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the two hand-written map styles the app ships (app/src/main/assets). */
class MapStylesTest {
    private fun style(name: String): JsonObject =
        Json.parseToJsonElement(File("../app/src/main/assets/waypoint-style-$name.json").readText()).jsonObject

    private val light by lazy { style("light") }
    private val layers by lazy { light["layers"]!!.jsonArray.map { it.jsonObject } }
    private fun layer(id: String) = layers.first { it["id"]!!.jsonPrimitive.content == id }
    private fun paint(id: String, key: String) = layer(id)["paint"]!!.jsonObject[key]!!.jsonPrimitive.content.uppercase()
    private fun hex(argb: Long) = "#%06X".format(argb and 0xFFFFFF)

    @Test fun bothStylesKeepWhatTheAppUses() {
        listOf("dark", "light").forEach { n ->
            val s = style(n)
            val sources = s["sources"]!!.jsonObject.keys
            assertTrue("$n sources $sources", sources.containsAll(listOf("openmaptiles", "routes", "incidents", "destination", "car")))
            val text = s.toString()
            assertTrue("$n car-arrow", text.contains("\"car-arrow\""))
            assertTrue("$n glyphs", s["glyphs"]!!.jsonPrimitive.content.startsWith("https://tiles.openfreemap.org/fonts/"))
        }
    }

    @Test fun lightUsesTheDesignedKeyColours() {
        assertEquals(hex(LightMap.LAND), paint("background", "background-color"))
        assertEquals(hex(LightMap.ROUTE_CORE), paint("route-core", "line-color"))
        assertEquals(hex(LightMap.ROUTE_CASING), paint("route-casing", "line-color"))
        assertEquals(hex(LightMap.ROAD_FILL), paint("road-primary", "line-color"))
        assertEquals(hex(LightMap.ROAD_LABEL), paint("road-label", "text-color"))
    }

    @Test fun lightHasNoGlowLayers() =
        assertTrue(layers.none { (it["paint"] as? JsonObject)?.containsKey("line-blur") == true })

    @Test fun everyLightRoadClassHasACasingDrawnFirst() {
        val ids = layers.map { it["id"]!!.jsonPrimitive.content }
        listOf("road-minor", "road-secondary", "road-primary", "road-motorway").forEach { road ->
            val casing = ids.indexOf("$road-casing")
            assertTrue("$road-casing missing", casing >= 0)
            assertTrue("$road-casing must be under every road fill", casing < ids.indexOf("road-minor"))
        }
        assertTrue(ids.indexOf("route-casing") < ids.indexOf("route-core"))
    }
}
