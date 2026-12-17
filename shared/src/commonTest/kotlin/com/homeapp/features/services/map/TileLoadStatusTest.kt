package com.homeapp.features.services.map

import kotlin.test.Test
import kotlin.test.assertEquals

class TileLoadStatusTest {
    @Test fun oneFailureDoesNotHideTilesStillLoading() {
        assertEquals(TileLoadStatus.LOADING, tileLoadStatus(setOf("a", "b"), mapOf("a" to false)))
    }

    @Test fun onlyVisibleTilesDetermineFailure() {
        assertEquals(TileLoadStatus.UNAVAILABLE, tileLoadStatus(setOf("b"), mapOf("a" to true, "b" to false)))
    }

    @Test fun retryCanRecoverTheSameTile() {
        val results = mutableMapOf("a" to false)
        assertEquals(TileLoadStatus.UNAVAILABLE, tileLoadStatus(setOf("a"), results))
        results["a"] = true
        assertEquals(TileLoadStatus.AVAILABLE, tileLoadStatus(setOf("a"), results))
    }

    @Test fun oneVisibleSuccessKeepsPartialMapUsable() {
        assertEquals(TileLoadStatus.AVAILABLE, tileLoadStatus(setOf("a", "b"), mapOf("a" to true, "b" to false)))
    }
}
