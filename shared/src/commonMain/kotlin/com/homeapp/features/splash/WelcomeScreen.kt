package com.homeapp.features.splash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.StitchText
import com.homeapp.features.shell.BrandMark
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private val WelcomeGold = Color(0xFFFFC526)
private val WelcomeCream = Color(0xFFFFECA6)
private val WelcomePlum = Color(0xFF380642)

/** Branded introduction, inspired by the supplied purple-and-gold artwork. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WelcomeScreen(onContinue: () -> Unit, onSkip: () -> Unit, onSignIn: () -> Unit = onSkip) {
    val pager = rememberPagerState(pageCount = { 5 })
    val scope = rememberCoroutineScope()
    val titles = listOf("Find a place. Make it yours.", "Your next chapter starts at home", "Festive delight, sparkling home", "A simpler way to manage home", "Your home life, together")
    val descriptions = listOf(
        "Welcome to 0Brocker. Discover property, home services and more — start exploring, no account needed.",
        "Explore homes to rent or buy. Browse owner listings and find a place that feels like you.",
        "Discover cleaning, painting and appliance care for a home that feels like yours.",
        "Explore payments and rewards. Sign in when you are ready to use your personal wallet.",
        "Keep saved homes, enquiries and service bookings together. Create an account whenever you are ready.",
    )
    BackHandler(enabled = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF46084F), Color(0xFF2A0334), Color(0xFF16001D))))) {
        val compact = maxHeight < 700.dp
        WelcomeBackdrop(Modifier.matchParentSize())
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                BrandMark(38)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { TextButton(onClick = onSkip) { StitchText("Skip", 12, WelcomeCream) } }
            }
            HorizontalPager(pager, modifier = Modifier.weight(1f)) { page ->
                WelcomeMedallion(page)
            }
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = if (compact) 320.dp else 400.dp), shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color(0xCC17001F), border = BorderStroke(1.dp, Color(0xFF735020)),
            ) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = if (compact) 12.dp else 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
                    Text(titles[pager.currentPage], color = WelcomeCream, fontFamily = FontFamily.Serif, fontSize = if (compact) 18.sp else 22.sp, lineHeight = if (compact) 23.sp else 27.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(descriptions[pager.currentPage], color = Color(0xFFDAC5DF), style = if (compact) MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp) else MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { repeat(5) { page -> Box(Modifier.height(5.dp).width(if (page == pager.currentPage) 22.dp else 5.dp).background(if (page == pager.currentPage) WelcomeGold else Color(0xFF775780), CircleShape)) } }
                    Button(
                        onClick = { if (pager.currentPage == 4) onContinue() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WelcomeGold, contentColor = WelcomePlum),
                    ) { StitchText(if (pager.currentPage == 4) "Explore the app  →" else "Continue  →", 14, WelcomePlum, FontWeight.Bold) }
                    if (!compact) TextButton(onClick = onSkip) { StitchText("Explore without signing in", 12, Color(0xFFCAB1D2)) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } }, enabled = pager.currentPage > 0) { Text("Back", color = if (pager.currentPage > 0) WelcomeCream else Color(0xFF76587E)) }
                        Spacer(Modifier.weight(1f)); StitchText("${pager.currentPage + 1} of 5", 11, Color(0xFFCAB1D2)); Spacer(Modifier.weight(1f))
                        TextButton(onClick = onSignIn) { StitchText("Sign in", 12, WelcomeCream) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeBackdrop(modifier: Modifier) {
    Canvas(modifier) {
        repeat(30) { i ->
            drawCircle(WelcomeCream.copy(alpha = if (i % 4 == 0) .55f else .18f), if (i % 4 == 0) 1.5.dp.toPx() else .7.dp.toPx(), Offset(size.width * (i * 37 % 101) / 100f, size.height * (i * 23 % 97) / 100f))
        }
        listOf(.06f, .17f, .32f, .69f, .84f, .95f).forEachIndexed { i, x ->
            val y = (18 + i % 3 * 30).dp.toPx(); val w = (22 + i % 2 * 5).dp.toPx(); val h = 38.dp.toPx(); val px = size.width * x
            drawLine(Color(0x778D652A), Offset(px, 0f), Offset(px, y), .7.dp.toPx())
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF55104C), Color(0xFF7D2F48))), Offset(px - w / 2, y), Size(w, h), CornerRadius(4.dp.toPx()))
            val light = Offset(px, y + h * .64f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFEDB3), Color(0x88E9B55A), Color.Transparent), light, w * .54f), w * .54f, light)
        }
    }
}

@Composable
private fun WelcomeMedallion(page: Int) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val diameter = minOf(maxWidth * .66f, maxHeight * .70f)
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = diameter.toPx() / 2
            drawCircle(Brush.radialGradient(listOf(Color(0x55FDCB53), Color.Transparent), center, radius * 1.6f), radius * 1.6f, center)
            repeat(40) { i ->
                val angle = i * kotlin.math.PI * 2 / 40
                val ray = Path().apply {
                    moveTo(center.x + cos(angle - .055).toFloat() * radius, center.y + sin(angle - .055).toFloat() * radius)
                    lineTo(center.x + cos(angle).toFloat() * radius * 1.14f, center.y + sin(angle).toFloat() * radius * 1.14f)
                    lineTo(center.x + cos(angle + .055).toFloat() * radius, center.y + sin(angle + .055).toFloat() * radius)
                    close()
                }
                drawPath(ray, if (i % 2 == 0) Color(0xFFE3A82C) else WelcomeCream)
            }
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE994), Color(0xFFF6CF63), Color(0xFFD99B29)), center, radius), radius, center)
            drawCircle(WelcomeCream, radius * .95f, center, style = Stroke(1.5.dp.toPx()))
            drawCircle(Color(0x88FFF3CB), radius * .91f, center, style = Stroke(.7.dp.toPx()))
            val flame = Offset(center.x, center.y - radius - 16.dp.toPx())
            drawOval(Color(0xFFB96308), Offset(flame.x - 25.dp.toPx(), flame.y + 8.dp.toPx()), Size(50.dp.toPx(), 12.dp.toPx()))
            drawOval(Brush.verticalGradient(listOf(Color(0xFFFFF4B1), WelcomeGold)), Offset(flame.x - 8.dp.toPx(), flame.y - 22.dp.toPx()), Size(16.dp.toPx(), 34.dp.toPx()))
        }
        Column(Modifier.width(diameter * .80f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (page == 0) BrandMark(if (diameter < 180.dp) 36 else 48)
            else Icon(listOf(IconHome, IconHome, IconWrench, IconWallet, IconCalendar)[page], null, Modifier.size(if (diameter < 180.dp) 30.dp else 44.dp), tint = WelcomePlum)
            Text(listOf("0BROCKER", "Your Next\nHome", "Home\nServices", "Payments\n& Rewards", "Your\nWorkspace")[page], fontFamily = FontFamily.Serif, fontSize = if (diameter < 180.dp) 22.sp else 28.sp, lineHeight = if (diameter < 180.dp) 24.sp else 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = WelcomePlum)
            Surface(shape = RoundedCornerShape(3.dp), color = Color(0xFF810C2A), border = BorderStroke(.7.dp, WelcomeCream)) {
                StitchText(if (page == 0) "HOME STARTS HERE" else "%  0BROCKER", 10, Color.White, FontWeight.Bold, Modifier.padding(horizontal = 18.dp, vertical = 7.dp))
            }
        }
    }
}
