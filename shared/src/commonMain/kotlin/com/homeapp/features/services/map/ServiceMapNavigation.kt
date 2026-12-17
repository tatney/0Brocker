package com.homeapp.features.services.map

import androidx.compose.foundation.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.homeapp.core.icons.*
import com.homeapp.core.model.icon
import com.homeapp.core.theme.ServicesBrand
import com.homeapp.core.theme.UiPalette
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import com.homeapp.data.model.ServiceCategory
import kotlinx.coroutines.launch

private data class ServiceGroup(val title:String,val categories:List<ServiceCategory>)
private val serviceGroups=listOf(
    ServiceGroup("Home care",listOf(ServiceCategory.CLEANING,ServiceCategory.GARDENING,ServiceCategory.PEST_CONTROL)),
    ServiceGroup("Repairs & installations",listOf(ServiceCategory.PLUMBING,ServiceCategory.ELECTRICAL,ServiceCategory.REPAIRS,ServiceCategory.CARPENTRY,ServiceCategory.AC_REPAIR,ServiceCategory.APPLIANCE,ServiceCategory.WELDING)),
    ServiceGroup("Home projects",listOf(ServiceCategory.PAINTING,ServiceCategory.INTERIOR_DESIGN,ServiceCategory.MOVING)),
    ServiceGroup("Personal & other",listOf(ServiceCategory.BEAUTY,ServiceCategory.CHEF,ServiceCategory.AUTOMOTIVE)),
)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun MoreServiceCategories(selected:ServiceCategory,onBack:()->Unit,onSelect:(ServiceCategory)->Unit) {
    androidx.compose.ui.backhandler.BackHandler { onBack() }
    val list=rememberLazyListState()
    val scope=rememberCoroutineScope()
    var activeGroup by remember {mutableStateOf(0)}
    Column(Modifier.fillMaxSize().background(ServicesBrand.Page).navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=onBack){Icon(IconBack,"Back to service map",tint=ServicesBrand.Ink)}
            Text("More services",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=ServicesBrand.Ink)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            serviceGroups.forEachIndexed{index,group->FilterChip(selected=activeGroup==index,onClick={activeGroup=index;scope.launch{list.animateScrollToItem(index)}},label={Text(group.title)},colors=FilterChipDefaults.filterChipColors(containerColor=UiPalette.Surface,labelColor=ServicesBrand.Ink,selectedContainerColor=ServicesBrand.Primary,selectedLabelColor=Color.White),border=BorderStroke(1.dp,ServicesBrand.Border))}
        }
        HorizontalDivider(color=ServicesBrand.Border)
        LazyColumn(state=list,modifier=Modifier.weight(1f),contentPadding=PaddingValues(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            serviceGroups.forEach{group->item(key=group.title) {
                Column(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(group.title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=ServicesBrand.Ink)
                    group.categories.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        row.forEach{category->CompactServiceChip(category,selected==category,{onSelect(category)},Modifier.weight(1f))}
                        if(row.size==1)Spacer(Modifier.weight(1f))
                    }}
                    HorizontalDivider(Modifier.padding(top=8.dp),color=ServicesBrand.Border)
                }
            }}
        }
        TextButton(onClick={onSelect(ServiceCategory.ALL)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Show all services")}
    }
}

@Composable
internal fun ServiceMapNavigation(onDismiss:()->Unit,onDestination:(String)->Unit) {
    val auth by remember{AppContainer.authRepository.observeSession()}.collectAsState(AuthState.SignedOut)
    val user=(auth as? AuthState.SignedIn)?.user
    fun go(key:String){onDismiss();onDestination(key)}
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.4f)).clickable(onClick=onDismiss)) {
            Surface(modifier=Modifier.align(Alignment.CenterEnd).fillMaxWidth(.9f).widthIn(max=380.dp).fillMaxHeight().clickable(interactionSource=remember{MutableInteractionSource()},indication=null){},shape=RoundedCornerShape(topStart=28.dp,bottomStart=28.dp),color=UiPalette.Surface) {
                Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(ServicesBrand.Gradient)).statusBarsPadding().padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Text("Menu",Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=Color.White)
                            IconButton(onClick=onDismiss){Icon(IconClose,"Close navigation menu",tint=Color.White)}
                        }
                        Text(user?.fullName?:"Explore services",style=MaterialTheme.typography.bodyMedium,color=ServicesBrand.OnPrimary)
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("EXPLORE",Modifier.padding(start=12.dp,top=8.dp,bottom=4.dp),style=MaterialTheme.typography.labelSmall,color=ServicesBrand.Muted)
                        MenuDestination("Home",IconHome,false){go("HOME")}
                        MenuDestination("Property",IconPropertyCubes,false){go("PROPERTY")}
                        MenuDestination("Services",IconWrench,true){go("SERVICES")}
                        HorizontalDivider(Modifier.padding(vertical=8.dp),color=ServicesBrand.Border)
                        Text("YOUR ACCOUNT",Modifier.padding(start=12.dp,bottom=4.dp),style=MaterialTheme.typography.labelSmall,color=ServicesBrand.Muted)
                        MenuDestination("My bookings",IconCalendar,false){go("BOOKINGS")}
                        MenuDestination("Messages",IconChat,false){go("CHAT")}
                        MenuDestination("Wallet",IconWallet,false){go("WALLET")}
                        MenuDestination("Profile",IconPerson,false){go("PROFILE")}
                        MenuDestination("Settings",IconSliders,false){go("SETTINGS")}
                    }
                    OutlinedButton(onClick=onDismiss,modifier=Modifier.fillMaxWidth().padding(20.dp).heightIn(min=48.dp)){Text("Return to map")}
                }
            }
        }
    }
}

@Composable
private fun MenuDestination(label:String,icon:ImageVector,selected:Boolean,onClick:()->Unit) {
    Surface(onClick=onClick,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),color=if(selected)ServicesBrand.Soft else Color.Transparent) {
        Row(Modifier.padding(horizontal=14.dp,vertical=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Icon(icon,null,Modifier.size(22.dp),tint=ServicesBrand.Ink)
            Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,color=ServicesBrand.Ink)
            Icon(IconChevronRight,null,Modifier.size(18.dp),tint=ServicesBrand.Muted)
        }
    }
}

/** Compact visible pill with a minimum 48dp touch area. */
@Composable
internal fun CompactServiceChip(category:ServiceCategory,selected:Boolean,onClick:()->Unit,modifier:Modifier=Modifier) {
    CompactMapChip(category.label,category.icon,selected,onClick,modifier)
}

@Composable
internal fun MoreServicesChip(onClick:()->Unit) {
    CompactMapChip("More",IconPlus,null,onClick)
}

@Composable
private fun CompactMapChip(label:String,icon:ImageVector,selected:Boolean?,onClick:()->Unit,modifier:Modifier=Modifier) {
    val touch=if(selected==null)Modifier.clickable(role=Role.Button,onClick=onClick) else Modifier.selectable(selected=selected,onClick=onClick,role=Role.RadioButton)
    val foreground=if(selected==true)Color.White else ServicesBrand.Ink
    Box(modifier.then(touch).heightIn(min=48.dp),contentAlignment=Alignment.CenterStart) {
        Surface(shape=CircleShape,color=if(selected==true)ServicesBrand.Primary else ServicesBrand.Soft,border=BorderStroke(1.dp,ServicesBrand.Border)) {
            Row(Modifier.heightIn(min=36.dp).padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Icon(icon,null,Modifier.size(16.dp),tint=foreground)
                Text(label,color=foreground,fontSize=12.sp,lineHeight=16.sp,fontWeight=FontWeight.SemiBold)
            }
        }
    }
}
