package com.homeapp.data.cloud

import com.homeapp.data.model.*
import com.homeapp.data.repository.*
import com.homeapp.db.HomeAppDatabase
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*

class CloudAuthRepository(private val db: HomeAppDatabase): AuthRepository {
    private val recovery=AccountRecovery(SupabaseGateway::recoveryRequest)
    override suspend fun sendEmailCode(email: String, confirmation: Boolean): Result<Unit> = runCatching { recovery.send(email,confirmation) }
    override suspend fun confirmEmail(email: String, code: String): Result<Unit> = runCatching { recovery.confirm(email,code) }
    override suspend fun resetPassword(email: String, code: String, password: String): Result<Unit> = runCatching { recovery.reset(email,code,password) }
    private val state=MutableStateFlow<AuthState>(AuthState.SignedOut)
    override fun observeSession(): Flow<AuthState> = state.asStateFlow()
    suspend fun restore() { if(SupabaseGateway.restore()) runCatching { profile() }.onFailure {SupabaseGateway.clear()} }
    private suspend fun profile(): SignInResult {
        val p=SupabaseGateway.rpc("ensure_my_profile").jsonObject
        val id=1000000000000L+p.long("id")
        val details=runCatching{SupabaseGateway.rpc("my_account_details",reportError=false).jsonObject}.getOrElse{if(it is kotlinx.coroutines.CancellationException)throw it;json()}
        val user=accountProfilePresentation(User(id,p.string("full_name"),p.string("phone"),p.string("email"),p.string("avatar_emoji","🙂"),p.bool("is_professional")),details,SupabaseGateway::avatarUrl)
        val q=db.homeAppDatabaseQueries
        if(q.selectAllUsers().executeAsList().none {it.id==id}) q.insertUser(id,user.fullName,user.phone,user.email,user.avatarEmoji,0,"")
        else q.updateUserProfile(user.fullName,user.avatarEmoji,id)
        state.value=AuthState.SignedIn(user,user.fullName.isNotBlank())
        return SignInResult(user,user.fullName.isNotBlank())
    }
    override suspend fun signIn(email: String,password: String): Result<SignInResult> = runCatching {
        SupabaseGateway.acceptSession(SupabaseGateway.auth("token?grant_type=password",json("email" to email.trim(),"password" to password)).jsonObject)
        profile()
    }.onFailure { state.value=AuthState.SignedOut;SupabaseGateway.clear() }
    override suspend fun signUp(email: String,password: String): Result<Unit> = runCatching {
        val result=SupabaseGateway.auth("signup",json("email" to email.trim(),"password" to password)).jsonObject
        if(result.string("access_token").isNotBlank()) {SupabaseGateway.acceptSession(result);profile()}
        Unit
    }
    override suspend fun signUp(email:String,password:String,details:com.homeapp.features.auth.RegistrationDetails):Result<Unit> = runCatching {
        val clean=details.validated()
        check(SupabaseGateway.usernameAvailable(clean.username)){"This username is already taken"}
        val personal=kotlinx.serialization.json.Json.encodeToJsonElement(com.homeapp.features.profile.PersonalDetails.serializer(),clean.personal(email.trim()))
        val result=SupabaseGateway.auth("signup",json("email" to email.trim(),"password" to password,"data" to json("signup_profile" to personal))).jsonObject
        if(result.string("access_token").isNotBlank()){SupabaseGateway.acceptSession(result);profile()}
        Unit
    }
    override suspend fun completeOnboarding(fullName: String,avatarEmoji: String) {
        SupabaseGateway.rpc("update_my_profile",json("p_name" to fullName,"p_avatar" to avatarEmoji));profile()
    }
    override suspend fun refreshProfile():Result<Unit> = runCatching{profile();Unit}
    override suspend fun updateProfile(name: String,phone: String): Result<Unit> = runCatching {
        SupabaseGateway.rpc("update_my_contact",json("p_name" to com.homeapp.features.profile.ProfileValidation.name(name),"p_phone" to com.homeapp.features.profile.ProfileValidation.phone(phone)));profile();Unit
    }
    override suspend fun updatePhoto(photo: ServicePhoto?): Result<Unit> = runCatching {
        val old=SupabaseGateway.rpc("my_account_details").jsonObject.string("photo_path")
        val path=if(photo==null) "" else SupabaseGateway.uploadAvatar(photo)
        try {SupabaseGateway.rpc("set_my_profile_photo",json("p_path" to path))} catch(e: Exception) {if(path.isNotBlank())runCatching{SupabaseGateway.removeAvatar(path)};throw e}
        profile()
        if(old.isNotBlank() && old!=path)runCatching{SupabaseGateway.removeAvatar(old)}
        Unit
    }
    override suspend fun submitIdentity(nin: String): Result<Unit> = runCatching {
        val clean=com.homeapp.features.profile.ProfileValidation.nin(nin)
        SupabaseGateway.function("account-profile",json("action" to "submit-nin","nin" to clean,"consent" to true));profile();Unit
    }
    override suspend fun deleteAccount(password: String): Result<Unit> = runCatching {
        require(password.isNotBlank()) { "Enter your current password" }
        val result=SupabaseGateway.function("account-profile",json("action" to "delete-account","password" to password,"confirmation" to "DELETE")).jsonObject
        check(result.bool("deleted")) { "Your account was not deleted. Please retry." }
        com.homeapp.features.chat.VoiceCalls.media?.disconnect()
        SupabaseGateway.clear();state.value=AuthState.SignedOut
        Unit
    }
    override suspend fun signOut() {
        try { runCatching {SupabaseGateway.logout()} } finally { SupabaseGateway.clear();state.value=AuthState.SignedOut }
    }
}

/** Never expose a private object path as an image URL. */
internal suspend fun accountProfilePresentation(user:User,details:JsonObject,signPhoto:suspend (String)->String):User {
 val path=details.string("photo_path")
 val photo=if(path.isBlank()) "" else try {signPhoto(path)} catch(e:kotlinx.coroutines.CancellationException){throw e} catch(_:Exception){""}
 return user.copy(photoUrl=photo,ninLast4=details.string("nin_last4"),identityStatus=details.string("identity_status","NOT_SUBMITTED"))
}
