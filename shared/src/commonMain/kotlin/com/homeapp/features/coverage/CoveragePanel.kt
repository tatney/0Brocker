package com.homeapp.features.coverage

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.data.cloud.*
import com.homeapp.data.model.ServiceCategory
import com.homeapp.features.services.map.GeoPoint
import com.homeapp.features.services.map.UserLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Coverage selection never replaces the precise destination used for a booking. */
@Composable
fun CoveragePanel(capability: String = "PROPERTIES", destination: GeoPoint? = null, destinationMode: Boolean = false) {
    if (!CloudRuntime.enabled) return
    val identity by SupabaseGateway.identity.collectAsState()
    val choice by CoverageSelection.choice.collectAsState()
    val selected = choice.area
    val useDevice = choice.useDevice
    val devicePoint by UserLocation.point.collectAsState()
    var open by rememberSaveable { mutableStateOf(false) }
    val normalCapability = ServiceCategory.entries.firstOrNull { it.name == capability || it.label.equals(capability,true) }?.name ?: capability
    var selectedCapability by rememberSaveable(capability) { mutableStateOf(if(capability=="SERVICES") "CLEANING" else normalCapability) }
    val effectiveCapability = if(destinationMode) normalCapability else selectedCapability
    val point = if(destinationMode) destination else if(useDevice) devicePoint else null
    var response by remember { mutableStateOf<CoverageResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    var requestedName by rememberSaveable { mutableStateOf("") }
    val scope=rememberCoroutineScope()
    LaunchedEffect(point,effectiveCapability,identity,refresh) {
        response=null; error=null
        while(true) {
            try { response=decodeCoverage(SupabaseGateway.launchCoverage(point,effectiveCapability));error=null }
            catch(e: CancellationException) { throw e }
            catch(_: Exception) { response=null;error="Coverage could not be checked. Retry when connected." }
            delay(30_000)
        }
    }
    val result=response
    // A newly installed backend keeps rollout off until the administrator chooses launch areas.
    if(result!=null&&!result.enabled) return
    val current = if(destinationMode||useDevice) result?.atPoint() else result?.areas?.firstOrNull { it.id==selected?.id }
    val needsChoice = !destinationMode&&selected==null&&(!useDevice||devicePoint==null)
    fun subscribe(area: LaunchArea?,name: String, enabled: Boolean) {
        scope.launch {
            pending=true;notice=null
            try {
                SupabaseGateway.rpc("launch_subscribe",json("p_area" to area?.id,"p_label" to name,"p_capability" to effectiveCapability,"p_subscribed" to enabled),reportError=false)
                notice=if(enabled) "Saved. We'll notify you in Hive when this service launches. You can turn this off here." else "Area notifications turned off."
                refresh++
            } catch(e: CancellationException) { throw e }
            catch(e: Exception) { notice=if(identity==null)"Sign in, then return here to save your notification preference." else e.message?:"Could not save. Please retry." }
            finally { pending=false }
        }
    }
    OutlinedCard(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp)) {
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(if(destinationMode)"Destination coverage" else "Hive in your area",style=MaterialTheme.typography.titleSmall)
            Text(error ?: if(result==null)"Checking coverage…" else if(destinationMode&&destination==null)"Choose a saved address or get a precise location to check coverage."
                else if(needsChoice)"Choose an area to see what's available."
                else coverageMessage(current?.status,current?.name,destinationMode),style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={open=true}) { Text(if(error!=null)"Check coverage / retry" else "Areas & launch updates") }
        }
    }
    if(open) AlertDialog(
        onDismissRequest={open=false},
        title={Text(if(destinationMode)"Service coverage" else "Choose your area")},
        text={Column(Modifier.heightIn(max=480.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            if(!destinationMode) {
                Text("Browse any area. Bookings are checked against the address where the work will happen.",style=MaterialTheme.typography.bodySmall)
                if(capability=="SERVICES") {
                    Text("Check a service",style=MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth()) {
                        var categoryMenu by remember {mutableStateOf(false)}
                        Box {
                            TextButton(onClick={categoryMenu=true}) {Text(ServiceCategory.entries.firstOrNull{it.name==selectedCapability}?.label?:"Choose service")}
                            DropdownMenu(expanded=categoryMenu,onDismissRequest={categoryMenu=false}) {
                                ServiceCategory.entries.filter{it!=ServiceCategory.ALL}.forEach{c->DropdownMenuItem(text={Text(c.label)},onClick={selectedCapability=c.name;categoryMenu=false})}
                            }
                        }
                    }
                }
                TextButton(onClick={CoverageSelection.choice.value=CoverageChoice(useDevice=true);UserLocation.request();notice=null}) {Text("Use current location")}
                TextButton(onClick={CoverageSelection.choice.value=CoverageChoice(useDevice=false);notice=null}) {Text("Browse all active areas")}
                if(useDevice) {
                    val status by UserLocation.status.collectAsState()
                    Text(status,style=MaterialTheme.typography.bodySmall)
                    Text("Location near a boundary may be approximate. Confirm your service address when booking.",style=MaterialTheme.typography.bodySmall)
                }
            }
            if(error!=null) {Text(error!!);TextButton(onClick={refresh++}){Text("Retry")}}
            if(result==null&&error==null) Text("Loading areas…")
            if(result!=null&&result.areas.isEmpty()) Text("No launch areas have been announced yet.")
            if(!destinationMode) result?.areas?.forEach { area ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(area.name,style=MaterialTheme.typography.titleSmall)
                        Text(coverageMessage(area.status,null),style=MaterialTheme.typography.bodySmall)
                        TextButton(onClick={CoverageSelection.choice.value=CoverageChoice(area,useDevice=false);notice=null}) {Text(if(selected?.id==area.id&&!useDevice)"Selected" else if(area.available)"Explore area" else "Select area")}
                        if(!area.available||area.subscribed) TextButton(enabled=!pending,onClick={subscribe(area,area.name,!area.subscribed)}) {Text(if(area.subscribed)"Turn off launch updates" else "Notify me in Hive")}
                    }
                }
            }
            if(destinationMode) {
                Text(coverageMessage(current?.status,current?.name,true))
                if(current!=null&&(!current.available||current.subscribed)) TextButton(enabled=!pending,onClick={subscribe(current,current.name,!current.subscribed)}) {Text(if(current.subscribed)"Turn off launch updates" else "Notify me in Hive")}
            }
            if(!destinationMode||current==null) {
                Text("Area not listed?",style=MaterialTheme.typography.titleSmall)
                OutlinedTextField(value=requestedName,onValueChange={requestedName=it.take(100);notice=null},label={Text("Town or neighbourhood")},singleLine=true,modifier=Modifier.fillMaxWidth())
                Text("Opt in to an in-app launch notification for this area and service. No launch date is promised.",style=MaterialTheme.typography.bodySmall)
                TextButton(enabled=!pending&&requestedName.trim().length>=2,onClick={subscribe(null,requestedName,true)}){Text("Request area & notify me")}
                TextButton(enabled=!pending&&requestedName.trim().length>=2,onClick={subscribe(null,requestedName,false)}){Text("Turn off updates for this area")}
            }
            if(identity==null)Text("Sign in to save launch updates.",style=MaterialTheme.typography.bodySmall)
            notice?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
        }},
        confirmButton={TextButton(onClick={open=false}){Text("Done")}}
    )
}
