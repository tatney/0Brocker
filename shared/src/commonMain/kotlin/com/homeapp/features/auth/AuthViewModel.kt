package com.homeapp.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homeapp.data.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Ordered steps of the sign-in / onboarding flow. */
enum class AuthStep { SIGN_IN, SIGN_UP, ONBOARDING, RECOVERY, CONFIRM_EMAIL }

data class AuthUiState(
    val step: AuthStep = AuthStep.SIGN_IN,
    val role: com.homeapp.features.marketplace.WorkspaceRole = com.homeapp.features.marketplace.WorkspaceRole.CUSTOMER,
    val email: String = "",
    val password: String = "",
    val fullName: String = "",
    val firstName:String="", val lastName:String="", val username:String="",
    val dateOfBirth:String="", val sex:String="", val locationPreferences:String="",
    val avatarEmoji: String = DEFAULT_AVATAR,
    val isBusy: Boolean = false,
    val locating:Boolean=false,
    val error: String? = null,
    val emailCode: String = "",
    val passwordConfirmation: String = "",
    val notice: String? = null,
) {
    companion object {
        val AVATAR_CHOICES = listOf("🙂", "🧑", "👩", "🧔", "👩‍🦰", "🧑‍🦱")
        const val DEFAULT_AVATAR = "🙂"
    }
}

/** Drives the sign-in → sign-up → onboarding auth flow. */
class AuthViewModel : ViewModel() {

    private val repo = AppContainer.authRepository

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun chooseRole(role: com.homeapp.features.marketplace.WorkspaceRole) { _uiState.update {it.copy(role=role)} }
    fun testAccount(role: String, onDone: () -> Unit) {
        if(!com.homeapp.data.cloud.CloudRuntime.preview) return
        _uiState.update {it.copy(
            email=if(role=="Customer") com.homeapp.data.PreviewTestAccount.EMAIL else role.lowercase()+"@test.0brocker.app",
            password=if(role=="Customer") com.homeapp.data.PreviewTestAccount.PASSWORD else "HomeTest!2026",
        )}
        signIn(onDone)
    }
    fun onFirstNameChange(value:String)=_uiState.update{it.copy(firstName=value.take(40),error=null)}
    fun onLastNameChange(value:String)=_uiState.update{it.copy(lastName=value.take(40),error=null)}
    fun onUsernameChange(value:String)=_uiState.update{it.copy(username=value.trim().take(24),error=null)}
    fun onBirthChange(value:String)=_uiState.update{it.copy(dateOfBirth=value.take(10),error=null)}
    fun onSexChange(value:String)=_uiState.update{it.copy(sex=value,error=null)}
    fun useCurrentLocation() {
        if(_uiState.value.locating || _uiState.value.isBusy)return
        _uiState.update{it.copy(locating=true,error=null)}
        viewModelScope.launch {
            runCatching {
                val location=com.homeapp.features.services.map.UserLocation
                val requested=com.homeapp.core.time.currentTimeEpochSeconds()
                location.request()
                val point=kotlinx.coroutines.withTimeout(25000L){kotlinx.coroutines.flow.combine(location.point,location.fixEpoch){point,time->point?.takeIf{time>=requested-60}}.first{it!=null}}!!
                val area=RegistrationLocation.areaName(point.lat,point.lng)?.trim()?.takeIf{it.length in 2..80}?:error("Could not find your town or area. Enter it manually.")
                _uiState.update{current->val areas=(current.locationPreferences.split(',').map{it.trim()}.filter{it.isNotBlank()}+area).distinct();require(areas.size<=5){"You can select up to five areas"};current.copy(locationPreferences=areas.joinToString(", "),locating=false)}
            }.onFailure{e->_uiState.update{it.copy(locating=false,error=if(e is kotlinx.coroutines.TimeoutCancellationException) "Location was unavailable. Allow location access or enter your area manually." else e.message?:"Enter your area manually.")}}
        }
    }
    fun onLocationsChange(value:String)=_uiState.update{it.copy(locationPreferences=value.take(404),error=null)}
    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value.trim(), error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun openRecovery(confirmation: Boolean = false) {
        _uiState.update { it.copy(step=if(confirmation) AuthStep.CONFIRM_EMAIL else AuthStep.RECOVERY,password="",passwordConfirmation="",emailCode="",error=null,notice=null) }
    }
    fun onEmailCodeChange(value: String) = _uiState.update {it.copy(emailCode=value.filter{it in '0'..'9'}.take(6),error=null)}
    fun onPasswordConfirmationChange(value: String) = _uiState.update {it.copy(passwordConfirmation=value,error=null)}
    fun sendEmailCode() {
        val s=_uiState.value
        if(s.isBusy) return
        _uiState.update {it.copy(isBusy=true,error=null,notice=null)}
        viewModelScope.launch {
            repo.sendEmailCode(s.email,s.step==AuthStep.CONFIRM_EMAIL)
                .onSuccess {_uiState.update {it.copy(isBusy=false,notice="If this address is eligible, a 6-digit code has been sent. Check your spam folder too.")}}
                .onFailure {e->_uiState.update {it.copy(isBusy=false,error=e.message?:"Unable to send code")}}
        }
    }
    fun finishEmailCode() {
        val s=_uiState.value
        if(s.isBusy) return
        if(!Regex("[0-9]{6}").matches(s.emailCode)){_uiState.update{it.copy(error="Enter the 6-digit code from your email")};return}
        if(s.step==AuthStep.RECOVERY && (s.password.length<8 || s.password!=s.passwordConfirmation)) {
            _uiState.update {it.copy(error="Use at least 8 characters and enter the same new password twice")};return
        }
        _uiState.update {it.copy(isBusy=true,error=null)}
        viewModelScope.launch {
            val result=if(s.step==AuthStep.CONFIRM_EMAIL) repo.confirmEmail(s.email,s.emailCode) else repo.resetPassword(s.email,s.emailCode,s.password)
            result.onSuccess {_uiState.update {it.copy(step=AuthStep.SIGN_IN,isBusy=false,password="",passwordConfirmation="",emailCode="",notice=if(s.step==AuthStep.CONFIRM_EMAIL) "Email confirmed. Sign in to continue." else "Password changed. Sign in with your new password.")}}
                .onFailure {e->_uiState.update {it.copy(isBusy=false,error=e.message?:"Code could not be verified. Request a new code.")}}
        }
    }

    fun toggleMode() {
        _uiState.update {
            it.copy(
                step = if (it.step == AuthStep.SIGN_IN) AuthStep.SIGN_UP else AuthStep.SIGN_IN,
                error = null,
            )
        }
    }

    fun signIn(onDone: () -> Unit) {
        val state = _uiState.value
        val email = state.email.trim()
        if (email.isBlank() || !email.contains("@")) {
            _uiState.update { it.copy(error = "Please enter a valid email address") }
            return
        }
        if (state.password.length < 6) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters") }
            return
        }
        _uiState.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            repo.signIn(email, state.password)
                .onSuccess { result ->
                    _uiState.update { it.copy(isBusy = false) }
                    if (result.isOnboarded) onDone() else {
                        _uiState.update { it.copy(step = AuthStep.ONBOARDING) }
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isBusy = false, error = signInErrorMessage(e.message, com.homeapp.data.cloud.CloudRuntime.enabled)) }
                }
        }
    }

    fun signUp(onDone: () -> Unit) {
        val state = _uiState.value
        val email = state.email.trim()
        val details=runCatching{validateRegistration(email,state.password,state.passwordConfirmation,RegistrationDetails(state.firstName,state.lastName,state.username,state.dateOfBirth,state.sex,state.locationPreferences.split(',')))}
            .getOrElse{e->_uiState.update{it.copy(error=e.message)};return}
        _uiState.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            repo.signUp(email, state.password,details)
                .onSuccess {
                    val signedIn=repo.observeSession().first() is com.homeapp.data.model.AuthState.SignedIn
                    _uiState.update { it.copy(isBusy = false, step = if(signedIn) AuthStep.SIGN_IN else AuthStep.CONFIRM_EMAIL,password="",passwordConfirmation="",fullName=details.fullName,notice=if(signedIn) null else "Enter the 6-digit code sent to your email address.") }
                    if(signedIn) onDone()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isBusy = false, error = e.message ?: "Unable to create account") }
                }
        }
    }

    fun backToSignUp() {
        _uiState.update { it.copy(step = AuthStep.SIGN_UP, error = null, isBusy = false) }
    }

    fun backToSignIn() {
        _uiState.update { it.copy(step = AuthStep.SIGN_IN, error = null, isBusy = false) }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(fullName = value.take(24), error = null) }
    }

    fun selectAvatar(emoji: String) {
        _uiState.update { it.copy(avatarEmoji = emoji) }
    }

    /** Completes onboarding; on success navigates to the main app. */
    fun completeOnboarding(onDone: () -> Unit) {
        val name = _uiState.value.fullName.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(error = "Please tell us your name") }
            return
        }
        _uiState.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            runCatching {
                repo.completeOnboarding(_uiState.value.fullName.trim(), _uiState.value.avatarEmoji)
                val user=(repo.observeSession().first() as? com.homeapp.data.model.AuthState.SignedIn)?.user?:error("Sign in required")
                if(com.homeapp.data.cloud.CloudRuntime.enabled) com.homeapp.data.cloud.SupabaseGateway.write("marketplace_preferences",com.homeapp.data.cloud.json("user_id" to com.homeapp.data.cloud.SupabaseGateway.identity.value,"workspace" to _uiState.value.role.name))
                AppContainer.workspaceRepository.selectRole(user.id,_uiState.value.role)
            }
                .onSuccess { _uiState.update { it.copy(isBusy=false) };onDone() }
                .onFailure { failure->_uiState.update {it.copy(isBusy=false,error=failure.message)} }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }
}

internal fun signInErrorMessage(message: String?, live: Boolean): String {
    val invalid = message?.lowercase() in setOf("invalid login credentials", "invalid email or password")
    return when {
        invalid && live -> "Email or password not recognised. Use your live account; Preview and demo logins do not automatically work here. New account? Confirm your email, then try again."
        invalid -> "Email or password not recognised for this device's offline workspace. Live accounts are separate."
        else -> message ?: "Unable to sign in. Please try again."
    }
}
