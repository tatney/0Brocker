package com.homeapp.features.property

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.core.widgets.AppTopBar
import com.homeapp.core.widgets.DesignHero
import com.homeapp.core.widgets.EmptyState
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState

/** Published listings are taken from the repository; applications stay in verification. */
@Composable
fun MyListingsScreen(onBack: () -> Unit, onPost: () -> Unit, onVerification: () -> Unit, onProperty: (Long) -> Unit,onPostForType:(String)->Unit={onPost()}) {
    val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
    val userId = (auth as? AuthState.SignedIn)?.user?.id
    val listings by remember { AppContainer.propertyRepository.observeAll() }.collectAsState(emptyList())
    val owned = listings.filter { userId != null && it.ownerId == userId }
    var editingTour by remember { mutableStateOf<com.homeapp.data.model.Property?>(null) }
    editingTour?.let { EditPropertyTour(it) { editingTour = null } }
    val visible = owned
    LazyColumn(Modifier.fillMaxSize().background(Color(0xFFFFFDFC)),contentPadding=PaddingValues(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(456.dp)) {
                Box(Modifier.fillMaxWidth().height(286.dp).background(Color(0xFFE3CEAF))) {
                    StitchSkyline(Modifier.fillMaxSize().padding(top=30.dp),warm=true)
                    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(IconBack,"Back",tint=StitchInk)};StitchText("Property Listing",18,weight=FontWeight.ExtraBold)}
                }
                Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(24.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(1.dp,Color(0xFFFEF3C7))) {
                    Column(Modifier.padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(18.dp)) {
                        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            StitchText("Ready to list your property for",18,weight=FontWeight.ExtraBold)
                            StitchText("FREE?",22,Color(0xFFFF624F),FontWeight.ExtraBold)
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                            listOf("Rent" to "Find tenants for residential & commercial spaces","Sale" to "Reach buyers for homes, commercial spaces & plots").forEach{(label,detail)->
                                Surface(onClick={onPostForType(if(label=="Sale")"BUY" else "RENT")},modifier=Modifier.weight(1f),shape=RoundedCornerShape(16.dp),color=Color(0xFFFFFEFD),border=BorderStroke(1.dp,Color(0xFFF0F1F4)),shadowElevation=1.dp){
                                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){StitchText(label,18,weight=FontWeight.Bold,modifier=Modifier.weight(1f));StitchIcon(IconChevronRight,Color.White,Color(0xFFFF3754),28)}
                                        StitchText(detail,11,StitchMuted)
                                    }
                                }
                            }
                        }
                        StitchText("Owner-first property listings — no middlemen",11,StitchMuted)
                    }
                }
            }
        }
        item {
            Surface(onClick=onVerification,modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(16.dp),color=Color(0xFFFFFCF3),border=BorderStroke(1.dp,Color(0xFFFDE8AC))) {
                Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    StitchIcon(IconShieldCheck,Color(0xFFB77905),Color(0xFFFFF5D9),36)
                    Column(Modifier.weight(1f)){StitchText("Need help in posting?",14,weight=FontWeight.Bold);StitchText("View your ownership applications",11,StitchMuted)}
                    StitchText("View  ›",11,Color(0xFFB77905),FontWeight.Bold)
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                StitchText("My Listings",18,weight=FontWeight.ExtraBold)
                StitchText("Published listings: ${owned.size}. Ownership applications are available in Verification.",12,StitchMuted)
            }
        }
        if(visible.isEmpty())item {
            Surface(Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(20.dp),color=Color(0xFFF7FFFD),border=BorderStroke(1.dp,Color(0xFFB5E6DB))) {
                Column(Modifier.padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
                    StitchIcon(IconHome,Color(0xFF168B7C),Color(0xFFE3F7F2),48)
                    StitchText("Add your first property and start",13,StitchMuted)
                    StitchText("finding its next chapter",13,StitchMuted)
                    TextButton(onClick=onPost){StitchText("Post a property  →",12,Color(0xFF168B7C),FontWeight.Bold)}
                }
            }
        }
        items(visible,key={it.id}){property->Column(Modifier.padding(horizontal=16.dp)){PropertyCard(property){onProperty(property.id)}; TextButton(onClick = { editingTour = property }) { Text(if (property.virtualTourUrl.isNullOrBlank()) "Add virtual tour" else "Manage virtual tour") }}}
    }
}
