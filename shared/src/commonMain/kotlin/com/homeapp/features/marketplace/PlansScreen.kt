package com.homeapp.features.marketplace

import com.homeapp.core.theme.HiveBrand

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.data.cloud.*
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState

@Composable
fun PlansScreen(onBack:()->Unit,initialPropertyType:String="Residential") {
    val accountAction = LocalAccountAction.current
    val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
    val userId=(auth as? AuthState.SignedIn)?.user?.id?:0L
    val role by remember(userId){AppContainer.workspaceRepository.observeRole(userId)}.collectAsState(WorkspaceRole.CUSTOMER)
    var audience by rememberSaveable{mutableStateOf("Tenant")}
    var propertyType by rememberSaveable(initialPropertyType){mutableStateOf(initialPropertyType)}
    val plan=if(audience in listOf("Owner","Seller"))"OWNER_PORTFOLIO" else "SEARCH_PASS"
    val interest by remember(userId){AppContainer.workspaceRepository.observePlanInterest(userId)}.collectAsState(emptyList())
    var cloudInterested by remember(plan){mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()
    val scroll=rememberScrollState()
    LaunchedEffect(plan,userId){if(CloudRuntime.enabled && userId != 0L)runCatching{cloudInterested=SupabaseGateway.read("marketplace_plan_interest?select=plan&plan=eq.$plan").rows().isNotEmpty()}}
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Surface(color=Color(0xFFC51F38)) {
            Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
                IconButton(onClick=onBack){Icon(IconBack,"Back",tint=Color.White)}
                StitchText("%",23,Color.White,FontWeight.ExtraBold,Modifier.padding(horizontal=8.dp))
                StitchText("HIVE Plans",18,Color.White,FontWeight.ExtraBold)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(16.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            PlanPanel {
                StitchText("Hey, are you Tenant, Owner, Buyer or Seller?",14,weight=FontWeight.SemiBold)
                Spacer(Modifier.height(18.dp))
                listOf(listOf("Tenant" to IconPerson,"Owner" to IconHome),listOf("Buyer" to IconPerson,"Seller" to IconBuilding)).forEach{row->
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){row.forEach{(label,icon)->PlanChoice(label,"",icon,audience==label,Modifier.weight(1f)){audience=label}}}
                    Spacer(Modifier.height(12.dp))
                }
            }
            PlanPanel {
                StitchText("What kind of property do you want to ${if(audience in listOf("Buyer","Seller"))"buy or sell" else "rent"}?",14,weight=FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    PlanChoice("Residential","Flats & Houses",IconHome,propertyType=="Residential",Modifier.weight(1f)){propertyType="Residential"}
                    PlanChoice("Commercial","Shops & Offices",IconBuilding,propertyType=="Commercial",Modifier.weight(1f)){propertyType="Commercial"}
                }
            }
            PlanPanel {
                Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){StitchIcon(IconCrown,HiveBrand.Plum,HiveBrand.Cream,42);Spacer(Modifier.height(12.dp));StitchText("Explore tools for your next chapter",17,weight=FontWeight.ExtraBold);StitchText("Free during launch. Future plans are optional.",12,StitchMuted,modifier=Modifier.padding(top=6.dp))}
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth().background(HiveBrand.Soft,RoundedCornerShape(10.dp)).padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                    StitchText("Features",12,weight=FontWeight.Bold,modifier=Modifier.weight(1.5f))
                    StitchText("Free",12,StitchMuted,FontWeight.Bold,Modifier.weight(1f))
                    StitchText("Future Plans",11,StitchTeal,FontWeight.Bold,Modifier.weight(1f))
                }
                listOf(Triple("Property discovery","Included","Included"),Triple("Basic owner chat","Included","Included"),Triple("Workspace records","Included","Included"),Triple("Advanced search","Basic","Planned"),Triple("Portfolio tools","Basic","Planned"),Triple("Subscriptions","Inactive","Inactive")).forEach{(feature,free,future)->
                    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                        StitchText(feature,11,modifier=Modifier.weight(1.5f))
                        StitchText(free,10,StitchMuted,modifier=Modifier.weight(1f))
                        StitchText(future,10,StitchTeal,FontWeight.Bold,Modifier.weight(1f))
                    }
                    HorizontalDivider(color=HiveBrand.Soft)
                }
                Spacer(Modifier.height(16.dp))
                StitchText(when(plan){"PROVIDER_PRO"->"Provider Pro";"OWNER_PORTFOLIO"->"Owner Portfolio";else->"House Search Pass"},16,weight=FontWeight.ExtraBold)
                StitchText("Pricing and release dates are not confirmed. Registering interest does not subscribe you or collect payment.",12,StitchMuted,modifier=Modifier.padding(top=6.dp))
                Spacer(Modifier.height(12.dp))
                OutlinedButton(enabled=!cloudInterested&&interest.none{it.plan==plan},onClick={accountAction("register interest in a plan") {scope.launch{runCatching{if(CloudRuntime.enabled){SupabaseGateway.write("marketplace_plan_interest",json("user_id" to SupabaseGateway.identity.value,"plan" to plan));cloudInterested=true}else AppContainer.workspaceRepository.interest(userId,plan)}.onSuccess{notice="Interest saved. You have not subscribed."}.onFailure{notice=it.message?:"Unable to save"}}}},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(10.dp)){
                    StitchText(if(cloudInterested||interest.any{it.plan==plan})"Interest saved" else "Register interest — no charge",12,StitchTeal,FontWeight.Bold)
                }
                if(notice.isNotBlank())StitchText(notice,12,StitchTeal)
            }
        }
        Surface(color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=4.dp){Button(onClick={scope.launch{scroll.animateScrollTo(scroll.maxValue)}},modifier=Modifier.fillMaxWidth().padding(10.dp),shape=RoundedCornerShape(8.dp),colors=ButtonDefaults.buttonColors(containerColor=HiveBrand.Plum)){StitchText("Show $propertyType Plans",14,Color.White,FontWeight.ExtraBold,Modifier.padding(vertical=5.dp))}}
    }
}
@Composable
private fun PlanPanel(content:@Composable ColumnScope.()->Unit){Surface(shape=RoundedCornerShape(18.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(1.dp,HiveBrand.Border),shadowElevation=2.dp){Column(Modifier.fillMaxWidth().padding(16.dp),content=content)}}
@Composable
private fun PlanChoice(title:String,subtitle:String,icon:ImageVector,selected:Boolean,modifier:Modifier,onClick:()->Unit){
    Surface(onClick=onClick,modifier=modifier.heightIn(min=96.dp),shape=RoundedCornerShape(12.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(if(selected)2.dp else 1.dp,if(selected)HiveBrand.Plum else HiveBrand.Border)){
        Box(Modifier.padding(12.dp)){
            if(selected)Icon(IconCheck,null,Modifier.align(Alignment.TopEnd).size(18.dp),tint=HiveBrand.Plum)
            Column(Modifier.fillMaxWidth().padding(top=7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                Icon(icon,null,Modifier.size(28.dp),tint=HiveBrand.Plum);StitchText(title,14,weight=if(selected)FontWeight.ExtraBold else FontWeight.Medium)
                if(subtitle.isNotBlank())StitchText(subtitle,10,StitchMuted)
            }
        }
    }
}
