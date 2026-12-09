package com.homeapp.features.property

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.homeapp.data.AppContainer
import com.homeapp.data.model.Property
import kotlinx.coroutines.launch

@Composable
internal fun VirtualTourField(value: String, onChange: (String) -> Unit, enabled: Boolean = true) {
    val uri = LocalUriHandler.current
    var openError by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Photos & Virtual Tour", style = MaterialTheme.typography.titleMedium)
        Text("Add virtual tour (optional)", style = MaterialTheme.typography.bodyMedium)
        Text("Create and publish a tour of your actual property with Matterport, Kuula or CloudPano, then paste its public share link here. Viewers will open it in their browser. You can also upload room panoramas or a GLB model above.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = value, onValueChange = { openError = null; onChange(it) }, enabled = enabled,
            label = { Text("Virtual tour share link") }, placeholder = { Text("https://kuula.co/share/...") },
            isError = virtualTourError(value) != null, modifier = Modifier.fillMaxWidth(), singleLine = true)
        virtualTourError(value)?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Row {
            TextButton(enabled = enabled && validVirtualTourUrl(value.trim()), onClick = {
                try { uri.openUri(value.trim()) } catch (_: Exception) { openError = "Unable to open the tour. Check that a browser is installed." }
            }) { Text("Preview tour") }
            if (value.isNotEmpty()) TextButton(enabled = enabled, onClick = { onChange("") }) { Text("Remove tour") }
        }
        openError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
internal fun EditPropertyTour(property: Property, onDismiss: () -> Unit) {
    var url by remember(property.id) { mutableStateOf(property.virtualTourUrl.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var media by remember(property.id) { mutableStateOf(decodeTourMedia(property.tourMedia)) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(onDismissRequest = { if (!busy && !uploading) onDismiss() }, title = { Text("Manage virtual tour") },
        text = { Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(property.title)
            TourMediaField(media,{media=it},!busy,{uploading=it})
            VirtualTourField(url, { url = it; error = null }, !busy)
            Text("Save applies your uploads and link to this listing. Remove uploaded files and clear the link to remove its tour.", style = MaterialTheme.typography.bodySmall)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton(enabled = !busy && !uploading && virtualTourError(url) == null && runCatching { validateTourMediaList(media) }.isSuccess, onClick = {
            busy = true
            scope.launch {
                try { AppContainer.propertyRepository.savePropertyTour(property.id,url.trim().ifEmpty { null },encodeTourMedia(media)); onDismiss() }
                catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (e: Exception) { error = e.message ?: "Unable to save tour. Please retry." }
                finally { busy = false }
            }
        }) { Text(if (busy) "Saving..." else "Save tour") } },
        dismissButton = { TextButton(enabled = !busy && !uploading, onClick = onDismiss) { Text("Cancel") } })
}
