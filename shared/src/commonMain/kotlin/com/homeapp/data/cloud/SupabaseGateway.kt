package com.homeapp.data.cloud

import io.ktor.client.plugins.timeout
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*
import com.homeapp.core.time.currentTimeEpochSeconds

object CloudRuntime {
    var url = ""; private set
    var key = ""; private set
    var preview = false; private set
    var voiceCallsEnabled = false; private set
    var loadSession: () -> String? = { null }
    var saveSession: (String?) -> Unit = {}
    val enabled get() = url.isNotBlank() && key.isNotBlank() && !preview
    fun configure(url: String, key: String, preview: Boolean = false, voiceCallsEnabled: Boolean = false) {
        require(url.isBlank() || url.startsWith("https://")) { "Supabase requires HTTPS" }
        require(!key.startsWith("sb_secret_")) { "Never ship a Supabase secret key" }
        this.url = url.trimEnd('/'); this.key = key; this.preview = preview; this.voiceCallsEnabled = voiceCallsEnabled
    }
}
internal fun json(vararg values: Pair<String, Any?>): JsonObject = JsonObject(values.associate { (k,v) -> k to when(v) {
    null -> JsonNull; is JsonElement -> v; is Boolean -> JsonPrimitive(v); is Number -> JsonPrimitive(v); else -> JsonPrimitive(v.toString())
} })
internal fun JsonObject.string(k: String, default: String = "") = (get(k) as? JsonPrimitive)?.contentOrNull ?: default
internal fun JsonObject.long(k: String, default: Long = 0) = (get(k) as? JsonPrimitive)?.longOrNull ?: default
internal fun JsonObject.double(k: String, default: Double = 0.0) = (get(k) as? JsonPrimitive)?.doubleOrNull ?: default
internal fun JsonObject.bool(k: String) = (get(k) as? JsonPrimitive)?.booleanOrNull == true
internal fun JsonObject.epoch(k: String): Long = runCatching { kotlin.time.Instant.parse(string(k)).epochSeconds }.getOrDefault(0)
internal fun JsonElement.rows(): List<JsonObject> = (this as? JsonArray)?.map { it.jsonObject } ?: emptyList()

object SupabaseGateway {
    private val client by lazy { HttpClient { install(io.ktor.client.plugins.HttpTimeout) { requestTimeoutMillis=20000; connectTimeoutMillis=15000 } } }
    val identity = MutableStateFlow<String?>(null)
    val error = MutableStateFlow<String?>(null)
    private var access = ""
    private var refresh = ""
    private var expires = 0L
    private val refreshLock = Mutex()
    fun acceptSession(session: JsonObject) {
        access=session.string("access_token"); refresh=session.string("refresh_token")
        expires=session.long("expires_at",currentTimeEpochSeconds()+session.long("expires_in",3600))
        identity.value=(session["user"] as? JsonObject)?.string("id")?.takeIf {it.isNotBlank()}
        require(access.isNotBlank() && identity.value!=null) { "Confirm your email, then sign in." }
        CloudRuntime.saveSession(JsonObject(session + ("expires_at" to JsonPrimitive(expires))).toString()); error.value=null
    }
    suspend fun restore(): Boolean {
        val saved=CloudRuntime.loadSession() ?: return false
        return try { acceptSession(Json.parseToJsonElement(saved).jsonObject); token(); true }
        catch(e: Exception) { if(e is CancellationException) throw e; clear(); false }
    }
    fun clear() { access="";refresh="";expires=0;identity.value=null;CloudRuntime.saveSession(null) }
    private suspend fun token(): String = refreshLock.withLock {
        require(access.isNotBlank()) { "Sign in to your cloud account" }
        if(expires < currentTimeEpochSeconds()+60) acceptSession(auth("token?grant_type=refresh_token",json("refresh_token" to refresh)).jsonObject)
        access
    }
    internal suspend fun accessToken(): String = token()
    suspend fun auth(path: String, payload: JsonObject): JsonElement = request("auth/v1/$path",HttpMethod.Post,payload,false)
    internal suspend fun recoveryRequest(path: String, method: HttpMethod, payload: JsonObject, bearer: String?): JsonObject {
        val response=client.request("${CloudRuntime.url}/auth/v1/$path") {
            this.method=method; header("apikey",CloudRuntime.key)
            if(bearer!=null) bearerAuth(bearer)
            contentType(ContentType.Application.Json);setBody(payload.toString())
        }
        val body=response.bodyAsText()
        check(response.status.value in 200..299) { if(response.status.value==429) "Please wait before requesting another code" else "Unable to verify this request. Check the email code or request a new one." }
        return if(body.isBlank()) json() else Json.parseToJsonElement(body).jsonObject
    }
    suspend fun usernameAvailable(username:String):Boolean = (request("rest/v1/rpc/registration_username_available",HttpMethod.Post,json("p_username" to username),false) as? JsonPrimitive)?.booleanOrNull==true
    suspend fun logout() { request("auth/v1/logout",HttpMethod.Post) }
    suspend fun rpc(name: String,payload: JsonObject = json(),reportError:Boolean=true): JsonElement = request("rest/v1/rpc/$name",HttpMethod.Post,payload,reportError=reportError)
    suspend fun function(name: String,payload: JsonObject): JsonElement = request("functions/v1/$name",HttpMethod.Post,payload)
    suspend fun discoveryPage(kind:String,query:String,filters:JsonObject,cursor:String?):JsonObject =
        request("rest/v1/rpc/discovery_page",HttpMethod.Post,JsonObject(mapOf(
            "p_kind" to JsonPrimitive(kind),"p_query" to JsonPrimitive(query.take(120)),"p_filters" to filters,
            "p_cursor" to (cursor?.let{Json.parseToJsonElement(it)}?:JsonNull),"p_limit" to JsonPrimitive(30)
        )),authenticated=identity.value!=null,reportError=false).jsonObject
    suspend fun catalog(name: String, payload: JsonObject = json()): JsonElement {
        require(name == "property_catalog" || name == "provider_catalog") { "Only discovery catalogs support guest reads" }
        return if (identity.value != null) rpc(name, payload)
        else request("rest/v1/rpc/" + if (name == "property_catalog") "browse_properties" else "browse_providers", HttpMethod.Post, payload, false)
    }
    suspend fun arrivalInvitation(code: String): JsonElement = request("rest/v1/rpc/open_arrival_invitation",HttpMethod.Post,json("p_code" to code),false)
    suspend fun launchCoverage(point: com.homeapp.features.services.map.GeoPoint?, capability: String): JsonObject =
        request("rest/v1/rpc/launch_coverage",HttpMethod.Post,json("p_lat" to point?.lat,"p_lng" to point?.lng,"p_capability" to capability),identity.value!=null,reportError=false).jsonObject
    suspend fun areaCatalog(name: String, area: String): JsonElement =
        request("rest/v1/rpc/"+if(name=="property_catalog")"launch_area_properties" else "launch_area_providers",
            HttpMethod.Post,json("p_area" to area),identity.value!=null,reportError=false)
    suspend fun read(path: String): JsonElement = request("rest/v1/$path",HttpMethod.Get)
    suspend fun paymentBalance(): JsonObject? =
        request("rest/v1/wallet_accounts?select=balance_minor,currency&limit=1",HttpMethod.Get,reportError=false).rows().firstOrNull()
    suspend fun verifyPaymentRecoveryPassword(expectedUser: String,password: String) {
        require(identity.value==expectedUser && password.isNotBlank()) { "Sign in to your account first" }
        val user=request("auth/v1/user",HttpMethod.Get,reportError=false).jsonObject
        check(user.string("id")==expectedUser) { "Your account changed. Please try again." }
        val session=request("auth/v1/token?grant_type=password",HttpMethod.Post,
            json("email" to user.string("email"),"password" to password),authenticated=false,reportError=false).jsonObject
        check((session["user"] as? JsonObject)?.string("id")==expectedUser && identity.value==expectedUser) { "Your account changed. Please try again." }
        acceptSession(session)
    }
    internal suspend fun serviceSearchCatalog(): JsonElement = request("rest/v1/rpc/service_search_catalog", HttpMethod.Post, json(), false)
    suspend fun write(path: String,payload: JsonElement,method: HttpMethod=HttpMethod.Post): JsonElement = request("rest/v1/$path",method,payload)
    private suspend fun request(path: String,method: HttpMethod,payload: JsonElement?=null,authenticated: Boolean=true,reportError:Boolean=true): JsonElement {
        val bearer=if(authenticated) token() else null
        val response=client.request("${CloudRuntime.url}/$path") {
            this.method=method; header("apikey",CloudRuntime.key)
            if(bearer!=null) bearerAuth(bearer)
            else if(CloudRuntime.key.startsWith("eyJ")) bearerAuth(CloudRuntime.key)
            contentType(ContentType.Application.Json); header("Prefer","return=representation,resolution=merge-duplicates")
            if(payload!=null) setBody(payload.toString())
        }
        val body=response.bodyAsText()
        if(response.status.value !in 200..299) {
            if(response.status.value==429) {
                val seconds=response.headers["Retry-After"]?.toLongOrNull()?.coerceIn(1,86400)?:60
                throw CloudRateLimitException(seconds)
            }
            val message=runCatching {Json.parseToJsonElement(body).jsonObject.let {it.string("msg",it.string("message",it.string("error_description","Cloud request failed (${response.status.value})")))}}.getOrDefault("Cloud request failed (${response.status.value})")
            if(reportError)error.value=message; throw IllegalStateException(message)
        }
        if(reportError)error.value=null
        return if(body.isBlank()) JsonNull else Json.parseToJsonElement(body)
    }
    suspend fun uploadAvatar(photo: ServicePhoto): String {
        require(photo.bytes.size in 1..5*1024*1024 && photo.mime in listOf("image/jpeg","image/png","image/webp")) { "Choose a JPEG, PNG or WebP up to 5 MB" }
        val owner=identity.value ?: error("Sign in first")
        val extension=when(photo.mime){"image/png"->"png";"image/webp"->"webp";else->"jpg"}
        val name=owner+"/"+kotlin.uuid.Uuid.random().toString()+"."+extension
        val response=client.post(CloudRuntime.url+"/storage/v1/object/profile-photos/"+name) {
            header("apikey",CloudRuntime.key);bearerAuth(token());contentType(ContentType.parse(photo.mime));setBody(photo.bytes)
        }
        check(response.status.value in 200..299) { "Profile photo upload failed. Please retry." }
        return name
    }
    suspend fun avatarUrl(path: String): String {
        require(path.startsWith((identity.value ?: error("Sign in first"))+"/") && !path.contains("..")) { "Invalid profile photo" }
        val result=request("storage/v1/object/sign/profile-photos/"+path,HttpMethod.Post,json("expiresIn" to 3600),reportError=false).jsonObject
        return CloudRuntime.url+"/storage/v1"+result.string("signedURL",result.string("signedUrl"))
    }
    suspend fun removeAvatar(path: String) {
        if(path.isBlank())return
        require(path.startsWith((identity.value ?: error("Sign in first"))+"/") && !path.contains(".."))
        request("storage/v1/object/profile-photos",HttpMethod.Delete,buildJsonObject { put("prefixes",buildJsonArray { add(path) }) })
    }
    suspend fun uploadTourAsset(path: String, mime: String, bytes: ByteArray) {
        val response=client.post("${CloudRuntime.url}/storage/v1/object/property-tours/$path") {
            timeout { requestTimeoutMillis=180000 }
            header("apikey",CloudRuntime.key);bearerAuth(token());contentType(ContentType.parse(mime));setBody(bytes)
        }
        check(response.status.value in 200..299) { "Tour upload failed. Check your connection and retry." }
    }
    suspend fun tourAssetUrl(path: String): String {
        require(Regex("[a-f0-9-]+/[a-f0-9-]+[.](jpg|png|glb)").matches(path)) { "Invalid tour asset path" }
        val response=request("storage/v1/object/sign/property-tours/"+path,HttpMethod.Post,json("expiresIn" to 3600),identity.value!=null).jsonObject
        return CloudRuntime.url+"/storage/v1"+response.string("signedURL",response.string("signedUrl"))
    }
    suspend fun uploadPhoto(bookingId: Long, photo: ServicePhoto): String {
        require(photo.bytes.size in 1..5*1024*1024 && photo.mime in listOf("image/jpeg","image/png","image/webp")) { "Choose JPEG, PNG or WebP up to 5 MB" }
        val name=rpc("prepare_booking_photo",json("p_booking" to bookingId,"p_mime" to photo.mime,"p_client_key" to photo.key)).jsonPrimitive.content
        val response=client.post("${CloudRuntime.url}/storage/v1/object/service-photos/$name") {
            header("apikey",CloudRuntime.key); bearerAuth(token()); contentType(ContentType.parse(photo.mime)); setBody(photo.bytes)
        }
        if(response.status.value !in 200..299 && response.status.value != 409) throw IllegalStateException("Photo upload failed. Open the booking to retry.")
        rpc("confirm_booking_photo",json("p_path" to name)); return name
    }
    suspend fun photoUrl(path: String): String {
        val response=request("storage/v1/object/sign/service-photos/$path",HttpMethod.Post,json("expiresIn" to 300)).jsonObject
        return CloudRuntime.url+"/storage/v1"+response.string("signedURL",response.string("signedUrl"))
    }
}
data class ServicePhoto(val name: String,val mime: String,val bytes: ByteArray,val key: String = kotlin.uuid.Uuid.random().toString())
object ServicePhotoPicker {
    var saveLocal: (Long, ServicePhoto) -> String = { _, _ -> error("Photo storage requires Android") }
    var pick: ((List<ServicePhoto>,String?) -> Unit) -> Unit = { callback -> callback(emptyList(),"Photo selection is supported in the Android app.") }
}
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> cloudFlow(empty: T, realtimeTables: Set<String> = emptySet(), allowGuest: Boolean = false, block: suspend () -> T): Flow<T> = SupabaseGateway.identity.flatMapLatest { id ->
    if(id==null && !allowGuest) flowOf(empty) else flow {
        emit(empty) // Clear the previous account before starting its replacement request.
        var failures=0
        var retryAfter=0L
        val fallback = flow { emit(Unit); while(currentCoroutineContext().isActive) {delay(cloudRefreshDelay(failures,retryAfter));emit(Unit)} }
        val triggers = if(realtimeTables.isEmpty()) fallback else merge(fallback,
            SupabaseRealtime.invalidations.filter {it=="*" || it in realtimeTables}.map {Unit})
        triggers.conflate().collect {
            try {emit(block());failures=0;retryAfter=0} catch(e: Exception) {
                if(e is CancellationException) throw e
                failures++;retryAfter=(e as? CloudRateLimitException)?.retryAfterSeconds?:0
                SupabaseGateway.error.value=e.message
                // Do not erase a useful same-account snapshot during a temporary outage.
                delay(cloudRefreshDelay(failures,retryAfter))
            }
        }
    }
}

class CloudRateLimitException(val retryAfterSeconds:Long):IllegalStateException("Too many requests. Try again in $retryAfterSeconds seconds.")
internal fun cloudRefreshDelay(failures:Int,retryAfter:Long):Long = maxOf(20000L*(1L shl failures.coerceIn(0,3)),retryAfter.coerceIn(0,86400)*1000)
