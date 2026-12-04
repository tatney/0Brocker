package com.homeapp.features.services.map

import androidx.compose.ui.geometry.Offset
import com.homeapp.data.model.ServiceCategory
import kotlin.test.*

class DiscoveryClustersTest {
    private fun pin(id: Long, x: Double) = DiscoveryPin(id, GeoPoint(0.0, x), "Provider $id", serviceCategory = ServiceCategory.PLUMBING)
    private val project: (GeoPoint) -> Offset = { Offset(it.lng.toFloat(), it.lat.toFloat()) }

    @Test fun closeProvidersGroupAndDistantProvidersStaySeparate() {
        val result = discoveryClusters(listOf(pin(1, 0.0), pin(2, 20.0), pin(3, 100.0)), project, 52f, null)
        assertEquals(listOf(listOf(1L, 2L), listOf(3L)), result.map { it.pins.map { p -> p.id } })
        assertEquals(Offset(10f, 0f), result.first().anchor)
    }

    @Test fun selectedProviderStaysIndividuallySelectableAndDrawsLast() {
        val result = discoveryClusters(listOf(pin(1, 0.0), pin(2, 0.0), pin(3, 0.0)), project, 52f, 1)
        assertEquals(listOf(2L, 3L), result.first().pins.map { it.id })
        assertEquals(1L, result.last().pins.single().id)
    }

    @Test fun zoomSeparatesProvidersWithoutLosingAnyOrChangingCoordinates() {
        val pins = listOf(pin(1, 0.0), pin(2, 20.0))
        val zoomed = discoveryClusters(pins, { project(it) * 4f }, 52f, null)
        assertEquals(2, zoomed.size)
        assertEquals(pins, zoomed.flatMap { it.pins })
        assertEquals(discoveryClusters(pins, project, 52f, null), discoveryClusters(pins.reversed(), project, 52f, null))
    }

    @Test fun propertyPinsRemainIndependentAndEmptyResultsStayEmpty() {
        val pins = listOf(pin(1, 0.0).copy(serviceCategory = null), pin(2, 0.0))
        assertEquals(2, discoveryClusters(pins, project, 52f, null).size)
        assertTrue(discoveryClusters(emptyList(), project, 52f, null).isEmpty())
    }
}
