package com.homeapp

import com.homeapp.features.services.map.*
import com.homeapp.core.time.currentTimeEpochSeconds
import kotlin.test.*

class LocationAccuracyTest {
    private val now = 1000L
    private val fix = DeviceLocationFix(GeoPoint(0.3,32.5),now,10f,true)

    @AfterTest fun cleanup() { UserLocation.clear("Test ended") }

    @Test fun precisePinsRequireFreshMeasuredAccuracyAndPermission() {
        assertTrue(fix.usable(now+30,true))
        assertFalse(fix.usable(now+31,true))
        assertFalse(fix.usable(now-1,true))
        assertFalse(fix.copy(accuracyMetres=26f).usable(now,true))
        assertFalse(fix.copy(precisePermission=false).usable(now,true))
        for (accuracy in listOf(0f,-1f,Float.NaN,Float.POSITIVE_INFINITY))
            assertFalse(fix.copy(accuracyMetres=accuracy).usable(now))
        assertFalse(fix.copy(point=GeoPoint(91.0,0.0)).usable(now))
    }

    @Test fun areaSearchAcceptsApproximateButRejectsStaleAndUnusableFixes() {
        val area=fix.copy(accuracyMetres=2500f,precisePermission=false)
        assertTrue(area.usable(now+60))
        assertFalse(area.usable(now+61))
        assertFalse(area.usable(now,true))
        assertFalse(area.copy(accuracyMetres=5001f).usable(now))
    }

    @Test fun freshGpsIsNotOverwrittenByPoorerNetworkOrOlderFixes() {
        val time=currentTimeEpochSeconds()
        UserLocation.update(0.3,32.5,time,10f,true)
        assertFalse(UserLocation.update(0.4,32.6,time,2000f,false))
        assertFalse(UserLocation.update(0.4,32.6,time-1,5f,true))
        assertEquals(GeoPoint(0.3,32.5),UserLocation.precisePoint(time))
        assertNull(UserLocation.precisePoint(time+31))
        UserLocation.acquiring()
        assertNull(UserLocation.point.value)
        assertNull(UserLocation.precisePoint())
        assertEquals(0,UserLocation.fixEpoch.value)
    }

    @Test fun unknownAccuracyDoesNotCreateAnAddress() {
        assertFalse(UserLocation.update(0.3,32.5))
        assertNull(UserLocation.point.value)
        assertTrue(UserLocation.update(0.3,32.5,accuracyMetres=1000f))
        assertNotNull(UserLocation.point.value)
        assertNull(UserLocation.precisePoint())
        UserLocation.clear("Stopped")
        assertNull(UserLocation.currentFix.value)
    }
}
