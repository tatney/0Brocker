package com.homeapp.features.services.map

import androidx.compose.ui.graphics.vector.ImageVector
import com.homeapp.core.icons.IconDroplet
import com.homeapp.core.icons.scoutIcon
import com.homeapp.data.model.ServiceCategory
import androidx.compose.runtime.Composable
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import com.homeapp.data.cloud.CloudRuntime
import coil3.compose.SubcomposeAsyncImage

internal fun serviceIconAssetUrl(base:String,assetId:String?):String? {
    if(!base.startsWith("https://")||assetId==null||!Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}").matches(assetId))return null
    return base.trimEnd('/')+"/storage/v1/object/public/service-icons/$assetId.png"
}

@Composable
internal fun ServiceCatalogueIcon(service:SearchService) {
    val url=if(CloudRuntime.preview)null else serviceIconAssetUrl(CloudRuntime.url,service.iconAssetId)
    if(url==null)Icon(service.icon,null,Modifier.size(20.dp))
    else SubcomposeAsyncImage(model=url,contentDescription=null,modifier=Modifier.size(20.dp),contentScale=ContentScale.Fit,
        loading={Icon(service.icon,null)},error={Icon(service.icon,null)})
}

internal fun serviceIconKey(iconKey: String?, category: ServiceCategory): String {
    val supported=setOf("brush-alt","wrench","water","bolt","paint-tool","setting","truck","drill","snowflake",
        "bug","trees","bed-double","user","car-wash","plug","restaurant","constructor")
    if(iconKey in supported) return iconKey!!
    return when(category) {
        ServiceCategory.CLEANING -> "brush-alt"
        ServiceCategory.ELECTRICAL -> "bolt"
        ServiceCategory.PAINTING -> "paint-tool"
        ServiceCategory.REPAIRS -> "setting"
        ServiceCategory.MOVING -> "truck"
        ServiceCategory.CARPENTRY -> "drill"
        ServiceCategory.AC_REPAIR -> "snowflake"
        ServiceCategory.PEST_CONTROL -> "bug"
        ServiceCategory.GARDENING -> "trees"
        ServiceCategory.INTERIOR_DESIGN -> "bed-double"
        ServiceCategory.BEAUTY -> "user"
        ServiceCategory.AUTOMOTIVE -> "car-wash"
        ServiceCategory.APPLIANCE -> "plug"
        ServiceCategory.CHEF -> "restaurant"
        ServiceCategory.WELDING -> "constructor"
        else -> "wrench"
    }
}

internal val SearchService.icon: ImageVector
    get() = serviceIconKey(iconKey,category).let { if(it=="water") IconDroplet else scoutIcon(it) }
