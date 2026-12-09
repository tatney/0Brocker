package com.homeapp.features.property
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable
internal fun PropertyPreviewCard(tourUrl: String? = null, uploadedMedia: String = "[]") {
 val media=remember(uploadedMedia) { decodeTourMedia(uploadedMedia) }
 var showUploads by remember { mutableStateOf(false) }
 var open by remember { mutableStateOf(false) }
 Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
 Text(if (media.isNotEmpty()) "Tour this property" else if (tourUrl != null && validVirtualTourUrl(tourUrl)) "Virtual tour" else "Explore in 3D", style = MaterialTheme.typography.titleMedium)
 Text(if (media.isNotEmpty()) "Explore the owner-uploaded rooms or model of this property." else if (tourUrl != null && validVirtualTourUrl(tourUrl)) "Explore this property in the owner-provided hosted tour." else "Try an illustrative sample home. This is not a model of this listing.", style = MaterialTheme.typography.bodySmall)
 val uri = androidx.compose.ui.platform.LocalUriHandler.current
 var error by remember { mutableStateOf<String?>(null) }
 if(media.isNotEmpty()) OutlinedButton(onClick={showUploads=true}) { Text("View uploaded property tour") }
 if(media.isEmpty() || tourUrl!=null) OutlinedButton(onClick = {
     if (tourUrl != null && validVirtualTourUrl(tourUrl)) {
         try { uri.openUri(tourUrl) } catch (_: Exception) { error = "Unable to open the tour. Check that a browser is installed." }
     } else open = true
 }) { Text(if (tourUrl != null && validVirtualTourUrl(tourUrl)) "Tour this property" else "Open 3D demo") }
 error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
 }
 if(showUploads) UploadedTourLaunch(media) {showUploads=false}
 if (open) PropertyPreviewDialog { open = false }
}
@Composable
internal expect fun PropertyPreviewDialog(onDismiss: () -> Unit)
