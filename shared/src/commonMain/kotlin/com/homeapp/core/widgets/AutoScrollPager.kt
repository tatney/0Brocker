package com.homeapp.core.widgets

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive

/** A swipeable rail with a steady dwell and eased slide. Touch and reduced motion suspend autoplay. */
@Composable
fun AutoScrollPager(
    itemCount: Int,
    modifier: Modifier = Modifier,
    pageSize: PageSize = PageSize.Fill,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    intervalMillis: Long = 4500L,
    content: @Composable (Int) -> Unit,
) {
    if (itemCount <= 0) return
    val start = if (itemCount == 1) 0 else 10_000 - 10_000 % itemCount
    val pager = rememberPagerState(initialPage = start, pageCount = { if (itemCount == 1) 1 else 20_000 })
    val dragging by pager.interactionSource.collectIsDraggedAsState()
    var touching by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ -> resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val timeout = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        intervalMillis, containsIcons = true, containsText = true, containsControls = false,
    ) ?: intervalMillis
    // Do not key this effect to page changes: an autoplay slide must finish uninterrupted.
    LaunchedEffect(dragging, touching, resumed, timeout, itemCount, com.homeapp.features.settings.AppSettings.reduceMotion) {
        val motionScale = coroutineContext[MotionDurationScale]
        snapshotFlow { motionScale?.scaleFactor ?: 1f }.collectLatest { scale ->
            if (!com.homeapp.features.settings.AppSettings.reduceMotion && scale > 0f && itemCount > 1 && !dragging && !touching && resumed) {
                while(isActive) {
                    delay(timeout)
                    if (!pager.isScrollInProgress) {
                        if (pager.settledPage < pager.pageCount - 1) pager.animateScrollToPage(pager.settledPage + 1,animationSpec=tween(850,easing=FastOutSlowInEasing))
                        else pager.scrollToPage(start)
                    }
                }
            }
        }
    }
    Column(modifier) {
        HorizontalPager(
            state = pager, pageSize = pageSize, pageSpacing = 10.dp, contentPadding = contentPadding,beyondViewportPageCount=1,
            modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touching = true
                    try { waitForUpOrCancellation(pass = PointerEventPass.Final) } finally { touching = false }
                }
            },
        ) { page -> content(page % itemCount) }
    }
}
