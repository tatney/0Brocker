package com.homeapp.features.marketplace

import com.homeapp.core.theme.HiveBrand

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import com.homeapp.features.property.StitchPropertyCard

@Composable
internal fun StitchWorkspaceDashboard(onBack:()->Unit,onChat:()->Unit,onBookings:()->Unit,onPost:()->Unit,onServices:()->Unit,onPlans:()->Unit,onTools:()->Unit,onProperty:(Long)->Unit) {
    val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
    val user=(auth as? AuthState.SignedIn)?.user
    val all by remember{AppContainer.propertyRepository.observeAll()}.collectAsState(emptyList())
    val saved by remember{AppContainer.propertyRepository.observeFavoriteProperties()}.collectAsState(emptyList())
    val conversations by remember{AppContainer.chatRepository.observeConversations()}.collectAsState(emptyList())
    val allBookings by remember{AppContainer.marketplaceRepository.observeAllBookings()}.collectAsState(emptyList())
    val properties=all.filter{it.ownerId==user?.id}
    val bookings=allBookings.filter{it.customerId==user?.id}
    val unread=conversations.sumOf{it.unreadCount}
    var tab by rememberSaveable{mutableStateOf(0)}
    val name=user?.fullName?:"Your account"
    val initials=name.split(" ").filter{it.isNotBlank()}.take(2).joinToString(""){it.take(1)}
    Column(Modifier.fillMaxSize().background(StitchPage)) {
        StitchHeader(com.homeapp.features.shell.LocalOpenStorefrontMenu.current, onChat, com.homeapp.features.shell.LocalOpenWalletBalance.current)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(top=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Surface(shape=CircleShape,color=HiveBrand.Plum){Box(Modifier.size(48.dp),contentAlignment=Alignment.Center){StitchText(initials.uppercase(),20,Color.White,FontWeight.Bold)}}
                Column(Modifier.weight(1f)){StitchText(name,18,weight=FontWeight.Bold);StitchText("Account workspace",11,StitchMuted)}
                IconButton(onClick=onTools){StitchIcon(IconSliders,StitchTeal,HiveBrand.Soft,36)}
            }
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("Active Listings" to properties.size,"Inquiries & Visits" to conversations.size,"Service Requests" to bookings.size,"Saved" to saved.size).forEachIndexed{index,(label,count)->
                    Surface(onClick={tab=index},shape=RoundedCornerShape(12.dp),color=if(tab==index)StitchTeal else HiveBrand.Soft){
                        Row(Modifier.padding(horizontal=14.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            StitchText(label,12,if(tab==index)Color.White else HiveBrand.Muted,FontWeight.SemiBold)
                            StitchPill("$count",if(tab==index)Color.White else HiveBrand.Muted,if(tab==index)Color.White.copy(alpha=.15f) else HiveBrand.Border)
                        }
                    }
                }
            }
            Surface(shape=RoundedCornerShape(14.dp),color=HiveBrand.Cream) {
                Row(Modifier.background(Brush.horizontalGradient(listOf(HiveBrand.Cream,Color.White))).padding(16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    StitchIcon(IconCalendar,HiveBrand.Cream,HiveBrand.Plum,40)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                        StitchText(if(bookings.isNotEmpty())"YOUR SERVICE ACTIVITY" else "GET STARTED",10,HiveBrand.Plum,FontWeight.ExtraBold)
                        StitchText(if(bookings.isNotEmpty())"${bookings.size} service request${if(bookings.size==1)"" else "s"} in your account" else "Everything for your home, in one place",16,Color(0xFF2C1600),FontWeight.Bold)
                        StitchText(if(bookings.isNotEmpty())"Review progress and agreed work." else "Find services, manage listings and stay in touch.",11,Color(0xFF693C00))
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Button(onClick=if(bookings.isNotEmpty())onBookings else onServices,shape=RoundedCornerShape(8.dp),contentPadding=PaddingValues(horizontal=12.dp,vertical=6.dp),modifier=Modifier.heightIn(min=36.dp),colors=ButtonDefaults.buttonColors(containerColor=StitchTeal)){StitchText(if(bookings.isNotEmpty())"Review Requests" else "Find Services",11,Color.White,FontWeight.Bold)}
                            TextButton(onClick=onTools){StitchText("Workspace tools",11,StitchTeal,FontWeight.SemiBold)}
                        }
                    }
                }
            }
            if(tab==0||tab==1){
                StitchSection("Direct Inquiries",if(unread>0)"$unread unread" else "Inbox",onChat)
                Surface(onClick=onChat,shape=RoundedCornerShape(14.dp),color=com.homeapp.core.theme.UiPalette.Surface,modifier=Modifier.fillMaxWidth()){
                    val conversation=conversations.firstOrNull()
                    Row(Modifier.padding(16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        StitchIcon(IconChat,StitchTeal,Color(0xFFCDE7ED),44)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            StitchText(conversation?.name?:"Your conversations start here",15,weight=FontWeight.Bold)
                            StitchText(conversation?.lastMessage?:"Send a direct enquiry about a property or service.",12,StitchMuted,maxLines=2)
                            Row{TextButton(onClick=onChat,contentPadding=PaddingValues(0.dp),modifier=Modifier.height(32.dp)){StitchText(if(conversation==null)"Open Inbox  →" else "Reply Now  →",11,StitchTeal,FontWeight.Bold)}}
                        }
                    }
                }
            }
            if(tab==0||tab==3){
                val displayed=if(tab==3)saved else if(properties.isNotEmpty())properties else all
                StitchSection(if(tab==3)"Saved Properties" else if(properties.isNotEmpty())"My Properties" else "Properties for you","Post Property",onPost)
                if(displayed.isEmpty())Surface(shape=RoundedCornerShape(14.dp),color=com.homeapp.core.theme.UiPalette.Surface,modifier=Modifier.fillMaxWidth()){
                    Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){StitchText("No properties here yet",14,weight=FontWeight.Bold);StitchText("Add a listing or save a home while you browse.",12,StitchMuted);TextButton(onClick=onPost){StitchText("Post your property  →",12,StitchTeal)}}
                } else displayed.take(2).forEach{property->StitchPropertyCard(property){onProperty(property.id)}}
                OutlinedButton(onClick=onPost,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp)){StitchText("＋  Post Another Property",12,StitchTeal,FontWeight.Bold)}
            }
            if(tab==0||tab==2){
                StitchSection("Active Service Orders","Book New",onServices)
                Surface(onClick=onBookings,shape=RoundedCornerShape(14.dp),color=com.homeapp.core.theme.UiPalette.Surface,modifier=Modifier.fillMaxWidth()){
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                        if(bookings.isEmpty()){StitchText("No service requests yet",14,weight=FontWeight.Bold);StitchText("Your bookings and progress will appear here.",12,StitchMuted)}
                        bookings.take(3).forEach{booking->Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            StitchIcon(IconWrench,StitchTeal,Color(0xFFCDE7ED),36)
                            Column(Modifier.weight(1f)){StitchPill(booking.status.label,StitchTeal);StitchText(booking.serviceType,14,weight=FontWeight.Bold);StitchText(booking.providerName,11,StitchMuted)}
                        }}
                        StitchText("View Orders  →",11,StitchTeal,FontWeight.Bold)
                    }
                }
            }
            Surface(onClick=onTools,shape=RoundedCornerShape(14.dp),color=StitchTeal,modifier=Modifier.fillMaxWidth()){
                Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){StitchIcon(IconList,Color.White,Color.White.copy(alpha=.15f));Column(Modifier.weight(1f).padding(start=10.dp)){StitchText("Your workspace tools",13,Color.White,FontWeight.Bold);StitchText("Owner, provider and customer tools",10,Color(0xFFA2EFFD))};StitchText("Open  ›",11,Color.White,FontWeight.Bold)}
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
