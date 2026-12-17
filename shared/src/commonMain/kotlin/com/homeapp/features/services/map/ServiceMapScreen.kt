package com.homeapp.features.services.map

import com.homeapp.core.theme.ServicesBrand

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.IconArrowForward
import com.homeapp.core.icons.IconBack
import com.homeapp.core.icons.IconList
import com.homeapp.core.icons.IconHome
import com.homeapp.core.icons.IconWrench
import com.homeapp.core.icons.IconCreditCard
import com.homeapp.core.widgets.AppBottomBarItem
import com.homeapp.features.shell.StorefrontBottomBar
import com.homeapp.core.icons.IconMap
import com.homeapp.core.model.icon
import com.homeapp.core.model.categoryIcon
import com.homeapp.core.icons.IconSearch
import com.homeapp.core.icons.IconShieldCheck
import com.homeapp.core.model.colors
import com.homeapp.core.model.serviceCategoryOf
import com.homeapp.core.theme.AppRadii
import com.homeapp.core.theme.AppSpacing
import com.homeapp.core.theme.kSpaceLG
import com.homeapp.core.theme.kSpaceMD
import com.homeapp.core.theme.kSpaceSM
import com.homeapp.core.theme.kSpaceXL
import com.homeapp.core.theme.kSpaceXS
import com.homeapp.core.widgets.AppAvatar
import com.homeapp.core.widgets.AppSearchBar
import com.homeapp.core.widgets.CategoryPillRow
import com.homeapp.core.widgets.CTAButton
import com.homeapp.core.widgets.EmptyState
import com.homeapp.core.widgets.MetricTile
import com.homeapp.core.widgets.OutlineButton
import com.homeapp.core.widgets.StarRating
import com.homeapp.core.widgets.StatusPill
import com.homeapp.core.widgets.TagBadge
import com.homeapp.data.model.ServiceCategory
import com.homeapp.data.model.ServiceProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

/**
 * Provider explore: one screen with a Map mode and a Browse mode over the same
 * filtered provider list.
 *
 * Previously `isMapView` only drove the toggle's highlight — the map rendered
 * unconditionally and Browse showed nothing. The five private widget copies in
 * this file (search bar, category chip, toggle, stat, status badge) have been
 * replaced by the shared design-system components, which is what removed the
 * last `category.emoji` usage on this route.
 *
 * @param initialCategory prefilters the list, so a category chip on a hub can
 *   deep-link straight into a filtered explore view.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceMapScreen(
    onProviderClick: (Long) -> Unit,
    onRequestService: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialCategory: ServiceCategory? = null,
    onNavigateMain: (String) -> Unit = { onBack() },
    viewModel: MapViewModel = viewModel { MapViewModel() },
) {
    val accountAction = com.homeapp.core.widgets.LocalAccountAction.current
    LaunchedEffect(initialCategory){if(initialCategory!=null)viewModel.onCategorySelect(initialCategory)}
    val viewport=viewModel.viewport
    val uiState by viewModel.uiState.collectAsState()
    val eligible by viewModel.providers.collectAsState()
    val paging by viewModel.paging.collectAsState()
    val all by remember{if(com.homeapp.data.cloud.CloudRuntime.enabled)viewModel.providers else com.homeapp.data.AppContainer.marketplaceRepository.observeAllProviders()}.collectAsState(emptyList())
    val userLocation by viewModel.userLocation.collectAsState()
    val coverageChoice by com.homeapp.features.coverage.CoverageSelection.choice.collectAsState()
    val areaBrowsing = !coverageChoice.useDevice
    val deviceLocationStatus by UserLocation.status.collectAsState()
    var ratingOnly by rememberSaveable{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    val previewMap=com.homeapp.data.cloud.CloudRuntime.preview&&userLocation==null
    val source=if(previewMap||areaBrowsing)all.filter{it.lat.isFinite()&&it.lng.isFinite()&&it.lat in -90.0..90.0&&it.lng in -180.0..180.0&&it.lng!=0.0}else eligible
    val hasSearch=uiState.searchQuery.isNotBlank()
    val displayed=if(com.homeapp.data.cloud.CloudRuntime.enabled)source.filter{!ratingOnly||it.rating>=4.5}
        else serviceMapResults(source,uiState.searchQuery,uiState.selectedCategory,ratingOnly,uiState.sortBy)
    LaunchedEffect(displayed.map{it.id}){if(displayed.none{it.id==uiState.selectedProvider?.id})viewModel.onProviderSelect(displayed.firstOrNull())}
    val selected=displayed.firstOrNull{it.id==uiState.selectedProvider?.id}
    val mapCenter = remember(userLocation, source.firstOrNull()?.id,areaBrowsing) { (if(areaBrowsing)null else userLocation) ?: source.firstOrNull()?.let { GeoPoint(it.lat,it.lng) } ?: GeoPoint(0.3476,32.5825) }
    var routeRequested by remember { mutableStateOf(false) }
    var roadRoute by remember { mutableStateOf<com.homeapp.core.map.RoadRoute?>(null) }
    var routeBusy by remember { mutableStateOf(false) }
    var routeNotice by remember { mutableStateOf("") }
    LaunchedEffect(selected?.id,userLocation) { routeRequested=false;roadRoute=null;routeNotice="" }
    LaunchedEffect(routeRequested,selected?.id,userLocation) {
        roadRoute=null;routeBusy=false
        if(routeRequested && selected!=null && userLocation!=null) {
            routeBusy=true
            try { roadRoute=com.homeapp.core.map.ValhallaRouting.route(GeoPoint(selected.lat,selected.lng),userLocation!!) }
            catch(cancelled:kotlinx.coroutines.CancellationException) { throw cancelled }
            catch(error:Exception) {
                // Log types only: never log the request URL, coordinates or credentials.
                println("Road routing failure: "+generateSequence(error as Throwable?){it.cause}.take(3).joinToString(" / "){it::class.simpleName.orEmpty()})
                routeNotice="Road route unavailable. Try again or use the provider list.";routeRequested=false
            }
            finally { routeBusy=false }
        }
    }
    val scope=rememberCoroutineScope()
    val sheetState=rememberBottomSheetScaffoldState()
    var menuOpen by remember { mutableStateOf(false) }
    var safetyOpen by remember { mutableStateOf(false) }
    var categoriesOpen by rememberSaveable { mutableStateOf(false) }
    val ink=ServicesBrand.Ink
    if(safetyOpen) AlertDialog(onDismissRequest={safetyOpen=false},title={Text("Service safety")},text={
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Check the provider's identity and trade verification details before booking.")
            Text("Agree to an itemised quote in Hive before work starts. Keep changes and completion records with your booking.")
            Text("For a booking problem, open your bookings to review the job. Messages opens your existing conversations; it does not automatically contact an emergency team.")
        }
    },confirmButton={TextButton(onClick={safetyOpen=false;onNavigateMain("BOOKINGS")}){Text("My bookings")}},dismissButton={TextButton(onClick={safetyOpen=false}){Text("Close")}})
    if(menuOpen)ServiceMapNavigation(onDismiss={menuOpen=false},onDestination=onNavigateMain)
    if(categoriesOpen) {
        MoreServiceCategories(uiState.selectedCategory,{categoriesOpen=false}){category->viewModel.onSearchQueryChange("");viewModel.onCategorySelect(category);categoriesOpen=false}
        return
    }
    if(!uiState.isMapView) {
        ProviderResultsPage(displayed,selected,previewMap,onBack={viewModel.toggleView()},onProviderClick={onProviderClick(it.id)})
        return
    }
    BoxWithConstraints(modifier.fillMaxSize().background(ServicesBrand.Page).navigationBarsPadding()) {
        val maxSheetHeight=maxHeight*.72f
        val peekHeight=if(selected==null)288.dp else 328.dp
        val density=LocalDensity.current
        val heightPx=with(density){maxHeight.toPx()}
        val visibleSheet by remember(sheetState,heightPx,peekHeight,density) { derivedStateOf {
            with(density){(heightPx-runCatching{sheetState.bottomSheetState.requireOffset()}.getOrDefault(heightPx-peekHeight.toPx())).coerceIn(0f,heightPx).toDp()}
        } }
        BottomSheetScaffold(
            scaffoldState=sheetState,
            sheetPeekHeight=peekHeight,
            sheetContainerColor=com.homeapp.core.theme.UiPalette.Surface,
            sheetContentColor=ink,
            sheetShape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),
            sheetShadowElevation=8.dp,
            containerColor=ServicesBrand.Page,
            sheetDragHandle={BottomSheetDefaults.DragHandle(color=ServicesBrand.Border)},
            sheetContent={
                Column(Modifier.fillMaxWidth().heightIn(max=maxSheetHeight).verticalScroll(rememberScrollState()).imePadding().padding(start=18.dp,end=18.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically) {
                        ServiceCategory.entries.filter{it!=ServiceCategory.ALL}.take(10).forEach { category ->
                            CompactServiceChip(category,uiState.selectedCategory==category,{viewModel.onSearchQueryChange("");viewModel.onCategorySelect(category)})
                        }
                        MoreServicesChip { categoriesOpen=true }
                    }
                    OutlinedTextField(
                        value=uiState.searchQuery,onValueChange=viewModel::onSearchQueryChange,
                        modifier=Modifier.fillMaxWidth().onFocusChanged{if(it.isFocused)scope.launch{sheetState.bottomSheetState.expand()}},
                        placeholder={Text("What service do you need?")},leadingIcon={Icon(IconSearch,null,tint=ink)},
                        trailingIcon={if(hasSearch)IconButton(onClick={viewModel.onSearchQueryChange("");viewModel.onCategorySelect(ServiceCategory.ALL)}){Icon(IconClose,"Clear service search")}},
                        singleLine=true,shape=RoundedCornerShape(18.dp),
                        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                        keyboardActions=KeyboardActions(onSearch={scope.launch{sheetState.bottomSheetState.partialExpand()}}),
                    )
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            StitchText(if(previewMap)"Sample service directory" else if(uiState.selectedCategory==ServiceCategory.ALL)"Services near you" else uiState.selectedCategory.label+" near you",17,ink,FontWeight.Bold)
                            StitchText(if(previewMap)"Illustrative profiles, not live availability" else if(userLocation==null)"Share your location to find available professionals" else "Available professionals within their service areas",11,ServicesBrand.Muted)
                        }
                        TextButton(onClick={scope.launch{if(sheetState.bottomSheetState.currentValue==SheetValue.Expanded)sheetState.bottomSheetState.partialExpand() else sheetState.bottomSheetState.expand()}} ){Text(if(sheetState.bottomSheetState.currentValue==SheetValue.Expanded)"Collapse" else "Expand")}
                    }
                    Text(deviceLocationStatus, style=MaterialTheme.typography.bodySmall, color=ServicesBrand.Muted)
                    com.homeapp.features.coverage.CoveragePanel(if(uiState.selectedCategory==ServiceCategory.ALL)"SERVICES" else uiState.selectedCategory.name)
                    if(com.homeapp.data.cloud.CloudRuntime.enabled)com.homeapp.core.widgets.DiscoveryPagingControls(paging,viewModel::loadMore,viewModel::refresh)
                    if(areaBrowsing) Text("Browsing an area. Availability is confirmed for your service address when booking.",style=MaterialTheme.typography.bodySmall)
                    TextButton(onClick={UserLocation.request()}) { Text("Refresh my location") }
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick=viewModel::toggleView,label={Text(if(uiState.isMapView)"View providers" else "Show map")},leadingIcon={Icon(if(uiState.isMapView)IconPerson else IconMap,null,Modifier.size(18.dp))})
                        FilterChip(selected=ratingOnly,onClick={ratingOnly=!ratingOnly},label={Text("4.5+ rating")})
                        FilterChip(selected=uiState.sortBy==SortOption.LOWEST_PRICE,onClick={viewModel.onSortChange(if(uiState.sortBy==SortOption.LOWEST_PRICE)SortOption.NEAREST else SortOption.LOWEST_PRICE)},label={Text("Lowest visit fee")})
                    }
                    if(notice.isNotBlank())Text(notice,color=MaterialTheme.colorScheme.error)
                    if(selected!=null) {
                        HorizontalDivider(color=ServicesBrand.Border)
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            StitchIcon(selected.categoryIcon,ink,ServicesBrand.Soft,44)
                            Column(Modifier.weight(1f)) {
                                StitchText(selected.name,16,ink,FontWeight.Bold)
                                StitchText(selected.category+" | "+if(previewMap)"Sample profile" else if(areaBrowsing)"Area provider" else selected.formatDistance(),12,ServicesBrand.Muted)
                                StitchText("Rating "+selected.formatRating()+" | Diagnostic visit "+selected.formatPrice(),11,ink)
                            }
                        }
                        roadRoute?.let{route->Text("Estimated drive: "+kotlin.math.ceil(route.durationSeconds/60).toInt()+" min | "+(kotlin.math.round(route.distanceKm*10)/10)+" km",style=MaterialTheme.typography.bodySmall)}
                        if(routeNotice.isNotBlank())Text(routeNotice,style=MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick={onProviderClick(selected.id)},modifier=Modifier.weight(1f)){Text("Profile")}
                            Button(onClick={accountAction("request a service") {
                                val current=if(areaBrowsing)selected else eligible.firstOrNull{it.id==selected.id}
                                if(current!=null && com.homeapp.features.verification.VerificationPolicy.eligible(current,com.homeapp.core.time.currentTimeEpochSeconds()))onRequestService(current.id)
                                else if(userLocation==null){UserLocation.request();notice="Share your location to check provider eligibility"}
                                else notice="Provider availability is refreshing. Try again shortly."
                            }},modifier=Modifier.weight(1f)){Text(if(previewMap)"Check availability" else "Request service")}
                        }
                        TextButton(enabled=!routeBusy,onClick={if(userLocation==null){UserLocation.request();routeNotice="Share location to calculate a road route"}else{routeNotice="";routeRequested=!routeRequested}}){Text(if(routeBusy)"Finding route..." else if(roadRoute!=null)"Hide road route" else "Show road route")}
                        Text("Visit fee excludes repair labour and materials. Approve the repair quote before work starts.",style=MaterialTheme.typography.bodySmall,color=ServicesBrand.Muted)
                    } else {
                        if(userLocation==null)OutlinedButton(onClick={UserLocation.request()},modifier=Modifier.fillMaxWidth()){Icon(IconFitToScreen,null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text("Use current location")}
                        if(hasSearch || userLocation!=null)Text("No matching available professionals. Try another service or refresh your location.",style=MaterialTheme.typography.bodySmall,color=ServicesBrand.Muted)
                        Text("Popular services",style=MaterialTheme.typography.titleSmall)
                        listOf(ServiceCategory.PLUMBING,ServiceCategory.ELECTRICAL,ServiceCategory.CLEANING).forEach{category->
                            Surface(onClick={viewModel.onSearchQueryChange(category.label);viewModel.onCategorySelect(category)},shape=RoundedCornerShape(16.dp),color=ServicesBrand.Input,modifier=Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Icon(category.icon,null,Modifier.size(22.dp),tint=ink);Text(category.label,Modifier.weight(1f));Icon(IconChevronRight,null,Modifier.size(18.dp),tint=ink)}
                            }
                        }
                    }
                    if(displayed.size>1) {
                        Text("Other matching professionals",style=MaterialTheme.typography.titleSmall)
                        displayed.filter{it.id!=selected?.id}.take(20).forEach{provider->
                            TextButton(onClick={viewModel.onProviderSelect(provider)},modifier=Modifier.fillMaxWidth()){Text(provider.name+" | "+provider.formatPrice(),Modifier.weight(1f));Icon(IconChevronRight,null,Modifier.size(18.dp))}
                        }
                    }
                    TextButton(onClick=onBack){Icon(IconBack,null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text("Back to services")}
                }
            },
        ) {
            Box(Modifier.fillMaxSize()) {
                if(uiState.isMapView)DiscoveryMapCanvas(
                    displayed.map{p->DiscoveryPin(p.id,GeoPoint(p.lat,p.lng),if(previewMap)"Sample profile" else if(areaBrowsing)"Rating "+p.formatRating() else p.formatDistance()+" | Rating "+p.formatRating(),serviceCategory=serviceCategoryOf(p.category),providerName=p.name)},
                    selected?.id,{id->viewModel.onProviderSelect(displayed.firstOrNull{it.id==id})},ServicesBrand.Primary,
                    Modifier.fillMaxSize(),mapCenter,userLocation,initialZoom=17,headerInsetDp=0,roadRoute=roadRoute,viewport=viewport,
                    compactControls=true,bottomInsetDp=visibleSheet.value.toInt(),
                ) else Box(Modifier.fillMaxSize().padding(top=76.dp,bottom=visibleSheet)){BrowseProviderList(displayed,selected,{viewModel.onProviderSelect(it);scope.launch{sheetState.bottomSheetState.expand()}})}
                Surface(modifier=Modifier.align(Alignment.TopEnd).padding(14.dp),shape=CircleShape,color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=4.dp) {
                    IconButton(onClick={menuOpen=true},modifier=Modifier.size(52.dp).semantics{contentDescription="Open map menu"}) {
                        androidx.compose.foundation.Canvas(Modifier.size(22.dp)){repeat(3){i->val y=(4+i*7).dp.toPx();drawLine(ink,androidx.compose.ui.geometry.Offset(0f,y),androidx.compose.ui.geometry.Offset(size.width,y),2.dp.toPx())}}
                    }
                }
                if(uiState.isMapView)Surface(onClick={safetyOpen=true},modifier=Modifier.align(Alignment.BottomStart).padding(start=14.dp,bottom=visibleSheet+40.dp),shape=CircleShape,color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=3.dp) {
                    Row(Modifier.padding(horizontal=14.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Icon(IconShieldCheck,null,Modifier.size(22.dp),tint=ink);Text("Service safety",style=MaterialTheme.typography.labelLarge,color=ink)}
                }
            }
        }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun ProviderResultsPage(providers:List<ServiceProvider>,selected:ServiceProvider?,preview:Boolean,onBack:()->Unit,onProviderClick:(ServiceProvider)->Unit) {
    androidx.compose.ui.backhandler.BackHandler { onBack() }
    Column(Modifier.fillMaxSize().background(ServicesBrand.Page).navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=onBack){Icon(IconBack,"Back to service map",tint=ServicesBrand.Ink)}
            Text("Service providers",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=ServicesBrand.Ink)
            TextButton(onClick=onBack){Text("Map")}
        }
        Text(if(preview)"Sample directory" else "Available matching professionals",Modifier.padding(horizontal=18.dp,vertical=8.dp),style=MaterialTheme.typography.bodySmall,color=ServicesBrand.Muted)
        Box(Modifier.weight(1f)){BrowseProviderList(providers,selected,onProviderClick)}
    }
}

/** Back button, Map/Browse toggle, search field and category filter. */
@Composable
private fun ExploreHeader(
    locationNotice: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: ServiceCategory,
    onCategorySelect: (ServiceCategory) -> Unit,
    isMapView: Boolean,
    onToggleView: () -> Unit,
    sort: SortOption, onSort: (SortOption) -> Unit,
    availableOnly: Boolean, onAvailable: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var sortOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(com.homeapp.core.theme.UiPalette.Surface.copy(alpha = 0.96f))
            .padding(horizontal = AppSpacing.gutter, vertical = AppSpacing.item),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(com.homeapp.core.theme.UiPalette.Surface, CircleShape)
                    .size(40.dp),
            ) {
                Icon(IconBack, contentDescription = "Back", tint = Color.Black, modifier = Modifier.size(20.dp))
            }
            ViewToggle(isMapView = isMapView, onToggle = onToggleView)
        }

        Spacer(Modifier.height(AppSpacing.item))

        AppSearchBar(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = "What service do you need?",
            height = 52.dp,
        )

        Spacer(Modifier.height(AppSpacing.item))

        Text(locationNotice, style = MaterialTheme.typography.labelSmall, color = ServicesBrand.Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { UserLocation.request() }) { Text("Use my location") }
            Box {
                TextButton(onClick = { sortOpen = true }) { Text(sort.label) }
                DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                    SortOption.entries.forEach { option -> DropdownMenuItem(text = { Text(option.label) }, onClick = { onSort(option); sortOpen = false }) }
                }
            }
        }
        com.homeapp.core.widgets.ServicePicker(selectedCategory,onCategorySelect,includeAll=true)
    }
}

/** Segmented Map / Browse control. */
@Composable
private fun ViewToggle(isMapView: Boolean, onToggle: () -> Unit) {
    Surface(shape = AppRadii.chip, color = com.homeapp.core.theme.UiPalette.Surface, shadowElevation = 2.dp) {
        Row {
            ToggleSegment("Map", isMapView, IconMap) { if (!isMapView) onToggle() }
            ToggleSegment("Browse", !isMapView, IconList) { if (isMapView) onToggle() }
        }
    }
}

@Composable
private fun ToggleSegment(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, AppRadii.chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) com.homeapp.core.theme.UiPalette.Surface else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(kSpaceXS))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) com.homeapp.core.theme.UiPalette.Surface else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** The Browse mode list. */
@Composable
private fun BrowseProviderList(
    providers: List<ServiceProvider>,
    selectedProvider: ServiceProvider?,
    onProviderClick: (ServiceProvider) -> Unit,
) {
    if (providers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                title = "No eligible providers",
                subtitle = "Share your location and choose a service. Only available qualified technicians within their service area can match.",
                icon = IconSearch,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Leave room for the header overlay and the count badge.
        contentPadding = PaddingValues(
            start = AppSpacing.gutter,
            end = AppSpacing.gutter,
            top = 16.dp,
            bottom = kSpaceXL + kSpaceLG,
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.card),
    ) {
        items(providers, key = { it.id }) { provider ->
            ProviderListCard(
                provider = provider,
                selected = selectedProvider?.id == provider.id,
                onClick = { onProviderClick(provider) },
            )
        }
    }
}

/** One provider as a browse row. */
@Composable
private fun ProviderListCard(
    provider: ServiceProvider,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val category = serviceCategoryOf(provider.category)
    val colors = category.colors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = AppRadii.tile,
        color = com.homeapp.core.theme.UiPalette.Surface,
        shadowElevation = if (selected) 6.dp else 2.dp,
    ) {
        Column(Modifier.padding(AppSpacing.cardInner)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppAvatar(
                    name = provider.name,
                    category = category,
                    icon = provider.categoryIcon,
                    size = 48.dp,
                    ringColor = if (selected) colors.accent else null,
                )
                Spacer(Modifier.width(AppSpacing.item + AppSpacing.tight))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = provider.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (provider.isVerified) {
                            Spacer(Modifier.width(kSpaceXS))
                            Icon(
                                imageVector = IconShieldCheck,
                                contentDescription = "Sample checked profile",
                                tint = ServicesBrand.Primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = provider.headline,
                        style = MaterialTheme.typography.bodySmall,
                        color = ServicesBrand.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = IconArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(Modifier.height(AppSpacing.item + AppSpacing.tight))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StarRating(rating = provider.rating, showValue = true)
                Spacer(Modifier.width(AppSpacing.chip))
                StatusPill(provider.status, showLabel = true)
                Spacer(Modifier.weight(1f))
                Text(
                    text = provider.formatPrice(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ServicesBrand.Ink,
                )
            }
        }
    }
}

/**
 * Provider preview sheet, shown when a marker or list row is tapped.
 *
 * The primary action opens the provider profile; the secondary starts a
 * service request. These previously both navigated to the same place.
 */
@Composable
fun ProviderPreviewSheet(
    provider: ServiceProvider,
    onViewProfile: () -> Unit,
    onRequestService: () -> Unit,
) {
    val category = serviceCategoryOf(provider.category)
    val colors = category.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = kSpaceLG)
            .padding(bottom = kSpaceXL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppAvatar(
                name = provider.name,
                category = category,
                icon = provider.categoryIcon,
                size = 56.dp,
            )
            Spacer(Modifier.width(kSpaceMD))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (provider.isVerified) {
                        Spacer(Modifier.width(kSpaceXS))
                        TagBadge(text = "Sample checked", foreground = ServicesBrand.Primary, background = colors.container)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${category.label} · ${provider.headline}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ServicesBrand.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(kSpaceMD))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.item),
        ) {
            MetricTile(
                value = provider.formatRating(),
                label = "Rating",
                accent = com.homeapp.core.theme.kAccentGold,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                value = "${provider.jobsCompleted}",
                label = "Jobs",
                accent = colors.accent,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(AppSpacing.item))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.item),
        ) {
            MetricTile(
                value = "${provider.distanceKm.toInt()}",
                label = "km away",
                accent = ServicesBrand.Primary,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                value = "${provider.etaMinutes}m",
                label = "Arrival",
                accent = ServicesBrand.Primary,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(kSpaceMD))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Diagnostic visit fee", style = MaterialTheme.typography.labelMedium, color = ServicesBrand.Muted)
                Text(
                    text = provider.formatPrice(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ServicesBrand.Ink,
                )
            }
            StatusPill(provider.status)
        }

        Spacer(Modifier.height(kSpaceMD))

        Text("Repair labour, parts and materials are excluded. Approve a separate repair quote before work begins.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(kSpaceSM))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(kSpaceSM),
        ) {
            OutlineButton(
                text = "View Profile",
                onClick = onViewProfile,
                modifier = Modifier.weight(1f),
                height = 48.dp,
                shape = com.homeapp.core.theme.kRadiusMD,
            )
            CTAButton(
                text = "Request Service",
                onClick = onRequestService,
                modifier = Modifier.weight(1f),
                height = 48.dp,
                shape = com.homeapp.core.theme.kRadiusMD,
            )
        }
    }
}
