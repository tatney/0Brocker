package com.homeapp.arrival

import android.opengl.GLES20
import android.opengl.GLES11Ext
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.google.ar.core.*
import com.homeapp.features.arrival.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

/** Actual ARCore camera + world-locked route rendering. No video is recorded. */
class ArrivalArRenderer(private val route:ArrivalRoute,private val recording:Boolean,private val report:(String)->Unit):GLSurfaceView.Renderer {
 @Volatile var session:Session?=null
 @Volatile var displayRotation=0
 @Volatile var nextIndex=0
 @Volatile var recorded:List<ArrivalArPoint> = emptyList();private set
 private var cameraTexture=0;private var backgroundProgram=0;private var routeProgram=0
 private var width=1;private var height=1;private var lastReport=0L
 private var markerAnchor:Anchor?=null;private var floorPoint:FloatArray?=null
 @Volatile var lastFloorCandidate:FloatArray?=null;private set
 private val geoAnchors=mutableMapOf<Int,Anchor>()
 private val quad=floats(floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f))
 private val uv=floats(FloatArray(8))
 private val projection=FloatArray(16);private val view=FloatArray(16);private val vp=FloatArray(16)
 private var lastError:String?=null
 override fun onSurfaceCreated(gl:GL10?,config:EGLConfig?) {
  val textures=IntArray(1);GLES20.glGenTextures(1,textures,0);cameraTexture=textures[0]
  GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,cameraTexture)
  GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR)
  GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR)
  GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE)
  GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE)
  backgroundProgram=program("attribute vec2 position; attribute vec2 texCoord; varying vec2 uv; void main(){ gl_Position=vec4(position,0.0,1.0);uv=texCoord; }", "#extension GL_OES_EGL_image_external : require\nprecision mediump float;uniform samplerExternalOES image;varying vec2 uv;void main(){gl_FragColor=texture2D(image,uv);}")
  routeProgram=program("attribute vec3 position;uniform mat4 mvp;void main(){gl_Position=mvp*vec4(position,1.0);}","precision mediump float;uniform vec4 color;void main(){gl_FragColor=color;}")
 }
 override fun onSurfaceChanged(gl:GL10?,w:Int,h:Int){width=w;height=h;GLES20.glViewport(0,0,w,h)}
 override fun onDrawFrame(gl:GL10?) {
  GLES20.glClearColor(.12f,.02f,.16f,1f);GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
  val active=session ?: return
  try {
   active.setDisplayGeometry(displayRotation,width,height);active.setCameraTextureName(cameraTexture)
   val frame=active.update();if(frame.timestamp==0L)return
   frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,quad,Coordinates2d.TEXTURE_NORMALIZED,uv)
   drawBackground()
   val camera=frame.camera
   if(camera.trackingState!=TrackingState.TRACKING){floorPoint=null;lastFloorCandidate=null;status("Tracking paused. Move slowly in a well-lit area. "+camera.trackingFailureReason.name.lowercase().replace('_',' '));return}
   camera.getProjectionMatrix(projection,0,.05f,250f);camera.getViewMatrix(view,0);Matrix.multiplyMM(vp,0,projection,0,view,0)
   if(recording || route.indoor.isNotEmpty())renderIndoor(frame,camera)else renderOutdoor(active,camera)
  }catch(e:Exception){floorPoint=null;status("AR tracking unavailable. Return to directions and retry. "+(e.message ?: e.javaClass.simpleName))}
 }
 private fun renderIndoor(frame:Frame,camera:Camera) {
  if(markerAnchor==null) {
   val image=frame.getUpdatedTrackables(AugmentedImage::class.java).firstOrNull {it.trackingState==TrackingState.TRACKING && it.trackingMethod==AugmentedImage.TrackingMethod.FULL_TRACKING}
   if(image!=null)markerAnchor=image.createAnchor(image.centerPose)
  }
  val anchor=markerAnchor
  if(anchor==null || anchor.trackingState!=TrackingState.TRACKING){floorPoint=null;status("Scan this destination's printed 20 cm starting marker. Arrows stay hidden until alignment is established.");return}
  if(recording) {
   val hit=frame.hitTest(width*.5f,height*.5f).firstOrNull {val p=it.trackable;p is Plane && p.type==Plane.Type.HORIZONTAL_UPWARD_FACING && p.isPoseInPolygon(it.hitPose)}
   floorPoint=hit?.hitPose?.translation
   lastFloorCandidate=floorPoint?.let {anchor.pose.inverse().transformPoint(it)}
   val points=recorded.map {anchor.pose.transformPoint(floatArrayOf(it.x,it.y,it.z))}
   drawPath(points,points.lastIndex)
   status(if(hit==null)"Marker aligned. Aim at a textured floor and move slowly until a surface is found." else "Floor found. Tap Add point to mark this spot. Recorded points: "+recorded.size)
  }else{
   val points=route.indoor.map {anchor.pose.transformPoint(floatArrayOf(it.x,it.y,it.z))};drawPath(points,nextIndex.coerceIn(0,points.lastIndex))
   val i=nextIndex.coerceIn(0,points.lastIndex);val p=points[i];val c=camera.pose.translation;val d=hypot((p[0]-c[0]).toDouble(),(p[2]-c[2]).toDouble())
   status("Point "+(i+1)+"/"+points.size+": "+route.indoor[i].label+" · "+String.format(java.util.Locale.US,"%.1f m",d)+". Confirm each point before advancing.")
  }
 }
 private fun renderOutdoor(active:Session,camera:Camera) {
  val earth=active.earth
  if(earth==null || earth.earthState!=Earth.EarthState.ENABLED || earth.trackingState!=TrackingState.TRACKING){clearGeo();status("Outdoor AR is not localized here. Use the map and landmark instructions.");return}
  val pose=earth.cameraGeospatialPose
  if(pose.horizontalAccuracy>8 || pose.orientationYawAccuracy>15){clearGeo();status("Waiting for better positioning. Accuracy "+pose.horizontalAccuracy.toInt()+" m / heading "+pose.orientationYawAccuracy.toInt()+"°. Arrows are hidden; use the map meanwhile.");return}
  val i=nextIndex.coerceIn(0,route.waypoints.lastIndex);val waypoint=route.waypoints[i]
  val distance=arrivalDistanceMetres(pose.latitude,pose.longitude,waypoint.latitude,waypoint.longitude)
  if(distance>80){clearGeo();status("Waypoint is "+distance.toInt()+" m away. Use the map until within 80 metres.");return}
  val anchor=geoAnchors.getOrPut(i){earth.createAnchor(waypoint.latitude,waypoint.longitude,pose.altitude-1.2,0f,0f,0f,1f)}
  if(anchor.trackingState==TrackingState.TRACKING)drawPath(listOf(anchor.pose.translation),0)
  status(waypoint.label+" · about "+distance.toInt()+" m. Outdoor beacon height is approximate; follow the recorded path and local signs.")
 }
 fun capture(label:String,candidate:FloatArray?=null,done:(String?)->Unit) {
  val anchor=markerAnchor;val floor=floorPoint
  if(anchor==null || anchor.trackingState!=TrackingState.TRACKING || floor==null){done("Scan the starting marker and find a floor surface first");return}
  if(recorded.size>=40){done("At most 40 indoor points");return}
  val local=candidate ?: anchor.pose.inverse().transformPoint(floor)
  if(!insideArrivalRadius(local[0],local[1],local[2])){done("Keep the route within 100 metres of the marker");return}
  if(recorded.lastOrNull()?.let {sqrt((it.x-local[0]).pow(2)+(it.y-local[1]).pow(2)+(it.z-local[2]).pow(2))<.4f}==true){done("Move to a distinct floor point before adding another");return}
  recorded=recorded+ArrivalArPoint(label.trim(),local[0],local[1],local[2]);done(null)
 }
 fun undo(){recorded=recorded.dropLast(1)}
 private fun clearGeo(){geoAnchors.values.forEach {it.detach()};geoAnchors.clear()}
 fun releaseAnchors(){markerAnchor?.detach();markerAnchor=null;clearGeo()}
 private fun status(message:String){val now=System.currentTimeMillis();if(message!=lastError || now-lastReport>1000){if(now-lastReport<250)return;lastError=message;lastReport=now;report(message)}}
 private fun drawBackground() {
  GLES20.glDisable(GLES20.GL_DEPTH_TEST);GLES20.glDepthMask(false);GLES20.glUseProgram(backgroundProgram)
  val p=GLES20.glGetAttribLocation(backgroundProgram,"position");val t=GLES20.glGetAttribLocation(backgroundProgram,"texCoord")
  quad.position(0);uv.position(0);GLES20.glVertexAttribPointer(p,2,GLES20.GL_FLOAT,false,0,quad);GLES20.glVertexAttribPointer(t,2,GLES20.GL_FLOAT,false,0,uv)
  GLES20.glEnableVertexAttribArray(p);GLES20.glEnableVertexAttribArray(t);GLES20.glActiveTexture(GLES20.GL_TEXTURE0);GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,cameraTexture)
  GLES20.glUniform1i(GLES20.glGetUniformLocation(backgroundProgram,"image"),0);GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
  GLES20.glDisableVertexAttribArray(p);GLES20.glDisableVertexAttribArray(t);GLES20.glDepthMask(true)
 }
 private fun drawPath(points:List<FloatArray>,selected:Int) {
  if(points.isEmpty())return
  GLES20.glEnable(GLES20.GL_DEPTH_TEST);GLES20.glUseProgram(routeProgram);GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(routeProgram,"mvp"),1,false,vp,0)
  if(points.size>1)draw(points.flatMap {listOf(it[0],it[1]+.025f,it[2])}.toFloatArray(),GLES20.GL_LINE_STRIP,floatArrayOf(1f,.773f,.149f,1f))
  points.forEachIndexed {i,p->
   val next=points.getOrNull(i+1);var dx=if(next==null)0f else next[0]-p[0];var dz=if(next==null)-1f else next[2]-p[2];val length=hypot(dx,dz).coerceAtLeast(.01f);dx/=length;dz/=length;val sideX=-dz;val sideZ=dx;val y=p[1]+.04f
   draw(floatArrayOf(p[0]+dx*.32f,y,p[2]+dz*.32f,p[0]-dx*.2f+sideX*.2f,y,p[2]-dz*.2f+sideZ*.2f,p[0]-dx*.2f-sideX*.2f,y,p[2]-dz*.2f-sideZ*.2f),GLES20.GL_TRIANGLES,if(i==selected)floatArrayOf(1f,.773f,.149f,1f)else floatArrayOf(.86f,.68f,.95f,1f))
  }
 }
 private fun draw(vertices:FloatArray,mode:Int,color:FloatArray) {
  val p=GLES20.glGetAttribLocation(routeProgram,"position");GLES20.glVertexAttribPointer(p,3,GLES20.GL_FLOAT,false,0,floats(vertices));GLES20.glEnableVertexAttribArray(p);GLES20.glUniform4fv(GLES20.glGetUniformLocation(routeProgram,"color"),1,color,0);GLES20.glLineWidth(4f);GLES20.glDrawArrays(mode,0,vertices.size/3);GLES20.glDisableVertexAttribArray(p)
 }
 private fun floats(data:FloatArray):FloatBuffer=ByteBuffer.allocateDirect(data.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply{put(data);position(0)}
 private fun program(vertex:String,fragment:String):Int {
  fun shader(type:Int,source:String):Int {val id=GLES20.glCreateShader(type);GLES20.glShaderSource(id,source);GLES20.glCompileShader(id);val ok=IntArray(1);GLES20.glGetShaderiv(id,GLES20.GL_COMPILE_STATUS,ok,0);check(ok[0]!=0){GLES20.glGetShaderInfoLog(id)};return id}
  val v=shader(GLES20.GL_VERTEX_SHADER,vertex);val f=shader(GLES20.GL_FRAGMENT_SHADER,fragment);val id=GLES20.glCreateProgram();GLES20.glAttachShader(id,v);GLES20.glAttachShader(id,f);GLES20.glLinkProgram(id);GLES20.glDeleteShader(v);GLES20.glDeleteShader(f);val ok=IntArray(1);GLES20.glGetProgramiv(id,GLES20.GL_LINK_STATUS,ok,0);check(ok[0]!=0){GLES20.glGetProgramInfoLog(id)};return id
 }
}
