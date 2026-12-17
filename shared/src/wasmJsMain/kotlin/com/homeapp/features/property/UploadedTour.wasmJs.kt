@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
package com.homeapp.features.property
import androidx.compose.runtime.*
import androidx.compose.material3.*
@JsFun("""(value,fail)=>{try{const request=indexedDB.open('homeapp-property-tour',1);request.onupgradeneeded=()=>request.result.createObjectStore('payload');request.onerror=()=>fail('Browser storage is unavailable');request.onsuccess=()=>{const db=request.result;const tx=db.transaction('payload','readwrite');tx.objectStore('payload').put(value,'manifest');tx.onerror=()=>{db.close();fail('Browser storage is full or disabled');};tx.oncomplete=()=>{db.close();location.assign('property-tour.html');};};}catch(e){fail('Browser storage is unavailable');}}""")
private external fun openUploadedTour(value: String, fail: (String)->Unit)
@Composable
internal actual fun UploadedTourDialog(manifest: String,onDismiss:()->Unit) {
 var error by remember {mutableStateOf(false)}
 LaunchedEffect(manifest) {try {openUploadedTour(manifest) { error=true }}catch(_:Exception){error=true}}
 if(error) AlertDialog(onDismissRequest=onDismiss,title={Text("Unable to open tour")},text={Text("Browser storage may be full or disabled. Try a smaller file or allow site storage.")},confirmButton={TextButton(onClick=onDismiss){Text("Back to property")}})
}
