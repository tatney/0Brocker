package com.homeapp.features.services.booking2

import com.homeapp.core.theme.ServicesBrand

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.IconBack
import com.homeapp.core.model.categoryIcon
import com.homeapp.core.model.serviceCategory
import com.homeapp.core.widgets.AppAvatar
import com.homeapp.core.theme.kRadiusMD
import com.homeapp.core.theme.kSpaceMD
import com.homeapp.core.theme.kSpaceSM
import com.homeapp.core.theme.kSurface
import com.homeapp.core.widgets.AppCard
import com.homeapp.core.widgets.CTAButton
import com.homeapp.core.widgets.TagBadge

data class RequestUiState(
    val destinationLat: Double? = null,
    val destinationLng: Double? = null,
    val savedPlaceLabel: String? = null,
    val feeAccepted: Boolean = false,
    val description: String = "",
    val photos: List<com.homeapp.data.cloud.ServicePhoto> = emptyList(),
    val serviceSubType: String = "General",
    val locationText: String = "Kampala, Uganda",
    val urgency: String = "NOW",
    val scheduledDate: String = "",
    val scheduledTime: String = "",
    val isBusy: Boolean = false,
    val requestSaved: Boolean = false,
    val error: String? = null,
) {
    val canSubmit: Boolean get() = description.trim().length >= 5 && locationText.isNotBlank() && feeAccepted && !isBusy
}

private val subTypes = listOf("Inspection", "Repair", "Installation", "Maintenance", "General")
private val urgencyOptions = listOf("NOW", "Schedule")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequestServiceScreen(
    onBack: () -> Unit,
    onSubmit: (Long) -> Unit,
    viewModel: RequestServiceViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val provider by viewModel.provider.collectAsState()
    val location by com.homeapp.features.services.map.UserLocation.point.collectAsState()
    val locationStatus by com.homeapp.features.services.map.UserLocation.status.collectAsState()
    val auth by com.homeapp.data.AppContainer.authRepository.observeSession().collectAsState(com.homeapp.data.model.AuthState.SignedOut)
    val userId=(auth as? com.homeapp.data.model.AuthState.SignedIn)?.user?.id
    val places=if(userId==null)emptyList() else com.homeapp.features.profile.PersonalDetailsStore.local(userId).places
    val fieldsEnabled = state.canEditDraft

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = kSpaceMD),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(IconBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text("Request Service", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }

            com.homeapp.core.widgets.BookingSteps(0)
            provider?.let {
                com.homeapp.features.coverage.CoveragePanel(
                    capability=it.category,
                    destination=requestDestination(state,com.homeapp.features.services.map.UserLocation.precisePoint()),
                    destinationMode=true,
                )
            }
            val p = provider
            if (p != null) {
                Spacer(Modifier.height(kSpaceMD))
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(kSpaceMD), verticalAlignment = Alignment.CenterVertically) {
                        AppAvatar(
                            name = p.name,
                            category = p.serviceCategory,
                            icon = p.categoryIcon,
                            size = 40.dp,
                        )
                        Spacer(Modifier.width(kSpaceSM))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Request from ${p.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(p.category, style = MaterialTheme.typography.labelMedium, color = ServicesBrand.Muted)
                        }
                        TagBadge(text = p.formatPrice(), foreground = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(Modifier.height(kSpaceMD))

            Text("Diagnostic visit fee: ${provider?.formatPrice() ?: "No eligible quote"}. Repair labour, parts and materials are excluded; approve a separate repair quote first.", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(checked = state.feeAccepted, onCheckedChange = viewModel::acceptFee, enabled=fieldsEnabled)
                Text("I understand the diagnostic fee and repair exclusions")
            }
            Text("What do you need help with?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(kSpaceSM))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(kSpaceSM), verticalArrangement = Arrangement.spacedBy(kSpaceSM)) {
                subTypes.forEach { type ->
                    val selected = type == state.serviceSubType
                    Box(
                        modifier = Modifier
                            .clip(kRadiusMD)
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer)
                            .clickable(enabled=fieldsEnabled) { viewModel.updateSubType(type) }
                            .padding(horizontal = kSpaceMD, vertical = kSpaceSM),
                    ) {
                        Text(type, style = MaterialTheme.typography.labelMedium, color = if (selected) kSurface else MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(Modifier.height(kSpaceMD))

            OutlinedTextField(
                enabled = fieldsEnabled,
                value = state.description,
                onValueChange = viewModel::updateDescription,
                modifier = Modifier.fillMaxWidth().height(120.dp),
                placeholder = { Text("Describe the issue in detail...", color = ServicesBrand.Muted) },
                shape = kRadiusMD,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, cursorColor = MaterialTheme.colorScheme.primary),
            )

            Spacer(Modifier.height(kSpaceMD))

            androidx.compose.material3.OutlinedButton(onClick = viewModel::pickPhotos, enabled = fieldsEnabled && state.photos.size < 5) { Text("Attach photos (${state.photos.size}/5)") }
            if(state.requestSaved) Text("Your request is already saved. These details and photos are locked; Send service request retries the remaining uploads without creating another booking.",style=MaterialTheme.typography.bodySmall)
            Text("Optional JPEG, PNG or WebP photos, up to 5 MB each.", style = MaterialTheme.typography.bodySmall)
            state.photos.forEachIndexed { index, photo ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    coil3.compose.AsyncImage(model = photo.bytes, contentDescription = photo.name, modifier = Modifier.height(60.dp).width(60.dp))
                    Text(photo.name, modifier = Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = { viewModel.removePhoto(index) },enabled=fieldsEnabled) { Text("Remove") }
                }
            }
            Text("When do you need the service?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(kSpaceSM))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(kSpaceSM)) {
                urgencyOptions.forEach { opt ->
                    val selected = opt == state.urgency
                    Box(
                        modifier = Modifier
                            .clip(kRadiusMD)
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer)
                            .clickable(enabled=fieldsEnabled) { viewModel.updateUrgency(opt) }
                            .padding(horizontal = kSpaceMD, vertical = kSpaceSM),
                    ) {
                        Text(opt, style = MaterialTheme.typography.labelMedium, color = if (selected) kSurface else MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(Modifier.height(kSpaceMD))

            if (state.urgency == "Schedule") {
                OutlinedTextField(value = state.scheduledDate, onValueChange = viewModel::updateScheduledDate, enabled=fieldsEnabled,
                    label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(kSpaceSM))
                OutlinedTextField(value = state.scheduledTime, onValueChange = viewModel::updateScheduledTime, enabled=fieldsEnabled,
                    label = { Text("Time (HH:mm), Kampala") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(kSpaceMD))
            }
            places.forEach{place->androidx.compose.material3.OutlinedButton(enabled=fieldsEnabled,onClick={viewModel.selectSavedPlace(place)}){Text("Use "+place.label+": "+place.address)}}
            state.savedPlaceLabel?.let{Text("Service destination: "+it+" (saved coordinates)",style=MaterialTheme.typography.bodyMedium)}
            Text("Service location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            androidx.compose.material3.OutlinedButton(onClick={viewModel.useCurrentLocation();com.homeapp.features.services.map.UserLocation.requestPrecise()},enabled=!state.isBusy && !state.requestSaved) { Text("Use current location") }
            Text(locationStatus,style=MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(kSpaceSM))
            OutlinedTextField(
                enabled = fieldsEnabled,
                value = state.locationText,
                onValueChange = viewModel::updateLocation,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Address, entrance and nearby landmark", color = ServicesBrand.Muted) },
                shape = kRadiusMD,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, cursorColor = MaterialTheme.colorScheme.primary),
            )

            state.error?.let {
                Spacer(Modifier.height(kSpaceSM))
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            }

            Spacer(Modifier.height(kSpaceMD))

            CTAButton(
                text = "Send service request",
                onClick = { viewModel.submit(onSubmit) },
                enabled = state.canSubmit,
            )
            Spacer(Modifier.height(kSpaceMD))
        }
    }
}
