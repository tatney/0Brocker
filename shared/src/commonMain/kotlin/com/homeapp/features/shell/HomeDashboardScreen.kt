package com.homeapp.features.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.PageSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.homeapp.core.theme.ServicesBrand
import com.homeapp.core.theme.HiveBrand
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.data.model.ServiceCategory

@Composable
fun HomeDashboardScreen(
    onProperty: () -> Unit, onPostProperty: () -> Unit, onProjects: () -> Unit,
    onServices: () -> Unit, onCategory: (ServiceCategory) -> Unit, onMoving: () -> Unit,
    onPayments: () -> Unit, onChat: () -> Unit, onProfile: () -> Unit, onResident: () -> Unit,
    onSaved: () -> Unit, onArrival: () -> Unit = {}, onVerification: () -> Unit = {}, onWorkspace: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().background(StitchPage)) {
        StitchHeader(LocalOpenStorefrontMenu.current, onChat, LocalOpenRewardsWallet.current)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AutoScrollPager(3, Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp)) { page ->
              Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StitchPill(listOf("FIND", "CARE", "MANAGE")[page], Color(0xFFBE123C), Color(0xFFFFE4E9))
                    StitchText(listOf("YOUR HOME", "FOR YOUR HOME", "YOUR PAYMENTS")[page], 20, weight = FontWeight.ExtraBold)
                    Box(Modifier.size(6.dp).background(StitchRose, CircleShape))
                }
                StitchText(listOf("Direct owner properties. Zero brokerage.", "Everyday repairs to a fresh start.", "Your home expenses, together.")[page], 11, StitchMuted, FontWeight.SemiBold, Modifier.padding(top = 5.dp))
              }
            }
            Surface(onClick=onArrival,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),color=HiveBrand.Plum) {
                Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically) {
                    StitchIcon(IconLocationPin,HiveBrand.Plum,HiveBrand.Gold,44)
                    Column(Modifier.weight(1f).padding(start=12.dp)) {StitchText("Destinations",18,Color.White,FontWeight.Bold);StitchText("Guide visitors from a certain point to your precise location",11,HiveBrand.OnPlum)}
                    Icon(IconChevronRight,"Open Destinations",tint=Color.White)
                }
            }
            Row(Modifier.fillMaxWidth().height(270.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientTile(listOf(Color(0xFFE11D48),Color(0xFFCE1544),Color(0xFF9F1239)), Modifier.weight(1f).fillMaxHeight(), onProperty) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        StitchPill("0% BROKERAGE",Color(0xFFFFE4E6),Color.White.copy(alpha=.16f),Modifier.weight(1f))
                        Spacer(Modifier.width(4.dp));StitchIcon(IconSearch,Color.White,Color.White.copy(alpha=.12f),26)
                    }
                    StitchText("Search\nProperty",22,Color.White,FontWeight.ExtraBold,Modifier.padding(top=10.dp))
                    StitchText("FIND YOUR NEXT HOME",9,Color(0xFFFFCDD5),FontWeight.Bold,Modifier.padding(top=4.dp))
                    IconLine(IconBuilding,"Buy & Rent Effortlessly",Color(0xFFFFE4E6))
                    IconLine(IconLocationPin,"Residential & Commercial",Color(0xFFFFE4E6))
                    Spacer(Modifier.weight(1f))
                    StitchSkyline(Modifier.align(Alignment.End).width(130.dp).height(78.dp))
                }
                Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    GradientTile(listOf(Color(0xFF45221B),Color(0xFF250E09)),Modifier.weight(1f).fillMaxWidth(),onPostProperty) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            StitchPill("FREE LISTING",Color(0xFFFCD34D),Color(0xFF714619),Modifier.weight(1f));Spacer(Modifier.width(3.dp));StitchIcon(IconUpload,Color(0xFFFCD34D),Color(0xFF714619),26)
                        }
                        StitchText("Post your\nProperty",16,Color(0xFFFFFBEB),FontWeight.ExtraBold,Modifier.padding(top=5.dp))
                        Spacer(Modifier.weight(1f))
                        Surface(shape=RoundedCornerShape(8.dp),color=Color.Black.copy(alpha=.20f)) { StitchText("Owner checks apply",10,Color(0xFFFDE68A),modifier=Modifier.padding(6.dp),maxLines=1) }
                    }
                    GradientTile(listOf(Color(0xFF53352E),Color(0xFF2D1612)),Modifier.weight(1f).fillMaxWidth(),onProjects) {
                        StitchPill("DISCOVER",Color(0xFFFFB7C6),Color(0xFF73343E))
                        StitchText("New Projects",15,Color.White,FontWeight.ExtraBold,Modifier.padding(top=5.dp))
                        Spacer(Modifier.weight(1f))
                        IconLine(IconBuilding,"Explore developments",Color(0xFFFDE6C7))
                        IconLine(IconPerson,"Find a place to belong",Color(0xFFFDE6C7))
                    }
                }
            }
            GradientTile(ServicesBrand.Gradient,Modifier.fillMaxWidth(),onServices) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    StitchText("Home Services",16,Color.White,FontWeight.ExtraBold)
                    Spacer(Modifier.width(7.dp));StitchPill("POPULAR",StitchInk,Color(0xFFFBBF24))
                    Spacer(Modifier.weight(1f));TextButton(onClick=onServices,contentPadding=PaddingValues(4.dp),modifier=Modifier.height(28.dp)){StitchText("All  ›",11,Color(0xFFC7D2FE),FontWeight.Bold)}
                }
                AutoScrollPager(5, Modifier.padding(top=10.dp), pageSize = PageSize.Fixed(138.dp)) { page ->
                    val service = listOf(
                        Triple("Full House\nCleaning", IconBroom, ServiceCategory.CLEANING),
                        Triple("Plumbing\n& repairs", IconWrench, ServiceCategory.PLUMBING),
                        Triple("Home\nPainting", IconPaintRoller, ServiceCategory.PAINTING),
                        Triple("AC & appliance\ncare", IconSnowflake, ServiceCategory.AC_REPAIR),
                        Triple("Packers &\nMovers", IconTruck, ServiceCategory.MOVING),
                    )[page]
                    HomeMicroService(service.first,"Local professionals","Explore",service.second,Color(0xFFC7C5FF),Modifier.fillMaxWidth()){onCategory(service.third)}
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                LifestyleTile("TRANSFORM","Interiors","Design ideas for your home",IconSofa,listOf(Color(0xFF29194F),Color(0xFF3F2B7B)),Modifier.weight(1f)){onCategory(ServiceCategory.INTERIOR_DESIGN)}
                LifestyleTile("RELOCATION","Packers &\nMovers","Plan your next move",IconTruck,listOf(Color(0xFF4D1557),Color(0xFF801B91)),Modifier.weight(1f),onMoving)
            }
            GradientTile(listOf(Color(0xFF0E494F),Color(0xFF155E67),Color(0xFF0A3D42)),Modifier.fillMaxWidth(),onPayments) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        StitchPill("HIVE PAY",Color(0xFF99F6E4))
                        StitchText("Payments & Rewards",15,Color.White,FontWeight.ExtraBold,Modifier.padding(top=5.dp))
                        IconLine(IconCreditCard,"Wallet, payments & bills",Color(0xFFCCFBF1))
                        StitchText("Keep your activity in one place",10,Color(0xFFFDE68A),FontWeight.Bold,Modifier.padding(top=3.dp))
                    }
                    StitchIcon(IconCreditCard,Color.White,StitchRose,48)
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick=onWorkspace,modifier=Modifier.weight(1f),shape=RoundedCornerShape(12.dp)){StitchText("My workspace",11)}
                OutlinedButton(onClick=onVerification,modifier=Modifier.weight(1f),shape=RoundedCornerShape(12.dp)){StitchText("Verification",11)}
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GradientTile(colors:List<Color>,modifier:Modifier,onClick:()->Unit,content:@Composable ColumnScope.()->Unit) {
    Surface(onClick=onClick,modifier=modifier,shape=RoundedCornerShape(22.dp),color=colors.first(),shadowElevation=3.dp,border=BorderStroke(.7.dp,Color.White.copy(alpha=.18f))) {
        Column(Modifier.background(Brush.linearGradient(colors)).padding(14.dp),content=content)
    }
}
@Composable
private fun IconLine(icon:ImageVector,text:String,color:Color) {
    Row(Modifier.padding(top=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        Icon(icon,null,Modifier.size(12.dp),tint=color);StitchText(text,10,color,modifier=Modifier.weight(1f))
    }
}
@Composable
private fun HomeMicroService(title:String,subtitle:String,tag:String,icon:ImageVector,color:Color,modifier:Modifier,onClick:()->Unit) {
    Surface(onClick=onClick,modifier=modifier.height(106.dp),shape=RoundedCornerShape(12.dp),color=com.homeapp.core.theme.UiPalette.Surface.copy(alpha=.10f),border=BorderStroke(1.dp,Color.White.copy(alpha=.15f))) {
        Column(Modifier.padding(9.dp)) {
            StitchText(title,11,Color.White,FontWeight.ExtraBold);StitchText(subtitle,9,color,modifier=Modifier.padding(top=3.dp),maxLines=1)
            Spacer(Modifier.weight(1f));Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){StitchText(tag,9,color,FontWeight.Bold,Modifier.weight(1f));StitchIcon(icon,color,color.copy(alpha=.18f),28)}
        }
    }
}
@Composable
private fun LifestyleTile(eyebrow:String,title:String,detail:String,icon:ImageVector,colors:List<Color>,modifier:Modifier,onClick:()->Unit) {
    GradientTile(colors,modifier.height(124.dp),onClick){
        Row(verticalAlignment=Alignment.Top){Column(Modifier.weight(1f)){StitchText(eyebrow,9,Color(0xFFD8B4FE),FontWeight.Bold);StitchText(title,15,Color.White,FontWeight.ExtraBold,Modifier.padding(top=3.dp))};StitchIcon(icon,Color(0xFFE9D5FF),Color.White.copy(alpha=.12f),28)}
        Spacer(Modifier.weight(1f));StitchText(detail,10,Color(0xFFFDE68A),FontWeight.SemiBold)
    }
}
@Composable
internal fun BrandMark(size:Int=20) {
    com.homeapp.core.widgets.HiveMark(Modifier.size(size.dp))
}
