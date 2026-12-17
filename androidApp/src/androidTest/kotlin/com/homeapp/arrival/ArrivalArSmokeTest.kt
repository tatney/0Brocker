package com.homeapp.arrival

import android.opengl.EGL14
import android.opengl.EGLConfig
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import com.homeapp.features.arrival.ArrivalRoute

@RunWith(AndroidJUnit4::class)
class ArrivalArSmokeTest {
 @Test fun markerIsRepeatableAndDestinationSpecific() {
  val a=ArrivalMarker.bitmap("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")
  val b=ArrivalMarker.bitmap("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")
  val c=ArrivalMarker.bitmap("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb")
  try {assertEquals(1024,a.width);assertTrue(a.sameAs(b));assertFalse(a.sameAs(c))}finally{a.recycle();b.recycle();c.recycle()}
 }
 @Test fun arcoreAcceptsTheStartingMarker() {
  val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
  org.junit.Assume.assumeTrue("Camera permission is needed for ARCore session setup",context.checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED)
  val session=try {com.google.ar.core.Session(context)}catch(e:com.google.ar.core.exceptions.UnavailableException){org.junit.Assume.assumeNoException("ARCore service update/device support required",e);return}
  val marker=ArrivalMarker.bitmap("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")
  try {val database=com.google.ar.core.AugmentedImageDatabase(session);assertEquals(0,database.addImage("test-start",marker,.2f))}finally{marker.recycle();session.close()}
 }
 @Test fun actualArCameraAndRouteShadersCompileOnDevice() {
  val display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
  assertTrue(EGL14.eglInitialize(display,IntArray(2),0,IntArray(2),0))
  val configs=arrayOfNulls<EGLConfig>(1);val count=IntArray(1)
  assertTrue(EGL14.eglChooseConfig(display,intArrayOf(EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_PBUFFER_BIT,EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_NONE),0,configs,0,1,count,0))
  assertTrue(count[0]>0)
  val context=EGL14.eglCreateContext(display,configs[0],EGL14.EGL_NO_CONTEXT,intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE),0)
  val surface=EGL14.eglCreatePbufferSurface(display,configs[0],intArrayOf(EGL14.EGL_WIDTH,16,EGL14.EGL_HEIGHT,16,EGL14.EGL_NONE),0)
  try {
   assertTrue(EGL14.eglMakeCurrent(display,surface,surface,context))
   val renderer=ArrivalArRenderer(ArrivalRoute(title="Shader test"),false){ }
   renderer.onSurfaceCreated(null,null);renderer.onSurfaceChanged(null,16,16);renderer.onDrawFrame(null)
  }finally{EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);EGL14.eglDestroySurface(display,surface);EGL14.eglDestroyContext(display,context);EGL14.eglTerminate(display)}
 }
}
