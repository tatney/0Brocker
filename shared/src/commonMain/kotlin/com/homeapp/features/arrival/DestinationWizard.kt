package com.homeapp.features.arrival

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.Color
import com.homeapp.core.theme.HiveBrand
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.*
import com.homeapp.core.time.currentTimeEpochSeconds
import com.homeapp.core.widgets.AppTopBar

private val setupTitles = listOf("Place details", "Outdoor approach", "Indoor AR", "Test and save")

@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun ArrivalEditor(initial: ArrivalRoute, onBack: () -> Unit, onSave: (ArrivalRoute, Boolean) -> Unit, saving: Boolean, serverError: String?) {
 var route by remember(initial.id) { mutableStateOf(initial) }
 var step by remember(initial.id) { mutableStateOf(0) }
 var label by remember(initial.id) { mutableStateOf(if(initial.waypoints.isEmpty()) "Starting point" else "Point ${initial.waypoints.size+1}") }
 var busy by remember { mutableStateOf(false) }
 var error by remember { mutableStateOf<String?>(null) }
 var testing by remember { mutableStateOf(false) }
 var reviewedRoute by remember { mutableStateOf<String?>(null) }
 var confirmExit by remember { mutableStateOf(false) }
 val scroll = rememberScrollState()
 val idle = !busy && !saving
 val valid = runCatching { validateArrivalRoute(route) }.isSuccess
 val checked = reviewedRoute == route.encode()
 LaunchedEffect(step) { scroll.scrollTo(0); error=null }
 fun leave() { if(idle) { if(route==initial)onBack() else confirmExit=true } }
 fun previous() { if(idle) { if(step>0)step-- else leave() } }
 fun next() {
  if(step==0 && route.title.isBlank())error="Give your destination a name before continuing."
  else { error=null; step=(step+1).coerceAtMost(3) }
 }
 fun capture() {
  busy=true; error=null
  ArrivalRuntime.captureLocation { fix, failure ->
   busy=false
   if(fix==null)error=failure ?: "Location was not available. Try again outdoors."
   else {
    val problem=arrivalFixProblem(fix,currentTimeEpochSeconds()*1000)
    if(problem!=null)error=problem
    else { route=route.copy(waypoints=route.waypoints+ArrivalWaypoint(label.trim(),fix.latitude,fix.longitude)); label="Point ${route.waypoints.size+1}" }
   }
  }
 }
 BackHandler(enabled=!testing) { previous() }
 if(testing) {
  ArrivalFollowScreen(route,onBack={testing=false},testing=true,onTestConfirmed={reviewedRoute=route.encode();testing=false})
  return
 }
 Column(Modifier.fillMaxSize().background(DestinationPage).imePadding()) {
  AppTopBar(if(initial.title.isBlank())"Create destination" else "Edit destination",onBack=::previous)
  Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Text("STEP ${step+1} OF 4",Modifier.weight(1f),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold,color=DestinationAccent)
    TextButton(enabled=idle,onClick=::leave) {Text("Exit setup")}
   }
   LinearProgressIndicator(progress={(step+1)/4f},modifier=Modifier.fillMaxWidth(),color=DestinationAccent,trackColor=HiveBrand.Border)
   Text(setupTitles[step],style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=DestinationAccent)
   Text(when(step) {
    0->"Tell visitors which place they are coming to."
    1->"Walk the approach once and save the points your visitor should follow."
    2->"Add guidance inside a building, or continue with your outdoor route."
    else->"Check your directions as a visitor before sending an invitation."
   },style=MaterialTheme.typography.bodyMedium,color=DestinationMuted)
   when(step) {
    0 -> {
     DestinationCard {
      DestinationIcon(IconHome)
      OutlinedTextField(route.title,{route=route.copy(title=it.take(80));error=null},label={Text("Destination name")},placeholder={Text("e.g. Hive office, second floor")},modifier=Modifier.fillMaxWidth(),enabled=idle,singleLine=true,shape=RoundedCornerShape(14.dp))
      OutlinedTextField(route.instructions,{route=route.copy(instructions=it.take(2000))},label={Text("Helpful directions (optional)")},placeholder={Text("e.g. Use the left entrance, take the stairs to floor 2, then find door 6.")},modifier=Modifier.fillMaxWidth(),enabled=idle,minLines=3,shape=RoundedCornerShape(14.dp))
     }
     SetupTip("What makes a useful instruction?","Mention a visible landmark, entrance, floor or door number. Include access arrangements your visitor needs.")
     Text("Your destination stays private. It appears only to people with a valid invitation.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
    }
    1 -> {
     SetupTip(if(route.waypoints.isEmpty())"Start where visitors can recognise the place" else "Walk to the next useful point",if(route.waypoints.isEmpty())"Stand at a clear, safe reference point. Name it, then tap Save this point." else "Save a point at each turn or entrance. Make your last point the place where your visitor should arrive. Stand still while saving.")
     DestinationCard {
      Text("${route.waypoints.size} of 40 points saved",fontWeight=FontWeight.Bold,color=DestinationAccent)
      OutlinedTextField(label,{label=it.take(100)},label={Text("Point name")},placeholder={Text(if(route.waypoints.isEmpty())"e.g. Beside the blue sign" else "e.g. Turn left beside the shop")},modifier=Modifier.fillMaxWidth(),enabled=idle,singleLine=true,shape=RoundedCornerShape(14.dp))
      Button(enabled=idle && label.isNotBlank() && route.waypoints.size<40,onClick=::capture,modifier=Modifier.fillMaxWidth().heightIn(min=50.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=DestinationAccent)) {
       Icon(IconLocationPin,null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text(if(busy)"Finding your location..." else "Save this point")
      }
      route.waypoints.forEachIndexed {index,point->
       Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(32.dp).background(HiveBrand.Soft,CircleShape),contentAlignment=Alignment.Center){Text("${index+1}",color=DestinationAccent)}
        Column(Modifier.weight(1f)) {Text(point.label,color=DestinationAccent);Text(if(index==0)"Starting point" else "Point ${index+1}",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)}
        TextButton(enabled=idle,onClick={route=route.copy(waypoints=route.waypoints.filterIndexed {i,_->i!=index})}){Text("Remove ${index+1}")}
       }
      }
     }
     Text("Keep points in walking order. GPS can vary: use clear names and landmarks to help visitors. There is no fixed outdoor distance cap.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
     if(route.waypoints.isEmpty())Text("Creating an indoor-only destination? Choose Skip outdoor approach below.",style=MaterialTheme.typography.bodyMedium,color=DestinationAccent)
    }
    2 -> {
     SetupTip("Optional: guide visitors inside","Indoor AR needs a printed starting marker and a supported Android phone. You can skip this and add it later.")
     DestinationCard {
      Text("1. Export and place your marker",style=MaterialTheme.typography.titleMedium,color=DestinationAccent,fontWeight=FontWeight.Bold)
      Text("Export this destination's marker. Print the complete square exactly 20 cm wide and fix it at the start of the indoor route. Keep it in the same place for your visitors.",color=DestinationMuted)
      OutlinedButton(enabled=idle,onClick={ArrivalRuntime.shareMarker(route){error=it}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(14.dp)){Text("Export starting marker")}
     }
     DestinationCard {
      Text("2. Scan, aim and name each point",style=MaterialTheme.typography.titleMedium,color=DestinationAccent,fontWeight=FontWeight.Bold)
      Text("Open the recorder and scan your marker. Aim the + at a textured floor until a surface is found. Tap Add point, give it a clear name, then walk to the next turn. Finish with Save route in the camera screen.",color=DestinationMuted)
      Text("Example point names: Turn toward the stairs; Continue along the corridor; Door 6 on your right.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
      OutlinedButton(enabled=idle,onClick={busy=true;error=null;ArrivalRuntime.openAr(route,true){updated,failure->busy=false;if(updated!=null)route=updated;error=failure}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(14.dp)){Text(if(route.indoor.isEmpty())"Record indoor route" else "Replace indoor route")}
      if(route.indoor.isNotEmpty()) {
       Text("${route.indoor.size} indoor points saved",fontWeight=FontWeight.Bold,color=DestinationAccent)
       TextButton(enabled=idle,onClick={route=route.copy(indoor=emptyList())}){Text("Remove indoor route")}
      }
     }
     SetupTip("Keep the route close to its marker","Pilot limit: 100 metres from the marker and 40 indoor points. Use well-lit spaces and stop to read or enter instructions.")
    }
    3 -> {
     DestinationCard {
      Text(route.title,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=DestinationAccent)
      Text("${route.waypoints.size} outdoor points · ${route.indoor.size} indoor points",color=DestinationMuted)
      if(route.instructions.isNotBlank())Text(route.instructions,color=DestinationMuted)
      TextButton(enabled=idle,onClick={step=0}){Text("Edit place details")}
      if(!valid) {
       Text("Add an outdoor point or an indoor route before saving.",color=MaterialTheme.colorScheme.error)
       OutlinedButton(enabled=idle,onClick={step=1},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Add outdoor points")}
       OutlinedButton(enabled=idle,onClick={step=2},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Add indoor route")}
      }
     }
     DestinationCard {
      Text(if(checked)"Route checked by you" else "Test your route before sharing",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=DestinationAccent)
      Text("Return to your starting point and follow the directions as a visitor. Check the order, names and final arrival point. For indoor AR, scan the fixed marker; for outdoor AR, wait for positioning before using the beacons.",color=DestinationMuted)
      OutlinedButton(enabled=idle && valid,onClick={testing=true;error=null},modifier=Modifier.fillMaxWidth().heightIn(min=50.dp),shape=RoundedCornerShape(14.dp)){Text(if(checked)"Test route again" else "Test route as a visitor")}
      if(checked)Text("You confirmed the walkthrough. Changing the route will require another check before sharing.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
      else Text("You can save now and test later from Share. Save your destination before leaving this setup.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
     }
    }
   }
   if(busy || saving)LinearProgressIndicator(Modifier.fillMaxWidth())
   (error ?: serverError)?.let {Text(it,color=MaterialTheme.colorScheme.error)}
   Spacer(Modifier.height(4.dp))
  }
  Surface(color=com.homeapp.core.theme.UiPalette.Surface,shadowElevation=3.dp) {
   Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
    if(step<3)Text("Next: ${setupTitles[step+1]}",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
     if(step>0)OutlinedButton(enabled=idle,onClick=::previous,modifier=Modifier.heightIn(min=50.dp),shape=RoundedCornerShape(14.dp)){Text("Back")}
     Button(enabled=idle && (step<3 || valid),onClick={if(step==3)onSave(route,checked) else next()},modifier=Modifier.weight(1f).heightIn(min=50.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=DestinationAccent)) {
      Text(when { saving->"Saving destination..."; step==3->if(checked)"Save destination" else "Save and test later"; step==1 && route.waypoints.isEmpty()->"Skip outdoor approach"; step==2 && route.indoor.isEmpty()->"Skip indoor AR"; else->"Continue" })
     }
    }
   }
  }
 }
 if(confirmExit)AlertDialog(onDismissRequest={confirmExit=false},title={Text("Leave destination setup?")},text={Text("Your unsaved changes will be lost. Choose Keep editing to finish your destination.")},confirmButton={TextButton(onClick=onBack){Text("Discard changes")}},dismissButton={TextButton(onClick={confirmExit=false}){Text("Keep editing")}})
}

@Composable
private fun SetupTip(title:String,body:String) {
 Surface(shape=RoundedCornerShape(16.dp),color=HiveBrand.Soft) {
  Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
   Text(title,fontWeight=FontWeight.Bold,color=DestinationAccent,style=MaterialTheme.typography.titleSmall)
   Text(body,color=DestinationMuted,style=MaterialTheme.typography.bodyMedium)
  }
 }
}
