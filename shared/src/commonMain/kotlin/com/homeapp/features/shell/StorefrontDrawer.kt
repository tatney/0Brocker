package com.homeapp.features.shell

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import com.homeapp.data.model.ServiceCategory
import homeapp.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource

internal val LocalOpenRewardsWallet=staticCompositionLocalOf<()->Unit>{{}}
internal val LocalOpenStorefrontMenu=staticCompositionLocalOf<()->Unit>{{}}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StorefrontDrawer(onDismiss:()->Unit,onProfile:()->Unit,onPost:()->Unit,onCategory:(ServiceCategory)->Unit,onDestination:(String)->Unit) {
    val auth by remember{AppContainer.authRepository.observeSession()}.collectAsState(AuthState.SignedOut)
    val wallet by remember{AppContainer.walletRepository.observePrimaryAccount()}.collectAsState(null)
    val user=(auth as? AuthState.SignedIn)?.user
    val name=user?.fullName?:"Guest"
    val initials=name.split(" ").filter{it.isNotBlank()}.take(2).joinToString(""){it.take(1).uppercase()}
    var more by rememberSaveable{mutableStateOf(false)}
    var expanded by rememberSaveable{mutableStateOf<String?>(null)}
    fun go(key:String){onDismiss();onDestination(key)}
    fun category(value:ServiceCategory){onDismiss();onCategory(value)}
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.25f)).clickable(onClick=onDismiss)) {
            Surface(Modifier.fillMaxWidth(.94f).widthIn(max=440.dp).fillMaxHeight().align(Alignment.CenterStart).clickable(interactionSource=remember{MutableInteractionSource()},indication=null){},color=StitchPage,shape=RoundedCornerShape(topEnd=24.dp,bottomEnd=24.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                    Surface(shape=RoundedCornerShape(bottomStart=28.dp,bottomEnd=28.dp),color=Color(0xFFF73560),shadowElevation=3.dp) {
                        Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFFE8184F),Color(0xFFF43F67)))).padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                Surface(onClick={onDismiss();onProfile()},shape=CircleShape,color=Color.White){Box(Modifier.size(46.dp),contentAlignment=Alignment.Center){StitchText(initials,20,StitchRose,FontWeight.Bold)}}
                                Column(Modifier.weight(1f).clickable{onDismiss();onProfile()}){StitchText(name,18,Color.White,FontWeight.Bold,maxLines=1);StitchText(user?.phone?.ifBlank{"Your account"}?:"Sign in to personalise",10,Color(0xFFFFD6E3),maxLines=1)}
                                IconButton(onClick=onDismiss){Icon(IconClose,"Close menu",tint=Color.White)}
                            }
                            Surface(onClick={onDismiss();onPost()},shape=RoundedCornerShape(16.dp),color=Color.White){Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){StitchIcon(IconUpload,StitchTeal,Color(0xFFE8F4F6),36);Column(Modifier.weight(1f)){StitchText("Post your property",17,weight=FontWeight.Bold);StitchText("Zero brokerage · Direct owners",11,StitchMuted)};StitchPill("FREE",Color.White,Color(0xFF292D31));Icon(IconChevronRight,null,Modifier.size(16.dp),tint=StitchRose)}}
                        }
                    }
                    Row(Modifier.padding(horizontal=16.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        listOf("Inbox" to "chat","My Activity" to "activity","My Listings" to "listings").forEach{(label,key)->Surface(onClick={go(key)},modifier=Modifier.weight(1f),shape=RoundedCornerShape(12.dp),color=Color.White,border=BorderStroke(.7.dp,Color(0xFFE2E8F0))){Box(Modifier.padding(vertical=10.dp),contentAlignment=Alignment.Center){StitchText(label,10,StitchTeal,FontWeight.Bold)}}}
                    }
                    Surface(Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(20.dp),color=Color.White,shadowElevation=1.dp){
                        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            StitchText("HOME CARE",10,StitchMuted,FontWeight.Bold)
                            StitchText("Because Your Home Deserves The Best.",18,weight=FontWeight.Bold)
                            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp))){
                                Image(painterResource(Res.drawable.service_painting_scene),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xB3000000)))))
                                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){StitchText("Home Painting",17,Color.White,FontWeight.Bold);StitchText("Find your painting partner",10,Color.White)};Button(onClick={category(ServiceCategory.PAINTING)},shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=StitchTeal),contentPadding=PaddingValues(horizontal=14.dp,vertical=6.dp)){StitchText("Book",12,Color.White,FontWeight.Bold)}}
                            }
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                listOf(Triple("Painting",IconPaintRoller,ServiceCategory.PAINTING),Triple("Packers &\nMovers",IconTruck,ServiceCategory.MOVING),Triple("Home\nCleaning",IconBroom,ServiceCategory.CLEANING),Triple("AC Repair",IconSnowflake,ServiceCategory.AC_REPAIR)).forEach{(label,icon,value)->Column(Modifier.weight(1f).clickable{category(value)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){StitchIcon(icon,StitchTeal,Color(0xFFEAF5F7),40);Text(label,style=MaterialTheme.typography.labelSmall,color=StitchInk,textAlign=androidx.compose.ui.text.style.TextAlign.Center)}}
                            }
                            if(more)FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                listOf("Plumbing" to ServiceCategory.PLUMBING,"Electrical" to ServiceCategory.ELECTRICAL,"Interiors" to ServiceCategory.INTERIOR_DESIGN,"Appliances" to ServiceCategory.APPLIANCE).forEach{(label,value)->TextButton(onClick={category(value)}){StitchText(label,11,StitchTeal)}}
                            }
                            Button(onClick={more=!more},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=StitchTeal)){StitchText(if(more)"Fewer Services  ⌃" else "+4 More Services  ⌄",13,Color.White,FontWeight.Bold)}
                        }
                    }
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        val groups=listOf(
                            Triple("Destinations",IconLocationPin,listOf("My destinations & invitations" to "arrival")),
                            Triple("Property Listings",IconBuilding,listOf("Browse listings" to "property","Property Map" to "propertyMap","Post a Property" to "post")),
                            Triple("My Services",IconWrench,listOf("Home Services" to "services","Home Services Map" to "map","My Orders" to "orders")),
                            Triple("Hive Cash Wallet",IconWallet,listOf("Wallet & Rewards" to "wallet","Transactions" to "transactions")),
                            Triple("Tenant & Owner Plans",IconCrown,listOf("Residential Plans" to "plans","Commercial Plans" to "commercialPlans")),
                            Triple("My Workspace",IconList,listOf("Workspace & Activity Hub" to "workspace","Leads & Meetings" to "activity")),
                            Triple("Account & Security",IconShieldCheck,listOf("My Profile" to "profile","Verification Centre" to "verification","Welcome & Onboarding" to "welcome"))
                        )
                        groups.forEach{(title,icon,children)->Surface(shape=RoundedCornerShape(14.dp),color=Color.White){Column{
                            Row(Modifier.fillMaxWidth().clickable{expanded=if(expanded==title)null else title}.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){StitchIcon(icon,StitchTeal,Color(0xFFF1F5F9),32);StitchText(title,15,weight=FontWeight.Bold,modifier=Modifier.weight(1f));if(title=="Hive Cash Wallet")StitchText(wallet?.formatBalance()?:"UGX 0",11,Color(0xFF9A5800),FontWeight.Bold);Icon(if(expanded==title)IconMinus else IconChevronRight,null,Modifier.size(16.dp),tint=StitchTeal)}
                            if(expanded==title)children.forEach{(label,key)->TextButton(onClick={if(key=="post"){onDismiss();onPost()}else go(key)},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(horizontal=18.dp,vertical=8.dp)){StitchText(label,12,StitchTeal,modifier=Modifier.weight(1f));StitchText("›",16,StitchTeal)}}
                        }}}
                        TextButton(onClick={go("chat")},modifier=Modifier.fillMaxWidth()){StitchText("Help & Support",12,StitchTeal,FontWeight.Bold)}
                        StitchText("Hive · Your property & living companion",9,StitchMuted,modifier=Modifier.padding(bottom=12.dp))
                    }
                }
            }
        }
    }
}