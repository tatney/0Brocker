package com.homeapp.data.repository

import com.homeapp.core.time.currentTimeEpochSeconds

import com.homeapp.data.model.AuthState
import com.homeapp.data.model.User
import com.homeapp.data.security.PasswordHasher
import com.homeapp.db.HomeAppDatabase
import com.homeapp.db.Users
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class AuthRepositoryImpl(
    private val db: HomeAppDatabase,
) : AuthRepository {

    private val queries get() = db.homeAppDatabaseQueries

    private val _state = MutableStateFlow(loadInitialState())

    override fun observeSession(): Flow<AuthState> = _state.asStateFlow()

    override suspend fun signIn(email: String, password: String): Result<SignInResult> {
        ensureDemoAccountPassword()
        val normalized = normalize(email)
        val user = queries.selectUserByEmail(normalized).executeAsOneOrNull()?.toDomain()
            ?: return Result.failure(invalidCredentials())

        // All secrets are stored hashed; existing demo account gets its hash
        // filled in during the upgrade path, so compare against the stored hash.
        val expectedHash = PasswordHasher.hash(password, user.email ?: normalized)
        if (user.passwordHash.isBlank() || expectedHash != user.passwordHash) {
            return Result.failure(invalidCredentials())
        }

        val onboarded = user.fullName.isNotBlank()
        upsertSessionFor(user, isOnboarded = onboarded)
        _state.value = AuthState.SignedIn(user = user, isOnboarded = onboarded)
        return Result.success(SignInResult(user = user, isOnboarded = onboarded))
    }

    override suspend fun signUp(email: String, password: String): Result<Unit> {
        val normalized = normalize(email)
        if (queries.selectUserByEmail(normalized).executeAsOneOrNull() != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists"))
        }
        val user = createNewUser(normalized, password)
        upsertSessionFor(user, isOnboarded = false)
        _state.value = AuthState.SignedIn(user = user, isOnboarded = false)
        return Result.success(Unit)
    }

    override suspend fun signUp(email:String,password:String,details:com.homeapp.features.auth.RegistrationDetails):Result<Unit> = runCatching {
        val clean=details.validated()
        require(queries.settingByKey("username:"+clean.username).executeAsOneOrNull()==null){"This username is already taken"}
        signUp(email,password).getOrThrow()
        completeOnboarding(clean.fullName,"??")
        val user=currentUser()
        queries.saveSetting("personal:"+user.id,kotlinx.serialization.json.Json.encodeToString(com.homeapp.features.profile.PersonalDetails.serializer(),clean.personal(email.trim())))
        queries.saveSetting("username:"+clean.username,user.id.toString())
    }

    override suspend fun completeOnboarding(fullName: String, avatarEmoji: String) {
        val session = queries.selectActiveSession().executeAsOneOrNull() ?: return
        val email = session.email ?: return
        val user = queries.selectUserByEmail(email).executeAsOneOrNull()?.toDomain() ?: return
        queries.updateUserProfile(full_name = fullName, avatar_emoji = avatarEmoji, id = user.id)
        queries.upsertSession(
            id = 1,
            user_id = user.id,
            phone = user.phone,
            email = user.email,
            otp_code = "",
            otp_expires_epoch = session.otp_expires_epoch,
            is_onboarded = 1,
        )
        _state.value = AuthState.SignedIn(
            user = user.copy(fullName = fullName, avatarEmoji = avatarEmoji),
            isOnboarded = true,
        )
    }

    private fun currentUser(): User = (_state.value as? AuthState.SignedIn)?.user ?: error("Sign in first")
    private fun refreshUser(user: User) {
        val d=queries.profileDetails(user.id).executeAsOneOrNull()
        _state.value=AuthState.SignedIn(user.copy(photoUrl=d?.photo_path.orEmpty(),ninLast4=d?.nin_last4.orEmpty(),identityStatus=d?.identity_status ?: "NOT_SUBMITTED"),true)
    }
    override suspend fun updateProfile(name: String,phone: String): Result<Unit> = runCatching {
        val user=currentUser()
        val cleanName=com.homeapp.features.profile.ProfileValidation.name(name)
        val cleanPhone=com.homeapp.features.profile.ProfileValidation.phone(phone)
        db.transaction {
            queries.updateUserContact(cleanName,cleanPhone,user.id)
            upsertSessionFor(user.copy(fullName=cleanName,phone=cleanPhone),true)
        }
        refreshUser(user.copy(fullName=cleanName,phone=cleanPhone))
    }
    override suspend fun updatePhoto(photo: com.homeapp.data.cloud.ServicePhoto?): Result<Unit> = runCatching {
        val user=currentUser();val old=queries.profileDetails(user.id).executeAsOneOrNull()
        if(photo!=null) require(photo.bytes.size in 1..5*1024*1024 && photo.mime in listOf("image/jpeg","image/png","image/webp")) { "Choose a JPEG, PNG or WebP up to 5 MB" }
        val path=if(photo==null) "" else com.homeapp.features.profile.ProfilePlatform.savePhoto(user.id,photo)
        queries.saveProfileDetails(user.id,path,old?.nin_last4.orEmpty(),old?.identity_status ?: "NOT_SUBMITTED")
        refreshUser(user)
        if(!old?.photo_path.isNullOrBlank() && old?.photo_path!=path) com.homeapp.features.profile.ProfilePlatform.removePhoto(old!!.photo_path)
    }
    override suspend fun submitIdentity(nin: String): Result<Unit> = runCatching {
        val user=currentUser();val clean=com.homeapp.features.profile.ProfileValidation.nin(nin)
        com.homeapp.features.profile.ProfilePlatform.saveNin(user.id,clean)
        val old=queries.profileDetails(user.id).executeAsOneOrNull()
        queries.saveProfileDetails(user.id,old?.photo_path.orEmpty(),clean.takeLast(4),"PREVIEW_PENDING")
        refreshUser(user)
    }
    override suspend fun deleteAccount(password: String): Result<Unit> = runCatching {
        val user=currentUser()
        require(password.isNotBlank() && PasswordHasher.hash(password,user.email.orEmpty())==user.passwordHash) { "Enter your current password to delete this account" }
        val registration=runCatching{kotlinx.serialization.json.Json.decodeFromString(com.homeapp.features.profile.PersonalDetails.serializer(),queries.settingByKey("personal:"+user.id).executeAsOneOrNull()?:"{}")}.getOrNull()
        val ownedProperties=queries.ownedPropertyIds(user.id).executeAsList()
        val ownTourContent=queries.selectAllProperties().executeAsList().filter{it.id in ownedProperties}.map{it.tour_media} + queries.verificationByUser(user.id).executeAsList().map{it.payload}
        val tourIds=ownTourContent.flatMap{value->Regex("local:([a-f0-9-]{36})").findAll(value).map{it.groupValues[1]}.toList()}.distinct()
        com.homeapp.features.profile.ProfilePlatform.removePrivateFiles(queries.bookingPhotosByUser(user.id).executeAsList())
        com.homeapp.features.profile.ProfilePlatform.clearAccount(user.id)
        db.transaction {
            val id=user.id
            queries.removeUserFeedback(id);queries.removeUserFeedbackEvents(id);queries.removeUserReviews(id)
            queries.removeUserBookingPhotos(id);queries.removeUserQuotes(id);queries.removeUserBookings(id)
            queries.removeUserPreviewDeposits(id)
            queries.removeUserWalletTransactions(id);queries.removeUserWallets(id);queries.removeUserServiceBookings(id)
            queries.removeUserNotes(id);queries.removeUserSearches(id);queries.removeUserWorkspace(id)
            queries.removeUserBusiness(id);queries.removeUserManagement(id);queries.removeUserPlanInterest(id)
            queries.removeUserTraining(id);queries.removeUserVerifications(id);queries.removeUserSuggestions(id)
            queries.removeUserMessages(id,id);queries.removeUserConversations(id,id)
            queries.removeUserInvitations(id);queries.removeUserRoutes(id);queries.removeUserPropertyOwners(id)
            ownedProperties.forEach{propertyId->queries.deleteFavorite(propertyId);queries.removeOwnedProperty(propertyId)}
            tourIds.forEach{asset->if(queries.remainingTourReferences(asset).executeAsOne()==0L)queries.removeLocalTourAsset(asset)}
            registration?.username?.takeIf{it.isNotBlank()}?.let{queries.removePersonalDetails("username:"+it)}
            queries.removePersonalDetails("personal:"+id);queries.removeProfileDetails(id);queries.removeUserSessions(id)
            queries.markDeletedPreviewAccount(deletedPreviewMarker(user.email.orEmpty()));queries.removeUserRecord(id)
        }
        _state.value=AuthState.SignedOut
    }

    override suspend fun signOut() {
        queries.clearSessions()
        _state.value = AuthState.SignedOut
    }

    private fun loadInitialState(): AuthState {
        val session = queries.selectActiveSession().executeAsOneOrNull() ?: return AuthState.SignedOut
        val email = session.email ?: return AuthState.SignedOut
        val user = queries.selectUserByEmail(email).executeAsOneOrNull()?.toDomain()
            ?: return AuthState.SignedOut
        return AuthState.SignedIn(user = user, isOnboarded = session.is_onboarded == 1L)
    }

    private fun upsertSessionFor(user: User, isOnboarded: Boolean) {
        queries.clearSessions()
        queries.upsertSession(
            id = 1,
            user_id = user.id,
            phone = user.phone,
            email = user.email,
            otp_code = "",
            otp_expires_epoch = currentTimeEpochSeconds(),
            is_onboarded = if (isOnboarded) 1L else 0L,
        )
    }

    private fun createNewUser(email: String, password: String): User {
        val id = queries.userMaxId().executeAsOne() + 1
        val user = User(
            id = id,
            fullName = "",
            phone = "",
            email = email,
            avatarEmoji = DEFAULT_AVATAR,
            isProfessional = false,
        )
        queries.insertUser(
            id = user.id,
            full_name = user.fullName,
            phone = user.phone,
            email = user.email,
            avatar_emoji = user.avatarEmoji,
            is_professional = 0,
            password_hash = PasswordHasher.hash(password, email),
        )
        return user
    }

    /**
     * Databases seeded before the email/password migration stored the demo
     * account with an empty password hash. Backfill the known demo password so
     * existing installs keep working.
     */
    private fun ensureDemoAccountPassword() {
        val demo = queries.selectUserByEmail(DEMO_EMAIL).executeAsOneOrNull() ?: return
        if (demo.password_hash.isBlank()) {
            queries.updateUserPassword(
                password_hash = PasswordHasher.hash(DEMO_PASSWORD, DEMO_EMAIL),
                id = demo.id,
            )
        }
    }

    private fun normalize(email: String): String = email.trim().lowercase()

    private fun invalidCredentials() = IllegalArgumentException("Invalid email or password")

    private fun Users.toDomain() = User(
        id = id,
        fullName = full_name,
        phone = phone,
        email = email,
        avatarEmoji = avatar_emoji,
        isProfessional = is_professional == 1L,
        passwordHash = password_hash,
        photoUrl = queries.profileDetails(id).executeAsOneOrNull()?.photo_path.orEmpty(),
        ninLast4 = queries.profileDetails(id).executeAsOneOrNull()?.nin_last4.orEmpty(),
        identityStatus = queries.profileDetails(id).executeAsOneOrNull()?.identity_status ?: "NOT_SUBMITTED",
    )

    private companion object {
        const val DEMO_EMAIL = "arjun@homeapp.in"
        const val DEMO_PASSWORD = "password123"
        const val DEFAULT_AVATAR = "🙂"
    }
}

internal fun deletedPreviewMarker(email: String): String = PasswordHasher.hash(email.trim().lowercase(),"deleted-preview-account")
