package com.homeapp.features.property

import kotlin.test.*
import kotlinx.serialization.json.*

class TourMediaTest {
 private fun png(width: Int,height: Int): ByteArray {
  val bytes=ByteArray(24);byteArrayOf(-119,80,78,71,13,10,26,10).copyInto(bytes)
  fun write(i: Int,n: Int) { for(k in 0..3)bytes[i+k]=(n ushr (24-k*8)).toByte() }
  write(16,width);write(20,height);return bytes
 }
 private fun glb(json: String): ByteArray {
  val raw=json.padEnd((json.length+3)/4*4,' ').encodeToByteArray();val bytes=ByteArray(20+raw.size)
  fun write(i: Int,n: Int) { for(k in 0..3)bytes[i+k]=(n ushr (k*8)).toByte() }
  "glTF".encodeToByteArray().copyInto(bytes);write(4,2);write(8,bytes.size);write(12,raw.size);write(16,0x4e4f534a);raw.copyInto(bytes,20);return bytes
 }
 @Test fun validatesPanoramaDimensionsAndLimits() {
  assertEquals("image/png",validateTourFile("panorama",png(2048,1024)))
  for (bytes in listOf(png(1920,1080),png(16384,8192),png(500,250),ByteArray(0),ByteArray(10*1024*1024+1))) assertFails { validateTourFile("panorama",bytes) }
 }
 @Test fun validatesGlbHeaderAndRejectsExternalResources() {
  assertEquals("model/gltf-binary",validateTourFile("model",glb("""{"asset":{"version":"2.0"}}""")))
  for (json in listOf("""{"asset":{"version":"1.0"}}""", """{"asset":{"version":"2.0"},"images":[{"uri":"https://example.com/tracker.png"}]}""", """{"asset":{"version":"2.0"},"buffers":[{"uri":"../buffer.bin"}]}""", """{"asset":{"version":"2.0"},"extensionsRequired":["KHR_draco_mesh_compression"]}""")) assertFails {validateTourFile("model",glb(json))}
  assertFails {validateTourFile("model",glb("""{"asset":{"version":"2.0"}}""").apply {this[8]=0})}
 }
 @Test fun labelledRoomsRoundTripAndCannotMixModels() {
  val room=TourMedia("one","panorama","Living room","local:one")
  assertEquals(listOf(room),decodeTourMedia(encodeTourMedia(listOf(room))))
  validateTourMediaList(listOf(room))
  assertFails {validateTourMediaList(listOf(room,room))}
  assertFails {validateTourMediaList((1..9).map {room.copy(id=it.toString())})}
  assertFails {validateTourMediaList(listOf(room,room.copy(id="model",kind="model")))}
  assertFails {validateTourMediaList(listOf(room.copy(label=" ")))}
  val draft=PostPropertyUiState(tourMedia=listOf(room)).publicationDraft(1000)
  assertEquals("Living room",draft.getValue("tour_media").jsonArray.single().jsonObject.getValue("label").jsonPrimitive.content)
 }
}
