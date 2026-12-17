package com.homeapp.features.property

import androidx.compose.foundation.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import com.homeapp.core.theme.HiveBrand
import com.homeapp.core.theme.ServicesBrand
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.core.theme.DmSansFontFamily
import com.homeapp.data.AppContainer
import com.homeapp.data.model.ServiceCategory
import com.homeapp.features.shell.LocalOpenWalletBalance
import com.homeapp.features.shell.LocalOpenStorefrontMenu
import com.homeapp.features.shell.BrandMark
import homeapp.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val PropertyRose get() = ServicesBrand.Ink
private val PropertyTeal get() = ServicesBrand.Ink
private val PropertyInk get() = ServicesBrand.Ink
private val PropertyLilac get() = ServicesBrand.Soft

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PropertyHubScreen(
    modifier: Modifier = Modifier,
    onPropertyClick: (Long) -> Unit = {},
    onSavedClick: () -> Unit = {},
    onHomeServices: () -> Unit = {},
    onServiceCategoryClick: (ServiceCategory) -> Unit = {},
    onPostProperty: () -> Unit = {},
    onNewListings: () -> Unit = {},
    onPackersMovers: () -> Unit = {},
    onHome: () -> Unit = {},
    onPayments: () -> Unit = {},
    onRentPayment: () -> Unit = onPayments,
    onChat: () -> Unit = {},
    onProfile: () -> Unit = {},
    onActivity: () -> Unit = {},
    onPlans: () -> Unit = {},
    onListings: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    viewModel: PropertyViewModel = viewModel { PropertyViewModel() },
) {
    var selected by rememberSaveable { mutableStateOf("Rent") }
    var locality by rememberSaveable { mutableStateOf("") }
    var results by rememberSaveable { mutableStateOf(false) }
    var information by rememberSaveable { mutableStateOf<String?>(null) }
    var calculator by rememberSaveable { mutableStateOf(false) }
    var receipts by rememberSaveable { mutableStateOf(false) }
    var priceGuide by rememberSaveable { mutableStateOf(false) }
    val allProperties by viewModel.properties.collectAsState()
    val paging by viewModel.paging.collectAsState()
    LaunchedEffect(locality,selected) { viewModel.applySearch(locality,PropertyFilter(
        listingType=when(selected){"Buy"->"BUY";"Rent"->"RENT";else->null},category=if(selected=="Commercial")"COMMERCIAL" else null)) }
    val buyProperties = filterProperties(allProperties, locality, PropertyFilter(listingType = "BUY", assetType = "HOUSE"))
    BackHandler(enabled = results) { results = false }
    val search = {
        viewModel.applySearch(locality, PropertyFilter(
            listingType = when (selected) { "Buy" -> "BUY"; "Rent" -> "RENT"; else -> null },
            category = if (selected == "Commercial") "COMMERCIAL" else null,
        ))
        results = true
    }
    if (information != null) AlertDialog(
        onDismissRequest = { information = null },
        title = { Text(information!!) },
        text = { Text(if (information == "My Listings") "Post a property or open your saved listings." else "${information!!} is not available for requests in this app yet. No enquiry has been sent or service booked.") },
        confirmButton = { TextButton(onClick = { val listing = information == "My Listings"; information = null; if (listing) onPostProperty() }) { Text(if (information == "My Listings") "Post a property" else "Understood") } },
        dismissButton = { TextButton(onClick = { val listing = information == "My Listings"; information = null; if (listing) onSavedClick() }) { Text(if (information == "My Listings") "Saved listings" else "Close") } },
    )
    if (priceGuide) AlertDialog(
        onDismissRequest = { priceGuide = false },
        title = { Text("Property Price Guide") },
        text = { Column {
            Text("Compare asking prices in the loaded listings. Load more results to include more homes. These are asking prices, not an independent valuation.", fontSize = 13.sp)
            Text(if(paging.loading) "Loading homes for sale…" else if (buyProperties.isEmpty()) "No matching homes for sale loaded. Try another locality or load more results." else "${buyProperties.size} loaded homes for sale\nUGX ${buyProperties.minOf { it.priceUgx }} - ${buyProperties.maxOf { it.priceUgx }}", Modifier.padding(top = 14.dp))
        } },
        confirmButton = { TextButton(onClick = { priceGuide = false; search() }) { Text("Browse homes") } },
        dismissButton = { TextButton(onClick = { priceGuide = false }) { Text("Close") } },
    )
    if (calculator) RentBudgetDialog { calculator = false }
    if (receipts) RentReceiptDialog { receipts = false }
    Column(modifier.fillMaxSize().background(com.homeapp.core.theme.UiPalette.Surface)) {
        StorefrontHeader(onChat, onProfile, onSavedClick)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = onActivity) { StitchText("My Activity", 11, PropertyRose, FontWeight.Bold) }
            TextButton(onClick = onPlans) { StitchText("Plans", 11, PropertyRose, FontWeight.Bold) }
            TextButton(onClick = onListings) { StitchText("My Listings", 11, PropertyRose, FontWeight.Bold) }
        }
        LazyColumn(Modifier.weight(1f).background(ServicesBrand.Page),contentPadding=PaddingValues(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item {
                StitchCategorySwitch(0,{},onHomeServices,onPayments)
                com.homeapp.features.coverage.CoveragePanel()
                Row(Modifier.fillMaxWidth().background(ServicesBrand.Soft).padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                    StitchText("✓  Direct owner properties · Zero brokerage",10,PropertyRose,FontWeight.Bold,Modifier.weight(1f));StitchText("Kampala",10,StitchMuted)
                }
                Row(Modifier.padding(horizontal=16.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Surface(Modifier.weight(1f),shape=RoundedCornerShape(12.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(1.dp,ServicesBrand.Border)) {
                        Row(Modifier.heightIn(min=48.dp).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                            Icon(IconSearch,null,Modifier.size(17.dp),tint=StitchMuted);Spacer(Modifier.width(8.dp))
                            androidx.compose.foundation.text.BasicTextField(locality,{locality=it},Modifier.weight(1f),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(fontFamily=com.homeapp.core.theme.JakartaFontFamily,fontSize=12.sp,color=ServicesBrand.Ink),decorationBox={field->Box{if(locality.isEmpty())StitchText("Search localities, projects or landmarks",11,ServicesBrand.Muted,maxLines=1);field()}},keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={search()}))
                        }
                    }
                    FilledIconButton(onClick=onOpenMap,modifier=Modifier.size(48.dp),shape=RoundedCornerShape(12.dp),colors=IconButtonDefaults.filledIconButtonColors(containerColor=ServicesBrand.Primary,contentColor=Color.White)){Icon(IconMap,"Property map",Modifier.size(20.dp))}
                }
                Surface(Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(10.dp),color=ServicesBrand.Page) {
                    Row(Modifier.padding(3.dp)) {listOf("Buy","Rent","Commercial").forEach{name->
                        Surface(onClick={selected=name},modifier=Modifier.weight(1f),shape=RoundedCornerShape(8.dp),color=if(selected==name)ServicesBrand.Primary else Color.Transparent){Box(Modifier.padding(vertical=9.dp),contentAlignment=Alignment.Center){StitchText(name,12,if(selected==name)Color.White else ServicesBrand.Ink,FontWeight.Bold)}}
                    }}
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    StitchPill("✓  Zero Brokerage",Color.White,ServicesBrand.Primary)
                    StitchPill("Owner listings",ServicesBrand.Primary,Color.White)
                    StitchPill(if(selected=="Commercial")"Commercial spaces" else "Homes & spaces",StitchMuted,com.homeapp.core.theme.UiPalette.Surface)
                }
            }
            item {
                Surface(onClick=onPostProperty,modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(16.dp),color=ServicesBrand.Soft) {
                    Box(Modifier.fillMaxWidth().heightIn(min=168.dp)) {
                        Image(painterResource(Res.drawable.property_house_key),null,Modifier.align(Alignment.BottomEnd).width(128.dp).height(108.dp),contentScale=ContentScale.Fit)
                        Column(Modifier.padding(16.dp).fillMaxWidth(.68f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            StitchPill("OWNER FIRST",ServicesBrand.Primary,HiveBrand.Cream)
                            StitchText("Looking for Tenants or Buyers?",16,weight=FontWeight.ExtraBold)
                            StitchText("List directly. Pay no brokerage.",11,StitchMuted)
                            Surface(shape=RoundedCornerShape(8.dp),color=ServicesBrand.Primary){StitchText("Post Property Free  →",11,Color.White,FontWeight.Bold,Modifier.padding(horizontal=12.dp,vertical=7.dp))}
                        }
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){StitchText("Explore Properties",17,weight=FontWeight.ExtraBold);StitchText("Find your next place to call home",10,StitchMuted)};TextButton(onClick=onSavedClick){StitchText("Saved  ›",11,PropertyRose,FontWeight.Bold)}}
            }
            val matches=filterProperties(allProperties,locality,PropertyFilter(listingType=when(selected){"Buy"->"BUY";"Rent"->"RENT";else->null},category=if(selected=="Commercial")"COMMERCIAL" else null))
            if(matches.isEmpty()&&!paging.loading&&paging.error==null)item{EmptyState("No matching properties",subtitle="Try a different locality or listing type.",actionLabel="Clear search",onAction={locality=""})}
            items(if (results) matches else matches.take(3),key={it.id}){property->Box(Modifier.padding(horizontal=16.dp)){StitchPropertyCard(property){onPropertyClick(property.id)}}}
            if (!results && matches.size > 3) item {
                TextButton(onClick = { results = true }, modifier = Modifier.fillMaxWidth()) { StitchText("View all ${matches.size} properties  →", 12, PropertyTeal, FontWeight.Bold) }
            }
            if(com.homeapp.data.cloud.CloudRuntime.enabled)item{DiscoveryPagingControls(paging,{results=true;viewModel.loadMore()},viewModel::refresh)}
            item {
                PropertyFeature("Packers & Movers", "Find moving professionals and plan your next move.", Res.drawable.property_truck, onPackersMovers)
                PropertyPlanRail("Assisted property plans", listOf(
                    "Guidance for your property search" to IconPerson,
                    "Compare tenant & owner plans" to IconShieldCheck,
                    "Keep enquiries in one workspace" to IconChat,
                ), onPlans)
            }
            item {
                PropertySection("Legal services") {
                    PropertyIconRow(listOf("Rental\nagreement" to IconList, "Tenant\nverification" to IconShieldCheck, "Sale\nagreement" to IconHome, "Property\nlegal support" to IconBriefcase)) { information = it.replace("\n", " ") }
                }
            }
            item {
                PropertySection("Tools & insights") {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PropertyToolCard("Rent receipt", "Create a draft receipt to share with your landlord.", IconList) { receipts = true }
                        PropertyToolCard("Price guide", "Compare asking prices in available listings.", IconChart) { selected="Buy"; priceGuide = true }
                        PropertyToolCard("Rent budget", "Plan rent around your monthly income.", IconGauge) { calculator = true }
                    }
                }
            }
            item {
                PropertyPlanRail("Managing a home from abroad?", listOf(
                    "Property management enquiries" to IconWrench,
                    "Keep conversations together" to IconPhone,
                    "Follow your property activity" to IconCalendar,
                )) { information = "Overseas owner support" }
            }
            item {
                PropertySection("One place for home payments", "See all", onPayments) {
                    Row(Modifier.fillMaxWidth().height(218.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PropertyPaymentTile("Rent payment", "Manage your home payments", ServicesBrand.Soft, Res.drawable.payment_house, Modifier.weight(.43f).fillMaxHeight(), onRentPayment)
                        Column(Modifier.weight(.57f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PropertyPaymentTile("Maintenance & fees", "Keep your expenses together", ServicesBrand.Soft, Res.drawable.payment_bank, Modifier.weight(1f), onPayments)
                            PropertyPaymentTile("Utility bills", "Explore payment options", ServicesBrand.Soft, Res.drawable.payment_bill, Modifier.weight(1f), onPayments)
                        }
                    }
                }
            }
            item {
                PropertyFeature("Property management services", "Discuss inspections, tenant placement and care for your property.", Res.drawable.property_house_key) { information = "Property management services" }
                PropertySection("Financial services") {
                    val rent = "Rent\npayment"
                    PropertyIconRow(listOf(rent to IconHome, "Utility\nbills" to IconCreditCard, "Maintenance" to IconWrench, "Fees" to IconWallet)) {
                        if (it == rent) onRentPayment() else onPayments()
                    }
                }
            }
            item {
                Surface(onClick = { calculator = true }, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = com.homeapp.core.theme.UiPalette.Surface, border = BorderStroke(1.dp, ServicesBrand.Border)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { StitchIcon(IconGauge, ServicesBrand.Ink, PropertyLilac, 44); Spacer(Modifier.width(12.dp)); Column { StitchText("Find your rent budget", 17, weight = FontWeight.Bold); StitchText("A practical starting point for your search", 11, StitchMuted) } }
                        Surface(shape = RoundedCornerShape(12.dp), color = PropertyLilac) { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { StitchText("Start with 30% of monthly income", 14, ServicesBrand.Ink, FontWeight.Bold); StitchText("Adjust for bills, savings and the costs that matter to you.", 11, StitchMuted); StitchText("Calculate my budget  →", 12, PropertyTeal, FontWeight.Bold) } }
                    }
                }
            }
            item {
                PropertyFeature("Relocation for your team", "Enquire about home search and moving support for employees.", Res.drawable.property_mover) { information = "Corporate relocation" }
                PropertySection("Need help?", "Open inbox", onChat) { StitchText("Ask about property services and the options available in your area.", 12, StitchMuted) }
            }
        }
    }
}

@Composable
internal fun StorefrontHeader(onChat: () -> Unit, onProfile: () -> Unit, onSaved: () -> Unit) {
    StitchHeader(LocalOpenStorefrontMenu.current, onChat, LocalOpenWalletBalance.current)
}

@Composable
private fun PropertyTopTab(title: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(57.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, if (selected) ServicesBrand.Border else ServicesBrand.Border), color = if (selected) ServicesBrand.Soft else com.homeapp.core.theme.UiPalette.Surface, shadowElevation = if (selected) 0.dp else 1.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Icon(icon, null, Modifier.size(16.dp), tint = if (selected) PropertyInk else Color.Gray); Text(title, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = if (selected) PropertyInk else Color.Gray, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun PropertySection(title: String, action: String? = null, onAction: () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(title, Modifier.weight(1f), fontSize = 14.sp, color = PropertyInk, fontWeight = FontWeight.Medium); if (action != null) Text(action + "  ›", Modifier.clickable(onClick = onAction).padding(4.dp), fontSize = 12.sp, color = PropertyTeal) }
        Spacer(Modifier.height(16.dp)); content()
    }
    PropertySeparator()
}

@Composable
private fun PropertySeparator() { Box(Modifier.fillMaxWidth().height(5.dp).background(ServicesBrand.Page)) }

@Composable
private fun PropertyServiceBanner(title: String, art: DrawableResource, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(96.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, ServicesBrand.Border), shadowElevation = 2.dp) {
        Box(Modifier.background(color)) {
            Image(painterResource(art), null, Modifier.align(Alignment.BottomEnd).width(78.dp).height(86.dp), contentScale = ContentScale.Fit)
            Text(title, Modifier.padding(12.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ServicesBrand.Ink)
            Text("Explore services  ›", Modifier.align(Alignment.BottomStart).background(HiveBrand.Cream, RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)).padding(horizontal = 12.dp, vertical = 5.dp), fontSize = 12.sp, color = ServicesBrand.Primary)
        }
    }
}

@Composable
private fun PropertyPhotoTile(title: String, art: DrawableResource, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.width(82.dp).height(114.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, ServicesBrand.Border), shadowElevation = 1.dp) {
        Column(Modifier.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(69.dp).background(ServicesBrand.Soft, RoundedCornerShape(10.dp)), contentAlignment = Alignment.BottomCenter) { Image(painterResource(art), null, Modifier.size(58.dp, 64.dp), contentScale = ContentScale.Fit) }; Text(title, Modifier.padding(top = 8.dp), fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun PropertyFeature(title: String, subtitle: String, art: DrawableResource, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = PropertyInk); Text(subtitle, Modifier.padding(top = 6.dp), fontSize = 12.sp, lineHeight = 17.sp, color = ServicesBrand.Muted); Text("Explore   \u2192", Modifier.padding(top = 10.dp), fontSize = 12.sp, color = PropertyTeal) }
        Image(painterResource(art), null, Modifier.padding(start = 12.dp).size(96.dp, 85.dp), contentScale = ContentScale.Fit)
    }
    PropertySeparator()
}

@Composable
private fun PropertyPlanRail(title: String, plans: List<Pair<String, ImageVector>>, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(PropertyLilac).padding(vertical = 14.dp)) {
        Text(title, Modifier.padding(horizontal = 14.dp), fontSize = 14.sp, color = PropertyInk)
        AutoScrollPager(plans.size, Modifier.padding(top = 14.dp), pageSize = PageSize.Fixed(168.dp), contentPadding = PaddingValues(horizontal = 16.dp)) { page ->
            val (label, icon) = plans[page]
            Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 144.dp), shape = RoundedCornerShape(14.dp), color = com.homeapp.core.theme.UiPalette.Surface, shadowElevation = 1.dp) {
                Column(Modifier.padding(14.dp)) {
                    Box(Modifier.size(42.dp).background(ServicesBrand.Soft, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(22.dp), tint = ServicesBrand.Ink) }
                    Text(label, Modifier.padding(top = 10.dp), fontSize = 12.sp, lineHeight = 17.sp, color = PropertyInk)
                }
            }
        }
    }
    PropertySeparator()
}

@Composable
private fun PropertyIconRow(items: List<Pair<String, ImageVector>>, onClick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { (label, icon) -> Column(Modifier.weight(1f).clickable { onClick(label) }, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(48.dp).background(ServicesBrand.Soft, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(22.dp), tint = ServicesBrand.Ink) }; Text(label, Modifier.padding(top = 7.dp), fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, color = PropertyInk) } }
    }
}

@Composable
private fun PropertyToolCard(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.width(168.dp).height(115.dp), shape = RoundedCornerShape(8.dp), color = ServicesBrand.Soft, shadowElevation = 2.dp) {
        Column(Modifier.padding(16.dp)) { Row { Text(title, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 18.sp); Icon(icon, null, Modifier.size(22.dp), tint = ServicesBrand.Ink) }; Text(subtitle, Modifier.padding(top = 14.dp), fontSize = 12.sp) }
    }
}

@Composable
private fun PropertyPaymentTile(title: String, subtitle: String, color: Color, art: DrawableResource, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(5.dp), color = color) {
        Box(Modifier.fillMaxSize()) { Image(painterResource(art), null, Modifier.align(Alignment.BottomEnd).size(65.dp, 58.dp), contentScale = ContentScale.Fit); Column(Modifier.padding(8.dp)) { Text(title, fontSize = 12.sp, lineHeight = 17.sp); Text(subtitle, Modifier.padding(top = 3.dp).fillMaxWidth(.78f), fontSize = 12.sp, lineHeight = 17.sp); Text("›", Modifier.padding(top = 9.dp), fontSize = 17.sp, color = PropertyTeal) } }
    }
}

@Composable
private fun PropertyNavigation(onHome: () -> Unit, onProperty: () -> Unit, onActivity: () -> Unit, onPlans: () -> Unit, onListings: () -> Unit) {
    val tabs = listOf(Triple("Hive", IconHome, onHome), Triple("Property", IconHome, onProperty), Triple("My Activity", IconCalendar, onActivity), Triple("Plans", IconCrown, onPlans), Triple("My Listings", IconClock, onListings))
    com.homeapp.features.shell.StorefrontBottomBar(tabs.mapIndexed { index, (label, icon, action) ->
        com.homeapp.core.widgets.AppBottomBarItem(label, icon, index == 1, onClick = action)
    })
}

@Composable
private fun RentBudgetDialog(onDismiss: () -> Unit) {
    var income by rememberSaveable { mutableStateOf("") }
    val estimate = income.toLongOrNull()?.takeIf { it > 0 }?.let { it * 3 / 10 }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Rent budget calculator") }, text = { Column { Text("Use 30% of monthly income as a starting point for your rent budget.", fontSize = 13.sp); OutlinedTextField(income, { income = it.filter(Char::isDigit).take(12) }, label = { Text("Monthly income (UGX)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.padding(top = 12.dp)); if (estimate != null) Text("Suggested monthly budget: UGX $estimate", Modifier.padding(top = 14.dp), fontWeight = FontWeight.Bold) } }, confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } })
}

@Composable
private fun RentReceiptDialog(onDismiss: () -> Unit) {
    var tenant by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var month by rememberSaveable { mutableStateOf("") }
    var generated by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Rent Receipt generator") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { if (generated) { SelectionContainer { Text("RENT RECEIPT\nTenant: $tenant\nPeriod: $month\nAmount: UGX $amount\n\nDraft — confirm payment and obtain the landlord's signature.") } } else { OutlinedTextField(tenant, { tenant = it }, label = { Text("Tenant name") }); OutlinedTextField(month, { month = it }, label = { Text("Rental period") }); OutlinedTextField(amount, { amount = it.filter(Char::isDigit).take(12) }, label = { Text("Amount (UGX)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) } } }, confirmButton = { TextButton(enabled = generated || (tenant.isNotBlank() && month.isNotBlank() && (amount.toLongOrNull() ?: 0) > 0), onClick = { if (generated) onDismiss() else generated = true }) { Text(if (generated) "Done" else "Generate draft") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}




@Composable
private fun PropertyRenovationCard(title: String, subtitle: String, art: DrawableResource, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(6.dp), shadowElevation = 2.dp) {
        Column {
            Image(painterResource(art), null, Modifier.fillMaxWidth().height(115.dp).background(ServicesBrand.Soft), contentScale = ContentScale.Fit)
            Column(Modifier.padding(10.dp)) {
                Text(title + "  ›", fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, Modifier.padding(top = 5.dp), fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }
}
