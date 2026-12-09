package com.homeapp.features.property
import androidx.compose.runtime.Composable
import androidx.compose.material3.*
@Composable
internal actual fun PropertyPreviewDialog(onDismiss: () -> Unit) {

 AlertDialog(onDismissRequest = onDismiss, title = { Text("3D demo") },
 text = { Text("The interactive demo is available in the Android and web apps. No model has been supplied for this listing.") },
 confirmButton = { TextButton(onClick = { onDismiss() }) { Text("Close") } },
 dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
