package com.homeapp.features.services.map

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
import com.homeapp.core.model.categoryIcon
import com.homeapp.core.icons.IconSearch
import com.homeapp.core.icons.IconShieldCheck
import com.homeapp.core.model.colors
import com.homeapp.core.model.serviceCategoryOf
import com.homeapp.core.theme.AppRadii
import com.homeapp.core.theme.AppSpacing
import com.homeapp.core.theme.kAccentTeal
import com.homeapp.core.theme.kPrimaryRed
import com.homeapp.core.theme.kSpaceLG
import com.homeapp.core.theme.kSpaceMD
import com.homeapp.core.theme.kSpaceSM
import com.homeapp.core.theme.kSpaceXL
import com.homeapp.core.theme.kSpaceXS
import com.homeapp.core.theme.kSurface
import com.homeapp.core.theme.kTextSecondary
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
    val all by remember{com.homeapp.data.AppContainer.marketplaceRepository.observeAllProviders()}.collectAsState(emptyList())
    val userLocation by viewModel.userLocation.collectAsState()
    var ratingOnly by rememberSaveable{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    val previewMap=com.homeapp.data.cloud.CloudRuntime.preview&&userLocation==null
    val source=if(previewMap)all.filter{it.lat.isFinite()&&it.lng.isFinite()&&it.lat in -90.0..90.0&&it.lng in -180.0..180.0&&it.lng!=0.0}else eligible
    val hasSearch=uiState.searchQuery.isNotBlank()
    val displayed=serviceMapResults(source,uiState.searchQuery,uiState.selectedCategory,ratingOnly,uiState.sortBy)
    LaunchedEffect(displayed.map{it.id}){if(displayed.none{it.id==uiState.selectedProvider?.id})viewModel.onProviderSelect(displayed.firstOrNull())}
    val selected=displayed.firstOrNull{it.id==uiState.selectedProvider?.id}
    val mapCenter = remember(userLocation, source.isNotEmpty()) { userLocation ?: source.firstOrNull()?.let { GeoPoint(it.lat,it.lng) } ?: GeoPoint(0.3476,32.5825) }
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
    val purple=Color(0xFF7321BC)
    Column(modifier.fillMaxSize().background(StitchPage).navigationBarsPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if(uiState.isMapView)DiscoveryMapCanvas(displayed.map{p->val distance=if(previewMap) "Sample" else p.formatDistance().removeSuffix(" away");DiscoveryPin(p.id,GeoPoint(p.lat,p.lng),if(previewMap)"Sample profile" else "$distance · ★ ${p.formatRating()}",serviceCategory=serviceCategoryOf(p.category),distanceLabel=distance,providerName=p.name)},selected?.id,{id->viewModel.onProviderSelect(displayed.firstOrNull{it.id==id})},purple,Modifier.fillMaxSize(),mapCenter,userLocation,initialZoom=16,headerInsetDp=150,roadRoute=roadRoute,viewport=viewport)
            else Column(Modifier.fillMaxSize().padding(top=154.dp)){if(hasSearch)BrowseProviderList(displayed,selected,{onProviderClick(it.id)})else EmptyState("Search for a service",subtitle="Type plumber, electrician or another service to see available professionals.")}
            Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Surface(shape=RoundedCornerShape(16.dp),color=Color.White,shadowElevation=2.dp){IconButton(onClick=onBack){Icon(IconBack,"Back")}}
                    Surface(Modifier.weight(1f),shape=RoundedCornerShape(16.dp),color=Color.White,shadowElevation=2.dp){Row(Modifier.heightIn(min=48.dp).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically){Icon(IconSearch,null,Modifier.size(18.dp),tint=purple);Spacer(Modifier.width(7.dp));androidx.compose.foundation.text.BasicTextField(uiState.searchQuery,viewModel::onSearchQueryChange,Modifier.weight(1f),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(fontFamily=com.homeapp.core.theme.JakartaFontFamily,fontSize=12.sp,color=StitchInk),decorationBox={field->Box{if(uiState.searchQuery.isBlank())StitchText("Search plumber, electrician…",12,StitchMuted,maxLines=1);field()}})}}
                    Surface(shape=RoundedCornerShape(16.dp),color=Color.White,shadowElevation=2.dp){IconButton(onClick=viewModel::toggleView){Icon(if(uiState.isMapView)IconList else IconMap,if(uiState.isMapView)"List view" else "Map view")}}
                }
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    var categoriesOpen by remember{mutableStateOf(false)}
                    Box{FilterChip(selected=true,onClick={categoriesOpen=true},label={StitchText(uiState.selectedCategory.label+"  ⌄",12,purple,FontWeight.Bold)});DropdownMenu(categoriesOpen,{categoriesOpen=false}){ServiceCategory.entries.forEach{category->DropdownMenuItem(text={Text(category.label)},onClick={viewModel.onCategorySelect(category);categoriesOpen=false})}}}
                    FilterChip(selected=ratingOnly,onClick={ratingOnly=!ratingOnly},label={StitchText("★ 4.5+",12,StitchInk)})
                    Surface(shape=RoundedCornerShape(30.dp),color=Color(0xFFECFDF5)){StitchText("Available now",12,Color(0xFF047857),FontWeight.Bold,Modifier.padding(horizontal=12.dp,vertical=10.dp))}
                    FilterChip(selected=uiState.sortBy==SortOption.LOWEST_PRICE,onClick={viewModel.onSortChange(if(uiState.sortBy==SortOption.LOWEST_PRICE)SortOption.NEAREST else SortOption.LOWEST_PRICE)},label={StitchText("Price  ⌄",12,StitchInk)})
                }
                if(previewMap)StitchPill("Sample directory · share location to request",purple,Color.White)
                else if(userLocation==null)Surface(shape=RoundedCornerShape(12.dp),color=Color.White){TextButton(onClick={UserLocation.request()}){StitchText("Use my location to find eligible professionals",11,purple,FontWeight.Bold)}}
            }
            if(uiState.isMapView)Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(hasSearch) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Surface(shape=RoundedCornerShape(30.dp),color=StitchInk,shadowElevation=3.dp,modifier=Modifier.weight(1f)){StitchText("${displayed.size} ${if(previewMap)"Sample Pros" else "Pros Nearby"}",12,Color.White,FontWeight.Bold,Modifier.padding(12.dp))}
                    Surface(onClick={viewModel.onSearchQueryChange("");viewModel.onCategorySelect(ServiceCategory.ALL);viewModel.onSortChange(SortOption.NEAREST);ratingOnly=false;notice=""},shape=RoundedCornerShape(30.dp),color=Color.White,shadowElevation=3.dp,modifier=Modifier.weight(1f)){StitchText("Clear filters",12,purple,FontWeight.Bold,Modifier.padding(12.dp))}
                }
                if(notice.isNotBlank())StitchPill(notice,purple,Color.White)
                if(selected!=null)Surface(shape=RoundedCornerShape(24.dp),color=Color.White,shadowElevation=5.dp,border=androidx.compose.foundation.BorderStroke(1.dp,Color(0xFFE2E8F0))) {
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
                        Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){StitchIcon(selected.categoryIcon,purple,Color(0xFFF3E8FF),48);Column(Modifier.weight(1f)){StitchText(selected.name,17,weight=FontWeight.ExtraBold,maxLines=1);StitchText(selected.category,12,StitchMuted);StitchText("★ ${selected.formatRating()}  ·  ${if(previewMap)"Sample profile" else selected.formatDistance()}",11,Color(0xFFB77905),FontWeight.Bold)}}
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                roadRoute?.let { route -> StitchText("Drive estimate: "+kotlin.math.ceil(route.durationSeconds/60).toInt()+" min / "+(kotlin.math.round(route.distanceKm*10)/10)+" km",11,purple,FontWeight.Bold) }
                                if(routeNotice.isNotBlank())StitchText(routeNotice,10,StitchMuted)
                            }
                            TextButton(enabled=!routeBusy,onClick={if(userLocation==null){UserLocation.request();routeNotice="Share location to calculate a road route"}else{routeNotice="";routeRequested=!routeRequested}}){StitchText(if(routeBusy)"Finding route..." else if(roadRoute!=null)"Hide route" else "Road route",11,purple,FontWeight.Bold)}
                        }
                        HorizontalDivider(color=Color(0xFFF1F5F9))
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Column(Modifier.weight(1f)){StitchText("STANDARD VISIT",9,Color(0xFF94A3B8),FontWeight.Bold);StitchText(selected.formatPrice(),16,weight=FontWeight.ExtraBold)}
                            TextButton(onClick={onProviderClick(selected.id)}){StitchText("Profile",12,purple,FontWeight.Bold)}
                            Button(onClick={accountAction("request a service") {
                                val current = eligible.firstOrNull { it.id == selected.id }
                                if(current != null && com.homeapp.features.verification.VerificationPolicy.eligible(current,com.homeapp.core.time.currentTimeEpochSeconds())) onRequestService(current.id)
                                else if(userLocation == null) { UserLocation.request(); notice="Share your location to check provider eligibility" }
                                else notice="Provider availability is refreshing. Try again shortly or choose another professional."
                            }},shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(containerColor=purple)){StitchText(if(previewMap)"Check Nearby" else "Book Now  →",12,Color.White,FontWeight.Bold)}
                        }
                    }
                }else Surface(shape=RoundedCornerShape(18.dp),color=Color.White){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){StitchText(if(!hasSearch) "What service do you need?" else if(userLocation==null && !previewMap) "Share your location" else "No available professionals nearby",15,weight=FontWeight.Bold);StitchText(if(!hasSearch) "Type a service such as plumber or electrician. Available matching professionals will appear here with their distance." else if(userLocation==null && !previewMap) "Location is needed to find nearby professionals and calculate distance." else "Try another service, adjust the filters or refresh your location.",12,StitchMuted);if(userLocation==null)TextButton(onClick={UserLocation.request()}){StitchText("Use my location",12,purple,FontWeight.Bold)}}}
            }
        }
        com.homeapp.features.shell.MainStorefrontBottomBar("SERVICES", onNavigateMain)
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
            .background(kSurface.copy(alpha = 0.96f))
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
                    .background(kSurface, CircleShape)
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

        Text(locationNotice, style = MaterialTheme.typography.labelSmall, color = kTextSecondary)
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
    Surface(shape = AppRadii.chip, color = kSurface, shadowElevation = 2.dp) {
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
            tint = if (selected) kSurface else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(kSpaceXS))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) kSurface else MaterialTheme.colorScheme.onSurface,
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
        color = kSurface,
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
                                tint = kAccentTeal,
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
                        color = kTextSecondary,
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
                    color = kPrimaryRed,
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
                        TagBadge(text = "Sample checked", foreground = kAccentTeal, background = colors.container)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${category.label} · ${provider.headline}",
                    style = MaterialTheme.typography.bodySmall,
                    color = kTextSecondary,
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
                accent = kAccentTeal,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                value = "${provider.etaMinutes}m",
                label = "Arrival",
                accent = kPrimaryRed,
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
                Text("Diagnostic visit fee", style = MaterialTheme.typography.labelMedium, color = kTextSecondary)
                Text(
                    text = provider.formatPrice(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = kPrimaryRed,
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
