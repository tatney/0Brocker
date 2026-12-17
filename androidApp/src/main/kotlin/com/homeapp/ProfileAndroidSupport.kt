package com.homeapp

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.homeapp.data.cloud.ServicePhoto
import com.homeapp.features.profile.ProfilePlatform
import kotlinx.coroutines.*
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64

class ProfileAndroidSupport(private val activity: ComponentActivity) {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
    private var callback: ((ServicePhoto?,String?)->Unit)?=null
    private val picker=activity.registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val done=callback;callback=null
        if(uri==null) done?.invoke(null,null) else scope.launch {
            val result=withContext(Dispatchers.IO) {runCatching {
                require(activity.contentResolver.getType(uri) in listOf("image/jpeg","image/png","image/webp")) {"Choose a JPEG, PNG or WebP image"}
                val bytes=activity.contentResolver.openInputStream(uri)?.use { input ->
                    val output=java.io.ByteArrayOutputStream();val chunk=ByteArray(8192)
                    while(true){val count=input.read(chunk);if(count<0)break;require(output.size()+count<=5*1024*1024){"Choose a photo up to 5 MB"};output.write(chunk,0,count)}
                    output.toByteArray()
                } ?: error("Cannot read this photo")
                val (clean,mime)=PhotoSanitizer.sanitize(bytes)
                ServicePhoto("Profile photo",mime,clean)
            }}
            done?.invoke(result.getOrNull(),result.exceptionOrNull()?.message)
        }
    }
    private fun accountDir(id: Long)=File(activity.filesDir,"profiles/$id")
    fun configure() {
        com.homeapp.features.auth.RegistrationLocation.areaName={lat,lng->withContext(Dispatchers.IO){
            if(!android.location.Geocoder.isPresent()) null else {
                @Suppress("DEPRECATION")
                val address=android.location.Geocoder(activity,java.util.Locale.getDefault()).getFromLocation(lat,lng,1)?.firstOrNull()
                listOfNotNull(address?.locality,address?.subAdminArea,address?.adminArea).firstOrNull{it.isNotBlank()}
            }
        }}

        ProfilePlatform.pickPhoto={done->if(callback!=null)done(null,"Finish the current photo selection first") else {callback=done;picker.launch("image/*")}}
        ProfilePlatform.savePhoto={id,photo->withContext(Dispatchers.IO){
            val dir=accountDir(id).apply{mkdirs()}
            val file=File(dir,java.util.UUID.randomUUID().toString()+if(photo.mime=="image/png")".png" else ".jpg")
            file.writeBytes(photo.bytes);file.absolutePath
        }}
        ProfilePlatform.removePhoto={path->withContext(Dispatchers.IO){
            val file=File(path).canonicalFile;val root=File(activity.filesDir,"profiles").canonicalFile
            require(file.path.startsWith(root.path+File.separator)){"Invalid profile photo"};file.delete();Unit
        }}
        ProfilePlatform.saveNin={id,nin->withContext(Dispatchers.IO){
            val keyStore=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
            val alias=activity.packageName+".profile-identity"
            val key=(keyStore.getKey(alias,null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());generateKey()
            }
            val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key)
            cipher.updateAAD((activity.packageName+":"+id).toByteArray())
            val encrypted=cipher.doFinal(nin.toByteArray())
            val prefs=activity.getSharedPreferences("profile-identities",0)
            check(prefs.edit().putString(id.toString(),Base64.encodeToString(cipher.iv+encrypted,Base64.NO_WRAP)).commit()) {"Could not save identity securely"}
        }}
        ProfilePlatform.removePrivateFiles={paths->withContext(Dispatchers.IO){
            val root=File(activity.filesDir,"request-photos").canonicalFile
            val files=paths.map{File(it).canonicalFile}
            require(files.all{it.path.startsWith(root.path+File.separator)}){"Invalid private photo path"}
            files.forEach{if(it.exists())check(it.delete()){"Could not remove a private booking photo"}}
        }}
        ProfilePlatform.clearAccount={id->withContext(Dispatchers.IO){
            val dir=accountDir(id).canonicalFile
            require(dir.path.startsWith(File(activity.filesDir,"profiles").canonicalPath+File.separator))
            if(dir.exists())check(dir.deleteRecursively()){"Could not remove profile photo files"}
            check(activity.getSharedPreferences("profile-identities",0).edit().remove(id.toString()).commit()){"Could not remove identity data"}
        }}
        ProfilePlatform.openAccessibility={activity.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))}
    }
    fun close(){callback?.invoke(null,"Photo selection cancelled");callback=null;scope.cancel()}
}
