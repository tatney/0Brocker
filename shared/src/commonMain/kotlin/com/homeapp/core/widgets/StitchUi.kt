package com.homeapp.core.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeapp.core.icons.*
import com.homeapp.core.theme.JakartaFontFamily
import com.homeapp.core.theme.HiveBrand

val StitchInk get() = com.homeapp.core.theme.UiPalette.Text
val StitchMuted get() = HiveBrand.Muted
val StitchPage get() = HiveBrand.Page
val StitchRose = HiveBrand.Plum
val StitchTeal = HiveBrand.Plum

@Composable
fun StitchText(text: String, size: Int = 12, color: Color = MaterialTheme.colorScheme.onSurface, weight: FontWeight = FontWeight.Medium,
               modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    Text(text, modifier, color = color, fontSize = size.sp, lineHeight = (size + 4).sp,
        fontWeight = weight, fontFamily = JakartaFontFamily, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
fun StitchPill(text: String, color: Color, background: Color = color.copy(alpha = .12f), modifier: Modifier = Modifier) {
    Surface(modifier, shape = CircleShape, color = background, border = BorderStroke(.5.dp, color.copy(alpha = .20f))) {
        StitchText(text, 10, color, FontWeight.Bold, Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1)
    }
}

@Composable
fun StitchIcon(icon: ImageVector, color: Color, background: Color = color.copy(alpha = .10f), size: Int = 36) {
    Surface(shape = RoundedCornerShape(12.dp), color = background) {
        Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size((size * .52f).dp), tint = color) }
    }
}

@Composable
fun StitchHeader(onMenu: () -> Unit, onChat: () -> Unit, onWalletBalance: () -> Unit) {
    val ink = MaterialTheme.colorScheme.primary
    Surface(color = MaterialTheme.colorScheme.background) {
        Column {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMenu, modifier = Modifier.semantics { contentDescription = "Open menu" }) {
                    Canvas(Modifier.size(20.dp)) {
                        repeat(3) { index ->
                            val y = (4 + index * 6).dp.toPx()
                            drawLine(ink, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onChat) {
                    Icon(IconChat, "Messages", Modifier.size(20.dp), tint = ink)
                }
                IconButton(onClick = onWalletBalance, modifier = Modifier.semantics { contentDescription = "View wallet balance" }) {
                    StitchIcon(com.homeapp.core.icons.IconWallet, ink, MaterialTheme.colorScheme.secondaryContainer, 34)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = .5.dp)
        }
    }
}

@Composable
fun StitchCategorySwitch(selected: Int, onProperty: () -> Unit, onServices: () -> Unit, onPayments: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=10.dp),shape=RoundedCornerShape(16.dp),
        color=MaterialTheme.colorScheme.primaryContainer,border=BorderStroke(.7.dp,MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            listOf(Triple("Property",IconHome,onProperty),Triple("Home Services",IconWrench,onServices),Triple("Payments",IconCreditCard,onPayments))
                .forEachIndexed { index,(label,icon,action) ->
                    Surface(onClick=action,modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(12.dp),
                        color=if(index==selected)accent else Color.Transparent,shadowElevation=if(index==selected)3.dp else 0.dp) {
                        Row(Modifier.padding(horizontal=5.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
                            Icon(icon,null,Modifier.size(16.dp),tint=if(index==selected)MaterialTheme.colorScheme.onPrimary else StitchMuted)
                            Spacer(Modifier.width(5.dp))
                            StitchText(label,11,if(index==selected)MaterialTheme.colorScheme.onPrimary else StitchMuted,FontWeight.Bold)
                        }
                    }
                }
        }
    }
}

@Composable
fun StitchSection(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StitchText(title, 16, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction, modifier=Modifier.height(28.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
            StitchText("$action  ›", 11, MaterialTheme.colorScheme.primary, FontWeight.Bold)
        }
    }
}

/** The geometric skyline in the source HTML, rather than a different photo asset. */
@Composable
fun StitchSkyline(modifier: Modifier = Modifier, warm: Boolean = false) {
    Canvas(modifier) {
        val scaleX = size.width / 130f
        val scaleY = size.height / 85f
        val buildings = listOf(floatArrayOf(6f,43f,16f,42f),floatArrayOf(25f,27f,18f,58f),floatArrayOf(88f,37f,18f,48f),floatArrayOf(108f,49f,18f,36f),floatArrayOf(46f,11f,24f,74f),floatArrayOf(71f,25f,20f,60f))
        buildings.forEachIndexed { i,b ->
            val color = if (warm) listOf(Color(0xFFEDE2CC),Color(0xFFDCC5A5),Color(0xFFCFAE83),Color(0xFFB9956B),Color(0xFF71452A),Color(0xFFE5D3B8))[i]
                else listOf(Color(0x66FCA5A5),Color(0x88F43F5E),Color(0x66FECDD3),Color(0x66F43F5E),Color.White,Color(0xFFFFCDD5))[i]
            drawRoundRect(color, Offset(b[0]*scaleX,b[1]*scaleY), Size(b[2]*scaleX,b[3]*scaleY), androidx.compose.ui.geometry.CornerRadius(3*scaleX))
            if (i >= 4) repeat(5) { row -> repeat(2) { col ->
                drawRoundRect(if(warm) Color(0xFF53341F) else Color(0xFFBE123C),Offset((b[0]+4+col*9)*scaleX,(b[1]+7+row*9)*scaleY),Size(4.5f*scaleX,3.5f*scaleY),androidx.compose.ui.geometry.CornerRadius(scaleX))
            } }
        }
    }
}
