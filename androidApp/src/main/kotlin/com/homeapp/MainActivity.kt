package com.homeapp

import android.os.Bundle
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import com.homeapp.data.database.AndroidDriverFactory
import com.homeapp.data.database.DatabaseProvider

class MainActivity : ComponentActivity() {
    private val profileSupport = ProfileAndroidSupport(this)
    private val arrivalHost = com.homeapp.arrival.ArrivalAndroidHost(this)
    override fun onNewIntent(intent: android.content.Intent) {super.onNewIntent(intent);setIntent(intent);arrivalHost.acceptIntent(intent)}
    private var pendingExport: Pair<String,(String?)->Unit>? = null
    private val exportPicker=registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) {uri->
        val pending=pendingExport;pendingExport=null
        if(pending!=null) {
            if(uri==null) pending.second("Export cancelled; no file was saved.")
            else photoScope.launch {
                val failure=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){runCatching{
                    contentResolver.openOutputStream(uri)?.use{it.write(pending.first.toByteArray(Charsets.UTF_8))}?:error("Cannot write the selected file")
                }.exceptionOrNull()}
                pending.second(if(failure==null)null else "Could not save the selected file.")
            }
        }
    }
    private suspend fun explainAccess(title:String, explanation:String, positive:String):Boolean = kotlinx.coroutines.suspendCancellableCoroutine { continuation->
        val dialog=android.app.AlertDialog.Builder(this).setTitle(title).setMessage(explanation)
            .setPositiveButton(positive){_,_->if(continuation.isActive)continuation.resumeWith(Result.success(true))}
            .setNegativeButton("Not now"){_,_->if(continuation.isActive)continuation.resumeWith(Result.success(false))}
            .setOnCancelListener{if(continuation.isActive)continuation.resumeWith(Result.success(false))}.create()
        continuation.invokeOnCancellation{runOnUiThread{dialog.dismiss()}}
        dialog.show()
    }
    private fun openPermissionSettings() {startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:$packageName")))}
    private var callRingtone: android.media.Ringtone? = null
    override fun onStart() { super.onStart();com.homeapp.features.chat.VoiceCalls.foreground.value=true }
    private var microphoneResult: kotlinx.coroutines.CancellableContinuation<Boolean>? = null
    private val microphonePermission = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        microphoneResult?.let { if(it.isActive) it.resumeWith(Result.success(granted)) };microphoneResult=null
    }
    private val photoScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
    private var tourCallback: ((com.homeapp.features.property.TourFile?, String?) -> Unit)? = null
    private var tourKind = "panorama"
    private val tourPicker = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        val done=tourCallback;tourCallback=null
        if(uri==null) done?.invoke(null,null) else photoScope.launch {
            val result=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
                val limit=if(tourKind=="model")30*1024*1024 else 10*1024*1024
                val bytes=contentResolver.openInputStream(uri)?.use { input ->
                    val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                    while(true) { val n=input.read(buffer);if(n<0)break;require(out.size()+n<=limit) {"File exceeds the upload size limit"};out.write(buffer,0,n) };out.toByteArray()
                } ?: error("Cannot read file")
                com.homeapp.features.property.validateTourFile(tourKind,bytes)
                com.homeapp.features.property.TourFile("Selected tour file",bytes)
            } }
            done?.invoke(result.getOrNull(),result.exceptionOrNull()?.message)
        }
    }
    private var photoCallback: ((List<com.homeapp.data.cloud.ServicePhoto>, String?) -> Unit)? = null
    private val photoPicker = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents()) { uris ->
        val callback = photoCallback; photoCallback = null
        photoScope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    require(uris.size <= 5) { "Choose at most five photos" }
                    uris.map { uri ->
                        val mime=contentResolver.getType(uri) ?: ""
                        require(mime in listOf("image/jpeg","image/png","image/webp")) { "Choose JPEG, PNG or WebP photos" }
                        val bytes=contentResolver.openInputStream(uri)?.use { input ->
                            val buffer=java.io.ByteArrayOutputStream();val chunk=ByteArray(8192)
                            while(true) {val n=input.read(chunk);if(n<0)break;require(buffer.size()+n<=5*1024*1024) {"Photo exceeds 5 MB"};buffer.write(chunk,0,n)}
                            buffer.toByteArray()
                        } ?: error("Cannot read photo")
                        require(bytes.isNotEmpty()) {"Photo is empty"}
                        val (clean,cleanMime)=PhotoSanitizer.sanitize(bytes)
                        com.homeapp.data.cloud.ServicePhoto(if(cleanMime=="image/png")"Photo.png" else "Photo.jpg",cleanMime,clean)
                    }
                }
            }
            callback?.invoke(result.getOrDefault(emptyList()),result.exceptionOrNull()?.message)
        }
    }
    private val locationListener = android.location.LocationListener { location ->
        com.homeapp.features.services.map.UserLocation.update(location.latitude,location.longitude,location.time/1000)
    }
    private val locationPermission = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) readLocation() else com.homeapp.features.services.map.UserLocation.clear("Approximate location permission was not granted.")
    }
    private val requestLocationPermission: () -> Unit = {
        com.homeapp.features.services.map.UserLocation.awaitingConsent()
        photoScope.launch {
            if(explainAccess("Share approximate location?","Location is optional. It is used for nearby matching and any location-sharing action you choose. Map and routing providers may receive the requested area or coordinates. Updates stop when you leave the app; browsing remains available without access.","Share location")) {
                if(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED)readLocation()
                else {
                    val prompts=getSharedPreferences("permission-prompts",MODE_PRIVATE)
                    if(prompts.getBoolean("location",false) && !shouldShowRequestPermissionRationale(android.Manifest.permission.ACCESS_COARSE_LOCATION)) {
                        if(explainAccess("Location access is off","You can enable approximate location under this app's permissions in Android settings. Browsing does not require it.","Open settings"))openPermissionSettings()
                    } else {
                        prompts.edit().putBoolean("location",true).apply()
                        locationPermission.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }
            } else com.homeapp.features.services.map.UserLocation.clear("Location was not shared. You can keep browsing.")
        }
    }
    private fun readLocation() {
        val manager = getSystemService(LOCATION_SERVICE) as android.location.LocationManager
        if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {com.homeapp.features.services.map.UserLocation.clear("Allow approximate location access or enter your area manually.");return}
        if (!manager.isLocationEnabled) {
            com.homeapp.features.services.map.UserLocation.clear("Turn on device location and try again.")
            return
        }
        com.homeapp.features.services.map.UserLocation.acquiring()
        com.homeapp.features.services.map.UserLocation.explain("Waiting for an approximate device location...")
        manager.getProviders(true).forEach { provider ->
            runCatching { manager.getLastKnownLocation(provider)?.takeIf { System.currentTimeMillis()-it.time < 300000 }?.let(locationListener::onLocationChanged) }
        }
        var subscribed=false
        manager.getProviders(true).forEach { provider ->
            runCatching {manager.requestLocationUpdates(provider,0L,0f,locationListener,mainLooper)}.onSuccess{subscribed=true}
        }
        if(!subscribed && com.homeapp.features.services.map.UserLocation.acquisitionState.value!=com.homeapp.features.services.map.LocationAcquisition.READY)com.homeapp.features.services.map.UserLocation.clear("No permitted location provider is available. Check device location or enter your area manually.")
    }
    override fun onStop() {
        arrivalHost.stop()
        com.homeapp.features.chat.VoiceCalls.foreground.value=false
        callRingtone?.stop()
        // Foreground-only calls in this first Android release: never keep a hidden microphone alive.
        com.homeapp.features.chat.VoiceCalls.media?.disconnect()
        (getSystemService(LOCATION_SERVICE) as android.location.LocationManager).removeUpdates(locationListener)
        com.homeapp.features.services.map.UserLocation.clear("Location sharing paused. Share location again to resume.")
        super.onStop()
    }
    override fun onDestroy() {
        microphoneResult?.cancel();microphoneResult=null
        com.homeapp.features.chat.VoiceCalls.media?.disconnect()
        (getSystemService(LOCATION_SERVICE) as android.location.LocationManager).removeUpdates(locationListener)
        if (com.homeapp.features.services.map.UserLocation.request === requestLocationPermission) com.homeapp.features.services.map.UserLocation.request = { com.homeapp.features.services.map.UserLocation.explain("Location is unavailable until the Android screen is active.") }
        profileSupport.close()
        photoScope.cancel()
        super.onDestroy()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
        )
        super.onCreate(savedInstanceState)

        AndroidDriverFactory.setAndroidContext(this)
        val secureSession=SecureCloudSession(this)
        com.homeapp.features.chat.SecureMessaging.crypto=androidChatCrypto(this)
        com.homeapp.features.chat.VoiceCalls.media=AndroidVoiceMedia(this)
        com.homeapp.features.chat.VoiceCalls.ringing = { ring ->
            if(ring && callRingtone?.isPlaying!=true) {
                callRingtone=android.media.RingtoneManager.getRingtone(this,android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE))
                callRingtone?.play()
            } else if(!ring) callRingtone?.stop()
        }
        com.homeapp.features.chat.VoiceCalls.requestMicrophone = {
            if(!explainAccess("Allow microphone for this call?","Your microphone audio is sent through LiveKit to the other participant while the call is active. The app does not record or transcribe calls. Leaving the app stops the microphone. You can decline and continue using other features.","Continue"))false
            else if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==android.content.pm.PackageManager.PERMISSION_GRANTED)true
            else {
                val prompts=getSharedPreferences("permission-prompts",MODE_PRIVATE)
                if(prompts.getBoolean("microphone",false) && !shouldShowRequestPermissionRationale(android.Manifest.permission.RECORD_AUDIO)) {
                    if(explainAccess("Microphone access is off","Enable microphone access under this app's permissions in Android settings to join a call. Other features remain available.","Open settings"))openPermissionSettings()
                    false
                } else kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
                    microphoneResult?.cancel();microphoneResult=continuation
                    continuation.invokeOnCancellation{if(microphoneResult===continuation)microphoneResult=null}
                    prompts.edit().putBoolean("microphone",true).apply()
                    microphonePermission.launch(android.Manifest.permission.RECORD_AUDIO)
                }
            }
        }
        com.homeapp.features.privacy.PrivacyRuntime.openPermissions=::openPermissionSettings
        com.homeapp.features.privacy.PrivacyRuntime.saveExport={data,done->
            if(pendingExport!=null)done("Finish the current file export first.")
            else {pendingExport=data to done;exportPicker.launch("Hive-personal-data.json")}
        }
        com.homeapp.data.cloud.CloudRuntime.configure(BuildConfig.SUPABASE_URL,BuildConfig.SUPABASE_KEY,BuildConfig.IS_PREVIEW)
        com.homeapp.core.map.MapProviders.configure(com.homeapp.core.map.MapProviderConfig(
            mapboxToken=BuildConfig.MAPBOX_PUBLIC_TOKEN,provider=com.homeapp.core.map.BasemapProvider.valueOf(BuildConfig.MAP_BASEMAP_PROVIDER),mapboxStyle=BuildConfig.MAPBOX_STYLE,valhallaBaseUrl=BuildConfig.VALHALLA_BASE_URL
        ))
        com.homeapp.data.cloud.CloudRuntime.loadSession=secureSession::load
        com.homeapp.data.cloud.CloudRuntime.saveSession=secureSession::save
        com.homeapp.features.property.TourFilePicker.androidPick = { kind, done ->
            if(tourCallback!=null) done(null,"Finish the current file selection first") else {
                tourKind=kind;tourCallback=done;tourPicker.launch(if(kind=="model")arrayOf("*/*") else arrayOf("image/jpeg","image/png"))
            }
        }
        com.homeapp.data.cloud.ServicePhotoPicker.pick = { callback -> photoCallback=callback;photoPicker.launch("image/*") }
        com.homeapp.data.cloud.ServicePhotoPicker.saveLocal = { bookingId, photo ->
            val dir=java.io.File(filesDir,"request-photos/$bookingId").apply {mkdirs()}
            val file=java.io.File(dir,java.util.UUID.randomUUID().toString()+if(photo.mime=="image/png") ".png" else if(photo.mime=="image/webp") ".webp" else ".jpg")
            file.writeBytes(photo.bytes);file.absolutePath
        }
        if(BuildConfig.IS_PREVIEW) {
            com.homeapp.features.services.map.UserLocation.update(0.3476,32.5825)
            com.homeapp.features.services.map.UserLocation.explain("Offline test location: Kampala. No live GPS travel.")
        }
        DatabaseProvider.initialize()
        profileSupport.configure()
        com.homeapp.features.settings.BuildInformation.version=BuildConfig.VERSION_NAME+" ("+BuildConfig.VERSION_CODE+")"
        arrivalHost.configure()
        arrivalHost.acceptIntent(intent)

        com.homeapp.features.services.map.UserLocation.request = requestLocationPermission
        com.homeapp.features.services.map.UserLocation.stop = {
            (getSystemService(LOCATION_SERVICE) as android.location.LocationManager).removeUpdates(locationListener)
            com.homeapp.features.services.map.UserLocation.clear("Location sharing stopped on this device.")
        }

        setContent {
            val dark=com.homeapp.features.settings.AppSettings.dark
            androidx.compose.runtime.SideEffect {
                enableEdgeToEdge(
                    statusBarStyle=if(dark)SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT),
                    navigationBarStyle=if(dark)SystemBarStyle.dark(android.graphics.Color.rgb(20,16,27)) else SystemBarStyle.light(android.graphics.Color.WHITE,android.graphics.Color.WHITE),
                )
            }
            App()
        }
    }
}
