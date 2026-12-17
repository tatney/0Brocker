package com.homeapp.core.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.homeapp.core.theme.HiveBrand
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

/** Compact honeycomb mark used throughout the Hive interface. */
@Composable
fun HiveMark(modifier: Modifier = Modifier) {
 Canvas(modifier) {
  val w=size.minDimension
  drawCircle(com.homeapp.core.theme.ServicesBrand.Primary,w/2,Offset(size.width/2,size.height/2))
  for ((x,y) in listOf(.37f to .39f,.63f to .39f,.5f to .615f)) {
   val hex=Path()
   repeat(6) { i ->
    val angle=(i*60-30)*kotlin.math.PI/180
    val px=(size.width-w)/2+w*x+w*.15f*cos(angle).toFloat();val py=(size.height-w)/2+w*(y-.0025f)+w*.15f*sin(angle).toFloat()
    if(i==0)hex.moveTo(px,py)else hex.lineTo(px,py)
   }
   hex.close();drawPath(hex,Color.White,style=Stroke(w*.045f))
  }
 }
}
