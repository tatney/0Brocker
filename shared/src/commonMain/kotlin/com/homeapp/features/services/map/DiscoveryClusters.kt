package com.homeapp.features.services.map

import androidx.compose.ui.geometry.Offset

internal data class DiscoveryCluster(val pins: List<DiscoveryPin>, val anchor: Offset)

/** Fixed screen-space groups avoid moving providers away from their real coordinates. */
internal fun discoveryClusters(
    pins: List<DiscoveryPin>,
    project: (GeoPoint) -> Offset,
    radiusPx: Float,
    selectedId: Long?,
): List<DiscoveryCluster> {
    val groups = mutableListOf<MutableList<DiscoveryPin>>()
    for (pin in pins.sortedBy { it.id }) {
        val point = project(pin.point)
        val group = if (pin.id == selectedId || pin.serviceCategory == null) null else groups.firstOrNull {
            it.first().id != selectedId && it.first().serviceCategory != null &&
                (project(it.first().point) - point).getDistance() < radiusPx
        }
        if (group == null) groups.add(mutableListOf(pin)) else group.add(pin)
    }
    return groups.map { group ->
        DiscoveryCluster(group, group.map { project(it.point) }.reduce { a, b -> a + b } / group.size.toFloat())
    }.sortedBy { if (selectedId != null && it.pins.singleOrNull()?.id == selectedId) 1 else 0 }
}
