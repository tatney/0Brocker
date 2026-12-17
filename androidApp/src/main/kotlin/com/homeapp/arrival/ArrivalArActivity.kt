package com.homeapp.arrival

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.ar.core.*
import com.homeapp.BuildConfig
import com.homeapp.features.arrival.*

class ArrivalArActivity:ComponentActivity() {
 private lateinit var route:ArrivalRoute;private var recording=false
 private lateinit var surface:GLSurfaceView;private lateinit var renderer:ArrivalArRenderer;private lateinit var status:TextView
 private var session:Session?=null;private var installRequested=false;private var ready=false;private var resumed=false
 private val cameraPermission=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
  if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED && (recording || route.indoor.isNotEmpty() || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED))startSession() else fail("Camera and, for outdoor AR, precise location permission are needed. Map directions remain available.")
 }
 override fun onCreate(state:Bundle?) {
  super.onCreate(state)
  try {
   val payload=intent.getStringExtra("route") ?: error("Missing route");require(payload.length<=30000)
   route=decodeArrivalDraft(payload);recording=intent.getBooleanExtra("record",false)
   require(Regex("[a-f0-9-]{36}").matches(route.id) && route.title.trim().length in 1..80)
   if(!recording)validateArrivalRoute(route)
  }catch(_:Exception){fail("Invalid arrival route");return}
  if(!recording && route.indoor.isEmpty() && !BuildConfig.ENABLE_ARRIVAL_OUTDOOR_AR){fail("Outdoor AR positioning is not configured in this build. Use map directions, or record an indoor route with a starting marker.");return}
  val root=android.widget.FrameLayout(this);root.setBackgroundColor(Color.BLACK)
  root.setOnApplyWindowInsetsListener {v,insets->v.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,insets.systemWindowInsetRight,insets.systemWindowInsetBottom);insets}
  status=TextView(this).apply {setTextColor(Color.WHITE);textSize=15f;text="Preparing AR camera...";setPadding(24,18,24,18);setBackgroundColor(0xDD380642.toInt())}
  renderer=ArrivalArRenderer(route,recording){message->runOnUiThread{if(!isFinishing)status.text=message}}
  surface=GLSurfaceView(this).apply {setEGLContextClientVersion(2);preserveEGLContextOnPause=true;setRenderer(renderer)}
  root.addView(surface,android.widget.FrameLayout.LayoutParams(-1,-1))
  if(recording)root.addView(TextView(this).apply{text="+";textSize=32f;setTextColor(Color.WHITE);gravity=Gravity.CENTER;contentDescription="Aim this crosshair at the floor"},android.widget.FrameLayout.LayoutParams(96,96,Gravity.CENTER))
  val top=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL;setPadding(12,12,12,12);setBackgroundColor(0xDD380642.toInt())}
  top.addView(Button(this).apply {text="Back to directions";setOnClickListener{finish()}})
  top.addView(TextView(this).apply {text=route.title+if(recording)" · Record indoor route" else " · AR guidance";textSize=19f;setTextColor(Color.WHITE);setPadding(12,6,12,12)})
  root.addView(top,android.widget.FrameLayout.LayoutParams(-1,-2,Gravity.TOP))
  val bottom=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL;setPadding(12,12,12,24);setBackgroundColor(0xDD380642.toInt())};bottom.addView(status)
  val actions=LinearLayout(this)
  fun action(label:String,click:()->Unit) {actions.addView(Button(this).apply{text=label;setOnClickListener{click()}},LinearLayout.LayoutParams(0,-2,1f))}
  if(recording) {
   action("Add point") {
    val candidate=renderer.lastFloorCandidate?.copyOf()
    if(candidate==null)status.text="Scan the marker and aim at a detected floor first" else {
    val input=EditText(this).apply {hint="e.g. Turn toward lift";setSingleLine(true);filters=arrayOf(android.text.InputFilter.LengthFilter(100))}
    android.app.AlertDialog.Builder(this).setTitle("Name this floor waypoint").setView(input).setPositiveButton("Add"){_,_->val label=input.text.toString().trim();if(label.isEmpty())status.text="Enter a point name" else surface.queueEvent {renderer.capture(label,candidate){error->if(error!=null)runOnUiThread{status.text=error}}}}.setNegativeButton("Cancel",null).show()
    }
   }
   action("Undo") {surface.queueEvent {renderer.undo()}}
   action("Save route") {val points=renderer.recorded;if(points.isEmpty())status.text="Record at least one floor waypoint first"else {setResult(RESULT_OK,Intent().putExtra("route",route.copy(indoor=points).encode()));finish()}}
  }else {
   action("Previous") {renderer.nextIndex=(renderer.nextIndex-1).coerceAtLeast(0)}
   action("Reached point") {val last=if(route.indoor.isNotEmpty())route.indoor.lastIndex else route.waypoints.lastIndex;if(renderer.nextIndex<last)renderer.nextIndex++ else status.text="Final point selected. Confirm the destination with your host."}
  }
  bottom.addView(actions);root.addView(bottom,android.widget.FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));setContentView(root);ready=true
 }
 override fun onResume(){super.onResume();if(ready)startSession()}
 private fun startSession() {
  if(isFinishing || !ready || resumed)return
  val outdoor=!recording && route.indoor.isEmpty()
  if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED || (outdoor && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)) {
   cameraPermission.launch(if(outdoor)arrayOf(Manifest.permission.CAMERA,Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION)else arrayOf(Manifest.permission.CAMERA));return
  }
  try {
   if(session==null) {
    when(ArCoreApk.getInstance().requestInstall(this,!installRequested)) {ArCoreApk.InstallStatus.INSTALL_REQUESTED->{installRequested=true;status.text="Install or update Google Play Services for AR, then return to Hive.";return};else->Unit}
    val created=Session(this)
    val config=Config(created).apply {focusMode=Config.FocusMode.AUTO;planeFindingMode=Config.PlaneFindingMode.HORIZONTAL}
    if(recording || route.indoor.isNotEmpty()) {
     val marker=ArrivalMarker.bitmap(route.id)
     try {config.augmentedImageDatabase=AugmentedImageDatabase(created).apply {addImage("hive-"+route.id,marker,.2f)}}finally{marker.recycle()}
    } else {
     if(!created.isGeospatialModeSupported(Config.GeospatialMode.ENABLED)){created.close();fail("This phone does not support precise outdoor AR. Map directions remain available.");return}
     config.geospatialMode=Config.GeospatialMode.ENABLED
    }
    created.configure(config);session=created;renderer.session=created
   }
   session!!.resume();resumed=true;renderer.displayRotation=windowManager.defaultDisplay.rotation;surface.onResume()
  }catch(e:Exception){fail("AR could not start on this device: "+(e.message ?: e.javaClass.simpleName)+". Use map directions.")}
 }
 override fun onPause(){if(ready){surface.onPause();runCatching{session?.pause()};resumed=false};super.onPause()}
 override fun onDestroy(){if(ready)renderer.session=null;runCatching{session?.close()};session=null;super.onDestroy()}
 private fun fail(message:String){setResult(RESULT_CANCELED,Intent().putExtra("error",message));finish()}
}
