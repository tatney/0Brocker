package com.homeapp.features.profile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SavedPlacesEditor(places:List<SavedPlace>,onChange:(List<SavedPlace>)->Unit) {
 var editing by remember{mutableStateOf<String?>(null)}
 var label by remember{mutableStateOf("Home")};var address by remember{mutableStateOf("")}
 var lat by remember{mutableStateOf("")};var lng by remember{mutableStateOf("")};var error by remember{mutableStateOf<String?>(null)}
 Text("Saved locations",style=MaterialTheme.typography.titleMedium)
 Text("Save Home, Work or another service address. Choose it when requesting a service, wherever you are.",style=MaterialTheme.typography.bodySmall)
 places.forEach{place->OutlinedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
  Text(place.label,style=MaterialTheme.typography.titleSmall);Text(place.address)
  TextButton(onClick={editing=place.id;label=place.label;address=place.address;lat=place.latitude.toString();lng=place.longitude.toString();error=null}){Text("Edit "+place.label)}
  TextButton(onClick={onChange(places.filterNot{it.id==place.id})}){Text("Remove "+place.label)}
 }}}
 if(editing==null)OutlinedButton(enabled=places.size<10,onClick={editing="new";label="Home";address="";lat="";lng="";error=null}){Text("Add saved location")}
 else {
  OutlinedTextField(label,{label=it.take(40)},label={Text("Location name, e.g. Home or Work")},modifier=Modifier.fillMaxWidth())
  OutlinedTextField(address,{address=it.take(200)},label={Text("Full address and directions")},modifier=Modifier.fillMaxWidth(),minLines=2)
  Text("Set coordinates for this address. Use device coordinates only when you are at that place.",style=MaterialTheme.typography.bodySmall)
  OutlinedTextField(lat,{lat=it.take(24)},label={Text("Latitude")},modifier=Modifier.fillMaxWidth())
  OutlinedTextField(lng,{lng=it.take(24)},label={Text("Longitude")},modifier=Modifier.fillMaxWidth())
  val locationNotice by com.homeapp.features.services.map.UserLocation.status.collectAsState()
  Text(locationNotice,style=MaterialTheme.typography.bodySmall)
  OutlinedButton(onClick={val p=com.homeapp.features.services.map.UserLocation.precisePoint();if(p==null){com.homeapp.features.services.map.UserLocation.requestPrecise();error="Allow precise location, then tap again at this address when accuracy is within 25 m."}else{lat=p.lat.toString();lng=p.lng.toString();error=null}}){Text("Use device coordinates for this place")}
  error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
  Button(onClick={val a=lat.toDoubleOrNull();val o=lng.toDoubleOrNull();if(label.isBlank()||address.trim().length<5||a==null||o==null||!a.isFinite()||!o.isFinite()||a !in -90.0..90.0||o !in -180.0..180.0){error="Enter a location name, full address and valid coordinates"}else{val id=if(editing=="new")kotlin.uuid.Uuid.random().toString() else editing!!;onChange(places.filterNot{it.id==id}+SavedPlace(id,label.trim(),address.trim(),a,o));editing=null}}){Text("Keep location in profile")}
  TextButton(onClick={editing=null}){Text("Cancel location")}
 }
}
