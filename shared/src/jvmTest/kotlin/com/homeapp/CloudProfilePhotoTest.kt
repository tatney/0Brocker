package com.homeapp.features.auth
import com.homeapp.data.cloud.accountProfilePresentation
import com.homeapp.data.cloud.json
import com.homeapp.data.model.User
import kotlinx.coroutines.runBlocking
import kotlin.test.*
class CloudProfilePhotoTest {
 @Test fun uploadedPhotoAndIdentityAreRestoredFromPrivateAccountDetails()=runBlocking {
  val user=User(1,"Test","","qa@example.test","avatar",false)
  var signed=""
  val restored=accountProfilePresentation(user,json("photo_path" to "owner/photo.jpg","nin_last4" to "1234","identity_status" to "SUBMITTED")){path->signed=path;"https://private.example/signed-photo"}
  assertEquals("owner/photo.jpg",signed);assertEquals("https://private.example/signed-photo",restored.photoUrl);assertEquals("1234",restored.ninLast4);assertEquals("SUBMITTED",restored.identityStatus)
  val removed=accountProfilePresentation(restored,json()){error("No signing request expected")}
  assertEquals("",removed.photoUrl)
 }
 @Test fun signingFailureDoesNotFailLoginOrLeakTheStoragePath()=runBlocking {
  val user=User(1,"Test","","qa@example.test","avatar",false)
  val restored=accountProfilePresentation(user,json("photo_path" to "private/path")){error("Storage offline")}
  assertEquals("",restored.photoUrl);assertEquals("Test",restored.fullName)
 }
}
