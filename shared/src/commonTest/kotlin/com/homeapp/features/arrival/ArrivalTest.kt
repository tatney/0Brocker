package com.homeapp.features.arrival
import kotlin.test.*
import kotlinx.serialization.json.*
class ArrivalTest {
 private val route=ArrivalRoute(title="Private destination",waypoints=listOf(ArrivalWaypoint("Gate",.3476,32.5825)))
 @Test fun roundTripIncludesDefaultMarkerAndArrays() {
  val value=route.copy(indoor=listOf(ArrivalArPoint("Lift",1f,0f,-3f)))
  assertEquals(value,decodeArrivalRoute(value.encode()))
  val json=arrivalJson.parseToJsonElement(route.encode()).jsonObject
  assertEquals(1,json.getValue("markerVersion").jsonPrimitive.int)
  assertTrue(json.getValue("indoor").jsonArray.isEmpty())
 }
 @Test fun validatesGeometryAndBounds() {
  for(point in listOf(ArrivalWaypoint("Bad",Double.NaN,0.0),ArrivalWaypoint("Bad",91.0,0.0)))assertFails {validateArrivalRoute(route.copy(waypoints=listOf(point)))}
  for(point in listOf(ArrivalArPoint("Bad",101f,0f,0f),ArrivalArPoint("Bad",Float.POSITIVE_INFINITY,0f,0f)))assertFails {validateArrivalRoute(route.copy(indoor=listOf(point)))}
  assertFails {validateArrivalRoute(route.copy(waypoints=List(41){route.waypoints[0]}))}
  assertFails {validateArrivalRoute(route.copy(title=" "))}
  assertFails {validateArrivalRoute(route.copy(waypoints=emptyList()))}
 }
 @Test fun invitationParsingUsesOnlyOpaqueCodes() {
  val code="a".repeat(64)
  assertEquals(code,arrivalInvitationCode(code))
  assertEquals(code,arrivalInvitationCode("https://example.test/arrival.html#code="+code))
  assertEquals(code,arrivalInvitationCode("hive://arrival?code="+code))
  for(value in listOf("a".repeat(63),"g".repeat(64),"javascript:alert(1)"))assertNull(arrivalInvitationCode(value))
 }
 @Test fun indoorRadiusIsSpherical() {
  assertTrue(insideArrivalRadius(100f,0f,0f))
  assertFalse(insideArrivalRadius(80f,0f,80f))
  assertFalse(insideArrivalRadius(100f,1f,0f))
  assertFalse(insideArrivalRadius(Float.NaN,0f,0f))
 }
 @Test fun distanceIsStable() {
  assertEquals(0.0,arrivalDistanceMetres(0.0,0.0,0.0,0.0),.001)
  assertEquals(111.195,arrivalDistanceMetres(0.0,0.0,.001,0.0),.1)
  assertTrue(arrivalDistanceMetres(90.0,0.0,-90.0,180.0).isFinite())
 }
 @Test fun pointCaptureRejectsStaleInaccurateAndInvalidFixes() {
  val now=100000L
  val fix=ArrivalFix(.3476,32.5825,10f,now)
  assertNull(arrivalFixProblem(fix,now))
  assertNull(arrivalFixProblem(fix.copy(accuracy=25f,timeMillis=now-30000),now))
  assertNotNull(arrivalFixProblem(fix.copy(timeMillis=now-30001),now))
  assertNotNull(arrivalFixProblem(fix.copy(timeMillis=now+5001),now))
  for(accuracy in listOf(-1f,25.1f,Float.NaN,Float.POSITIVE_INFINITY))assertNotNull(arrivalFixProblem(fix.copy(accuracy=accuracy),now))
  assertNotNull(arrivalFixProblem(fix.copy(latitude=Double.NaN),now))
  assertNotNull(arrivalFixProblem(fix.copy(longitude=181.0),now))
 }
}
