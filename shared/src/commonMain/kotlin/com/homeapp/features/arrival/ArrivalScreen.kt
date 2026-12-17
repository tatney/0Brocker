package com.homeapp.features.arrival

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.Color
import com.homeapp.core.theme.HiveBrand
import com.homeapp.core.theme.HiveBrandTheme
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.data.AppContainer
import com.homeapp.data.model.AuthState
import com.homeapp.features.services.map.*
import com.homeapp.core.map.RoadRoute
import kotlinx.coroutines.launch

internal val DestinationAccent=HiveBrand.Plum
internal val DestinationGold=HiveBrand.Gold
internal val DestinationPage=HiveBrand.Page
internal val DestinationMuted=HiveBrand.Muted

@Composable
internal fun DestinationCard(modifier:Modifier=Modifier, content:@Composable ColumnScope.()->Unit) {
 Surface(modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(1.dp,HiveBrand.Border)) {
  Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
 }
}

@Composable
internal fun DestinationIcon(icon:ImageVector,modifier:Modifier=Modifier) {
 Box(modifier.size(46.dp).background(HiveBrand.Soft,RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center) {Icon(icon,null,Modifier.size(23.dp),tint=DestinationAccent)}
}

@Composable
fun ArrivalScreen(onBack:()->Unit) {
 HiveBrandTheme { ArrivalContent(onBack) }
}

@Composable
private fun ArrivalContent(onBack:()->Unit) {
 val auth by AppContainer.authRepository.observeSession().collectAsState(AuthState.SignedOut)
 val incoming by ArrivalRuntime.incomingInvite.collectAsState()
 val scope=rememberCoroutineScope();val accountAction=LocalAccountAction.current
 var code by remember {mutableStateOf(incoming.orEmpty())}
 var routes by remember {mutableStateOf(emptyList<ArrivalRoute>())}
 var selected by remember {mutableStateOf<ArrivalRoute?>(null)}
 var editing by remember {mutableStateOf<ArrivalRoute?>(null)}
 var sharing by remember {mutableStateOf<ArrivalRoute?>(null)}
 var checkedRoutes by remember {mutableStateOf(emptySet<String>())}
 var testingSelected by remember {mutableStateOf(false)}
 var confirmAction by remember {mutableStateOf<Pair<ArrivalRoute,Boolean>?>(null)}
 var busy by remember {mutableStateOf(false)};var loading by remember {mutableStateOf(false)}
 var error by remember {mutableStateOf<String?>(null)};var notice by remember {mutableStateOf<String?>(null)}
 var refresh by remember {mutableStateOf(0)}
 var tab by remember {mutableStateOf(if(incoming!=null)1 else 0)}
 LaunchedEffect(incoming) {if(incoming!=null){code=incoming!!;tab=1}}
 LaunchedEffect(auth,refresh) {
  routes=emptyList();loading=auth is AuthState.SignedIn
  if(auth is AuthState.SignedIn)try {routes=ArrivalRepository.destinations()}catch(e:Exception){if(e is kotlinx.coroutines.CancellationException)throw e;error=e.message}finally{loading=false}
 }
 fun task(work:suspend ()->Unit) {busy=true;error=null;notice=null;scope.launch {try {work()}catch(e:Exception){if(e is kotlinx.coroutines.CancellationException)throw e;error=e.message ?: "Unable to complete this action"}finally{busy=false}}}
 fun create()=accountAction("save a destination"){error=null;editing=ArrivalRoute()}
 if(editing!=null) {ArrivalEditor(editing!!,{editing=null},{route,checked->task {
  ArrivalRepository.save(route)
  checkedRoutes=if(checked)checkedRoutes+route.encode() else checkedRoutes-route.encode()
  editing=null;refresh++;notice=if(checked)"Destination saved. Your checked route is ready to share." else "Destination saved. Choose Share to test your route before inviting a visitor."
 }},busy,error);return}
 if(selected!=null) {
  val route=selected!!
  ArrivalFollowScreen(route,testing=testingSelected,onTestConfirmed={checkedRoutes=checkedRoutes+route.encode();selected=null;testingSelected=false;sharing=route}){selected=null;testingSelected=false}
  return
 }
 Column(Modifier.fillMaxSize().background(DestinationPage)) {
  AppTopBar("Destinations",onBack=onBack)
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
   Spacer(Modifier.height(2.dp))
   Surface(shape=RoundedCornerShape(26.dp),color=DestinationAccent,modifier=Modifier.fillMaxWidth()) {
    Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
     Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      Icon(IconLocationPin,null,Modifier.size(20.dp),tint=DestinationGold)
      Text("YOUR PLACES, EASILY SHARED",style=MaterialTheme.typography.labelSmall,color=HiveBrand.Cream,fontWeight=FontWeight.Bold)
     }
     Text("Guide visitors from a certain point to your precise location",style=MaterialTheme.typography.headlineSmall,color=Color.White,fontWeight=FontWeight.Bold)
     Text("Home, office, shop or a place to meet. Share the route that makes finding you easier.",style=MaterialTheme.typography.bodyMedium,color=HiveBrand.OnPlum)
     Button(onClick=::create,enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=50.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=DestinationGold,contentColor=DestinationAccent)) {
      Icon(IconPlus,null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text("Create destination",fontWeight=FontWeight.Bold)
     }
    }
   }
   Surface(shape=RoundedCornerShape(16.dp),color=HiveBrand.Soft) {
    Row(Modifier.fillMaxWidth().padding(5.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
     listOf("My destinations","Open invitation").forEachIndexed {index,title->
      Surface(onClick={tab=index;error=null},modifier=Modifier.weight(1f),shape=RoundedCornerShape(12.dp),color=if(tab==index)Color.White else Color.Transparent,shadowElevation=if(tab==index)1.dp else 0.dp) {
       Box(Modifier.heightIn(min=48.dp).padding(horizontal=8.dp,vertical=12.dp),contentAlignment=Alignment.Center){Text(title,style=MaterialTheme.typography.labelLarge,color=DestinationAccent,fontWeight=if(tab==index)FontWeight.Bold else FontWeight.Medium)}
      }
     }
    }
   }
   if(com.homeapp.data.cloud.CloudRuntime.preview)Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
    Icon(IconShieldCheck,null,Modifier.size(17.dp),tint=DestinationMuted)
    Text("Preview: invitations work on this device only.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
   }
   if(tab==1) {
    DestinationCard {
     DestinationIcon(IconChat)
     Text("Someone shared a place?",style=MaterialTheme.typography.titleLarge,color=DestinationAccent,fontWeight=FontWeight.Bold)
     Text("Paste their invitation to open the route. You do not need an account to follow it.",style=MaterialTheme.typography.bodyMedium,color=DestinationMuted)
     OutlinedTextField(code,{code=it;error=null},label={Text("Invitation link or code")},placeholder={Text("Paste the link or code here")},modifier=Modifier.fillMaxWidth(),enabled=!busy,minLines=2,maxLines=4,shape=RoundedCornerShape(14.dp))
     Button(enabled=!busy && arrivalInvitationCode(code)!=null,onClick={task {selected=ArrivalRepository.open(arrivalInvitationCode(code)!!);ArrivalRuntime.incomingInvite.value=null}},modifier=Modifier.fillMaxWidth().heightIn(min=50.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=DestinationAccent)) {Text(if(busy)"Opening directions..." else "Open directions")}
    }
   } else {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) {Text("Saved places",style=MaterialTheme.typography.titleLarge,color=DestinationAccent,fontWeight=FontWeight.Bold);Text("Manage the places you share.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)}
     if(routes.isNotEmpty())Surface(shape=CircleShape,color=HiveBrand.Soft){Text(routes.size.toString(),Modifier.padding(horizontal=13.dp,vertical=8.dp),color=DestinationAccent,fontWeight=FontWeight.Bold)}
    }
    if(loading)DestinationCard {LinearProgressIndicator(Modifier.fillMaxWidth());Text("Loading your destinations...",color=DestinationMuted)}
    else if(routes.isEmpty())DestinationCard {
     DestinationIcon(IconHome)
     Text(if(auth is AuthState.SignedIn)"Your next visitor starts here" else "Keep your places together",style=MaterialTheme.typography.titleMedium,color=DestinationAccent,fontWeight=FontWeight.Bold)
     Text(if(auth is AuthState.SignedIn)"Save a destination, add clear directions, and send a private invitation when someone needs to find you." else "Sign in to create and manage destinations. You can still open an invitation without signing in.",style=MaterialTheme.typography.bodyMedium,color=DestinationMuted)
     OutlinedButton(onClick=::create,enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(14.dp)){Text(if(auth is AuthState.SignedIn)"Add your first destination" else "Sign in to create")}
    }
    routes.forEach {route->
     var menu by remember(route.id) {mutableStateOf(false)}
     DestinationCard {
      Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
       DestinationIcon(IconLocationPin)
       Column(Modifier.weight(1f)) {Text(route.title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=DestinationAccent);Text(if(route.indoor.isNotEmpty())"Indoor AR ready" else "Map & written directions",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)}
       Box {TextButton(enabled=!busy,onClick={menu=true},contentPadding=PaddingValues(8.dp)){Text("Manage")};DropdownMenu(menu,{menu=false}) {
        DropdownMenuItem(text={Text("Edit destination")},onClick={menu=false;error=null;editing=route})
        DropdownMenuItem(text={Text("Revoke invitations")},onClick={menu=false;confirmAction=route to false})
        DropdownMenuItem(text={Text("Delete destination")},onClick={menu=false;confirmAction=route to true})
       }}
      }
      Text(route.waypoints.size.toString()+" approach points  ·  "+route.indoor.size+" indoor points",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
      Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
       OutlinedButton(enabled=!busy,onClick={selected=route},modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(13.dp)){Text("View route")}
       Button(enabled=!busy,onClick={sharing=route},modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(13.dp),colors=ButtonDefaults.buttonColors(containerColor=DestinationAccent)){Text("Share")}
      }
     }
    }
   }
   if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
   notice?.let {Surface(shape=RoundedCornerShape(14.dp),color=HiveBrand.Soft){Text(it,Modifier.fillMaxWidth().padding(14.dp),color=DestinationAccent)}}
   error?.let {Surface(shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.errorContainer){Column(Modifier.padding(14.dp)){Text(it,color=MaterialTheme.colorScheme.onErrorContainer);if(tab==0)TextButton(onClick={error=null;refresh++}){Text("Retry")}}}}
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {Icon(IconShieldCheck,null,Modifier.size(17.dp),tint=DestinationMuted);Text("Your places stay private. Only people with a valid invitation can open shared directions.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)}
   Spacer(Modifier.height(12.dp))
  }
 }
 sharing?.let {route->DestinationShareDialog(route,route.encode() in checkedRoutes,onTest={sharing=null;testingSelected=true;selected=route}){sharing=null}}
 confirmAction?.let {(route,deleting)->AlertDialog(onDismissRequest={if(!busy)confirmAction=null},title={Text(if(deleting)"Delete this destination?" else "Revoke all invitations?")},text={Text(if(deleting)"This removes "+route.title+" and invalidates its invitations." else "Existing invitations to "+route.title+" will no longer open. You can create a new invitation later.")},confirmButton={TextButton(enabled=!busy,onClick={task {if(deleting)ArrivalRepository.delete(route)else ArrivalRepository.revoke(route);confirmAction=null;notice=if(deleting)"Destination deleted." else "Invitations revoked.";refresh++}}){Text(if(busy)"Please wait..." else if(deleting)"Delete" else "Revoke")}},dismissButton={TextButton(enabled=!busy,onClick={confirmAction=null}){Text("Keep destination")}})}
}

@Composable
private fun DestinationShareDialog(route:ArrivalRoute,initiallyChecked:Boolean,onTest:()->Unit,onDismiss:()->Unit) {
 var hours by remember {mutableStateOf(24)}
 var invitation by remember {mutableStateOf<ArrivalInvite?>(null)}
 var busy by remember {mutableStateOf(false)}
 var error by remember {mutableStateOf<String?>(null)}
 var copied by remember {mutableStateOf(false)}
 var routeChecked by remember(route.encode()) {mutableStateOf(initiallyChecked)}
 val clipboard=LocalClipboardManager.current;val scope=rememberCoroutineScope()
 AlertDialog(onDismissRequest={if(!busy)onDismiss()},title={Text("Share "+route.title)},text={Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  if(invitation==null) {
   Text("Test your route before sharing",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=DestinationAccent)
   Text("Walk from the starting point to your destination. Check the point order, directions and arrival location.",style=MaterialTheme.typography.bodyMedium)
   OutlinedButton(enabled=!busy,onClick=onTest,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Test route as a visitor")}
   Row(verticalAlignment=Alignment.CenterVertically) {
    Checkbox(checked=routeChecked,onCheckedChange={routeChecked=it},enabled=!busy)
    Text("I have walked this route and checked these directions.",style=MaterialTheme.typography.bodySmall,modifier=Modifier.weight(1f))
   }
  }
  Text("Choose how long your visitor can open these directions.",style=MaterialTheme.typography.bodyMedium)
  if(invitation==null)Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
   for(h in listOf(1,24,168))FilterChip(selected=hours==h,onClick={hours=h},label={Text(when(h){1->"1 hour";24->"24 hours";else->"7 days"})},modifier=Modifier.fillMaxWidth(),enabled=!busy)
  } else {
   Surface(shape=RoundedCornerShape(14.dp),color=HiveBrand.Soft){SelectionContainer {Text(ArrivalRepository.invitationText(invitation!!),Modifier.padding(12.dp),style=MaterialTheme.typography.bodySmall)}}
   Text("Valid for "+when(hours){1->"1 hour";24->"24 hours";else->"7 days"}+". You can revoke it from Manage.",style=MaterialTheme.typography.bodySmall)
  }
  Text("Anyone holding the invitation can see this route until it expires or is revoked. Share it only with intended visitors.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
  if(copied)Text("Invitation copied. Paste it into your message.",color=DestinationAccent)
  if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
  error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
 }},confirmButton={TextButton(enabled=!busy && (invitation!=null || routeChecked),onClick={
  val current=invitation
  if(current!=null){clipboard.setText(AnnotatedString(ArrivalRepository.invitationText(current)));copied=true}
  else {busy=true;error=null;scope.launch {try {invitation=ArrivalRepository.invite(route,hours)}catch(e:Exception){if(e is kotlinx.coroutines.CancellationException)throw e;error=e.message ?: "Unable to create invitation"}finally{busy=false}}}
 }){Text(if(invitation==null)"Create invitation" else "Copy invitation")}},dismissButton={TextButton(enabled=!busy,onClick=onDismiss){Text("Done")}})
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun ArrivalFollowScreen(route:ArrivalRoute,testing:Boolean=false,onTestConfirmed:(()->Unit)?=null,onBack:()->Unit) {
 BackHandler(onBack=onBack)
 var selected by remember(route.id){mutableStateOf(0)}
 var error by remember {mutableStateOf<String?>(null)}
 val point=route.waypoints.getOrNull(selected)
 Column(Modifier.fillMaxSize().background(DestinationPage)) {
  AppTopBar(route.title,onBack=onBack)
  if(route.waypoints.isNotEmpty()) {
   val pins=route.waypoints.mapIndexed {i,p->DiscoveryPin(i.toLong(),GeoPoint(p.latitude,p.longitude),(i+1).toString()+" · "+p.label)}
   DiscoveryMapCanvas(pins,selected.toLong(),{selected=it.toInt()},DestinationAccent,Modifier.fillMaxWidth().weight(.9f),GeoPoint(route.waypoints.first().latitude,route.waypoints.first().longitude),initialZoom=17,roadRoute=RoadRoute(route.waypoints.map{GeoPoint(it.latitude,it.longitude)},0.0,0.0))
  }
  Column(Modifier.fillMaxWidth().weight(1.1f).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
   if(testing)DestinationCard {
    Text("Test your route",style=MaterialTheme.typography.titleMedium,color=DestinationAccent,fontWeight=FontWeight.Bold)
    Text("Start at the first point and walk to the destination. Check every turn, point name and arrival instruction. For indoor AR, scan the fixed starting marker. Go back to edit anything unclear.",style=MaterialTheme.typography.bodyMedium,color=DestinationMuted)
    if(onTestConfirmed!=null)OutlinedButton(onClick=onTestConfirmed,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(13.dp)){Text("I walked and checked this route")}
   }
   if(point!=null)DestinationCard {
    Text("POINT "+(selected+1)+" OF "+route.waypoints.size,style=MaterialTheme.typography.labelSmall,color=DestinationMuted,fontWeight=FontWeight.Bold)
    Text(point.label,style=MaterialTheme.typography.titleLarge,color=DestinationAccent,fontWeight=FontWeight.Bold)
    Text("Follow the host's recorded points and local access signs.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {OutlinedButton(enabled=selected>0,onClick={selected--},modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(13.dp)){Text("Previous")};Button(enabled=selected<route.waypoints.lastIndex,onClick={selected++},modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(13.dp),colors=ButtonDefaults.buttonColors(containerColor=DestinationAccent)){Text("Next point")}}
   }
   if(route.instructions.isNotBlank())DestinationCard {Text("Helpful directions",style=MaterialTheme.typography.titleMedium,color=DestinationAccent,fontWeight=FontWeight.Bold);Text(route.instructions,color=DestinationMuted)}
   DestinationCard {
    Text("AR guidance",style=MaterialTheme.typography.titleMedium,color=DestinationAccent,fontWeight=FontWeight.Bold)
    if(route.indoor.isNotEmpty()) {
     Text("Start at the printed marker. This destination has "+route.indoor.size+" recorded indoor points.",style=MaterialTheme.typography.bodyMedium,color=DestinationMuted)
     Button(onClick={ArrivalRuntime.openAr(route.copy(waypoints=emptyList()),false){_,failure->error=failure}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=DestinationAccent)){Text("Start indoor AR")}
    } else Text("This destination has no indoor AR route yet. Use the map and written directions.",style=MaterialTheme.typography.bodyMedium,color=DestinationMuted)
    if(route.waypoints.isNotEmpty() && ArrivalRuntime.outdoorArConfigured)OutlinedButton(onClick={ArrivalRuntime.openAr(route.copy(indoor=emptyList()),false){_,failure->error=failure}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Outdoor AR directions")}
    else if(route.waypoints.isNotEmpty())Text("Outdoor AR is reserved for a later update. Map directions are available now.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
    Text("Stop to check the screen. If tracking is unavailable, follow the written directions.",style=MaterialTheme.typography.bodySmall,color=DestinationMuted)
   }
   error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
  }
 }
}
