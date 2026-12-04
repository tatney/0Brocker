package com.homeapp.features.services.booking2

internal fun initialRequestState(scheduled: Boolean) = RequestUiState(urgency = if (scheduled) "Schedule" else "NOW")

/** The saved request and its remaining uploads must keep the same snapshot. */
internal val RequestUiState.canEditDraft: Boolean get() = !isBusy && !requestSaved

internal fun RequestUiState.editDraft(change: RequestUiState.() -> RequestUiState): RequestUiState =
    if (canEditDraft) change() else this
