package com.homeapp.features.auth
import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.data.cloud.SupabaseGateway
import com.homeapp.features.chat.VoiceCalls
import kotlinx.coroutines.runBlocking
import kotlin.test.*
class VoiceReleaseGateTest {
 @Test fun unconfiguredCallsNeverRequestBackendOrOverwriteUnrelatedErrors()=runBlocking {
  val url=CloudRuntime.url;val key=CloudRuntime.key;val preview=CloudRuntime.preview
  try {
   CloudRuntime.configure("https://unused.example.test","public-key")
   SupabaseGateway.error.value="unrelated error"
   assertFalse(VoiceCalls.available)
   assertEquals(emptyList(),VoiceCalls.refresh())
   assertFailsWith<IllegalStateException>{VoiceCalls.start(1)}
   assertEquals("unrelated error",SupabaseGateway.error.value)
  }finally{CloudRuntime.configure(url,key,preview);SupabaseGateway.error.value=null}
 }
}
