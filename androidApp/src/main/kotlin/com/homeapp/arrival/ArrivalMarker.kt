package com.homeapp.arrival

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.security.MessageDigest
import java.util.Random

/** Deterministic, feature-rich starting image. Print the complete square 20 cm wide. */
object ArrivalMarker {
 fun bitmap(id:String):Bitmap {
  val seed=MessageDigest.getInstance("SHA-256").digest(("hive-arrival-v1:"+id).toByteArray()).take(8).fold(0L){n,b->(n shl 8) or (b.toLong() and 255)}
  val random=Random(seed);val image=Bitmap.createBitmap(1024,1024,Bitmap.Config.ARGB_8888);val canvas=Canvas(image);canvas.drawColor(Color.WHITE)
  val ink=Paint().apply {color=Color.BLACK;isAntiAlias=false}
  canvas.drawRect(32f,32f,992f,48f,ink);canvas.drawRect(32f,976f,992f,992f,ink);canvas.drawRect(32f,32f,48f,992f,ink);canvas.drawRect(976f,32f,992f,992f,ink)
  for(y in 0 until 24)for(x in 0 until 24) {
   val left=80+x*36f;val top=80+y*36f
   if(random.nextBoolean())canvas.drawRect(left,top,left+28,top+28,ink)
   else if(random.nextBoolean())canvas.drawCircle(left+14,top+14,5f+random.nextInt(8),ink)
  }
  return image
 }
}
