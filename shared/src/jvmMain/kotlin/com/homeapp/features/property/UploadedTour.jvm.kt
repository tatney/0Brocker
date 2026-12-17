package com.homeapp.features.property
import androidx.compose.runtime.Composable
import androidx.compose.material3.*
@Composable
internal actual fun UploadedTourDialog(manifest: String, onDismiss: () -> Unit) {
 AlertDialog(onDismissRequest=onDismiss,title={Text("Property tour")},text={Text("Uploaded tours are viewable in Android and web. Hosted tour links remain available on this platform.")},confirmButton={TextButton(onClick=onDismiss){Text("Back to property")}})
}
