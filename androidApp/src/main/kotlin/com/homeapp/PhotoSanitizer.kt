package com.homeapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

/** Re-encode selected image pixels: filenames, EXIF GPS, comments and device metadata never upload. */
object PhotoSanitizer {
    fun sanitize(bytes: ByteArray): Pair<ByteArray,String> {
        require(bytes.size in 1..5*1024*1024){"Choose an image up to 5 MB"}
        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
        require(bounds.outWidth in 1..30000 && bounds.outHeight in 1..30000){"Unsupported image dimensions"}
        var sample=1
        while(bounds.outWidth/sample>2048 || bounds.outHeight/sample>2048)sample*=2
        var bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample})?:error("Cannot decode image")
        val orientation=runCatching{android.media.ExifInterface(bytes.inputStream()).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1)}.getOrDefault(1)
        val matrix=android.graphics.Matrix().apply{when(orientation){
            2->setScale(-1f,1f);3->setRotate(180f);4->setScale(1f,-1f)
            5->{setRotate(90f);postScale(-1f,1f)};6->setRotate(90f)
            7->{setRotate(270f);postScale(-1f,1f)};8->setRotate(270f)
        }}
        if(!matrix.isIdentity){val corrected=Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true);if(corrected!==bitmap)bitmap.recycle();bitmap=corrected}
        try {
            val png=bitmap.hasAlpha()
            val out=ByteArrayOutputStream()
            check(bitmap.compress(if(png)Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,90,out)){"Cannot prepare image"}
            require(out.size()<=5*1024*1024){"Choose a smaller image"}
            return out.toByteArray() to if(png)"image/png" else "image/jpeg"
        } finally {bitmap.recycle()}
    }
}
