package com.homeapp.features.auth

import com.homeapp.features.services.map.UserLocation
import kotlinx.coroutines.*
import kotlin.test.*

class SignupLocationTest {
 @Test fun consentTimeDoesNotConsumeFixTimeoutAndRecentApproximateCacheIsAccepted()=runBlocking {
  val original=UserLocation.request
  try {
   UserLocation.clear("test reset")
   UserLocation.request={UserLocation.awaitingConsent()}
   val result=async{UserLocation.currentAreaPoint(100)}
   delay(200)
   assertFalse(result.isCompleted)
   UserLocation.acquiring()
   UserLocation.update(0.3,32.5,com.homeapp.core.time.currentTimeEpochSeconds()-20, accuracyMetres=2000f)
   assertEquals(0.3,result.await().lat)
  }finally{UserLocation.request=original;UserLocation.clear("test finished")}
 }
 @Test fun deniedConsentReturnsTheActualReason()=runBlocking {
  val original=UserLocation.request
  try {
   UserLocation.request={UserLocation.clear("Location was not shared")}
   val e=assertFailsWith<IllegalStateException>{UserLocation.currentAreaPoint(100)}
   assertEquals("Location was not shared",e.message)
  }finally{UserLocation.request=original;UserLocation.clear("test finished")}
 }
}
