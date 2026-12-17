package com.homeapp.features.property
import android.webkit.WebView
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
@Composable
internal actual fun UploadedTourDialog(manifest: String, onDismiss: () -> Unit) {
 val html=remember(manifest) { uploadedTourHtml.replaceFirst("__TOUR_MANIFEST__",manifest.replace("<","\u003c")) }
 Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
 Surface(Modifier.fillMaxSize()) { Column(Modifier.statusBarsPadding().navigationBarsPadding()) {
 TextButton(onClick=onDismiss) { Text("Back to property") }
 AndroidView(modifier=Modifier.weight(1f).fillMaxWidth(),factory={context->WebView(context).apply {
 settings.javaScriptEnabled=true;settings.allowFileAccess=false;settings.allowContentAccess=false
 settings.mixedContentMode=android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
 loadDataWithBaseURL("https://preview.homeapp.invalid/",html,"text/html","UTF-8",null)
 }},onRelease={it.stopLoading();it.loadUrl("about:blank");it.destroy()})
 } }
 }
}
