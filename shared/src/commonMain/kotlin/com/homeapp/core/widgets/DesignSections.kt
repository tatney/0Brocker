package com.homeapp.core.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.IconChat
import com.homeapp.core.icons.IconHome
import com.homeapp.core.icons.IconWrench

@Composable
fun DesignHero(eyebrow: String, title: String, subtitle: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = colors.primary) {
        Column(Modifier.background(Brush.linearGradient(listOf(colors.primary, colors.primary.copy(alpha = .80f))))
            .padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .85f))
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .90f))
        }
    }
}

/** A truthful progress indicator: the active step comes from the actual route. */
@Composable
fun BookingSteps(current: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        listOf("Request","Confirm","Track").forEachIndexed { index,label ->
            val active=index<=current
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Surface(shape=CircleShape,color=if(active)MaterialTheme.colorScheme.primary else Color.White,
                    border=androidx.compose.foundation.BorderStroke(1.dp,if(active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                    Box(Modifier.size(30.dp),contentAlignment=Alignment.Center){StitchText((index+1).toString(),12,if(active)Color.White else MaterialTheme.colorScheme.onSurfaceVariant,FontWeight.Bold)}
                }
                StitchText(label,10,if(active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,if(index==current)FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun WorkspaceOverview(name: String, role: String, onBookings: () -> Unit, onChat: () -> Unit, onPost: () -> Unit) {
    DesignHero("Your workspace · $role", "Welcome, ${name.ifBlank { "there" }.substringBefore(' ')}",
        "Your home, conversations and service activity in one place.")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Triple("Bookings", IconWrench, onBookings), Triple("Inbox", IconChat, onChat), Triple("List property", IconHome, onPost))
            .forEach { (label, icon, action) ->
                Surface(onClick = action, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
    }
}
