package com.waypoint.core.search

import com.waypoint.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotonParserTest {
    private val places = parsePhoton(javaClass.getResource("/photon_search.json")!!.readText())

    @Test fun skipsItemsWithoutGeometryOrName() = assertEquals(4, places.size)
    @Test fun namedPoiShowsAddress() {
        assertEquals("Sherlock Holmes Museum", places[0].name)
        assertEquals("221B Baker Street, London, NW1 6XE", places[0].detail)
        assertEquals(LatLng(51.5237, -0.1585), places[0].pos)
    }
    @Test fun streetShowsCityAndPostcode() = assertEquals("London, NW1", places[1].detail)
    @Test fun houseWithoutNameUsesAddressAsName() {
        assertEquals("12 Park Street", places[2].name)
        assertEquals("Bristol, BS1 5HX", places[2].detail)
    }
    @Test fun cityWithoutStreetUsesState() = assertEquals("England", places[3].detail)
}
