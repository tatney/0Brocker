package com.homeapp.arrival

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.location.LocationListener
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.homeapp.features.arrival.*
import java.io.File

class ArrivalAndroidHost(private val activity:ComponentActivity) {
 private var fixCallback:((ArrivalFix?,String?)->Unit)?=null
 private var arCallback:((ArrivalRoute?,String?)->Unit)?=null
 private val handler=Handler(Looper.getMainLooper())
 private val locationManager get()=activity.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
 private val listener=LocationListener {location->
  if(System.currentTimeMillis()-location.time<=30000 && location.hasAccuracy() && location.accuracy<=25)finishFix(ArrivalFix(location.latitude,location.longitude,location.accuracy,location.time),null)
 }
 private val timeout=Runnable {finishFix(null,"No fresh precise fix was available. Stand outdoors, enable precise location and retry.")}
 private val permission=activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
  if(activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startFix() else finishFix(null,"Precise location permission is needed to record an arrival waypoint. Browsing remains available.")
 }
 private val ar=activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {result->
  val done=arCallback;arCallback=null
  val value=result.data?.getStringExtra("route")
  done?.invoke(value?.let {runCatching {decodeArrivalRoute(it)}.getOrNull()},result.data?.getStringExtra("error"))
 }
 fun configure() {
  ArrivalRuntime.outdoorArConfigured=com.homeapp.BuildConfig.ENABLE_ARRIVAL_OUTDOOR_AR
  ArrivalRuntime.captureLocation={done->
   if(fixCallback!=null)done(null,"Wait for the current location request") else {
    android.app.AlertDialog.Builder(activity).setTitle("Record this location?")
     .setMessage("Destinations records a precise point only when you add it. Saved points are shared with holders of your private invitation. No background location is collected.")
     .setPositiveButton("Use location"){_,_->fixCallback=done;if(activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startFix()else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))}
     .setNegativeButton("Cancel"){_,_->done(null,null)}.setOnCancelListener{done(null,null)}.show()
   }
  }
  ArrivalRuntime.openAr={route,record,done->
   if(arCallback!=null)done(null,"Finish the current AR session first")else {
    android.app.AlertDialog.Builder(activity).setTitle(if(record)"Record indoor AR points?" else "Start AR guidance?")
     .setMessage("AR uses the camera while this screen is open. Hive does not record or upload camera frames. Outdoor geospatial guidance, when configured, uses Google ARCore and sends camera/location/sensor information to Google for positioning. Indoors, scan your 20 cm starting marker. Stop walking to read directions; follow access rules and local signs.")
     .setPositiveButton("Continue"){_,_->arCallback=done;ar.launch(Intent(activity,ArrivalArActivity::class.java).putExtra("route",route.encode()).putExtra("record",record))}
     .setNegativeButton("Cancel"){_,_->done(null,null)}.setOnCancelListener{done(null,null)}.show()
   }
  }
  ArrivalRuntime.shareMarker={route,done->runCatching {
   val directory=File(activity.cacheDir,"arrival").apply {mkdirs()};val file=File(directory,"hive-start-"+route.id+".png")
   val bitmap=ArrivalMarker.bitmap(route.id);file.outputStream().use {bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
   val uri=FileProvider.getUriForFile(activity,activity.packageName+".arrival-files",file)
   activity.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM,uri).putExtra(Intent.EXTRA_TEXT,"Print the complete marker square at 20 cm wide, keep it fixed at the route start, and scan the same marker when recording or following.").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Export destination starting marker"))
  }.fold({done(null)},{done("Unable to export the starting marker")})}
 }
 private fun startFix() {
  if(!locationManager.isLocationEnabled){finishFix(null,"Enable device location and retry");return}
  var requested=false
  for(provider in listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER))if(locationManager.isProviderEnabled(provider)) {
   try {locationManager.requestLocationUpdates(provider,1000,0f,listener,Looper.getMainLooper());requested=true}catch(_:SecurityException){}
  }
  if(!requested)finishFix(null,"No location provider is available")else handler.postDelayed(timeout,25000)
 }
 private fun finishFix(fix:ArrivalFix?,error:String?) {val done=fixCallback;fixCallback=null;handler.removeCallbacks(timeout);runCatching{locationManager.removeUpdates(listener)};ArrivalRuntime.lastFix.value=fix;done?.invoke(fix,error)}
 fun stop() {if(fixCallback!=null)finishFix(null,"Location capture paused. Return to Hive and try again.")}
 fun acceptIntent(intent:Intent?) {
  val uri=intent?.data ?: return
  val scheme=if(com.homeapp.BuildConfig.IS_PREVIEW)"hive-preview" else "hive"
  if(uri.scheme==scheme && uri.host=="arrival")arrivalInvitationCode(uri.getQueryParameter("code").orEmpty())?.let {ArrivalRuntime.incomingInvite.value=it}
 }
}
