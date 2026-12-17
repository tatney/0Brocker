package com.homeapp.features.property
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
internal fun TourMediaField(media: List<TourMedia>, onChange: (List<TourMedia>) -> Unit, enabled: Boolean = true, onBusyChange: (Boolean) -> Unit = {}) {
    val scope=rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { onBusyChange(false) } }
    fun choose(kind: String) {
        picking=true;onBusyChange(true);error=null
        pickTourFile(kind) { file, failure ->
            picking=false
            if(file==null) { onBusyChange(false);error=failure } else {
                busy=true
                scope.launch {
                    try {
                        val uploaded=uploadTourFile(kind,file)
                        val next=media+uploaded.copy(label=if(kind=="model") "Property model" else if(media.isEmpty()) "Living room" else "Room "+(media.size+1))
                        validateTourMediaList(next);onChange(next)
                    } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (e: Exception) { error=e.message ?: "Upload failed. Please retry." }
                    finally { busy=false;onBusyChange(false) }
                }
            }
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("Upload your property tour",style=MaterialTheme.typography.titleMedium)
        Text("Add up to 8 labelled 360° room photos (2:1 JPEG/PNG, 10 MB each), or one self-contained GLB model (30 MB). Use media of this actual property. Uploads stay private until the listing is published and the tour is saved.",style=MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled=enabled && !busy && !picking && media.size<8 && media.none { it.kind=="model" },onClick={choose("panorama")},modifier=Modifier.weight(1f)) { Text("Add 360° room") }
            OutlinedButton(enabled=enabled && !busy && !picking && media.isEmpty(),onClick={choose("model")},modifier=Modifier.weight(1f)) { Text("Upload GLB") }
        }
        if(busy || picking) { LinearProgressIndicator(Modifier.fillMaxWidth());Text(if(picking)"Choose a file..." else "Validating and uploading...",style=MaterialTheme.typography.bodySmall) }
        media.forEachIndexed { index, item ->
            OutlinedTextField(item.label,{label->onChange(media.mapIndexed { i,m->if(i==index)m.copy(label=label.take(60)) else m })},label={Text(if(item.kind=="model")"Model name" else "Room name")},enabled=enabled && !busy && !picking,modifier=Modifier.fillMaxWidth(),singleLine=true,isError=item.label.isBlank())
            Row {
                TextButton(enabled=enabled && !busy && !picking,onClick={onChange(media.filterIndexed {i,_->i!=index})}) { Text("Remove "+item.label.ifBlank {"file"}) }
                if(index>0)TextButton(enabled=enabled && !busy && !picking,onClick={val moved=media.toMutableList();moved[index]=media[index-1];moved[index-1]=item;onChange(moved)}) { Text("Move up") }
            }
        }
        if(media.isNotEmpty()) TextButton(enabled=!busy && !picking && runCatching {validateTourMediaList(media)}.isSuccess,onClick={preview=true}) { Text("Preview uploaded tour") }
        error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
    }
    if(preview) UploadedTourLaunch(media) { preview=false }
}

@Composable
internal fun UploadedTourLaunch(media: List<TourMedia>, onDismiss: () -> Unit) {
    var document by remember(media) { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(media,retry) {
        try { document=resolveTourMedia(media) }
        catch(cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch(e: Exception) { error="Unable to load tour media. Check your connection and retry." }
    }
    if(document!=null) UploadedTourDialog(document!!,onDismiss) else AlertDialog(onDismissRequest=onDismiss,title={Text("Property tour")},text={Text(error ?: "Preparing your tour...")},confirmButton={TextButton(onClick={if(error!=null){error=null;retry++}else onDismiss()}){Text(if(error!=null)"Retry" else "Cancel")}},dismissButton={TextButton(onClick=onDismiss){Text("Back to property")}})
}
@Composable
internal expect fun UploadedTourDialog(manifest: String, onDismiss: () -> Unit)
