package com.homeapp.features.property
actual fun pickTourFile(kind: String, done: (TourFile?, String?) -> Unit) = TourFilePicker.androidPick(kind, done)
