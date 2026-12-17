package com.homeapp.features.payments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.*
import com.homeapp.core.theme.HiveBrand
import com.homeapp.core.theme.ServicesBrand
import com.homeapp.core.theme.UiPalette
import com.homeapp.core.widgets.EmptyState
import com.homeapp.core.widgets.StitchPill
import com.homeapp.data.cloud.CloudRuntime

/** Wallet-only capabilities now live inside the existing Payments storefront. */
@Composable
internal fun PaymentsRewardsSection(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var category by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }
    var information by rememberSaveable { mutableStateOf<String?>(null) }
    val samples = listOf("Domino's Pizza" to "Food", "Zomato Gift Card" to "Food",
        "Swiggy Money" to "Food", "Amazon Pay Card" to "Marketplace")
    val shown = samples.filter { (category == "All" || it.second == category) && it.first.contains(query.trim(), true) }

    information?.let { title ->
        AlertDialog(onDismissRequest = { information = null }, title = { Text(title) },
            text = { Text(if (title == "Membership rewards") "Membership benefits are not active yet. Eligible benefits will appear here when available."
                else "This is an offline sample catalogue. Voucher purchase and redemption are not active.") },
            confirmButton = { TextButton(onClick = { information = null }) { Text("Close") } })
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = ServicesBrand.Soft) {
            Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Gift Cards", "My Rewards").forEach { label ->
                    val selected = label == selectedTab
                    Surface(modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onTabSelected(label) }),
                        shape = RoundedCornerShape(12.dp), color = if (selected) ServicesBrand.Primary else Color.Transparent) {
                        Box(Modifier.padding(horizontal = 8.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else ServicesBrand.Primary)
                        }
                    }
                }
            }
        }
        if (selectedTab == "My Rewards") {
            EmptyState("No rewards to claim", subtitle = "Eligible rewards will appear here when available.", icon = IconCrown)
        } else {
            Text("Gift vouchers", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(if (CloudRuntime.preview) "Sample catalogue - redemptions unavailable" else "Available brand offers will appear here.",
                style = MaterialTheme.typography.bodyMedium, color = ServicesBrand.Muted)
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search gift vouchers") },
                singleLine = true, shape = RoundedCornerShape(14.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Food", "Marketplace", "Fashion", "E-Commerce").forEach { label ->
                    FilterChip(selected = category == label, onClick = { category = label }, label = { Text(label) })
                }
            }
            if (CloudRuntime.preview) {
                if (shown.isEmpty()) EmptyState("No matching vouchers", subtitle = "Try a different search or category.", icon = IconSearch)
                val fontScale = LocalDensity.current.fontScale
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth < 340.dp || fontScale > 1.2f) 1 else 2
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        shown.chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { (name, _) ->
                                    Surface(onClick = { information = "Sample reward" }, modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(18.dp), color = UiPalette.Surface,
                                        border = BorderStroke(1.dp, ServicesBrand.Border)) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            StitchPill("Preview offer", ServicesBrand.Primary, HiveBrand.Cream)
                                        }
                                    }
                                }
                                if (row.size < columns) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else EmptyState("No vouchers available yet", subtitle = "Available brand offers will be listed here.", icon = IconWallet)
        }
        Surface(onClick = { information = "Membership rewards" }, shape = RoundedCornerShape(18.dp), color = HiveBrand.Cream) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(IconCrown, null, tint = ServicesBrand.Primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Membership rewards", fontWeight = FontWeight.Bold, color = ServicesBrand.Ink)
                    Text("Benefits are not active yet.", style = MaterialTheme.typography.bodySmall, color = ServicesBrand.Ink)
                }
            }
        }
    }
}
