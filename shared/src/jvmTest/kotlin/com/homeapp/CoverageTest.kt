package com.homeapp

import com.homeapp.features.coverage.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.*

class CoverageTest {
    @Test fun overlappingAreasPreferAvailableServiceOverPreparingArea() {
        val result=decodeCoverage(Json.parseToJsonElement("""{"enabled":true,"allowed":true,"areas":[
            {"id":"a","name":"District","status":"PREPARING","contains":true,"subscribed":false},
            {"id":"b","name":"Local pilot","status":"PILOT","contains":true,"subscribed":true},
            {"id":"c","name":"Another area","status":"LIVE","contains":false,"subscribed":false}]}""").jsonObject)
        assertEquals("b",result.atPoint()?.id)
        assertTrue(result.atPoint()!!.subscribed)
    }
    @Test fun missingCoverageDoesNotClaimAnUpcomingLaunch() {
        assertEquals("This service has not launched at this address yet",coverageMessage(null,null,true))
        assertFalse(LaunchArea("a","Area","PAUSED",true,false).available)
        assertFalse(LaunchArea("a","Area","UNAVAILABLE",true,false).available)
    }
}
