package com.homeapp.features.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.homeapp.core.widgets.*
import com.homeapp.core.theme.JakartaFontFamily
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.homeapp.features.shell.BrandMark
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeapp.core.theme.PoppinsFontFamily
import com.homeapp.core.theme.kPrimaryRed
import com.homeapp.core.theme.kRadiusXL
import com.homeapp.core.theme.kSpaceLG
import com.homeapp.core.theme.kSpaceXS
import com.homeapp.core.theme.kSurface
import com.homeapp.core.theme.kTextSecondary
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * Brand splash screen; checks the persisted session and routes to the main
 * shell (signed-in + onboarded) or the auth flow (otherwise).
 */
@Composable
fun SplashScreen(onFinished: (Boolean) -> Unit) {
    LaunchedEffect(Unit) {
        delay(2200)
        (AppContainer.authRepository as? com.homeapp.data.cloud.CloudAuthRepository)?.restore()
        val state = AppContainer.authRepository.observeSession().first()
        val signedIn = state is AuthState.SignedIn && state.isOnboarded
        onFinished(signedIn)
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF440850),Color(0xFF2D0537),Color(0xFF16001D))))) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(45){i->val x=size.width*((i*37%101)/100f);val y=size.height*((i*19%97)/100f);drawCircle(Color(0xFFFBBF24).copy(alpha=if(i%3==0).6f else .18f),(if(i%3==0)1.5f else 1f).dp.toPx(),Offset(x,y))}
            listOf(.08f,.24f,.72f,.91f).forEachIndexed{index,x->val top=(34+index%2*23).dp.toPx();val w=26.dp.toPx();val h=42.dp.toPx();val px=size.width*x;drawLine(Color(0x66FBBF24),Offset(px,0f),Offset(px,top),1.dp.toPx());drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF6B174D),Color(0xFFD97706))),Offset(px-w/2,top),Size(w,h),androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()));drawLine(Color(0xFFFCD34D),Offset(px-w/2,top+4.dp.toPx()),Offset(px+w/2,top+4.dp.toPx()),1.dp.toPx());drawLine(Color(0xFFD97706),Offset(px,top+h),Offset(px,top+h+14.dp.toPx()),2.dp.toPx())}
            val lamp=Offset(size.width/2,size.height*.48f)
            drawCircle(Brush.radialGradient(listOf(Color(0x55F59E0B),Color.Transparent),lamp,130.dp.toPx()),130.dp.toPx(),lamp)
            drawOval(Color(0xFFB45309),Offset(lamp.x-60.dp.toPx(),lamp.y+14.dp.toPx()),Size(120.dp.toPx(),35.dp.toPx()))
            drawOval(Color(0xFFF59E0B),Offset(lamp.x-60.dp.toPx(),lamp.y+8.dp.toPx()),Size(120.dp.toPx(),25.dp.toPx()))
            drawOval(Brush.verticalGradient(listOf(Color(0xFFFFFBEB),Color(0xFFFBBF24),Color(0xFFEA580C))),Offset(lamp.x-9.dp.toPx(),lamp.y-30.dp.toPx()),Size(18.dp.toPx(),45.dp.toPx()))
        }
        Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal=28.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            BrandMark(48)
            Spacer(Modifier.height(18.dp))
            StitchText("0BROCKER",30,Color.White,FontWeight.ExtraBold)
            StitchText("A brighter beginning for your home",12,Color(0xFFFDE68A),modifier=Modifier.padding(top=8.dp))
            Spacer(Modifier.height(180.dp))
            StitchText("WELCOME HOME",23,Color(0xFFFCD34D),FontWeight.ExtraBold)
            StitchText("Find a place. Make it yours.",13,Color(0xFFE9D5FF),modifier=Modifier.padding(top=10.dp))
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(32.dp),horizontalAlignment=Alignment.CenterHorizontally){
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp),color=Color(0xFFFBBF24),strokeWidth=2.dp)
            Spacer(Modifier.height(14.dp));StitchText("Property • Home Services • Payments",10,Color(0xFFC4A7CA))
        }
    }
}
