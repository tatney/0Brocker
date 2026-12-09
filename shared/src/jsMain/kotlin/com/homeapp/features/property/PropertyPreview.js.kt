package com.homeapp.features.property
import androidx.compose.runtime.Composable
import androidx.compose.material3.*
@Composable
internal actual fun PropertyPreviewDialog(onDismiss: () -> Unit) {
val uri = androidx.compose.ui.platform.LocalUriHandler.current
 AlertDialog(onDismissRequest = onDismiss, title = { Text("3D demo") },
 text = { Text("Open an illustrative sample in your browser. This is not a model of this listing.") },
 confirmButton = { TextButton(onClick = { uri.openUri("property-preview.html"); onDismiss() }) { Text("Open preview") } },
 dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
