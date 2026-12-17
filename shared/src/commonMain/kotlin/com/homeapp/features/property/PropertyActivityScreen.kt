package com.homeapp.features.property

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.homeapp.core.theme.HiveBrand
import com.homeapp.core.theme.ServicesBrand
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState

/** Property leads and meetings have their own destination, separate from the business workspace. */
@Composable
fun PropertyActivityScreen(onBack:()->Unit,onBrowse:()->Unit,onThread:(Long)->Unit,onWorkspace:()->Unit,onProperty:(Long)->Unit) {
    val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
    val userId=(auth as? AuthState.SignedIn)?.user?.id?:0L
    val saved by remember{AppContainer.propertyRepository.observeFavoriteProperties()}.collectAsState(emptyList())
    val conversations by remember{AppContainer.chatRepository.observeConversations()}.collectAsState(emptyList())
    val propertyConversations = conversations.filter { it.propertyId != null }
    val records by remember(userId){AppContainer.workspaceRepository.observeRecords(userId)}.collectAsState(emptyList())
    val viewings=records.filter{it.kind=="VIEWING"}
    var tab by rememberSaveable{mutableStateOf(0)}
    var filter by rememberSaveable{mutableStateOf("Shortlisted")}
    Column(Modifier.fillMaxSize().background(ServicesBrand.Page)) {
        Surface(color=ServicesBrand.Primary) {
            Column {
                Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(IconBack,"Back",tint=Color.White)};StitchText("My Activity",23,Color.White,FontWeight.ExtraBold)}
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp)) {
                    listOf("Property Leads" to IconHome,"Meetings & Feedback" to IconCalendar).forEachIndexed{index,(title,icon)->
                        Surface(onClick={tab=index},modifier=Modifier.weight(1f),shape=RoundedCornerShape(topStart=20.dp,topEnd=20.dp),color=if(tab==index)com.homeapp.core.theme.UiPalette.Surface else Color.Transparent){
                            Row(Modifier.padding(horizontal=10.dp,vertical=15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                Icon(icon,null,Modifier.size(18.dp),tint=if(tab==index)ServicesBrand.Ink else Color.White)
                                StitchText(title,12,if(tab==index)ServicesBrand.Ink else Color.White,FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if(tab==0) {
            Row(Modifier.fillMaxWidth().background(com.homeapp.core.theme.UiPalette.Surface).horizontalScroll(rememberScrollState()).padding(16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("Shortlisted","Contacted").forEach{label->
                    Surface(onClick={filter=label},shape=RoundedCornerShape(30.dp),color=if(filter==label)ServicesBrand.Soft else com.homeapp.core.theme.UiPalette.Surface,border=androidx.compose.foundation.BorderStroke(1.dp,if(filter==label)ServicesBrand.Border else ServicesBrand.Border)){StitchText(label,12,if(filter==label)ServicesBrand.Ink else StitchMuted,FontWeight.SemiBold,Modifier.padding(horizontal=15.dp,vertical=8.dp))}
                }
            }
            HorizontalDivider(color=ServicesBrand.Border)
        }
        val empty=if(tab==1)viewings.isEmpty() else when(filter){"Shortlisted"->saved.isEmpty();"Contacted"->propertyConversations.isEmpty();else->true}
        if(empty) {
            Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                Column(Modifier.fillMaxWidth().padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    ActivityEmptyArt(Modifier.size(182.dp))
                    StitchText("No Data To Show",18,weight=FontWeight.Bold)
                    androidx.compose.material3.Text(if(tab==1)"Scheduled property visits and meeting notes will appear here." else "Properties you shortlist, owners you contact, and scheduled property visits will show up here.",style=MaterialTheme.typography.bodyMedium,color=StitchMuted,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    Button(onClick=if(tab==1)onWorkspace else onBrowse,shape=RoundedCornerShape(9.dp),colors=ButtonDefaults.buttonColors(containerColor=ServicesBrand.Primary)){Icon(if(tab==1)IconCalendar else IconSearch,null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));StitchText(if(tab==1)"Manage viewing notes" else "Browse Properties",13,Color.White,FontWeight.Bold,Modifier.padding(vertical=4.dp))}
                }
            }
        }else LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(tab==1)items(viewings,key={it.id}){record->Surface(onClick=onWorkspace,shape=RoundedCornerShape(16.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=androidx.compose.foundation.BorderStroke(.7.dp,ServicesBrand.Border)){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){StitchPill(if(record.done==1L)"Completed" else "Viewing note",ServicesBrand.Ink);StitchText(record.title,15,weight=FontWeight.Bold);StitchText(record.detail,12,StitchMuted)}}}
            else if(filter=="Shortlisted")items(saved,key={it.id}){property->PropertyCard(property){onProperty(property.id)}}
            else items(propertyConversations,key={it.id}){conversation->Surface(onClick={onThread(conversation.id)},shape=RoundedCornerShape(16.dp),color=com.homeapp.core.theme.UiPalette.Surface){Row(Modifier.padding(16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){StitchIcon(IconChat,ServicesBrand.Ink);Column(Modifier.weight(1f)){StitchText(conversation.name,15,weight=FontWeight.Bold);StitchText(conversation.lastMessage,12,StitchMuted,maxLines=2)}}}}
        }
    }
}

@Composable
private fun ActivityEmptyArt(modifier:Modifier) {
    Canvas(modifier) {
        val w=size.width;val h=size.height
        drawCircle(ServicesBrand.Soft,w*.48f,Offset(w*.5f,h*.5f))
        drawRoundRect(ServicesBrand.Border,Offset(w*.15f,h*.20f),Size(w*.64f,h*.68f),androidx.compose.ui.geometry.CornerRadius(w*.08f))
        drawRoundRect(Color.White,Offset(w*.23f,h*.16f),Size(w*.62f,h*.70f),androidx.compose.ui.geometry.CornerRadius(w*.08f))
        drawRoundRect(ServicesBrand.Soft,Offset(w*.42f,h*.23f),Size(w*.12f,h*.02f),androidx.compose.ui.geometry.CornerRadius(w*.01f))
        drawCircle(ServicesBrand.Border,w*.15f,Offset(w*.54f,h*.50f),style=Stroke(w*.023f))
        drawLine(ServicesBrand.Muted,Offset(w*.68f,h*.66f),Offset(w*.76f,h*.74f),w*.055f,cap=androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(ServicesBrand.Border,w*.025f,Offset(w*.54f,h*.51f))
    }
}
