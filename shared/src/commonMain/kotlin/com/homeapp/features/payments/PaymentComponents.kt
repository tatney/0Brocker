package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.IconBack
import com.homeapp.core.theme.*

@Composable
internal fun PaymentPageHeading(title: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(IconBack, "Back") }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 12.dp))
    }
}

@Composable
internal fun PaymentPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = AccountPalette.Surface,
        contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun PaymentNotice(preview: Boolean) {
    Surface(color = AccountPalette.Row, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (preview) "Demo wallet" else "Live payments coming soon", fontWeight = FontWeight.SemiBold)
            Text(if (preview) "Test balance only. No bank or mobile money account is charged, and no recipient receives money."
                else "Mobile money, bank top-ups and transfers are not connected yet. No real money can be added or sent.",
                style = MaterialTheme.typography.bodyMedium, color = AccountPalette.Muted)
        }
    }
}

@Composable
internal fun PaymentPrimary(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = HiveBrand.Gold,
            contentColor = HiveBrand.Plum)) { Text(label, fontWeight = FontWeight.Bold) }
}
