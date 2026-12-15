package com.homeapp.features.services.map

import com.homeapp.core.map.*
import kotlin.test.*

class MapProvidersTest {
    @Test fun basemapChoiceComesFromDeploymentConfiguration() {
        assertFailsWith<IllegalArgumentException> { MapProviderConfig(provider=BasemapProvider.MAPBOX) }
        val previous=MapProviders.config
        try {
            MapProviders.configure(MapProviderConfig(mapboxToken="pk.test",provider=BasemapProvider.MAPBOX))
            assertEquals(BasemapProvider.MAPBOX,MapProviders.selected)
            assertTrue(MapProviders.config.tileTemplate(MapProviders.selected).startsWith("https://api.mapbox.com/"))
            MapProviders.configure(MapProviderConfig())
            assertEquals(BasemapProvider.OPENSTREETMAP,MapProviders.selected)
        } finally { MapProviders.configure(previous) }
    }

    @Test fun mapboxRequiresPublicTokenAndUsesSame256Projection() {
        assertFailsWith<IllegalArgumentException> { MapProviderConfig(mapboxToken="sk.secret") }
        assertFailsWith<IllegalArgumentException> { MapProviderConfig().tileTemplate(BasemapProvider.MAPBOX) }
        assertTrue(MapProviderConfig(mapboxToken="pk.test").tileTemplate(BasemapProvider.MAPBOX).contains("/tiles/256/{z}/{x}/{y}"))
    }
    @Test fun routingConvertsGeoJsonLongitudeLatitudeAndMeters() {
        val route=parseRoadRoute("""{"code":"Ok","routes":[{"distance":2500,"duration":300,"geometry":{"coordinates":[[32.58,0.34],[32.59,0.35]]}}]}""")
        assertEquals(GeoPoint(0.34,32.58),route.points.first())
        assertEquals(2.5,route.distanceKm)
        assertEquals(300.0,route.durationSeconds)
    }
    @Test fun failedOrInvalidRoutesNeverProduceEstimatedDirections() {
        assertFailsWith<IllegalArgumentException> { parseRoadRoute("""{"code":"NoRoute"}""") }
        assertFailsWith<IllegalArgumentException> { parseRoadRoute("""{"code":"Ok","routes":[{"distance":1,"duration":2,"geometry":{"coordinates":[[32,95],[32,0]]}}]}""") }
    }
}
