package com.waypoint.core.api

import com.waypoint.core.geo.BBox
import com.waypoint.core.geo.LatLng
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class EndpointsTest {
    private val saved = Locale.getDefault()
    @Before fun germanLocale() = Locale.setDefault(Locale.GERMANY)
    @After fun restore() = Locale.setDefault(saved)

    private val box = BBox(south = 51.4, west = -0.2, north = 51.6, east = 0.1)

    @Test fun osrmUsesLonLatAndDots() = assertEquals(
        "https://r.example/route/v1/driving/-0.1276,51.5072;-0.1,51.52?overview=full&steps=true&geometries=polyline6&alternatives=3",
        Endpoints.osrmRoute("https://r.example", LatLng(51.5072, -0.1276), LatLng(51.52, -0.1)),
    )

    @Test fun photonEncodesQueryAndBiases() {
        val url = Endpoints.photon("https://p.example", "221b baker st & co", LatLng(51.5, -0.12))
        assertEquals(
            "https://p.example/api/?q=221b+baker+st+%26+co&limit=8&lang=en&bbox=-8.75,49.8,1.85,60.95&lat=51.5&lon=-0.12",
            url,
        )
    }

    @Test fun photonWithoutPosition() = assertTrue(!Endpoints.photon("https://p.example", "x", null).contains("lat="))

    @Test fun tomTomBboxIsWestSouthEastNorth() {
        val url = Endpoints.tomTom("KEY", box)
        assertTrue(url.startsWith("https://api.tomtom.com/traffic/services/5/incidentDetails?key=KEY&bbox=-0.2,51.4,0.1,51.6&fields="))
        assertTrue(url.endsWith("&language=en-GB&timeValidityFilter=present"))
    }

    @Test fun overpassBboxIsSouthWestNorthEast() = assertEquals(
        "[out:json][timeout:15];node[highway=speed_camera](51.4,-0.2,51.6,0.1);out;",
        Endpoints.overpassCameras(box),
    )

    @Test fun supabaseNearbyFilters() = assertEquals(
        "https://s.example/rest/v1/reports?select=*&lat=gte.51.4&lat=lte.51.6&lon=gte.-0.2&lon=lte.0.1&created_at=gte.2026-12-14T14:00:00Z&order=created_at.desc&limit=200",
        Endpoints.supabaseNearby("https://s.example", box, "2026-12-14T14:00:00Z"),
    )

    @Test fun wazeLink() = assertEquals("https://waze.com/ul?ll=51.5,-0.12&navigate=yes", Endpoints.waze(LatLng(51.5, -0.12)))
}
