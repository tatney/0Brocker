package com.homeapp.features.services.booking2

internal fun initialRequestState(scheduled: Boolean) = RequestUiState(urgency = if (scheduled) "Schedule" else "NOW")

/** The saved request and its remaining uploads must keep the same snapshot. */
internal val RequestUiState.canEditDraft: Boolean get() = !isBusy && !requestSaved

internal fun RequestUiState.editDraft(change: RequestUiState.() -> RequestUiState): RequestUiState =
    if (canEditDraft) change() else this

/** A saved destination must never fall back to the customer's present position. */
internal fun requestDestination(state: RequestUiState, device: com.homeapp.features.services.map.GeoPoint?): com.homeapp.features.services.map.GeoPoint? =
 if(state.savedPlaceLabel==null)device else if(state.destinationLat!=null && state.destinationLng!=null && state.destinationLat.isFinite() && state.destinationLng.isFinite() && state.destinationLat in -90.0..90.0 && state.destinationLng in -180.0..180.0)com.homeapp.features.services.map.GeoPoint(state.destinationLat,state.destinationLng) else null
