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
import coil3.compose.AsyncImage
import androidx.compose.ui.graphics.Brush
import com.homeapp.core.theme.HiveBrand
import com.homeapp.core.theme.ServicesBrand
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
    var username by remember(user?.id){mutableStateOf("")}
    LaunchedEffect(user?.id){if(user!=null)runCatching{com.homeapp.features.profile.PersonalDetailsStore.load(user.id).username}.onSuccess{username=it}}
    val name=username.ifBlank{user?.fullName?:"Guest"}
    val initials=name.split(" ").filter{it.isNotBlank()}.take(2).joinToString(""){it.take(1).uppercase()}
    var more by rememberSaveable{mutableStateOf(false)}
    var expanded by rememberSaveable{mutableStateOf<String?>(null)}
    fun go(key:String){onDismiss();onDestination(key)}
    fun category(value:ServiceCategory){onDismiss();onCategory(value)}
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.25f)).clickable(onClick=onDismiss)) {
            Surface(Modifier.fillMaxWidth(.94f).widthIn(max=440.dp).fillMaxHeight().align(Alignment.CenterStart).clickable(interactionSource=remember{MutableInteractionSource()},indication=null){},color=ServicesBrand.Page,shape=RoundedCornerShape(topEnd=24.dp,bottomEnd=24.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                    Surface(shape=RoundedCornerShape(bottomStart=28.dp,bottomEnd=28.dp),color=ServicesBrand.Primary,shadowElevation=3.dp) {
                        Column(Modifier.background(Brush.linearGradient(ServicesBrand.Gradient)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                Surface(onClick={go("settings")},shape=CircleShape,color=com.homeapp.core.theme.UiPalette.Surface){Box(Modifier.size(46.dp),contentAlignment=Alignment.Center){if(!user?.photoUrl.isNullOrBlank()) AsyncImage(model=user?.photoUrl,contentDescription="Your profile picture",modifier=Modifier.size(46.dp).clip(CircleShape),contentScale=ContentScale.Crop) else StitchText(initials,20,ServicesBrand.Ink,FontWeight.Bold)}}
                                Column(Modifier.weight(1f).clickable{go("settings")}){StitchText(name,18,Color.White,FontWeight.Bold,maxLines=1);StitchText(user?.phone?.ifBlank{"Your account"}?:"Sign in to personalise",10,ServicesBrand.OnPrimary,maxLines=1)}
                                IconButton(onClick={go("settings")}){Icon(IconSliders,"Settings",tint=Color.White)}
                                IconButton(onClick=onDismiss){Icon(IconClose,"Close menu",tint=Color.White)}
                            }
                            Surface(onClick={onDismiss();onPost()},shape=RoundedCornerShape(16.dp),color=com.homeapp.core.theme.UiPalette.Surface){Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){StitchIcon(IconUpload,ServicesBrand.Ink,ServicesBrand.Soft,36);Column(Modifier.weight(1f)){StitchText("Post your property",17,weight=FontWeight.Bold);StitchText("Zero brokerage · Direct owners",11,StitchMuted)};StitchPill("FREE",Color.White,ServicesBrand.Primary);Icon(IconChevronRight,null,Modifier.size(16.dp),tint=ServicesBrand.Ink)}}
                        }
                    }
                    Row(Modifier.padding(horizontal=16.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        listOf("Inbox" to "chat","My Activity" to "activity","My Listings" to "listings").forEach{(label,key)->Surface(onClick={go(key)},modifier=Modifier.weight(1f),shape=RoundedCornerShape(12.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(.7.dp,ServicesBrand.Border)){Box(Modifier.padding(vertical=10.dp),contentAlignment=Alignment.Center){StitchText(label,10,ServicesBrand.Ink,FontWeight.Bold)}}}
                    }
                    Surface(Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(20.dp),color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=1.dp){
                        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            StitchText("HOME CARE",10,StitchMuted,FontWeight.Bold)
                            StitchText("Because Your Home Deserves The Best.",18,weight=FontWeight.Bold)
                            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp))){
                                Image(painterResource(Res.drawable.service_painting_scene),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xB3000000)))))
                                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){StitchText("Home Painting",17,Color.White,FontWeight.Bold);StitchText("Find your painting partner",10,Color.White)};Button(onClick={category(ServiceCategory.PAINTING)},shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=ServicesBrand.Primary),contentPadding=PaddingValues(horizontal=14.dp,vertical=6.dp)){StitchText("Book",12,Color.White,FontWeight.Bold)}}
                            }
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                listOf(Triple("Painting",IconPaintRoller,ServiceCategory.PAINTING),Triple("Packers &\nMovers",IconTruck,ServiceCategory.MOVING),Triple("Home\nCleaning",IconBroom,ServiceCategory.CLEANING),Triple("AC Repair",IconSnowflake,ServiceCategory.AC_REPAIR)).forEach{(label,icon,value)->Column(Modifier.weight(1f).clickable{category(value)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){StitchIcon(icon,ServicesBrand.Ink,ServicesBrand.Soft,40);Text(label,style=MaterialTheme.typography.labelSmall,color=ServicesBrand.Ink,textAlign=androidx.compose.ui.text.style.TextAlign.Center)}}
                            }
                            if(more)FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                listOf("Plumbing" to ServiceCategory.PLUMBING,"Electrical" to ServiceCategory.ELECTRICAL,"Interiors" to ServiceCategory.INTERIOR_DESIGN,"Appliances" to ServiceCategory.APPLIANCE).forEach{(label,value)->TextButton(onClick={category(value)}){StitchText(label,11,ServicesBrand.Ink)}}
                            }
                            Button(onClick={more=!more},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=ServicesBrand.Primary)){StitchText(if(more)"Fewer Services  ⌃" else "+4 More Services  ⌄",13,Color.White,FontWeight.Bold)}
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
                            Triple("Account & Security",IconShieldCheck,listOf("Settings" to "settings","Verification Centre" to "verification","Welcome & Onboarding" to "welcome"))
                        )
                        groups.forEach{(title,icon,children)->Surface(shape=RoundedCornerShape(14.dp),color=com.homeapp.core.theme.UiPalette.Surface){Column{
                            Row(Modifier.fillMaxWidth().clickable{expanded=if(expanded==title)null else title}.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){StitchIcon(icon,ServicesBrand.Ink,ServicesBrand.Soft,32);StitchText(title,15,weight=FontWeight.Bold,modifier=Modifier.weight(1f));if(title=="Hive Cash Wallet")StitchText(wallet?.formatBalance()?:"UGX 0",11,ServicesBrand.Ink,FontWeight.Bold);Icon(if(expanded==title)IconMinus else IconChevronRight,null,Modifier.size(16.dp),tint=ServicesBrand.Ink)}
                            if(expanded==title)children.forEach{(label,key)->TextButton(onClick={if(key=="post"){onDismiss();onPost()}else go(key)},modifier=Modifier.fillMaxWidth(),contentPadding=PaddingValues(horizontal=18.dp,vertical=8.dp)){StitchText(label,12,ServicesBrand.Ink,modifier=Modifier.weight(1f));StitchText("›",16,ServicesBrand.Ink)}}
                        }}}
                        TextButton(onClick={go("chat")},modifier=Modifier.fillMaxWidth()){StitchText("Help & Support",12,ServicesBrand.Ink,FontWeight.Bold)}
                        StitchText("Hive · Your property & living companion",9,StitchMuted,modifier=Modifier.padding(bottom=12.dp))
                    }
                }
            }
        }
    }
}