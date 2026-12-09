package com.homeapp.features.property

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.homeapp.core.widgets.AppTopBar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.IconBack
import com.homeapp.core.model.assetIcon
import com.homeapp.core.model.assetStyle
import com.homeapp.core.model.colors
import com.homeapp.core.widgets.AppAvatar
import com.homeapp.core.widgets.AppStateIcon
import com.homeapp.core.icons.IconBookmark
import com.homeapp.core.icons.IconChat
import com.homeapp.core.icons.IconLocationPin
import com.homeapp.core.icons.IconPhone
import com.homeapp.core.map.MapContract
import com.homeapp.core.map.MapPoint
import com.homeapp.core.map.MapUi
import com.homeapp.core.map.StaticMapPlaceholder
import com.homeapp.core.theme.kAccentTeal
import com.homeapp.core.theme.kPrimaryRed
import com.homeapp.core.theme.kRadiusLG
import com.homeapp.core.theme.kRadiusXL
import com.homeapp.core.theme.kSpaceLG
import com.homeapp.core.theme.kSpaceMD
import com.homeapp.core.theme.kSpaceSM
import com.homeapp.core.theme.kSpaceXS
import com.homeapp.core.theme.kTealLight
import com.homeapp.core.theme.kTextSecondary
import com.homeapp.core.widgets.StitchText
import com.homeapp.core.widgets.StitchPill
import com.homeapp.core.widgets.StitchInk
import com.homeapp.core.widgets.StitchMuted
import com.homeapp.core.widgets.LocalAccountAction
import com.homeapp.core.widgets.AppCard
import com.homeapp.core.widgets.CTAButton
import com.homeapp.core.widgets.OutlineButton
import com.homeapp.core.widgets.StarRating
import com.homeapp.core.widgets.TagBadge
import com.homeapp.data.model.Property

/** Full-screen property detail rendered via navigation. */
@Composable
fun PropertyDetailScreen(
    onBack: () -> Unit,
    onOpenThread: (Long) -> Unit = {},
    mapContract: MapContract = StaticMapPlaceholder,
    viewModel: PropertyDetailViewModel = viewModel(),
    onMap: () -> Unit = {},
) {
    val accountAction = LocalAccountAction.current
    val property by viewModel.property.collectAsState()
    val saved by viewModel.isSaved.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isContacting by viewModel.isContacting.collectAsState()
    val error by viewModel.error.collectAsState()
    error?.let { message -> AlertDialog(onDismissRequest={viewModel.error.value=null},title={Text("Unable to complete action")},text={Text(message)},confirmButton={TextButton(onClick={viewModel.error.value=null}){Text("Close")}}) }
    var showContact by remember { mutableStateOf(false) }
    if (showContact) AlertDialog(onDismissRequest = { showContact = false }, title = { Text("Direct owner contact") },
        text = { Text(if(com.homeapp.data.cloud.CloudRuntime.enabled) "Send a direct enquiry to this listing's owner. Calling is not connected." else "This is an offline test conversation between the sample customer and owner accounts.") },
        confirmButton = { TextButton(onClick = { showContact = false; viewModel.messageOwner(onOpenThread) }) { Text(if(com.homeapp.data.cloud.CloudRuntime.enabled) "Message owner" else "Test conversation") } },
        dismissButton = { TextButton(onClick = { showContact = false }) { Text("Close") } })

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (property != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .navigationBarsPadding()
                        .padding(horizontal = kSpaceMD, vertical = kSpaceSM),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(kSpaceSM)) {
                        OutlineButton(
                            text = "Contact",
                            onClick = { accountAction("contact a property owner") { showContact = true } },
                            icon = IconPhone,
                            modifier = Modifier.weight(1f),
                        )
                        CTAButton(
                            text = "Message owner",
                            enabled = !isContacting,
                            onClick = { accountAction("message a property owner") { viewModel.messageOwner(onOpenThread) } },
                            icon = IconChat,
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        val p = property
        if (p == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) Text("Loading listing…", style = MaterialTheme.typography.bodyLarge)
                else com.homeapp.core.widgets.EmptyState("Listing unavailable",subtitle="It may have been removed or is no longer published.",actionLabel="Back to properties",onAction=onBack)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(bottom = kSpaceSM),
        ) {
            item { HeroHeader(p, saved, { accountAction("save this home") { viewModel.onToggleFavorite() } }, onBack) }
            item { PriceBanner(p) }
            if (p.assetType == "HOUSE" || p.virtualTourUrl != null || p.tourMedia != "[]") item { PropertyPreviewCard(p.virtualTourUrl,p.tourMedia) }
            item { AmenitiesSection(p) }
            item { DescriptionSection(p) }
            item { MapSection(p, mapContract,onMap) }
            item { LandlordCard(p) }
        }
    }
}

@Composable
private fun HeroHeader(
    property: Property,
    saved: Boolean,
    onToggleSave: () -> Unit,
    onBack: () -> Unit,
) {
    Column {
        AppTopBar("Property Details",onBack=onBack)
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            StitchPill("ZERO BROKERAGE · DIRECT OWNER",MaterialTheme.colorScheme.primary,MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
            IconButton(onClick=onToggleSave) {Icon(IconBookmark,if(saved)"Remove saved listing" else "Save listing",tint=if(saved)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)}
        }
        StitchPropertyVisual(Modifier.fillMaxWidth().padding(horizontal=16.dp).height(246.dp).clip(RoundedCornerShape(12.dp)))
    }
}

@Composable
private fun PriceBanner(property: Property) {
        Column(modifier = Modifier.padding(horizontal = kSpaceMD).padding(top = kSpaceSM)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = property.formatPrice(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(kSpaceSM))
            TagBadge(text = property.priceUnitLabel(), foreground = kTextSecondary, background = MaterialTheme.colorScheme.surfaceVariant)
        }
        Spacer(Modifier.height(kSpaceSM))
        Text(
            text = property.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(kSpaceXS))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = IconLocationPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(kSpaceXS))
            Text(
                text = "${property.location}, ${property.city}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(kSpaceSM))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (property.isVerified) {
                    TagBadge(text = "Sample checked", foreground = kAccentTeal)
                }
            }
        }
        Spacer(Modifier.height(kSpaceSM))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarRating(rating = property.rating, showValue = true)
            Spacer(Modifier.width(kSpaceXS))
            Text(
                text = "· ${property.bedrooms}",
                style = MaterialTheme.typography.bodyMedium,
                color = kTextSecondary,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = kSpaceMD, vertical = kSpaceXS),
    )
}

@Composable
private fun AmenitiesSection(property: Property) {
    Column(Modifier.padding(horizontal=16.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        androidx.compose.material3.Surface(shape=RoundedCornerShape(14.dp),color=androidx.compose.ui.graphics.Color.White) {
            Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                property.amenities().take(4).forEach { (label,value) ->
                    androidx.compose.material3.Surface(modifier=Modifier.weight(1f),shape=RoundedCornerShape(10.dp),color=androidx.compose.ui.graphics.Color(0xFFF1F4F6)) {
                        Column(Modifier.padding(horizontal=6.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Icon(property.assetIcon,null,Modifier.size(20.dp),tint=MaterialTheme.colorScheme.primary)
                            StitchText(value,11,weight=FontWeight.SemiBold,maxLines=3)
                            StitchText(label,9,StitchMuted,maxLines=2)
                        }
                    }
                }
            }
        }
        StitchText("Property Features",16,weight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            StitchPill(property.assetType.lowercase().replaceFirstChar{it.uppercase()},MaterialTheme.colorScheme.primary)
            StitchPill(if(property.isRent())"For rent" else "For sale",MaterialTheme.colorScheme.primary)
            StitchPill("Direct owner",MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun DescriptionSection(property: Property) {
    Column(modifier = Modifier.padding(top = kSpaceMD)) {
        SectionTitle("About this ${if (property.isRent()) "rental" else "property"}")
        Text(
            text = "Located at " + property.location + ", " + property.city + ". Confirm the condition, deposit, measurements and ownership documents directly with the owner before committing. V1 sample listings and map locations are illustrative.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = kSpaceMD),
        )
    }
}

@Composable
private fun MapSection(property: Property, mapContract: MapContract,onMap:()->Unit) {
    Column(modifier = Modifier.padding(top = kSpaceMD)) {
        SectionTitle("Location")
        AppCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = kSpaceMD),
            shape = kRadiusXL,
        ) {
            Box(modifier = Modifier.height(200.dp)) {
                mapContract.Draw(
                    ui = MapUi(
                        points = listOf(MapPoint("${property.location}, ${property.city}")),
                        centerLabel = "${property.location}, ${property.city}",
                    ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        TextButton(onClick=onMap,modifier=Modifier.fillMaxWidth()){Text("Browse property map")}
    }
}

@Composable
private fun LandlordCard(property: Property) {
    Column(modifier = Modifier.padding(top = kSpaceMD)) {
        SectionTitle("Owner contact")
        AppCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = kSpaceMD),
            shape = kRadiusLG,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(kSpaceMD),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppAvatar(
                    name = property.ownerName.ifBlank { "Property owner" },
                    size = 48.dp,
                )
                Spacer(Modifier.width(kSpaceSM))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = property.ownerName.ifBlank { "Property owner" },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Direct contact - no intermediary",
                        style = MaterialTheme.typography.labelSmall,
                        color = kTextSecondary,
                    )
                }
                Text(
                    text = if (property.ownerDeclared) "Owner declared" else "Sample listing",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = kAccentTeal,
                )
            }
        }
        Spacer(Modifier.height(kSpaceMD))
    }
}
