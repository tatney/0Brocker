package com.homeapp.features.property

import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.core.theme.ServicesBrand
import com.homeapp.data.AppContainer
import com.homeapp.data.cloud.CloudRuntime
import com.homeapp.data.database.DatabaseProvider
import com.homeapp.data.model.AuthState
import com.homeapp.features.services.map.*
import kotlinx.coroutines.launch

@Composable
fun PropertyMapScreen(onBack:()->Unit,onProperty:(Long)->Unit,viewModel:PropertyViewModel=viewModel{PropertyViewModel()}) {
    val results by viewModel.properties.collectAsState()
    val catalogue=if(CloudRuntime.enabled)results else AppContainer.propertyRepository.observeAll().collectAsState(emptyList()).value
    val paging by viewModel.paging.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
    var list by rememberSaveable{mutableStateOf(false)}
    var filtersOpen by rememberSaveable{mutableStateOf(false)}
    var selected by rememberSaveable{mutableStateOf<Long?>(null)}
    var notice by remember{mutableStateOf("")}
    val viewport=viewModel.viewport
    val center=GeoPoint(0.3476,32.5825)
    // Fixture locations are explicitly illustrative. No hosted address is converted into an invented coordinate.
    val pins=if(CloudRuntime.preview)catalogue.mapIndexed{index,p->DiscoveryPin(p.id,GeoPoint(center.lat+((index%5)-2)*.022,center.lng+((index/5)-1)*.032),p.formatPrice())}.filter { pin -> results.any { it.id == pin.id } }else results.mapNotNull {p->
        val lat=p.mapLatitude;val lng=p.mapLongitude
        if(lat!=null && lng!=null && lat in -90.0..90.0 && lng in -180.0..180.0) DiscoveryPin(p.id,GeoPoint(lat,lng),p.formatPrice()) else null
    }
    LaunchedEffect(results) { if(results.none { it.id == selected }) selected = results.firstOrNull()?.id }
    if(filtersOpen)AlertDialog(onDismissRequest={filtersOpen=false},title={StitchText("Property filters",18,weight=FontWeight.Bold)},text={Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())){DiscoveryControls(viewModel)}},confirmButton={TextButton(onClick={filtersOpen=false}){Text("Show results")}},dismissButton={TextButton(onClick={viewModel.clearFilters();viewModel.onSearchQueryChange("")}){Text("Clear search & filters")}})
    Column(Modifier.fillMaxSize().background(ServicesBrand.Page).navigationBarsPadding()) {
        Surface(color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=2.dp){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                IconButton(onClick=onBack){Icon(IconBack,"Back")}
                OutlinedTextField(query,viewModel::onSearchQueryChange,modifier=Modifier.weight(1f),singleLine=true,shape=RoundedCornerShape(30.dp),placeholder={StitchText("Area, city or landmark",12,StitchMuted)},leadingIcon={Icon(IconSearch,null,Modifier.size(18.dp))})
                TextButton(onClick={list=!list}){Icon(if(list)IconMap else IconList,null,Modifier.size(18.dp));Spacer(Modifier.width(4.dp));StitchText(if(list)"Map" else "List",13,weight=FontWeight.Bold)}
            }
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(selected=filtersOpen,onClick={filtersOpen=true},label={Icon(IconSliders,"Filters",Modifier.size(17.dp))})
                FilterChip(selected=filter.assetType=="HOUSE",onClick={viewModel.onAssetTypeChange("HOUSE")},label={StitchText("House  ⌄",12)})
                FilterChip(selected=filter.maxPrice!=null,onClick={filtersOpen=true},label={StitchText("Price  ⌄",12)})
                FilterChip(selected=filter.listingType=="RENT",onClick={viewModel.onListingTypeChange("RENT")},label={StitchText("For Rent",12)})
                FilterChip(selected=filter.listingType=="BUY",onClick={viewModel.onListingTypeChange("BUY")},label={StitchText("For Sale",12)})
            }
        }}
        com.homeapp.features.coverage.CoveragePanel()
        if(CloudRuntime.enabled)DiscoveryPagingControls(paging,viewModel::loadMore,viewModel::refresh)
        Box(Modifier.weight(1f)) {
            if(list)LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                item{StitchText("${results.size} matching properties",16,weight=FontWeight.Bold)}
                if(results.isEmpty()&&!paging.loading&&paging.error==null)item{EmptyState("No matching properties",subtitle="Try another area or clear the filters.")}
                items(results,key={it.id}){property->PropertyCard(property){onProperty(property.id)}}
            }else{
                DiscoveryMapCanvas(pins,selected,{selected=it},Color(0xFFEF3340),Modifier.fillMaxSize(),pins.firstOrNull { it.id == selected }?.point ?: pins.firstOrNull()?.point ?: center,viewport=viewport)
                if(CloudRuntime.preview)StitchPill("Illustrative sample locations",Color(0xFF475569),Color.White,Modifier.align(Alignment.TopCenter).padding(top=10.dp))
                else Surface(Modifier.align(Alignment.TopCenter).padding(16.dp),shape=RoundedCornerShape(14.dp),color=com.homeapp.core.theme.UiPalette.Surface){StitchText(if(pins.isEmpty()) "No map pins shared for these listings. All results are available in List view." else "Approximate owner-shared locations. ${results.size-pins.size} listings have no map pin; use List to see all results.",12,StitchMuted,modifier=Modifier.padding(14.dp))}
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                    val property=results.firstOrNull{it.id==selected}
                    if(property!=null)Surface(onClick={onProperty(property.id)},shape=RoundedCornerShape(18.dp),color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=4.dp){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){StitchText(property.title,16,weight=FontWeight.ExtraBold);StitchText(property.location,11,StitchMuted);Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){StitchText(property.formatPrice(),17,ServicesBrand.Ink,FontWeight.Bold,Modifier.weight(1f));StitchText("View Details  →",12,ServicesBrand.Ink,FontWeight.Bold)}}}
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Surface(shape=RoundedCornerShape(30.dp),color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=3.dp,modifier=Modifier.weight(1f)){StitchText("${results.size} results",13,weight=FontWeight.ExtraBold,modifier=Modifier.padding(14.dp))}
                        Surface(onClick={val id=(auth as? AuthState.SignedIn)?.user?.id;notice=if(id==null||id<=0)"Sign in to save a search" else runCatching{DatabaseProvider.database.homeAppDatabaseQueries.insertSavedSearch(id,query,filter.listingType,filter.assetType,filter.category,filter.maxPrice,if(filter.verifiedOnly)1L else 0L,filter.sort);"Search saved on this device"}.getOrElse{it.message?:"Unable to save search"}},shape=RoundedCornerShape(30.dp),color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=3.dp,modifier=Modifier.weight(1f)){StitchText("Save search",13,weight=FontWeight.Bold,modifier=Modifier.padding(14.dp))}
                    }
                    if(notice.isNotBlank())Surface(shape=RoundedCornerShape(10.dp),color=com.homeapp.core.theme.UiPalette.Surface){StitchText(notice,11,ServicesBrand.Ink,modifier=Modifier.padding(10.dp))}
                }
            }
        }
    }
}
