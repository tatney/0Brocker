package com.homeapp.features.auth

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.homeapp.core.widgets.*
import com.homeapp.features.shell.BrandMark
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.theme.PoppinsFontFamily
import com.homeapp.core.theme.kPrimaryRed
import com.homeapp.core.theme.kPrimaryRedLight
import com.homeapp.core.theme.kRadiusLG
import com.homeapp.core.theme.kRadiusMD
import com.homeapp.core.theme.kSpaceLG
import com.homeapp.core.theme.kSpaceMD
import com.homeapp.core.theme.kSpaceSM
import com.homeapp.core.theme.kSpaceXL
import com.homeapp.core.theme.kSpaceXS
import com.homeapp.core.theme.kSurface
import com.homeapp.core.theme.kTextSecondary
import com.homeapp.core.widgets.CTAButton

/**
 * Root of the sign-in / sign-up + onboarding flow. Renders the current auth
 * step (sign-in, sign-up, profile) based on the view model, then hands off to
 * [onDone].
 */
@Composable
fun AuthFlow(onDone: () -> Unit, onBrowse: () -> Unit = {}) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel() }
    val state = viewModel.uiState.collectAsState()
    var privacy by remember {mutableStateOf(false)}
    if(privacy){com.homeapp.features.privacy.PrivacyCentre {privacy=false};return}
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick={privacy=true}){Text("Privacy")}
            TextButton(onClick = onBrowse, enabled = !state.value.isBusy) { Text("Continue browsing") }
        } },
        bottomBar = {
            state.value.error?.let { message ->
                AuthErrorBar(message = message, onDismiss = viewModel::dismissError)
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = kSpaceMD),
        ) {
            when (state.value.step) {
                AuthStep.SIGN_IN -> SignInStep(state.value, viewModel, onDone)
                AuthStep.SIGN_UP -> {
                    @OptIn(ExperimentalComposeUiApi::class)
                    BackHandler(onBack = viewModel::backToSignIn)
                    SignUpStep(state.value, viewModel, onDone)
                }
                AuthStep.RECOVERY, AuthStep.CONFIRM_EMAIL -> {
                    @OptIn(ExperimentalComposeUiApi::class)
                    BackHandler(onBack=viewModel::backToSignIn)
                    EmailCodeStep(state.value,viewModel)
                }
                AuthStep.ONBOARDING -> {
                    @OptIn(ExperimentalComposeUiApi::class)
                    BackHandler(onBack = viewModel::backToSignUp)
                    OnboardingStep(state.value, viewModel) {
                        viewModel.completeOnboarding(onDone)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthTitle(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(kSpaceXS))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = kTextSecondary,
        )
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onSubmit: (() -> Unit)? = null,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val password = keyboardType == KeyboardType.Password
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(placeholder, color = kTextSecondary) },
        trailingIcon = if (password) ({ TextButton(onClick = { passwordVisible = !passwordVisible }, enabled = enabled) { Text(if (passwordVisible) "Hide" else "Show") } }) else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { if (enabled) focus.moveFocus(FocusDirection.Down) },
            onDone = { if (enabled) { keyboard?.hide(); onSubmit?.invoke() } },
        ),
        shape = kRadiusMD,
        visualTransformation = if (password && passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else visualTransformation,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = kPrimaryRed,
            focusedLeadingIconColor = kPrimaryRed,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            cursorColor = kPrimaryRed,
        ),
        textStyle = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun SignInStep(
    state: AuthUiState,
    viewModel: AuthViewModel,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Surface(shape = RoundedCornerShape(28.dp), color = kPrimaryRedLight, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.background(Brush.linearGradient(listOf(kPrimaryRedLight, Color(0xFFFFF9F2)))).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { BrandMark(36); StitchText("0BROCKER", 18, weight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 10.dp)) }
                StitchText("A place to call home.\nA simpler way to live.", 24, weight = FontWeight.ExtraBold)
                StitchText("Properties · Home services · Payments", 11, StitchMuted)
            }
        }
        AuthEnvironmentNotice()
        AuthTitle("Welcome back", "Sign in to pick up where you left off.")
        state.notice?.let { Text(it,color=MaterialTheme.colorScheme.primary) }
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE7E9EF))) {
          Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AuthField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            placeholder = "Email address",
            keyboardType = KeyboardType.Email,
            enabled = !state.isBusy,
            imeAction = ImeAction.Next,
        )
        AuthField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            placeholder = "Password",
            keyboardType = KeyboardType.Password,
            visualTransformation = PasswordVisualTransformation(),
            enabled = !state.isBusy,
            onSubmit = { viewModel.signIn(onDone) },
        )
        CTAButton(
            text = if (state.isBusy) "Signing in…" else "Sign in",
            onClick = { viewModel.signIn(onDone) },
            enabled = state.email.isNotBlank() && state.password.length >= 6 && !state.isBusy,
        )
        if (state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if(com.homeapp.data.cloud.CloudRuntime.enabled) {
            TextButton(onClick={viewModel.openRecovery()},enabled=!state.isBusy) {Text("Forgot password?")}
            TextButton(onClick={viewModel.openRecovery(true)},enabled=!state.isBusy) {Text("Confirm email / resend code")}
        }
        StitchText("Your account keeps your saved homes, bookings and conversations together.", 11, StitchMuted)
          }
        }
        ToggleLink(
            prompt = "New here? ",
            action = "Create account",
            onClick = viewModel::toggleMode,
        )
        if(com.homeapp.data.cloud.CloudRuntime.preview) {
            Text("Offline test workspace - sample data, no live approvals or money.")
            Text("Test login: ${com.homeapp.data.PreviewTestAccount.EMAIL}\nPassword: ${com.homeapp.data.PreviewTestAccount.PASSWORD}", style = MaterialTheme.typography.bodySmall)
            for(role in listOf("Customer","Owner","Provider")) androidx.compose.material3.OutlinedButton(
                onClick={viewModel.testAccount(role,onDone)},enabled=!state.isBusy,modifier=Modifier.fillMaxWidth()
            ) {Text("Continue as test " + role.lowercase())}
        }
    }
}

@Composable
private fun EmailCodeStep(state: AuthUiState, viewModel: AuthViewModel) {
    val confirmation=state.step==AuthStep.CONFIRM_EMAIL
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        TextButton(onClick=viewModel::backToSignIn,enabled=!state.isBusy){Text("Back to sign in")}
        AuthTitle(if(confirmation) "Confirm your email" else "Reset your password","Request an email, then paste its original verification link without opening it, or enter its code. Links and codes expire and can only be used once.")
        AuthField(state.email,viewModel::onEmailChange,"Email address",KeyboardType.Email,enabled=!state.isBusy)
        OutlinedButton(onClick=viewModel::sendEmailCode,enabled=!state.isBusy && state.email.contains('@')){Text("Send verification email")}
        state.notice?.let {Text(it,style=MaterialTheme.typography.bodyMedium)}
        AuthField(state.emailCode,viewModel::onEmailCodeChange,"Email code or verification link",KeyboardType.Text,enabled=!state.isBusy)
        if(!confirmation) {
            AuthField(state.password,viewModel::onPasswordChange,"New password",KeyboardType.Password,PasswordVisualTransformation(),enabled=!state.isBusy)
            AuthField(state.passwordConfirmation,viewModel::onPasswordConfirmationChange,"Confirm new password",KeyboardType.Password,PasswordVisualTransformation(),enabled=!state.isBusy)
        }
        CTAButton(if(confirmation) "Confirm email" else "Change password",viewModel::finishEmailCode,enabled=!state.isBusy && state.emailCode.length>=6)
        if(state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun SignUpStep(
    state: AuthUiState,
    viewModel: AuthViewModel,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 32.dp),
        verticalArrangement = Arrangement.spacedBy(kSpaceLG),
    ) {
        AuthTitle(
            title = "Create your account",
            subtitle = "Choose a strong password to keep your account safe.",
        )
        AuthEnvironmentNotice()
        AuthField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            placeholder = "Email address",
            keyboardType = KeyboardType.Email,
            enabled = !state.isBusy,
            imeAction = ImeAction.Next,
        )
        AuthField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            placeholder = "Password (min 6 characters)",
            keyboardType = KeyboardType.Password,
            visualTransformation = PasswordVisualTransformation(),
            enabled = !state.isBusy,
            onSubmit = { viewModel.signUp(onDone) },
        )
        Spacer(Modifier.height(kSpaceSM))
        CTAButton(
            text = if (state.isBusy) "Creating account…" else "Create account",
            onClick = { viewModel.signUp(onDone) },
            enabled = state.email.isNotBlank() && state.password.length >= 6 && !state.isBusy,
        )
        ToggleLink(
            prompt = "Already have an account? ",
            action = "Sign in",
            onClick = viewModel::toggleMode,
        )
    }
}

@Composable
private fun AuthEnvironmentNotice() {
    val preview = com.homeapp.data.cloud.CloudRuntime.preview
    val live = com.homeapp.data.cloud.CloudRuntime.enabled
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(kRadiusLG)
            .background(kPrimaryRedLight)
            .padding(kSpaceSM),
    ) {
        Text(
            text = when {
                preview -> "PREVIEW · Offline sample data\nTest accounts stay on this device. Live account credentials do not sign in here."
                live -> "LIVE ACCOUNT\nUse an account registered in this app. Preview and demo accounts are separate. If you just registered, confirm your email before signing in."
                else -> "LOCAL WORKSPACE · Offline\nAccounts are stored on this device and are separate from live accounts."
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = kPrimaryRed,
        )
    }
}

@Composable
private fun ToggleLink(prompt: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = kTextSecondary,
        )
        Text(
            text = action,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(kSpaceXS),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = kPrimaryRed,
        )
    }
}

@Composable
private fun OnboardingStep(
    state: AuthUiState,
    viewModel: AuthViewModel,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = kSpaceXL),
        verticalArrangement = Arrangement.spacedBy(kSpaceLG),
    ) {
        AuthTitle(
            title = "Almost there",
            subtitle = "Tell us a little about yourself so we can personalise 0Brocker.",
        )
        Text("Choose your starting workspace. You can switch later.")
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            com.homeapp.features.marketplace.WorkspaceRole.entries.forEach {role ->
                androidx.compose.material3.FilterChip(selected=state.role==role,enabled=!state.isBusy,onClick={viewModel.chooseRole(role)},label={Text(role.name.lowercase())})
            }
        }
        AuthField(
            value = state.fullName,
            onValueChange = viewModel::onNameChange,
            placeholder = "Your full name",
            keyboardType = KeyboardType.Text,
            enabled = !state.isBusy,
        )

        Text(
            text = "Pick an avatar",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(kSpaceSM)) {
            AuthUiState.AVATAR_CHOICES.forEach { emoji ->
                val selected = emoji == state.avatarEmoji
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (selected) kPrimaryRedLight else MaterialTheme.colorScheme.surface)
                        .alpha(if (selected) 1f else 0.55f)
                        .clickable(enabled = !state.isBusy) { viewModel.selectAvatar(emoji) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(emoji, fontSize = 24.sp)
                }
            }
        }
        Spacer(Modifier.height(kSpaceSM))
        CTAButton(
            text = "Continue",
            onClick = onDone,
            enabled = state.fullName.isNotBlank() && !state.isBusy,
        )
    }
}

@Composable
private fun AuthErrorBar(message: String, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(kPrimaryRed, kRadiusLG)
            .padding(horizontal = kSpaceMD, vertical = kSpaceSM),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = kSurface,
            )
            IconButton(onClick = onDismiss) {
                Text("\u2715", color = kSurface, fontWeight = FontWeight.Bold)
            }
        }
    }
}
