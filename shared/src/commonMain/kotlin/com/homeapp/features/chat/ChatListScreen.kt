package com.homeapp.features.chat

import com.homeapp.core.theme.ServicesBrand

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.homeapp.core.theme.HiveBrand
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.core.time.formatRelativeAge
import com.homeapp.data.AppContainer
import com.homeapp.data.cloud.CloudRuntime

private data class InboxCard(val id:Long,val name:String,val message:String,val role:String,val context:String,val time:String,val unread:Long,val sample:Boolean=false)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun ChatListScreen(onOpenThread:(Long)->Unit,onBack:()->Unit={},viewModel:ChatListViewModel=viewModel{ChatListViewModel()},onBrowse:()->Unit=onBack,onBookings:()->Unit=onBack,onProfile:()->Unit=onBack) {
    val state by viewModel.ui.collectAsState()
    val properties by remember{AppContainer.propertyRepository.observeAll()}.collectAsState(emptyList())
    val providers by remember{AppContainer.marketplaceRepository.observeAllProviders()}.collectAsState(emptyList())
    var tab by rememberSaveable{mutableStateOf(0)}
    var query by rememberSaveable{mutableStateOf("")}
    var filter by rememberSaveable{mutableStateOf("All Messages")}
    var showMenu by remember{mutableStateOf(false)}
    var sampleThread by rememberSaveable{mutableStateOf<Long?>(null)}
    val rows=state.conversations.map{conversation->
        val property=properties.firstOrNull{it.id==conversation.propertyId}
        val provider=providers.firstOrNull{it.name==conversation.name}
        InboxCard(conversation.id,conversation.name,conversation.lastMessage,if(conversation.propertyId!=null)"Owner" else if(provider!=null)"Partner" else "Inquiry",property?.let{"${it.formatPrice()} · ${it.title}"}?:conversation.propertyId?.let{"Property enquiry · listing #$it"}?:provider?.category?:"Direct conversation",formatRelativeAge(conversation.lastMessageAtEpoch),conversation.unreadCount)
    }.ifEmpty{if(CloudRuntime.preview)listOf(
        InboxCard(-1,"Sample Property Owner","Yes, the parking space is included. Let me know when you would like to visit.","Owner","Sample home · Direct owner enquiry","10:42 AM",1,true),
        InboxCard(-2,"Sample Home Care","Your cleaning request is being reviewed. Choose a suitable time in your booking.","Partner","Sample service conversation","Yesterday",0,true),
        InboxCard(-3,"Sample Home Owner","You: Is the security deposit negotiable?","Owner","Sample property enquiry","2d ago",0,true),
        InboxCard(-4,"HIVE Support Preview","Welcome to the offline inbox preview. Explore messages and enquiries here.","Preview","Sample support thread","3d ago",0,true)
    )else emptyList()}
    val selectedSample=rows.firstOrNull{it.id==sampleThread}
    if(selectedSample!=null){androidx.compose.ui.backhandler.BackHandler{sampleThread=null};SampleInboxThread(selectedSample,{sampleThread=null},onBrowse);return}
    val visible=rows.filter{(query.isBlank()||"${it.name} ${it.message} ${it.context}".contains(query.trim(),true))&&when(filter){"Property Owners"->it.role=="Owner";"Service Pros"->it.role=="Partner";"Unread"->it.unread>0;else->true}}
    Column(Modifier.fillMaxSize().background(ServicesBrand.Page).navigationBarsPadding().imePadding()) {
        Surface(color=ServicesBrand.Page){Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=onBack){Icon(IconBack,"Back")};StitchText("Inbox Messages",20,weight=FontWeight.Bold,modifier=Modifier.weight(1f))
            Box{IconButton(onClick={showMenu=true}){Icon(IconSliders,"Inbox options",Modifier.size(20.dp))};DropdownMenu(showMenu,{showMenu=false}){DropdownMenuItem(text={Text("Unread messages")},onClick={filter="Unread";tab=0;showMenu=false});DropdownMenuItem(text={Text("New inquiry")},onClick={showMenu=false;onBrowse()})}}
            IconButton(onClick=onProfile){StitchIcon(IconPerson,Color.White,ServicesBrand.Primary,32)}
        }}
        Row(Modifier.fillMaxWidth().background(Color.White)){
            listOf("Chat","Call","Feedback").forEachIndexed{index,label->Column(Modifier.weight(1f)){
                TextButton(onClick={tab=index},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){StitchText(label,16,if(tab==index)ServicesBrand.Primary else ServicesBrand.Muted,if(tab==index)FontWeight.Bold else FontWeight.Medium)}
                Box(Modifier.fillMaxWidth().height(2.dp).background(if(tab==index)ServicesBrand.Primary else Color.Transparent))
            }}
        }
        if(tab==0) {
            Column(Modifier.padding(horizontal=16.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,shape=RoundedCornerShape(16.dp),placeholder={StitchText("Search chats, owners, or listing…",13,ServicesBrand.Muted)},leadingIcon={Icon(IconSearch,null,Modifier.size(20.dp))},colors=OutlinedTextFieldDefaults.colors(unfocusedBorderColor=Color.Transparent,focusedBorderColor=ServicesBrand.Primary,unfocusedContainerColor=Color.White,focusedContainerColor=Color.White))
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    listOf("All Messages","Property Owners","Service Pros","Unread").forEach{label->Surface(onClick={filter=label},shape=RoundedCornerShape(10.dp),color=if(filter==label)ServicesBrand.Primary else Color.White){StitchText(label,12,if(filter==label)Color.White else ServicesBrand.Muted,FontWeight.SemiBold,Modifier.padding(horizontal=14.dp,vertical=10.dp))}}
                }
                if(rows.any{it.sample})StitchText("Sample conversations · offline preview",10,ServicesBrand.Muted)
            }
            Box(Modifier.weight(1f)) {
                LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=16.dp,end=16.dp,bottom=88.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    if(visible.isEmpty())item{EmptyState("No matching conversations",subtitle="Try another search or start a property enquiry.",icon=IconChat,actionLabel="Browse properties",onAction=onBrowse)}
                    items(visible,key={it.id}){row->
                        Surface(onClick={if(row.sample)sampleThread=row.id else onOpenThread(row.id)},shape=RoundedCornerShape(18.dp),color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=1.dp){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                                Surface(shape=RoundedCornerShape(14.dp),color=ServicesBrand.Soft){Box(Modifier.size(46.dp),contentAlignment=Alignment.Center){if(row.role=="Partner")Icon(IconBroom,null,tint=ServicesBrand.Primary)else if(row.role=="Preview")Icon(IconShieldCheck,null,tint=ServicesBrand.Primary)else StitchText(row.name.split(" ").take(2).joinToString(""){it.take(1)},18,ServicesBrand.Ink,FontWeight.Bold)}}
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){StitchText(row.name,15,weight=FontWeight.Bold,modifier=Modifier.weight(1f),maxLines=1);StitchPill(row.role,ServicesBrand.Primary,ServicesBrand.Soft)}
                                    StitchText(row.message,13,ServicesBrand.Ink,maxLines=2)
                                }
                            }
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                Surface(Modifier.weight(1f),shape=RoundedCornerShape(8.dp),color=ServicesBrand.Soft){StitchText(row.context,11,ServicesBrand.Ink,FontWeight.SemiBold,Modifier.padding(8.dp),maxLines=1)}
                                if(row.unread>0)Badge(containerColor=ServicesBrand.Primary){Text(row.unread.toString(),Modifier.padding(2.dp))}else StitchText(row.time,9,ServicesBrand.Muted)
                            }
                        }}
                    }
                    item{Surface(shape=RoundedCornerShape(16.dp),color=ServicesBrand.Soft){Row(Modifier.padding(16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){StitchIcon(IconShieldCheck,ServicesBrand.Primary,Color.White);Column(Modifier.weight(1f)){StitchText("Your conversations, your choice",12,weight=FontWeight.Bold);StitchText("Share contact details only when you are comfortable.",11,ServicesBrand.Muted)}}}}
                }
                FloatingActionButton(onClick=onBrowse,modifier=Modifier.align(Alignment.BottomEnd).padding(16.dp),shape=RoundedCornerShape(30.dp),containerColor=ServicesBrand.Primary){Row(Modifier.padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Icon(IconChat,null,tint=Color.White);StitchText("New Inquiry",14,Color.White,FontWeight.Bold)}}
            }
        }else if(tab==1) VoiceCallHistory(state.conversations,onOpenThread,Modifier.weight(1f))
        else Box(Modifier.weight(1f),contentAlignment=Alignment.Center){EmptyState("Your service feedback",subtitle="Open a booking to review completed work or report a problem.",icon=IconStar,actionLabel="Open my bookings",onAction=onBookings)}
    }
}

@Composable
private fun SampleInboxThread(row:InboxCard,onBack:()->Unit,onBrowse:()->Unit) {
    var draft by rememberSaveable(row.id){mutableStateOf("")}
    var messages by rememberSaveable(row.id){mutableStateOf(listOf(row.message))}
    Column(Modifier.fillMaxSize().background(ServicesBrand.Page).navigationBarsPadding().imePadding()){
        AppTopBar(row.name,onBack=onBack,subtitle="Offline sample thread")
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){item{StitchPill("Sample only · no messages are delivered",ServicesBrand.Primary)};items(messages.size){index->Surface(shape=RoundedCornerShape(14.dp),color=com.homeapp.core.theme.UiPalette.Surface){StitchText(messages[index],14,modifier=Modifier.padding(14.dp))}}}
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){OutlinedTextField(draft,{draft=it},modifier=Modifier.weight(1f),placeholder={Text("Try a sample message")},shape=RoundedCornerShape(16.dp));IconButton(onClick={if(draft.isNotBlank()){messages=messages+"You: $draft";draft=""}},enabled=draft.isNotBlank()){Icon(IconSend,"Send sample message",tint=ServicesBrand.Primary)}}
        TextButton(onClick=onBrowse,modifier=Modifier.fillMaxWidth()){StitchText("Start an actual property enquiry",12,ServicesBrand.Ink,FontWeight.Bold)}
    }
}
