package com.homeapp.features.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.widgets.*

internal val storefrontDestinations = listOf("HOME", "PROPERTY", "SERVICES", "PAYMENTS")

internal fun storefrontSection(destination: String): String = when (destination) {
    "PLANS", "LISTINGS", "ACTIVITY", "VERIFICATION" -> "PROPERTY"
    "BOOKINGS", "BOOKING_RULES" -> "SERVICES"
    "WALLET" -> "PAYMENTS"
    "ARRIVAL" -> "HOME"
    else -> destination
}

@Composable
internal fun MainStorefrontBottomBar(selected: String, onNavigate: (String) -> Unit) {
    val labels = listOf("Home", "Property", "Services", "Payments")
    val icons = listOf(com.homeapp.core.icons.IconHome, com.homeapp.core.icons.IconPropertyCubes, com.homeapp.core.icons.IconWrench, com.homeapp.core.icons.IconCreditCard)
    StorefrontBottomBar(storefrontDestinations.mapIndexed { index, destination ->
        AppBottomBarItem(labels[index], icons[index], storefrontSection(selected) == destination) { onNavigate(destination) }
    })
}

@Composable
internal fun StorefrontBottomBar(items: List<AppBottomBarItem>) {
    Surface(color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=3.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=8.dp,vertical=5.dp)) {
            items.forEachIndexed { index,item ->
                val accent=MaterialTheme.colorScheme.primary
                val navigationIcon=when(item.label) {
                    "Property" -> com.homeapp.core.icons.IconPropertyCubes
                    "Services" -> com.homeapp.core.icons.scoutIcon("wrench")
                    "My Listings" -> com.homeapp.core.icons.scoutIcon("building")
                    "My Orders", "Bookings" -> com.homeapp.core.icons.scoutIcon("clipboard-notes")
                    "Activity", "My Activity" -> com.homeapp.core.icons.scoutIcon("calendar-alt")
                    "Plans" -> com.homeapp.core.icons.scoutIcon("layer-group")
                    "Payments", "Wallet" -> com.homeapp.core.icons.scoutIcon("wallet")
                    else -> item.icon
                }
                Column(Modifier.weight(1f).heightIn(min=54.dp).selectable(item.selected,role=Role.Tab,onClick=item.onClick).padding(vertical=3.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(44.dp,28.dp).background(if(item.selected)accent.copy(alpha=.10f) else Color.Transparent,CircleShape),contentAlignment=Alignment.Center) {
                        Icon(navigationIcon,null,Modifier.size(20.dp),tint=if(item.selected)accent else Color(0xFF94A3B8))
                    }
                    StitchText(item.label,10,if(item.selected)accent else StitchMuted,if(item.selected)FontWeight.ExtraBold else FontWeight.SemiBold,maxLines=1)
                }
            }
        }
    }
}
