package com.homeapp.features.arrival

import com.homeapp.data.AppContainer
import com.homeapp.data.cloud.*
import com.homeapp.data.database.DatabaseProvider
import com.homeapp.data.model.AuthState
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.*
import com.homeapp.core.time.currentTimeEpochSeconds

object ArrivalRepository {
 private val q get()=DatabaseProvider.database.homeAppDatabaseQueries
 private suspend fun owner():Long=(AppContainer.authRepository.observeSession().first() as? AuthState.SignedIn)?.user?.id ?: error("Sign in to create or manage destinations")
 suspend fun destinations():List<ArrivalRoute> {
  val owner=owner()
  return if(CloudRuntime.enabled)SupabaseGateway.rpc("my_arrival_routes").jsonArray.map {decodeArrivalRoute(it.jsonObject.getValue("payload").toString())}
  else q.arrivalRoutesByOwner(owner).executeAsList().map {decodeArrivalRoute(it.payload)}
 }
 suspend fun save(route:ArrivalRoute) {
  validateArrivalRoute(route);val owner=owner()
  if(CloudRuntime.enabled)SupabaseGateway.rpc("save_arrival_route",json("p_id" to route.id,"p_payload" to arrivalJson.parseToJsonElement(route.encode())))
  else { val existing=q.arrivalRouteById(route.id).executeAsOneOrNull();require(existing==null || existing.owner_id==owner) {"Destination access denied"};q.transaction {q.saveArrivalRoute(route.id,owner,route.encode());q.updateArrivalRoute(route.encode(),route.id,owner)} }
 }
 suspend fun invite(route:ArrivalRoute,hours:Int):ArrivalInvite {
  require(hours in listOf(1,24,168)) {"Choose a supported expiry"};val owner=owner()
  if(CloudRuntime.enabled) {
   val result=SupabaseGateway.rpc("create_arrival_invitation",json("p_route" to route.id,"p_hours" to hours)).jsonObject
   return ArrivalInvite(result.getValue("code").jsonPrimitive.content,result.getValue("expires_at").jsonPrimitive.long)
  }
  require(q.arrivalRouteById(route.id).executeAsOneOrNull()?.owner_id==owner) {"Save your destination first"}
  val code=(kotlin.uuid.Uuid.random().toString()+kotlin.uuid.Uuid.random().toString()).replace("-","")
  val until=currentTimeEpochSeconds()+hours*3600
  q.insertArrivalInvitation(code,route.id,owner,until)
  return ArrivalInvite(code,until)
 }
 suspend fun open(code:String):ArrivalRoute {
  require(arrivalInvitationCode(code)==code) {"Enter a valid invitation code or link"}
  return if(CloudRuntime.enabled) {
   val result=SupabaseGateway.arrivalInvitation(code)
   require(result !is JsonNull) {"This invitation is invalid, expired or revoked"}
   decodeArrivalRoute(result.toString())
  } else {
   val row=q.arrivalInvitationByCode(code,currentTimeEpochSeconds()).executeAsOneOrNull() ?: error("Invitation unavailable. Preview invitations work only on this device; live sharing needs the hosted backend.")
   decodeArrivalRoute(row)
  }
 }
 suspend fun revoke(route:ArrivalRoute) {
  val owner=owner()
  if(CloudRuntime.enabled)SupabaseGateway.rpc("revoke_arrival_invitations",json("p_route" to route.id))
  else {require(q.arrivalRouteById(route.id).executeAsOneOrNull()?.owner_id==owner);q.revokeArrivalInvitations(route.id,owner)}
 }
 suspend fun delete(route:ArrivalRoute) {
  val owner=owner()
  if(CloudRuntime.enabled)SupabaseGateway.rpc("delete_arrival_route",json("p_route" to route.id))
  else q.transaction {q.revokeArrivalInvitations(route.id,owner);q.deleteArrivalRoute(route.id,owner)}
 }
 fun invitationText(invite:ArrivalInvite):String = if(CloudRuntime.preview)
  "Hive Destinations test invitation (same device only): hive-preview://arrival?code="+invite.code
 else "Open my private arrival directions in Hive: https://0brocker-admin.vercel.app/arrival.html#code="+invite.code
}
