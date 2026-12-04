package com.homeapp.core.map

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.IconLocationPin
import com.homeapp.core.widgets.StitchText
import com.homeapp.core.widgets.StitchMuted
import com.homeapp.features.services.map.GeoPoint
import com.homeapp.features.services.map.DiscoveryMapCanvas

/** Address labels alone are never converted to invented coordinates. */
data class MapPoint(val label: String, val latitude: Double?=null,val longitude: Double?=null)
data class MapUi(val points: List<MapPoint> = emptyList(),val centerLabel: String = "")
interface MapContract { @Composable fun Draw(ui: MapUi,modifier: Modifier) }

/** Uses configured basemaps when coordinates exist; otherwise shows an honest address panel. */
object StaticMapPlaceholder : MapContract {
    @Composable override fun Draw(ui: MapUi,modifier: Modifier) {
        val location=ui.points.firstOrNull { p -> p.latitude?.isFinite()==true && p.longitude?.isFinite()==true && p.latitude in -90.0..90.0 && p.longitude in -180.0..180.0 }
        if(location!=null) DiscoveryMapCanvas(emptyList(),null,{},MaterialTheme.colorScheme.primary,modifier,center=GeoPoint(location.latitude!!,location.longitude!!))
        else Column(modifier.padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            Icon(IconLocationPin,null,Modifier.size(28.dp),tint=MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            StitchText(ui.centerLabel,13,weight=androidx.compose.ui.text.font.FontWeight.SemiBold)
            StitchText("Exact map location has not been supplied",11,StitchMuted,modifier=Modifier.padding(top=6.dp))
        }
    }
}