package com.homeapp.features.profile

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlinx.datetime.toLocalDateTime
import com.homeapp.data.database.DatabaseProvider
import com.homeapp.data.cloud.*

@Serializable data class SavedPlace(val id:String,val label:String,val address:String,val latitude:Double,val longitude:Double)
@Serializable data class PersonalDetails(val firstName:String="",val lastName:String="",val dateOfBirth:String="",val gender:String="Prefer not to say",val emailAddress:String="",val places:List<SavedPlace> = emptyList(),val username:String="",val locationPreferences:List<String> = emptyList())
object PersonalDetailsStore {
 private val codec=Json{ignoreUnknownKeys=true}
 fun local(id:Long):PersonalDetails = runCatching{codec.decodeFromString<PersonalDetails>(DatabaseProvider.database.homeAppDatabaseQueries.settingByKey("personal:"+id).executeAsOneOrNull()?:"{}")}.getOrDefault(PersonalDetails())
 suspend fun load(id:Long):PersonalDetails {
  if(!CloudRuntime.enabled)return local(id)
  val data=SupabaseGateway.rpc("get_my_personal_details").jsonObject
  return codec.decodeFromString<PersonalDetails>(data.toString()).also{DatabaseProvider.database.homeAppDatabaseQueries.saveSetting("personal:"+id,codec.encodeToString(it))}
 }
 suspend fun save(id:Long,value:PersonalDetails){
  validate(value)
  val payload=codec.encodeToString(value)
  if(CloudRuntime.enabled){
   SupabaseGateway.rpc("set_my_username",json("p_username" to value.username.trim().lowercase()))
   SupabaseGateway.rpc("save_my_personal_details",buildJsonObject{put("p_details",codec.parseToJsonElement(payload))})
  }
  if(!CloudRuntime.enabled){
   val q=DatabaseProvider.database.homeAppDatabaseQueries
   val handle=value.username.trim().lowercase()
   val owner=q.settingByKey("username:"+handle).executeAsOneOrNull()
   require(owner==null||owner==id.toString()){"This username is already taken"}
   val previous=local(id).username
   if(previous.isNotBlank()&&previous!=handle)q.removePersonalDetails("username:"+previous)
   q.saveSetting("username:"+handle,id.toString())
  }
  DatabaseProvider.database.homeAppDatabaseQueries.saveSetting("personal:"+id,payload)
 }
 fun validate(value:PersonalDetails){
  require(value.firstName.trim().length in 1..40 && value.lastName.trim().length in 1..40){"Enter your first and last names"}
  require(value.emailAddress.isBlank()||Regex("[^ @]+@[^ @]+[.][^ @]+").matches(value.emailAddress)){"Enter a valid email address"}
  if(value.dateOfBirth.isNotBlank()) {
   val birth=runCatching{kotlinx.datetime.LocalDate.parse(value.dateOfBirth)}.getOrNull()?:error("Use YYYY-MM-DD for date of birth")
   val today=kotlinx.datetime.Instant.fromEpochSeconds(com.homeapp.core.time.currentTimeEpochSeconds()).toLocalDateTime(kotlinx.datetime.TimeZone.UTC).date
   require(birth<=today && birth.year>=1900){"Enter a valid date of birth"}
  }
  require(value.gender in listOf("Male","Female")){"Select Male or Female"}
  require(Regex("[a-z0-9_]{3,24}").matches(value.username.trim().lowercase())){"Choose a username with 3-24 letters, numbers or underscores"}
  require(value.places.size<=10 && value.places.map{it.id}.distinct().size==value.places.size)
  value.places.forEach{require(it.label.trim().length in 1..40 && it.address.trim().length in 5..200 && it.latitude.isFinite() && it.latitude in -90.0..90.0 && it.longitude.isFinite() && it.longitude in -180.0..180.0){"Each saved place needs a name, address and valid coordinates"}}
 }
}
