package com.homeapp.core.icons

import androidx.compose.ui.graphics.vector.ImageVector

/** Three interlocking wireframe cubes, matching the supplied Property reference. */
val IconPropertyCubes: ImageVector by lazy {
    iconBuilder("App.PropertyCubes").apply {
        fun cube(cx: Float, top: Float) {
            addPath(polyline(cx,top,cx+4.6f,top+2.7f,cx,top+5.4f,cx-4.6f,top+2.7f,cx,top),stroke=ink,strokeWidth=1.4f)
            addPath(polyline(cx-4.6f,top+2.7f,cx-4.6f,top+8.1f,cx,top+10.8f,cx+4.6f,top+8.1f,cx+4.6f,top+2.7f),stroke=ink,strokeWidth=1.4f)
            addPath(polyline(cx,top+5.4f,cx,top+10.8f),stroke=ink,strokeWidth=1.4f)
        }
        cube(12f,1.5f)
        cube(6.9f,10f)
        cube(17.1f,10f)
    }.build()
}
