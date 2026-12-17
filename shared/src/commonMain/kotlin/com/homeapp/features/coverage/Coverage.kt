package com.homeapp.features.coverage

import com.homeapp.data.cloud.*
import com.homeapp.features.services.map.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.*

data class LaunchArea(val id: String, val name: String, val status: String, val contains: Boolean, val subscribed: Boolean) {
    val available get() = status == "LIVE" || status == "PILOT"
}
data class CoverageResult(val enabled: Boolean, val areas: List<LaunchArea>, val allowed: Boolean) {
    fun atPoint(): LaunchArea? = areas.filter { it.contains }.sortedBy { when(it.status) { "LIVE" -> 0; "PILOT" -> 1; "PREPARING" -> 2; else -> 3 } }.firstOrNull()
}
data class CoverageChoice(val area: LaunchArea? = null, val useDevice: Boolean = true)
object CoverageSelection { val choice = MutableStateFlow(CoverageChoice()) }
internal fun decodeCoverage(row: JsonObject) = CoverageResult(row.bool("enabled"), (row["areas"] as? JsonArray).orEmpty().map {
    val area = it.jsonObject
    LaunchArea(area.string("id"),area.string("name"),area.string("status"),area.bool("contains"),area.bool("subscribed"))
},row.bool("allowed"))
internal fun coverageMessage(status: String?, name: String?, destination: Boolean = false): String {
    val place = name?.let { " in $it" } ?: if(destination) " at this address" else " in your area"
    return when(status) {
        "LIVE" -> "Available$place"
        "PILOT" -> "Pilot availability$place"
        "PREPARING" -> "Preparing to launch$place"
        "PAUSED" -> "Temporarily unavailable$place"
        else -> "This service has not launched$place yet"
    }
}
