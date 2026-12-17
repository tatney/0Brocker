package com.homeapp.features.property

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeapp.core.widgets.*
import com.homeapp.core.theme.ServicesBrand
import com.homeapp.core.icons.*
import com.homeapp.data.model.Property
import com.homeapp.data.cloud.CloudRuntime
import homeapp.shared.generated.resources.Res
import homeapp.shared.generated.resources.stitch_property_sample
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun StitchPropertyVisual(modifier:Modifier=Modifier) {
    Box(modifier.background(Color(0xFFE4EEEF))) {
        if(CloudRuntime.preview) {
            Image(painterResource(Res.drawable.stitch_property_sample),"Sample property illustration",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            Surface(Modifier.align(Alignment.BottomEnd).padding(8.dp),color=Color.Black.copy(alpha=.65f),shape=RoundedCornerShape(6.dp)) {StitchText("Sample image",9,Color.White,modifier=Modifier.padding(horizontal=6.dp,vertical=3.dp))}
        }else StitchSkyline(Modifier.align(Alignment.Center).fillMaxWidth(.8f).fillMaxHeight(.7f),warm=true)
    }
}

@Composable
internal fun StitchPropertyCard(property:Property,onClick:()->Unit) {
    Surface(onClick=onClick,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),color=com.homeapp.core.theme.UiPalette.Surface,border=BorderStroke(.5.dp,Color(0xFFE2E8F0)),shadowElevation=1.dp) {
        Column {
            Box {
                StitchPropertyVisual(Modifier.fillMaxWidth().height(174.dp))
                StitchPill(if(property.isRent())"FOR RENT" else "FOR SALE",ServicesBrand.Primary,Color.White,Modifier.padding(10.dp))
                Surface(Modifier.align(Alignment.BottomStart).padding(10.dp),shape=RoundedCornerShape(8.dp),color=Color(0xDD1E293B)) {
                    Row(Modifier.padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                        StitchText(property.formatPrice(),18,Color.White,FontWeight.ExtraBold);StitchText(" / ${property.priceUnitLabel()}",9,Color.White.copy(alpha=.85f))
                    }
                }
            }
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                StitchText(property.title,15,weight=FontWeight.ExtraBold,maxLines=2)
                Row(verticalAlignment=Alignment.CenterVertically){Icon(IconLocationPin,null,Modifier.size(14.dp),tint=ServicesBrand.Ink);Spacer(Modifier.width(4.dp));StitchText("${property.location}, ${property.city}",11,StitchMuted,maxLines=1)}
                Surface(shape=RoundedCornerShape(8.dp),color=ServicesBrand.Soft) {
                    Row(Modifier.fillMaxWidth().padding(10.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                        StitchText(property.bedrooms.ifBlank{"Details with owner"},11,StitchMuted)
                        StitchText(property.category.lowercase().replaceFirstChar{it.uppercase()},11,StitchMuted)
                        StitchText("0 brokerage",11,ServicesBrand.Ink,FontWeight.Bold)
                    }
                }
                TextButton(onClick=onClick,modifier=Modifier.fillMaxWidth().height(34.dp),contentPadding=PaddingValues(4.dp)){StitchText("View property  →",12,ServicesBrand.Ink,FontWeight.Bold)}
            }
        }
    }
}
