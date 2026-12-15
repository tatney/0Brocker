package com.homeapp.features.payments

import com.homeapp.core.theme.ServicesBrand

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.*
import com.homeapp.core.theme.HiveBrand
import com.homeapp.core.widgets.*
import com.homeapp.data.cloud.CloudRuntime

@Composable
@Suppress("UNUSED_PARAMETER")
fun RewardsWalletScreen(onBack:()->Unit,onAddMoney:()->Unit,onTransactions:()->Unit,onSendMoney:()->Unit={},onPayments:()->Unit={},onProperty:()->Unit={},onServices:()->Unit={},onChat:()->Unit={},onProfile:()->Unit={},onSaved:()->Unit={}) {
 val vm:PaymentsViewModel=viewModel{PaymentsViewModel()}
 val state by vm.uiState.collectAsState()
 var tab by rememberSaveable{mutableStateOf("Hive Cash")}
 var category by rememberSaveable{mutableStateOf("All")}
 var query by rememberSaveable{mutableStateOf("")}
 var info by remember{mutableStateOf(false)}
 val samples=listOf("Domino's Pizza" to "Food","Zomato Gift Card" to "Food","Swiggy Money" to "Food","Amazon Pay Card" to "Marketplace")
 val shown=samples.filter{(category=="All"||it.second==category)&&it.first.contains(query.trim(),true)}
 if(info)AlertDialog(onDismissRequest={info=false},title={Text("Sample reward")},text={Text("This is an offline sample catalogue. Voucher purchase, redemption and membership benefits are not active.")},confirmButton={TextButton(onClick={info=false}){Text("Close")}})
 Column(Modifier.fillMaxSize().background(ServicesBrand.Page).navigationBarsPadding(),horizontalAlignment=Alignment.CenterHorizontally) {
  AppTopBar("Wallet",onBack=onBack)
  Column(Modifier.weight(1f).widthIn(max=720.dp).fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
   Surface(shape=RoundedCornerShape(24.dp),color=ServicesBrand.Primary) {
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(ServicesBrand.Gradient)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
     Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
      StitchIcon(IconWallet,ServicesBrand.Primary,HiveBrand.Gold,40)
      Text("Your Hive Cash",style=MaterialTheme.typography.titleMedium,color=Color.White,fontWeight=FontWeight.Bold)
     }
     Text("Available balance",style=MaterialTheme.typography.bodyMedium,color=ServicesBrand.OnPrimary)
     Text(state.account?.formatBalance()?:"UGX 0",style=MaterialTheme.typography.headlineLarge,color=Color.White,fontWeight=FontWeight.Bold)
     Text(if(CloudRuntime.preview)"Offline test wallet. No real money is moved." else "Live money transfers and reward redemption are not connected yet.",style=MaterialTheme.typography.bodySmall,color=ServicesBrand.OnPrimary)
    }
   }
   Surface(shape=RoundedCornerShape(16.dp),color=ServicesBrand.Soft) {
    Row(Modifier.fillMaxWidth().padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
     listOf("Hive Cash","Gift Cards","My Rewards").forEach{label->
      Surface(onClick={tab=label},modifier=Modifier.weight(1f).heightIn(min=52.dp),shape=RoundedCornerShape(12.dp),color=if(tab==label)ServicesBrand.Primary else Color.Transparent) {
       Box(Modifier.padding(horizontal=8.dp,vertical=12.dp),contentAlignment=Alignment.Center){Text(label,style=MaterialTheme.typography.labelLarge,color=if(tab==label)Color.White else ServicesBrand.Primary,fontWeight=FontWeight.Bold)}
      }
     }
    }
   }
   when(tab) {
    "Hive Cash"->{
     Button(onClick=onAddMoney,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=HiveBrand.Gold,contentColor=ServicesBrand.Primary)){Icon(IconPlus,null,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Add money",fontWeight=FontWeight.Bold)}
     OutlinedButton(onClick=onSendMoney,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=RoundedCornerShape(14.dp)){Icon(IconSend,null,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Send money")}
     Surface(onClick=onTransactions,shape=RoundedCornerShape(18.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(1.dp,ServicesBrand.Border)) {
      Row(Modifier.fillMaxWidth().padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
       StitchIcon(IconClock,ServicesBrand.Primary,ServicesBrand.Soft,44)
       Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text("Transaction history",fontWeight=FontWeight.Bold);Text("Review your wallet activity",style=MaterialTheme.typography.bodyMedium,color=ServicesBrand.Muted)}
       Icon(IconChevronRight,null,tint=ServicesBrand.Primary)
      }
     }
    }
    "My Rewards"->EmptyState("No rewards to claim",subtitle="Eligible rewards will appear here when available.",icon=IconCrown)
    else->{
     Text("Gift vouchers",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
     Text(if(CloudRuntime.preview)"Sample catalogue · redemptions unavailable" else "Available brand offers will appear here.",style=MaterialTheme.typography.bodyMedium,color=ServicesBrand.Muted)
     OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),label={Text("Search gift vouchers")},singleLine=true,shape=RoundedCornerShape(14.dp))
     Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("All","Food","Marketplace","Fashion","E-Commerce").forEach{label->FilterChip(selected=category==label,onClick={category=label},label={Text(label)})}}
     if(CloudRuntime.preview) {
      if(shown.isEmpty())EmptyState("No matching vouchers",subtitle="Try a different search or category.",icon=IconSearch)
      val fontScale=LocalDensity.current.fontScale
      BoxWithConstraints(Modifier.fillMaxWidth()) {
       val columns=if(maxWidth<340.dp||fontScale>1.2f)1 else 2
       Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        shown.chunked(columns).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
         row.forEach{(name,_)->Surface(onClick={info=true},modifier=Modifier.weight(1f),shape=RoundedCornerShape(18.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(1.dp,ServicesBrand.Border)) {
          Column {
           Box(Modifier.fillMaxWidth().heightIn(min=110.dp).background(ServicesBrand.Soft).padding(16.dp),contentAlignment=Alignment.Center){Text(name,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=ServicesBrand.Ink)}
           Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(name,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Bold);StitchPill("Preview offer",ServicesBrand.Primary,HiveBrand.Cream)}
          }
         }}
         if(row.size<columns)Spacer(Modifier.weight(1f))
        }}
       }
      }
     }else EmptyState("No vouchers available yet",subtitle="Available brand offers will be listed here.",icon=IconWallet)
    }
   }
   Surface(onClick={info=true},shape=RoundedCornerShape(18.dp),color=HiveBrand.Cream) {
    Row(Modifier.fillMaxWidth().padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
     Icon(IconCrown,null,tint=ServicesBrand.Primary)
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text("Membership rewards",fontWeight=FontWeight.Bold);Text("Preview only. Benefits are not active yet.",style=MaterialTheme.typography.bodySmall,color=ServicesBrand.Ink)}
    }
   }
  }
 }
}
