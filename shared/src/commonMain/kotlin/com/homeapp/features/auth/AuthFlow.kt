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
import com.homeapp.core.theme.HiveBrand
import com.homeapp.core.theme.HiveBrandTheme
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
import com.homeapp.core.icons.IconBack

/**
 * Root of the sign-in / sign-up + onboarding flow. Renders the current auth
 * step (sign-in, sign-up, profile) based on the view model, then hands off to
 * [onDone].
 */
@Composable
fun AuthFlow(onDone: () -> Unit, onBrowse: () -> Unit = {}) {
    HiveBrandTheme { AuthFlowContent(onDone,onBrowse) }
}

@Composable
private fun AuthFlowContent(onDone: () -> Unit, onBrowse: () -> Unit) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel() }
    val state = viewModel.uiState.collectAsState()
    var privacy by remember {mutableStateOf(false)}
    if(privacy){com.homeapp.features.privacy.PrivacyCentre {privacy=false};return}
    Scaffold(
        containerColor = AuthCanvas,
        topBar = { Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(enabled=!state.value.isBusy,onClick={when(state.value.step){AuthStep.SIGN_IN->onBrowse();AuthStep.ONBOARDING->viewModel.backToSignUp();else->viewModel.backToSignIn()}}){Icon(IconBack,"Back",tint=AuthAccent)}
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onBrowse, enabled = !state.value.isBusy) { Text("Browse Hive",color=AuthAccent) }
        } },
        bottomBar = {
            state.value.error?.takeIf {state.value.step !in listOf(AuthStep.SIGN_IN,AuthStep.SIGN_UP)}?.let { message ->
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
                AuthStep.SIGN_IN -> SignInStep(state.value, viewModel, onDone){privacy=true}
                AuthStep.SIGN_UP -> {
                    @OptIn(ExperimentalComposeUiApi::class)
                    BackHandler {if(!state.value.isBusy)viewModel.backToSignIn()}
                    SignUpStep(state.value, viewModel, onDone){privacy=true}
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
internal fun AuthField(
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
        label = { Text(placeholder) },
        placeholder = if(keyboardType==KeyboardType.Email) ({Text("you@example.com")}) else null,
        trailingIcon = if (password) ({ TextButton(onClick = { passwordVisible = !passwordVisible }, enabled = enabled) { Text(if (passwordVisible) "Hide" else "Show",color=AuthAccent) } }) else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { if (enabled) focus.moveFocus(FocusDirection.Down) },
            onDone = { if (enabled) { keyboard?.hide(); onSubmit?.invoke() } },
        ),
        shape = RoundedCornerShape(14.dp),
        visualTransformation = if (password && passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else visualTransformation,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AuthAccent,
            focusedLeadingIconColor = AuthAccent,
            focusedLabelColor = AuthAccent,
            unfocusedLabelColor = AuthMuted,
            unfocusedBorderColor = com.homeapp.core.theme.AccountPalette.Border,
            focusedContainerColor = com.homeapp.core.theme.AccountPalette.Input,
            unfocusedContainerColor = com.homeapp.core.theme.AccountPalette.Input,
            cursorColor = AuthAccent,
        ),
        textStyle = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun EmailCodeStep(state: AuthUiState, viewModel: AuthViewModel) {
    val confirmation=state.step==AuthStep.CONFIRM_EMAIL
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        TextButton(onClick=viewModel::backToSignIn,enabled=!state.isBusy){Text("Back to sign in")}
        AuthTitle(if(confirmation) "Confirm your email" else "Reset your password","Enter the 6-digit code from your email. Codes expire and can only be used once.")
        AuthField(state.email,viewModel::onEmailChange,"Email address",KeyboardType.Email,enabled=!state.isBusy)
        OutlinedButton(onClick=viewModel::sendEmailCode,enabled=!state.isBusy && state.email.contains('@')){Text("Send verification code")}
        state.notice?.let {Text(it,style=MaterialTheme.typography.bodyMedium)}
        AuthField(state.emailCode,viewModel::onEmailCodeChange,"6-digit email code",KeyboardType.Number,enabled=!state.isBusy)
        if(!confirmation) {
            AuthField(state.password,viewModel::onPasswordChange,"New password",KeyboardType.Password,PasswordVisualTransformation(),enabled=!state.isBusy)
            AuthField(state.passwordConfirmation,viewModel::onPasswordConfirmationChange,"Confirm new password",KeyboardType.Password,PasswordVisualTransformation(),enabled=!state.isBusy)
        }
        CTAButton(if(confirmation) "Confirm email" else "Change password",viewModel::finishEmailCode,enabled=!state.isBusy && state.emailCode.length==6)
        if(state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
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
            subtitle = "Tell us a little about yourself so we can personalise Hive.",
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
