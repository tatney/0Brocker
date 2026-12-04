package com.homeapp.core.map

import com.homeapp.features.services.map.GeoPoint
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.*

data class RoadRoute(val points: List<GeoPoint>, val distanceKm: Double, val durationSeconds: Double)

/** Driving estimates are road routes, never claims about a technician's live position. */
object ValhallaRouting {
    private val client by lazy { HttpClient { install(HttpTimeout) { requestTimeoutMillis=15_000;connectTimeoutMillis=8_000 } } }
    suspend fun route(from: GeoPoint, to: GeoPoint): RoadRoute {
        require(listOf(from,to).all { it.lat.isFinite() && it.lng.isFinite() && it.lat in -90.0..90.0 && it.lng in -180.0..180.0 })
        val endpoint=MapProviders.config.valhallaBaseUrl.trimEnd('/')
        require(endpoint.isNotBlank()) { "Road routing is not configured" }
        val request=buildJsonObject {
            putJsonArray("locations") { listOf(from,to).forEach { p -> addJsonObject { put("lat",p.lat);put("lon",p.lng) } } }
            put("costing","auto");put("format","osrm");put("shape_format","geojson");put("units","kilometers")
        }
        val response=client.get("$endpoint/route") {
            parameter("json",request.toString());header("X-Client-Id","0brocker-mobile");header("User-Agent","0Brocker/1.0")
        }
        if(response.status.value !in 200..299) println("Valhalla HTTP status: ${response.status.value}")
        require(response.status.value in 200..299) { "Road route unavailable. Try again later." }
        return parseRoadRoute(response.bodyAsText())
    }
}

internal fun parseRoadRoute(json: String): RoadRoute {
    val root=Json.parseToJsonElement(json).jsonObject
    require(root["code"]?.jsonPrimitive?.content == "Ok") { "No road route found" }
    val route=root["routes"]?.jsonArray?.firstOrNull()?.jsonObject ?: error("No road route found")
    val points=route["geometry"]?.jsonObject?.get("coordinates")?.jsonArray?.map { coordinate ->
        val pair=coordinate.jsonArray
        require(pair.size >= 2)
        GeoPoint(pair[1].jsonPrimitive.double,pair[0].jsonPrimitive.double).also {
            require(it.lat.isFinite() && it.lng.isFinite() && it.lat in -90.0..90.0 && it.lng in -180.0..180.0)
        }
    }.orEmpty()
    val meters=route["distance"]?.jsonPrimitive?.double ?: error("Missing route distance")
    val seconds=route["duration"]?.jsonPrimitive?.double ?: error("Missing route duration")
    require(points.size>=2 && meters.isFinite() && meters>=0 && seconds.isFinite() && seconds>=0)
    return RoadRoute(points,meters/1000,seconds)
}
