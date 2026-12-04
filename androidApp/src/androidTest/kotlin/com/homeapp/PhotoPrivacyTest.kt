package com.homeapp

import android.graphics.Bitmap
import android.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PhotoPrivacyTest {
    @Test fun uploadReencodingRemovesGpsAndDeviceMetadata() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val file=File.createTempFile("photo-privacy-test-",".jpg",context.cacheDir)
        try {
            val bitmap=Bitmap.createBitmap(80,60,Bitmap.Config.RGB_565)
            file.outputStream().use{bitmap.compress(Bitmap.CompressFormat.JPEG,90,it)};bitmap.recycle()
            ExifInterface(file.absolutePath).apply{
                setAttribute(ExifInterface.TAG_GPS_LATITUDE,"1/1,2/1,3/1")
                setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF,"N")
                setAttribute(ExifInterface.TAG_MAKE,"Private device")
                setAttribute(ExifInterface.TAG_ORIENTATION,"6")
                saveAttributes()
            }
            val (clean,mime)=PhotoSanitizer.sanitize(file.readBytes())
            assertEquals("image/jpeg",mime)
            val metadata=ExifInterface(clean.inputStream())
            assertNull(metadata.getAttribute(ExifInterface.TAG_GPS_LATITUDE))
            assertNull(metadata.getAttribute(ExifInterface.TAG_MAKE))
            val decoded=android.graphics.BitmapFactory.decodeByteArray(clean,0,clean.size)
            assertEquals(60,decoded.width);assertEquals(80,decoded.height);decoded.recycle()
        } finally {file.delete()}
    }
}
