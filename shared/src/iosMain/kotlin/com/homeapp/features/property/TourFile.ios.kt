package com.homeapp.features.property
actual fun pickTourFile(kind: String, done: (TourFile?, String?) -> Unit) { done(null, "Direct tour uploads are available in Android and web. You can still attach a hosted tour link here.") }
