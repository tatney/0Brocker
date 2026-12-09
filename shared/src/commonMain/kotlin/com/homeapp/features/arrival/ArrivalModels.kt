package com.homeapp.features.arrival

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.*

@Serializable data class ArrivalWaypoint(val label: String, val latitude: Double, val longitude: Double)
@Serializable data class ArrivalArPoint(val label: String, val x: Float, val y: Float, val z: Float)
@Serializable data class ArrivalRoute(
 val id: String = kotlin.uuid.Uuid.random().toString(),
 val title: String = "", val instructions: String = "",
 val waypoints: List<ArrivalWaypoint> = emptyList(),
 val indoor: List<ArrivalArPoint> = emptyList(),
 val markerVersion: Int = 1,
)
data class ArrivalFix(val latitude: Double,val longitude: Double,val accuracy: Float,val timeMillis: Long)
fun arrivalFixProblem(fix:ArrivalFix,nowMillis:Long):String? {
 if(!fix.latitude.isFinite() || !fix.longitude.isFinite() || fix.latitude !in -90.0..90.0 || fix.longitude !in -180.0..180.0)return "The phone returned an invalid location. Try again outdoors."
 if(!fix.accuracy.isFinite() || fix.accuracy !in 0f..25f || fix.timeMillis !in (nowMillis-30000)..(nowMillis+5000))return "A fresh location accurate to 25 metres or better is needed. Stand still outdoors and retry."
 return null
}
data class ArrivalInvite(val code: String,val expiresAt: Long)
val arrivalJson=Json { ignoreUnknownKeys=true;encodeDefaults=true }
fun ArrivalRoute.encode(): String = arrivalJson.encodeToString(this)
fun decodeArrivalDraft(value:String): ArrivalRoute = arrivalJson.decodeFromString<ArrivalRoute>(value)
fun decodeArrivalRoute(value:String): ArrivalRoute = arrivalJson.decodeFromString<ArrivalRoute>(value).also(::validateArrivalRoute)
fun validateArrivalRoute(route: ArrivalRoute) {
 require(Regex("[a-f0-9-]{36}").matches(route.id)) { "Invalid destination identifier" }
 require(route.title.trim().length in 1..80 && route.instructions.length<=2000) { "Enter a destination name (up to 80 characters) and instructions up to 2000 characters" }
 require(route.waypoints.size<=40 && route.indoor.size<=40 && route.markerVersion==1) { "Use up to 40 waypoints per route" }
 require(route.waypoints.isNotEmpty() || route.indoor.isNotEmpty()) { "Add a location point or record an indoor route first" }
 route.waypoints.forEach { require(it.label.trim().length in 1..100 && it.latitude.isFinite() && it.longitude.isFinite() && it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0) { "Invalid outdoor waypoint" } }
 route.indoor.forEach { require(it.label.trim().length in 1..100 && insideArrivalRadius(it.x,it.y,it.z)) { "Indoor points must be within 100 metres of the starting marker" } }
}
fun insideArrivalRadius(x:Float,y:Float,z:Float):Boolean = listOf(x,y,z).all {it.isFinite()} && x.toDouble()*x+y.toDouble()*y+z.toDouble()*z<=10000.0
fun arrivalDistanceMetres(lat1:Double,lng1:Double,lat2:Double,lng2:Double):Double {
 val p=PI/180;val dlat=(lat2-lat1)*p;val dlng=(lng2-lng1)*p
 val a=sin(dlat/2).pow(2)+cos(lat1*p)*cos(lat2*p)*sin(dlng/2).pow(2)
 return 6371000*2*atan2(sqrt(a.coerceIn(0.0,1.0)),sqrt((1-a).coerceIn(0.0,1.0)))
}
fun arrivalInvitationCode(value:String):String? {
 val text=value.trim()
 val candidate=if(text.contains("code="))text.substringAfter("code=").substringBefore('&').substringBefore('#')else text
 return candidate.takeIf {Regex("[a-f0-9]{64}").matches(it)}
}
object ArrivalRuntime {
 var outdoorArConfigured=false
 val incomingInvite=MutableStateFlow<String?>(null)
 var captureLocation: ((ArrivalFix?,String?)->Unit)->Unit = {it(null,"Precise location capture is available in the Android app")}
 var openAr: (ArrivalRoute,Boolean,(ArrivalRoute?,String?)->Unit)->Unit = {_,_,done->done(null,"AR guidance is available on supported Android phones. Map and written directions remain available.")}
 var shareMarker: (ArrivalRoute,(String?)->Unit)->Unit = {_,done->done("Starting markers can be exported from the Android app")}
 var shareText: (String)->Unit = {}
 var lastFix=MutableStateFlow<ArrivalFix?>(null)
}
