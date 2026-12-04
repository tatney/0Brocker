package com.homeapp.features.services.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.*
import com.homeapp.core.widgets.*
import com.homeapp.core.map.*
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.roundToInt

internal data class DiscoveryPin(val id:Long,val point:GeoPoint,val label:String,val icon:ImageVector?=null,val serviceCategory:com.homeapp.data.model.ServiceCategory?=null,val distanceLabel:String?=null,val providerName:String=label)
internal class DiscoveryViewport {
    var camera:MapCamera?=null
    var hasInteracted=false
    var fittedRoute:RoadRoute?=null
}

/** Shared real OSM viewport; all overlays use the same projected camera as its tiles. */
@Composable
internal fun DiscoveryMapCanvas(pins:List<DiscoveryPin>,selectedId:Long?,onSelect:(Long)->Unit,
    accent:Color,modifier:Modifier=Modifier,center:GeoPoint=GeoPoint(0.3476,32.5825),userPoint:GeoPoint?=null,initialZoom:Int=14,headerInsetDp:Int=0,roadRoute:RoadRoute?=null,viewport:DiscoveryViewport=remember{DiscoveryViewport()}) {
    val density=LocalDensity.current
    val uriHandler=LocalUriHandler.current
    val provider=MapProviders.selected
    var providersOpen by remember { mutableStateOf(false) }
    var expandedClusterIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    val expandedPins = pins.filter { it.id in expandedClusterIds }
    if (expandedPins.isNotEmpty()) AlertDialog(
        onDismissRequest = { expandedClusterIds = emptyList() },
        title = { Text("Providers at this location") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { expandedPins.forEach { pin ->
            TextButton(onClick = { expandedClusterIds = emptyList(); onSelect(pin.id) }) { Text(pin.providerName) }
        } } },
        confirmButton = { TextButton(onClick = { expandedClusterIds = emptyList() }) { Text("Close") } },
    )
    BoxWithConstraints(modifier.clipToBounds()) {
        val width=with(density){maxWidth.toPx()};val height=with(density){maxHeight.toPx()}
        var camera by remember { mutableStateOf(viewport.camera ?: MapCamera(center,initialZoom,width,height,with(density){headerInsetDp.dp.toPx()})) }
        var hasInteracted by remember { mutableStateOf(viewport.hasInteracted) }
        DisposableEffect(viewport) { onDispose { viewport.camera=camera;viewport.hasInteracted=hasInteracted } }
        LaunchedEffect(width,height) { camera=camera.copy(widthPx=width,heightPx=height) }
        LaunchedEffect(center) { if(!hasInteracted) camera=camera.copy(center=center) }
        LaunchedEffect(roadRoute) {
            if(roadRoute==null) viewport.fittedRoute=null
            else if(viewport.fittedRoute!=roadRoute) MapCamera.fitting(roadRoute.points,width,height,insetTopPx=with(density){headerInsetDp.dp.toPx()})?.let { fit -> camera=fit;hasInteracted=true;viewport.fittedRoute=roadRoute }
        }
        var tilesUnavailable by remember { mutableStateOf(false) }
        var tilesLoading by remember { mutableStateOf(true) }
        var slowLoading by remember { mutableStateOf(false) }
        var retryKey by remember { mutableStateOf(0) }
        LaunchedEffect(tilesLoading, retryKey) {
            slowLoading=false
            if(tilesLoading) { kotlinx.coroutines.delay(15_000); slowLoading=true }
        }
        TileLayer(camera,Modifier.fillMaxSize().pointerInput(Unit){
            var accumulatedZoom = 1f
            detectTransformGestures{centroid,pan,zoom,_->
            hasInteracted=true
            camera=camera.panned(pan)
            accumulatedZoom *= zoom
            if(accumulatedZoom > 1.4f || accumulatedZoom < 1f/1.4f) {
                val anchor = camera.unproject(centroid)
                val zoomed = camera.atZoom(camera.zoom + if(accumulatedZoom > 1f) 1 else -1)
                val shifted = zoomed.project(anchor)
                camera = zoomed.panned(centroid - shifted)
                accumulatedZoom = 1f
            }
        }},tileUrlTemplate=MapProviders.config.tileTemplate(provider), onAnyTileLoaded={tilesUnavailable=false;tilesLoading=false}, onAllTilesFailed={tilesUnavailable=true;tilesLoading=false},retryKey=retryKey,onTilesLoading={tilesLoading=true;tilesUnavailable=false})
        roadRoute?.let { route -> Canvas(Modifier.fillMaxSize()) {
            val path=Path()
            route.points.forEachIndexed { index, geo -> val p=camera.project(geo);if(index==0)path.moveTo(p.x,p.y)else path.lineTo(p.x,p.y) }
            drawPath(path,Color.White,style=Stroke(width=7.dp.toPx()))
            drawPath(path,accent,style=Stroke(width=4.dp.toPx()))
        } }
        Box(Modifier.align(Alignment.TopEnd).padding(top=(headerInsetDp+12).dp,end=12.dp)) {
            Surface(onClick={providersOpen=true},shape=RoundedCornerShape(18.dp),color=Color.White,shadowElevation=2.dp) { StitchText(provider.label+"  ⌄",10,StitchInk,modifier=Modifier.padding(horizontal=12.dp,vertical=8.dp)) }
            DropdownMenu(providersOpen,{providersOpen=false}) {
                BasemapProvider.entries.forEach { choice -> DropdownMenuItem(text={Text(if(choice==BasemapProvider.MAPBOX && MapProviders.config.mapboxToken.isBlank()) "Mapbox · token needed" else choice.label)},enabled=choice!=BasemapProvider.MAPBOX||MapProviders.config.mapboxToken.isNotBlank(),onClick={MapProviders.select(choice);providersOpen=false}) }
            }
        }
        if(tilesUnavailable || slowLoading) Surface(Modifier.align(Alignment.TopStart).padding(start=12.dp,top=(headerInsetDp+48).dp),shape=RoundedCornerShape(10.dp),color=Color.White) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                StitchText(if(tilesUnavailable) "Map tiles unavailable" else "Map is taking longer to load",10,StitchMuted,modifier=Modifier.padding(start=10.dp))
                TextButton(onClick={tilesUnavailable=false;tilesLoading=true;slowLoading=false;retryKey++}){StitchText("Retry map tiles",10,accent)}
            }
        }
        val clusters = remember(pins, camera, selectedId, density) {
            discoveryClusters(pins, camera::project, with(density) { 52.dp.toPx() }, selectedId)
        }
        clusters.filter { it.pins.size > 1 }.forEach { cluster ->
            val point = cluster.anchor
            val size = with(density) { 48.dp.toPx() }
            if (point.x in 0f..width && point.y in 0f..height) Surface(
                onClick = {
                    hasInteracted = true
                    val zoomed = camera.atZoom(camera.zoom + 2)
                    if (zoomed.zoom == camera.zoom) expandedClusterIds = cluster.pins.map { it.id }
                    else camera = zoomed.copy(center = camera.unproject(point))
                },
                shape = CircleShape, color = accent, shadowElevation = 4.dp,
                modifier = Modifier.offset { IntOffset((point.x-size/2).roundToInt(), (point.y-size).roundToInt()) }
                    .size(48.dp).semantics { contentDescription = "${cluster.pins.size} nearby providers. Tap to expand" },
            ) { Box(contentAlignment = Alignment.Center) { Text(cluster.pins.size.toString(), color = Color.White) } }
        }
        clusters.filter { it.pins.size == 1 }.map { it.pins.single() }.forEach {pin->
            val point=camera.project(pin.point)
            val isSelected=selectedId==pin.id
            val markerWidth=if(pin.serviceCategory!=null) {if(isSelected)104.dp else 48.dp} else if(isSelected)112.dp else 40.dp
            val markerPx=with(density){markerWidth.toPx()}
            if(point.x in -markerPx..width+markerPx && point.y in 0f..height) {
                if(pin.serviceCategory!=null) {
                    val markerHeight=if(isSelected)76.dp else if(pin.distanceLabel!=null)66.dp else 48.dp
                    Box(Modifier.offset{IntOffset((point.x-markerPx/2).roundToInt(),(point.y-with(density){markerHeight.toPx()}).roundToInt())}.size(markerWidth,markerHeight)) {
                        val markerLabel=if(isSelected) pin.label else pin.distanceLabel
                        if(markerLabel!=null) Surface(Modifier.align(Alignment.TopCenter),shape=RoundedCornerShape(18.dp),color=Color.White,shadowElevation=2.dp){StitchText(markerLabel,if(isSelected)10 else 9,StitchInk,androidx.compose.ui.text.font.FontWeight.Bold,Modifier.padding(horizontal=if(isSelected)8.dp else 4.dp,vertical=if(isSelected)5.dp else 3.dp),maxLines=1)}
                        ServiceObjectMarker(pin.serviceCategory,isSelected,"${pin.serviceCategory.label}: ${pin.label}",{onSelect(pin.id)},Modifier.align(Alignment.BottomCenter))
                    }
                } else {
                Column(Modifier.offset{IntOffset((point.x-markerPx/2).roundToInt(),(point.y-with(density){42.dp.toPx()}).roundToInt())}.width(markerWidth),horizontalAlignment=Alignment.CenterHorizontally) {
                    if(selectedId==pin.id)Surface(shape=RoundedCornerShape(18.dp),color=accent,shadowElevation=4.dp){StitchText(pin.label,10,Color.White,androidx.compose.ui.text.font.FontWeight.Bold,Modifier.padding(horizontal=8.dp,vertical=5.dp),maxLines=1)}
                    Surface(onClick={onSelect(pin.id)},shape=CircleShape,color=accent,shadowElevation=3.dp,modifier=Modifier.size(if(selectedId==pin.id)48.dp else 40.dp).semantics{contentDescription="Map result ${pin.id}: ${pin.label}"}) {
                        Box(contentAlignment=Alignment.Center){if(pin.icon!=null)Icon(pin.icon,null,Modifier.size(20.dp),tint=Color.White)else Box(Modifier.size(10.dp).background(Color.White,CircleShape))}
                    }
                    Canvas(Modifier.size(12.dp,7.dp)){drawPath(Path().apply{moveTo(0f,0f);lineTo(size.width,0f);lineTo(size.width/2,size.height);close()},accent)}
                }
                }
            }
        }
        userPoint?.let{point->val anchor=camera.project(point);Box(Modifier.offset{IntOffset(anchor.x.roundToInt()-10,anchor.y.roundToInt()-10)}.size(16.dp).background(Color(0xFF2563EB),CircleShape))}
        Column(Modifier.align(Alignment.CenterEnd).padding(end=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Surface(shape=CircleShape,color=Color.White,shadowElevation=3.dp){IconButton(onClick={hasInteracted=true;camera=camera.copy(center=userPoint?:center)}){Icon(IconFitToScreen,"Recenter map",tint=accent)}}
            Surface(shape=CircleShape,color=Color.White,shadowElevation=3.dp){IconButton(onClick={hasInteracted=true;camera=camera.atZoom(camera.zoom+1)}){Icon(IconPlus,"Zoom in",tint=StitchInk)}}
            Surface(shape=CircleShape,color=Color.White,shadowElevation=3.dp){IconButton(onClick={hasInteracted=true;camera=camera.atZoom(camera.zoom-1)}){Icon(IconMinus,"Zoom out",tint=StitchInk)}}
        }
        Surface(modifier=Modifier.align(Alignment.BottomStart).padding(start=8.dp,bottom=2.dp),color=Color.White.copy(alpha=.94f),shape=RoundedCornerShape(4.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                if(provider==BasemapProvider.MAPBOX) {
                    Icon(com.homeapp.core.icons.MapboxLogo,"Mapbox",Modifier.size(58.dp,18.dp).clickable{uriHandler.openUri("https://www.mapbox.com/")},tint=Color(0xFF334155))
                    StitchText("© Mapbox",9,StitchMuted,modifier=Modifier.clickable{uriHandler.openUri("https://www.mapbox.com/about/maps/")}.padding(3.dp))
                }
                StitchText("© OpenStreetMap contributors",9,StitchMuted,modifier=Modifier.clickable{uriHandler.openUri("https://www.openstreetmap.org/copyright")}.padding(3.dp))
                if(provider==BasemapProvider.MAPBOX) StitchText("Improve map",9,StitchMuted,modifier=Modifier.clickable{uriHandler.openUri("https://apps.mapbox.com/feedback/")}.padding(3.dp))
            }
        }
    }
}
