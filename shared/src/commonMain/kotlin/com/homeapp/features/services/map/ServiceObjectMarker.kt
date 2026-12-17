package com.homeapp.features.services.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.homeapp.data.model.ServiceCategory
import coil3.compose.AsyncImage
import homeapp.shared.generated.resources.Res

/** The service object itself is the marker: no coloured disc or teardrop shell. */
@Composable
internal fun ServiceObjectMarker(category: ServiceCategory, selected: Boolean, description: String,
    onClick: () -> Unit, modifier: Modifier = Modifier) {
    val objectSize=if(selected) 34.dp else 28.dp
    // The visible object stays compact; its transparent 48dp target remains easy to tap.
    Box(modifier.size(48.dp).clickable(onClick=onClick).semantics {contentDescription=description},contentAlignment=Alignment.BottomCenter) {
        Canvas(Modifier.align(Alignment.BottomCenter).padding(bottom=1.dp).size(if(selected) 27.dp else 22.dp,5.dp)) {
            drawOval(Brush.radialGradient(listOf(Color(0x40334155),Color.Transparent),radius=size.width/2f))
        }
        val asset=if(category==ServiceCategory.ALL) "repairs" else category.name.lowercase()
        // Coil decodes bundled high-resolution originals at the displayed size.
        AsyncImage(model=Res.getUri("files/service-map-objects/$asset.png"),contentDescription=null,
            contentScale=ContentScale.Fit,modifier=Modifier.size(objectSize).offset(y=(-4).dp))
    }
}
