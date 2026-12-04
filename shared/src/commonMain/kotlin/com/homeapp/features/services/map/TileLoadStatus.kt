package com.homeapp.features.services.map

internal enum class TileLoadStatus { LOADING, AVAILABLE, UNAVAILABLE }

/** Only the current viewport determines whether its map has loaded. */
internal fun tileLoadStatus(visible: Set<String>, results: Map<String, Boolean>): TileLoadStatus = when {
    visible.any { results[it] == true } -> TileLoadStatus.AVAILABLE
    visible.isNotEmpty() && visible.all { results[it] == false } -> TileLoadStatus.UNAVAILABLE
    else -> TileLoadStatus.LOADING
}
