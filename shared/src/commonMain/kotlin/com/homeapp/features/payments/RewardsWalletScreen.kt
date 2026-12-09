package com.homeapp.features.payments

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.features.shell.StorefrontBottomBar

@Composable
fun RewardsWalletScreen(onBack:()->Unit,onAddMoney:()->Unit,onTransactions:()->Unit,onSendMoney:()->Unit={},onPayments:()->Unit={},onProperty:()->Unit={},onServices:()->Unit={},onChat:()->Unit={},onProfile:()->Unit={},onSaved:()->Unit={}) {
    val vm:PaymentsViewModel=viewModel{PaymentsViewModel()}
    val state by vm.uiState.collectAsState()
    var tab by rememberSaveable{mutableStateOf("Gift Cards")}
    var category by rememberSaveable{mutableStateOf("All")}
    var query by rememberSaveable{mutableStateOf("")}
    var info by remember{mutableStateOf(false)}
    val navy=Color(0xFF101744)
    val samples=listOf(Triple("Domino's Pizza","Food",Color(0xFF006491)),Triple("Zomato Gift Card","Food",Color(0xFFE23744)),Triple("Swiggy Money","Food",Color(0xFFFC8019)),Triple("Amazon Pay Card","Marketplace",Color(0xFF0F172A)))
    val shown=samples.filter{(category=="All"||it.second==category)&&it.first.contains(query.trim(),true)}
    if(info)AlertDialog(onDismissRequest={info=false},title={StitchText("Sample reward",17,weight=FontWeight.Bold)},text={Text("This is an offline sample catalogue. Voucher purchase, redemption and membership benefits are not active.")},confirmButton={TextButton(onClick={info=false}){Text("Close")}})
    Column(Modifier.fillMaxSize().background(StitchPage)) {
        Surface(color=Color.White){Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(IconBack,"Back")};StitchIcon(IconWallet,Color.White,Color(0xFFFF3752),28);StitchText("HIVE",18,weight=FontWeight.ExtraBold,modifier=Modifier.padding(start=8.dp));StitchText("Wallet",11,StitchMuted,modifier=Modifier.padding(start=5.dp))}}
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().background(navy).padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    listOf("Hive Cash","Gift Cards","My Rewards").forEach{label->Surface(onClick={tab=label},modifier=Modifier.weight(1f),shape=RoundedCornerShape(30.dp),color=if(tab==label)Color(0xFF28366F)else Color.White.copy(alpha=.10f),border=BorderStroke(.7.dp,Color.White.copy(alpha=.15f))){Box(Modifier.padding(vertical=8.dp),contentAlignment=Alignment.Center){StitchText(label,11,Color.White,FontWeight.Bold)}}}
                }
                Surface(shape=RoundedCornerShape(12.dp),color=Color(0xFF1B2358),border=BorderStroke(.7.dp,Color(0xFF3B4788))) {
                    Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Column(Modifier.weight(1f)){StitchText("Your balance",10,Color(0xFFBAC4E7));StitchText(state.account?.formatBalance()?:"UGX 0",15,Color.White,FontWeight.ExtraBold)}
                        Column(Modifier.weight(1f)){StitchText("Reward activity",10,Color(0xFFBAC4E7));StitchText(if(CloudRuntime.preview)"Offline preview" else "No rewards yet",12,Color.White,FontWeight.Bold)}
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Surface(onClick=onTransactions,modifier=Modifier.width(275.dp),shape=RoundedCornerShape(16.dp),color=Color(0xFFECFDF5)){
                        Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){StitchText("Your wallet, at a glance",15,weight=FontWeight.ExtraBold);StitchText("Track your payment activity in one place",11,StitchMuted);StitchPill("View History  →",Color.White,Color(0xFF00A368))};StitchIcon(IconCreditCard,Color(0xFF00A368),Color(0xFFD1FAE5),44)}
                    }
                    Surface(onClick=onAddMoney,modifier=Modifier.width(210.dp),shape=RoundedCornerShape(16.dp),color=Color(0xFF33246B)){Column(Modifier.padding(16.dp)){StitchText("Hive Cash",17,Color(0xFFE9D5FF),FontWeight.ExtraBold);StitchText("Manage your test balance",11,Color.White);TextButton(onClick=onAddMoney){StitchText("Add Money  →",11,Color.White,FontWeight.Bold)}}}
                }
            }
            Surface(onClick={info=true},modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp).offset(y=(-8).dp),shape=RoundedCornerShape(12.dp),color=Color(0xFF141414),border=BorderStroke(1.dp,Color(0xFF927036))){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){StitchIcon(IconCrown,Color(0xFFFBBF24),Color(0xFF34280F),36);Column(Modifier.weight(1f).padding(start=10.dp)){StitchText("VIP MEMBERSHIP",10,Color(0xFFFBBF24),FontWeight.ExtraBold);StitchText("Explore future member rewards",11,Color(0xFFD4D4D8))};StitchText("Preview",11,Color.White,FontWeight.Bold)}}
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(tab=="Hive Cash"){
                    StitchText("Your Hive Cash",18,weight=FontWeight.ExtraBold);StitchText(state.account?.formatBalance()?:"UGX 0",28,navy,FontWeight.ExtraBold)
                    StitchText("Test wallet activity. No real money is moved.",12,StitchMuted)
                    Button(onClick=onSendMoney,modifier=Modifier.fillMaxWidth()){Text("Send money")};OutlinedButton(onClick=onAddMoney,modifier=Modifier.fillMaxWidth()){Text("Add money")};TextButton(onClick=onTransactions){Text("View transactions")}
                }else if(tab=="My Rewards"){
                    EmptyState("No rewards to claim",subtitle="Eligible rewards will appear here when available.",icon=IconCrown)
                }else{
                    StitchSection("Gift Vouchers","View History",onTransactions)
                    StitchText(if(CloudRuntime.preview)"Sample catalogue · redemptions unavailable" else "Browse available brand vouchers",11,StitchMuted)
                    OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),placeholder={StitchText("Search brand voucher…",11,Color(0xFF94A3B8))},singleLine=true,shape=RoundedCornerShape(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("All","Food","Marketplace","Fashion","E-Commerce").forEach{label->FilterChip(selected=category==label,onClick={category=label},label={StitchText(label,11,if(category==label)Color(0xFF1D4ED8)else StitchMuted)})}}
                    if(CloudRuntime.preview)shown.chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){row.forEach{(name,_,color)->Surface(onClick={info=true},modifier=Modifier.weight(1f),shape=RoundedCornerShape(16.dp),color=Color.White,border=BorderStroke(1.dp,Color(0xFFE2E8F0))){Column{Box(Modifier.fillMaxWidth().height(128.dp).background(color).padding(12.dp)){StitchText(name.substringBefore(" Gift").substringBefore(" Card"),if(name.startsWith("Zomato"))24 else 18,Color.White,FontWeight.ExtraBold,Modifier.align(Alignment.Center));StitchText("GIFT CARD",9,Color.White.copy(alpha=.8f),modifier=Modifier.align(Alignment.BottomStart))};Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){StitchText(name,12,weight=FontWeight.Bold,maxLines=1);StitchPill("Preview offer",Color(0xFF92610C),Color(0xFFFFF7DF))}}}};if(row.size==1)Spacer(Modifier.weight(1f))}}
                    else EmptyState("No vouchers available yet",subtitle="Available brand offers will be listed here.",icon=IconWallet)
                }
            }
        }
    }
}
