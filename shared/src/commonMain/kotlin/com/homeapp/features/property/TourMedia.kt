package com.homeapp.features.property

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.io.encoding.Base64
import com.homeapp.data.cloud.*

@Serializable
data class TourMedia(val id: String, val kind: String, val label: String, val path: String)
data class TourFile(val name: String, val bytes: ByteArray)
object TourFilePicker {
    var androidPick: (String, (TourFile?, String?) -> Unit) -> Unit = { _, done -> done(null, "File selection is unavailable on this device") }
}
expect fun pickTourFile(kind: String, done: (TourFile?, String?) -> Unit)
internal val tourJson = Json { ignoreUnknownKeys = true }
fun decodeTourMedia(value: String): List<TourMedia> = runCatching { tourJson.decodeFromString<List<TourMedia>>(value) }.getOrDefault(emptyList())
fun encodeTourMedia(value: List<TourMedia>): String = tourJson.encodeToString(value)
fun validateTourMediaList(media: List<TourMedia>) {
    require(media.size <= 8 && media.map { it.id }.distinct().size == media.size) { "Choose up to eight rooms or one model" }
    require(media.all { it.kind in listOf("panorama", "model") && it.label.trim().length in 1..60 }) { "Name each room or model (up to 60 characters)" }
    require(media.none { it.kind == "model" } || (media.size == 1 && media[0].kind == "model")) { "Use either room panoramas or one GLB model" }
}
/** Checks bytes rather than trusting extensions or picker MIME types. */
fun validateTourFile(kind: String, bytes: ByteArray): String {
    val max = if (kind == "model") 30*1024*1024 else 10*1024*1024
    require(kind in listOf("panorama", "model") && bytes.size in 1..max) { "Choose a panorama up to 10 MB or GLB up to 30 MB" }
    fun u(i: Int) = bytes[i].toInt() and 255
    fun le(i: Int) = u(i) or (u(i+1) shl 8) or (u(i+2) shl 16) or (u(i+3) shl 24)
    if (kind == "model") {
        require(bytes.size >= 20 && bytes.copyOfRange(0,4).decodeToString() == "glTF" && le(4) == 2 && le(8) == bytes.size) { "Choose a self-contained GLB 2.0 model" }
        val n=le(12)
        require(n > 0 && n <= bytes.size-20 && le(16) == 0x4e4f534a) { "Invalid GLB JSON chunk" }
        val document=tourJson.parseToJsonElement(bytes.copyOfRange(20,20+n).decodeToString()).jsonObject
        require(document["asset"]?.jsonObject?.get("version")?.jsonPrimitive?.content == "2.0") { "GLB version 2.0 required" }
        for (key in listOf("buffers","images")) for (item in (document[key] as? JsonArray).orEmpty()) {
            val uri=item.jsonObject["uri"]?.jsonPrimitive?.contentOrNull
            require(uri == null || uri.startsWith("data:")) { "Embed all textures and buffers in the GLB; external files are not supported" }
        }
        require((document["extensionsRequired"] as? JsonArray).orEmpty().isEmpty()) { "Export a standard GLB without required compression extensions" }
        return "model/gltf-binary"
    }
    var width=0;var height=0;var mime=""
    if (bytes.size >= 24 && bytes.copyOfRange(0,8).contentEquals(byteArrayOf(-119,80,78,71,13,10,26,10))) {
        fun be(i: Int) = (u(i) shl 24) or (u(i+1) shl 16) or (u(i+2) shl 8) or u(i+3)
        width=be(16);height=be(20);mime="image/png"
    } else if (bytes.size > 4 && u(0)==255 && u(1)==216) {
        var i=2
        while(i+3<bytes.size) {
            require(u(i)==255) { "Invalid JPEG panorama" };while(i<bytes.size && u(i)==255)i++
            if(i>=bytes.size)break
            val marker=u(i++);if(marker==217 || marker==218)break
            if(marker==1 || marker in 208..215)continue
            require(i+1<bytes.size) { "Invalid JPEG panorama" };val n=(u(i) shl 8)+u(i+1)
            require(n>=2 && i+n<=bytes.size) { "Invalid JPEG panorama" }
            if(marker in listOf(192,193,194)) { require(n>=7);height=(u(i+3) shl 8)+u(i+4);width=(u(i+5) shl 8)+u(i+6);mime="image/jpeg";break };i+=n
        }
    }
    require(mime.isNotEmpty() && width in 1024..8192 && height in 512..4096 && width==height*2) { "Choose a 2:1 equirectangular JPEG or PNG panorama, 1024–8192 pixels wide" }
    return mime
}

suspend fun uploadTourFile(kind: String, file: TourFile): TourMedia {
    val mime=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { validateTourFile(kind,file.bytes) }
    val id=kotlin.uuid.Uuid.random().toString()
    val label=if(kind=="model") "Property model" else "Living room"
    if (!CloudRuntime.enabled) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.homeapp.data.database.DatabaseProvider.database.homeAppDatabaseQueries.insertLocalTourAsset(id,"data:"+mime+";base64,"+Base64.encode(file.bytes)) }
        return TourMedia(id,kind,label,"local:"+id)
    }
    val path=SupabaseGateway.rpc("prepare_property_tour_asset",json("p_id" to id,"p_kind" to kind,"p_mime" to mime)).jsonPrimitive.content
    SupabaseGateway.uploadTourAsset(path,mime,file.bytes)
    SupabaseGateway.rpc("confirm_property_tour_asset",json("p_path" to path))
    return TourMedia(id,kind,label,path)
}
suspend fun resolveTourMedia(media: List<TourMedia>): String {
    validateTourMediaList(media)
    return encodeTourMedia(media.map { it.copy(path=if (it.path.startsWith("local:")) com.homeapp.data.database.DatabaseProvider.database.homeAppDatabaseQueries.selectLocalTourAsset(it.path.removePrefix("local:")).executeAsOneOrNull() ?: error("Local tour file is missing") else SupabaseGateway.tourAssetUrl(it.path)) })
}
