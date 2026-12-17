package com.homeapp.features.services

import com.homeapp.core.theme.ServicesBrand

import com.homeapp.core.theme.HiveBrand

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.core.theme.JakartaFontFamily
import com.homeapp.data.model.ServiceCategory
import com.homeapp.data.model.ServiceProvider
import com.homeapp.features.property.StorefrontHeader
import com.homeapp.features.services.map.ServiceSearchCatalogue
import com.homeapp.features.services.map.ServiceCatalogueIcon
import homeapp.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val Purple = ServicesBrand.Primary
private val Teal = ServicesBrand.Primary
private val Ink = ServicesBrand.Primary
private val Pale = ServicesBrand.Soft

@Composable
fun ServicesHubScreen(
    modifier: Modifier = Modifier,
    onCategoryClick: (ServiceCategory) -> Unit = {},
    onServiceClick: (Long) -> Unit = {},
    onBookNow: (Long) -> Unit = {},
    onMyBookings: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    onHome: () -> Unit = {},
    onProperty: () -> Unit = {},
    onPayments: () -> Unit = {},
    onChat: () -> Unit = {},
    onProfile: () -> Unit = {},
    onSaved: () -> Unit = {},
    viewModel: MarketplaceHubViewModel = viewModel { MarketplaceHubViewModel() },
) {
    val providers by viewModel.professionals.collectAsState()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var query by rememberSaveable { mutableStateOf("") }
    var cart by rememberSaveable { mutableStateOf(listOf<Long>()) }
    var cartOpen by rememberSaveable { mutableStateOf(false) }
    var information by rememberSaveable { mutableStateOf<String?>(null) }
    val clearSearch = { query = ""; focus.clearFocus(); keyboard?.hide(); Unit }
    val filtered = providers.filter { "${it.name} ${it.category} ${it.headline} ${it.services.joinToString()}".contains(query.trim(), ignoreCase = true) }
    val cleaning = { onCategoryClick(ServiceCategory.CLEANING) }
    val painting = { onCategoryClick(ServiceCategory.PAINTING) }
    val moving = { onCategoryClick(ServiceCategory.MOVING) }
    val repairs = { onCategoryClick(ServiceCategory.REPAIRS) }
    val legal = { information = "Rental Agreement & Legal" }
    val vip = { information = "VIP Membership" }
    if (information != null) AlertDialog(onDismissRequest = { information = null }, title = { Text(information!!) }, text = { Text("Contact our team to discuss ${information!!.lowercase()}, availability, and pricing for your home.") }, confirmButton = { TextButton(onClick = { information = null; onChat() }) { Text("Contact team") } }, dismissButton = { TextButton(onClick = { information = null }) { Text("Close") } })
    if (cartOpen) AlertDialog(onDismissRequest = { cartOpen = false }, title = { Text("Your service cart") }, text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
        if (cart.isEmpty()) { Text("Your cart is empty. Search for a service or add a provider below."); TextButton(onClick = { cartOpen = false; onOpenMap() }) { Text("Browse providers") } }
        providers.filter { it.id in cart }.forEach { p -> Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text(p.name, fontWeight = FontWeight.Bold); Text("${p.category} · ${p.formatPrice()}", fontSize = 12.sp, lineHeight = 17.sp); Row { TextButton(onClick = { cartOpen = false; onBookNow(p.id) }) { Text("Book") }; TextButton(onClick = { cart = cart - p.id }) { Text("Remove") } } } }
    } }, confirmButton = { TextButton(onClick = { cartOpen = false }) { Text("Done") } })
    Column(modifier.fillMaxSize().background(ServicesBrand.Page)) {
        StorefrontHeader(onChat,onProfile,onSaved)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { focus.clearFocus(); keyboard?.hide(); cartOpen = true }) {
                StitchText(if (cart.isEmpty()) "Cart" else "Cart (${cart.size})", 11, Purple, FontWeight.Bold)
            }
            TextButton(onClick = onMyBookings) { StitchText("My Orders", 11, Purple, FontWeight.Bold) }
        }
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=16.dp)) {
            item {
                StitchCategorySwitch(1,onProperty,{clearSearch()},onPayments)
                com.homeapp.features.coverage.CoveragePanel("SERVICES")
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart=32.dp,bottomEnd=32.dp)).background(Brush.linearGradient(ServicesBrand.Gradient))) {
                    Canvas(Modifier.matchParentSize()) {var y=7.dp.toPx();while(y<size.height){var x=7.dp.toPx();while(x<size.width){drawCircle(Color.White.copy(alpha=.10f),.8.dp.toPx(),androidx.compose.ui.geometry.Offset(x,y));x+=14.dp.toPx()};y+=14.dp.toPx()}}
                    Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=20.dp,bottom=32.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        AutoScrollPager(3) { page ->
                            val category = listOf(ServiceCategory.CLEANING, ServiceCategory.PAINTING, ServiceCategory.AC_REPAIR)[page]
                            Column(Modifier.fillMaxWidth().heightIn(min = 104.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StitchPill("CARE FOR YOUR HOME",ServicesBrand.OnPrimary,Color.White.copy(alpha=.15f))
                                StitchText(listOf("Full house cleaning", "A fresh coat. A fresh start.", "Keep your cool at home")[page], 21, Color.White, FontWeight.ExtraBold)
                                Surface(onClick = { onCategoryClick(category) }, shape = RoundedCornerShape(20.dp), color = HiveBrand.Gold) { StitchText(listOf("Explore cleaning", "Explore painting", "Explore AC care")[page] + "  →", 11, ServicesBrand.Ink, FontWeight.Bold, Modifier.padding(horizontal = 14.dp, vertical = 7.dp)) }
                            }
                        }
                        Surface(Modifier.fillMaxWidth().padding(top=20.dp),shape=RoundedCornerShape(16.dp),color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=4.dp) {
                            Row(Modifier.padding(start=14.dp,end=4.dp).heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically) {
                                Icon(IconSearch,null,Modifier.size(19.dp),tint=ServicesBrand.Muted);Spacer(Modifier.width(8.dp))
                                BasicTextField(query,{query=it},Modifier.weight(1f),singleLine=true,textStyle=TextStyle(fontFamily=JakartaFontFamily,color=ServicesBrand.Ink,fontSize=12.sp),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={focus.clearFocus();keyboard?.hide()}),decorationBox={field->Box{if(query.isEmpty())StitchText("Search cleaning, plumbing, painting…",11,ServicesBrand.Muted,maxLines=1);field()}})
                                IconButton(onClick={if(query.isNotEmpty())clearSearch() else onOpenMap()}){Icon(if(query.isNotEmpty())IconClose else IconSliders,if(query.isNotEmpty())"Clear search" else "Browse providers",Modifier.size(18.dp),tint=ServicesBrand.Muted)}
                            }
                        }
                    }
                }
                Column(Modifier.offset(y=(-12).dp).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        StitchServiceTile("Nearby","Find nearby",IconBolt,ServicesBrand.Primary,Modifier.weight(1f),onOpenMap)
                        StitchServiceTile("Cleaning","Deep sanitise",IconBroom,ServicesBrand.Primary,Modifier.weight(1f),cleaning)
                        StitchServiceTile("Painting","Explore colors",IconPaintRoller,ServicesBrand.Primary,Modifier.weight(1f),painting)
                        StitchServiceTile("AC repair","Repair & care",IconSnowflake,ServicesBrand.Primary,Modifier.weight(1f)){onCategoryClick(ServiceCategory.AC_REPAIR)}
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        StitchServiceTile("Plumbing","At your doorstep",IconWrench,ServicesBrand.Primary,Modifier.weight(1f)){onCategoryClick(ServiceCategory.PLUMBING)}
                        StitchServiceTile("Moving","Plan a move",IconTruck,ServicesBrand.Primary,Modifier.weight(1f),moving)
                        StitchServiceTile("Agreements","Property support",IconList,ServicesBrand.Primary,Modifier.weight(1f),legal)
                        StitchServiceTile("Interiors","Design ideas",IconSofa,ServicesBrand.Primary,Modifier.weight(1f)){onCategoryClick(ServiceCategory.INTERIOR_DESIGN)}
                    }
                }
            }
            if(ServiceSearchCatalogue.services.isNotEmpty()) item {
                Text("Browse services",style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(horizontal=16.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    ServiceSearchCatalogue.services.forEach { service ->
                        AssistChip(onClick={clearSearch();onCategoryClick(service.category)},
                            label={Text(service.name)},leadingIcon={ServiceCatalogueIcon(service)})
                    }
                }
            }
            if(query.isNotBlank()) {
                item{Heading("Search results","Clear",clearSearch)}
                if(filtered.isEmpty())item{EmptyState("No matching providers",subtitle="Try another service or category.")}
                items(filtered,key={"search-${it.id}"}){p->ProviderCard(p,p.id in cart,{onServiceClick(p.id)},{cart=if(p.id in cart)cart-p.id else cart+p.id})}
            }else {
                item {
                    Row(Modifier.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){StitchText("Offers for you",16,weight=FontWeight.ExtraBold,modifier=Modifier.weight(1f));StitchPill("Explore",ServicesBrand.Primary);TextButton(onClick=onOpenMap){StitchText("View all  ›",12,Purple,FontWeight.Bold)}}
                    AutoScrollPager(2, pageSize = PageSize.Fixed(275.dp), contentPadding = PaddingValues(horizontal = 16.dp)) { page ->
                        if (page == 0) StitchServiceOffer("ELECTRICAL REPAIRS","Expert electricians on demand","Compare available professionals",IconBolt,listOf(HiveBrand.Cream,HiveBrand.Cream)){onCategoryClick(ServiceCategory.ELECTRICAL)}
                        else StitchServiceOffer("PLUMBING SERVICES","Leakage? We've got you","Explore local plumbing services",IconDroplet,listOf(ServicesBrand.Soft,ServicesBrand.Soft)){onCategoryClick(ServiceCategory.PLUMBING)}
                    }
                }
                item{Heading("In the spotlight","View providers",onOpenMap)}
                item {
                    Surface(onClick=cleaning,modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(20.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(1.dp,ServicesBrand.Border)) {
                        Column(Modifier.padding(14.dp)) {
                            StitchText("A fresh start for your home",18,Purple,FontWeight.ExtraBold);StitchText("Full house cleaning",12,ServicesBrand.Muted,modifier=Modifier.padding(top=4.dp))
                            Image(painterResource(Res.drawable.service_cleaning_scene),null,Modifier.padding(top=12.dp).fillMaxWidth().height(132.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Crop)
                            TextButton(onClick=cleaning,modifier=Modifier.fillMaxWidth()){StitchText("Explore home cleaning  →",12,Purple,FontWeight.Bold)}
                        }
                    }
                }
                item{Heading("Browse professionals","View map",onOpenMap)}
                items(providers.take(6),key={"provider-${it.id}"}){p->ProviderCard(p,p.id in cart,{onServiceClick(p.id)},{cart=if(p.id in cart)cart-p.id else cart+p.id})}
                item{TextButton(onClick=onMyBookings,modifier=Modifier.fillMaxWidth()){StitchText("My service orders",12,Purple,FontWeight.Bold)}}
            }
        }
    }
}

@Composable
private fun StitchServiceTile(title:String,subtitle:String,icon:ImageVector,color:Color,modifier:Modifier,onClick:()->Unit) {
    Surface(onClick=onClick,modifier=modifier.heightIn(min=88.dp),shape=RoundedCornerShape(16.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(.7.dp,ServicesBrand.Border)) {
        Column(Modifier.padding(horizontal=4.dp,vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(color.copy(alpha=.16f),color.copy(alpha=.05f)))),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(25.dp),tint=color)}
            Text(title,color=ServicesBrand.Ink,fontSize=10.sp,lineHeight=13.sp,fontWeight=FontWeight.SemiBold,fontFamily=JakartaFontFamily,textAlign=TextAlign.Center,maxLines=2)
        }
    }
}
@Composable
private fun StitchServiceOffer(label:String,title:String,subtitle:String,icon:ImageVector,colors:List<Color>,onClick:()->Unit) {
    Surface(onClick=onClick,modifier=Modifier.width(275.dp),shape=RoundedCornerShape(24.dp),color=colors.first(),border=BorderStroke(1.dp,colors.last())) {
        Column(Modifier.background(Brush.linearGradient(colors)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){StitchPill(label,ServicesBrand.Primary,Color.White.copy(alpha=.45f),Modifier.weight(1f));Spacer(Modifier.width(8.dp));StitchIcon(icon,ServicesBrand.Primary,HiveBrand.Gold,32)}
            StitchText(title,14,ServicesBrand.Ink,FontWeight.ExtraBold);StitchText(subtitle,11,ServicesBrand.Muted)
            Surface(shape=RoundedCornerShape(10.dp),color=ServicesBrand.Primary){StitchText("Explore service  →",11,Color.White,FontWeight.Bold,Modifier.padding(horizontal=12.dp,vertical=8.dp))}
        }
    }
}



@Composable
private fun Heading(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) { Text(title, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = Ink); if (action != null) Text(action + "  ›", Modifier.clickable(onClick = onAction).padding(4.dp), fontSize = 12.sp, lineHeight = 17.sp, color = Teal) }
}









@Composable
private fun ProviderCard(p: ServiceProvider, added: Boolean, onClick: () -> Unit, onCart: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(36.dp).background(ServicesBrand.Soft, CircleShape), contentAlignment = Alignment.Center) { Icon(IconPerson, null, Modifier.size(16.dp), tint = Purple) }; Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(p.name, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold); Text("${p.category} · ${p.formatRating()} ★", fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray); Text(p.formatPrice(), fontSize = 12.sp, lineHeight = 17.sp, color = Teal) }; OutlinedButton(onClick = onCart, shape = RoundedCornerShape(6.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) { Text(if (added) "Added" else "Add", fontSize = 12.sp, lineHeight = 17.sp) } }
}


@Composable
private fun ServiceNavigation(cartSize: Int, onHome: () -> Unit, onServices: () -> Unit, onCart: () -> Unit, onOrders: () -> Unit) {
    val tabs = listOf(Triple("Hive", IconHome, onHome), Triple("Services", IconWrench, onServices), Triple(if (cartSize == 0) "Cart" else "Cart ($cartSize)", IconShoppingCart, onCart), Triple("My Orders", IconClock, onOrders))
    com.homeapp.features.shell.StorefrontBottomBar(tabs.mapIndexed { index, (label, icon, action) ->
        com.homeapp.core.widgets.AppBottomBarItem(label, icon, index == 1, onClick = action)
    })
}
