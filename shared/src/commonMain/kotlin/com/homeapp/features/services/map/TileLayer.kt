package com.homeapp.features.services.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.CachePolicy
import kotlin.math.roundToInt

/** Wash behind the tiles, visible while they load and if they never arrive. */
private val kTileFallbackWash = Color(0xFFE8F0E8)
private val kTileFallbackGrid = Color(0xFFD6E2D6)

/**
 * Raster tile backdrop.
 *
 * Deliberately built from one `AsyncImage` per tile rather than a single Canvas.
 * Canvas would need the decoded `ImageBitmap` for every tile pulled out of Coil by
 * hand and drawn with `drawImage`; letting `AsyncImage` own the lifecycle gets
 * memory-cache reuse, request deduplication and cancellation for free, and a
 * dozen-odd tiles is not a composition cost worth optimising.
 *
 * No explicit `ImageLoader` is passed. `coil-network-ktor3` ships a
 * `META-INF/services/coil3.util.FetcherServiceLoaderTarget` entry and
 * `ImageLoader.Builder` calls `addServiceLoaderComponents()`, so the default loader
 * already has the Ktor fetcher that the URL scheme needs. Constructing a private
 * loader here would have been redundant at best, and a second fetcher at worst.
 */
@Composable
fun TileLayer(
    camera: MapCamera,
    modifier: Modifier = Modifier,
    tileUrlTemplate: String = TileMath.OSM_TILE_URL,
    onAnyTileLoaded: () -> Unit = {},
    onAllTilesFailed: () -> Unit = {},
    retryKey: Int = 0,
    onTilesLoading: () -> Unit = {},
) {
    val context = LocalPlatformContext.current
    val headers = remember { NetworkHeaders.Builder().set("User-Agent", "0Brocker/1.0 (property and home-service discovery)").build() }
    val density = LocalDensity.current
    val tiles = remember(camera) { camera.visibleTiles() }
    val tileDp = with(density) { TileMath.TILE_SIZE.toFloat().toDp() }

    // Tile results, keyed by zoom/x/y so a re-pan of the same tile is not a new key.
    val results = remember(tileUrlTemplate, retryKey) { mutableStateMapOf<String, Boolean>() }
    val visible = tiles.map { it.key.cacheKey }.toSet()
    val status = tileLoadStatus(visible, results)
    val loadedCallback by rememberUpdatedState(onAnyTileLoaded)
    val failedCallback by rememberUpdatedState(onAllTilesFailed)
    val loadingCallback by rememberUpdatedState(onTilesLoading)
    LaunchedEffect(status, retryKey) {
        when (status) {
            TileLoadStatus.AVAILABLE -> loadedCallback()
            TileLoadStatus.UNAVAILABLE -> failedCallback()
            TileLoadStatus.LOADING -> loadingCallback()
        }
    }

    Box(modifier = modifier) {
        TileFallbackWash(Modifier.fillMaxSize())

        tiles.forEach { placed ->
            key(placed.key.cacheKey, retryKey) {
                AsyncImage(
                    // Identify the app to the tile provider while retaining URL-based caching.
                    // Each visible tile owns one stable image request.
                    model = remember(placed.key, tileUrlTemplate, context, retryKey) {
                        val url = placed.key.url(tileUrlTemplate)
                        ImageRequest.Builder(context).data(url).httpHeaders(headers)
                            // Separate identified requests from cached provider-block responses.
                            .diskCacheKey("0brocker-map-v1:$url").memoryCacheKey("0brocker-map-v1:$url")
                            .diskCachePolicy(if(retryKey>0) CachePolicy.WRITE_ONLY else CachePolicy.ENABLED)
                            .memoryCachePolicy(if(retryKey>0) CachePolicy.WRITE_ONLY else CachePolicy.ENABLED).build()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    // Tiles are drawn at exactly their native 256px, so any
                    // filtering would only soften them.
                    filterQuality = FilterQuality.None,
                    modifier = Modifier
                        .offset {
                            IntOffset(placed.offset.x.roundToInt(), placed.offset.y.roundToInt())
                        }
                        .size(tileDp),
                    onSuccess = {
                        results[placed.key.cacheKey] = true
                    },
                    onError = {
                        results[placed.key.cacheKey] = false
                    },
                )
            }
        }
    }
}

/**
 * Stand-in for missing tiles.
 *
 * Two jobs. While loading it stops the map flashing as empty white, and with no
 * network it keeps the screen showing *something* useful — the provider pins are
 * still positioned by real coordinates on top of it, so the map degrades to a
 * plain coordinate scatter instead of a blank panel.
 */
@Composable
private fun TileFallbackWash(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(kTileFallbackWash)

        // A coarse grid, enough to read pan and zoom motion by.
        val step = TileMath.TILE_SIZE / 2f
        var x = 0f
        while (x <= size.width) {
            drawLine(kTileFallbackGrid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(kTileFallbackGrid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }
}
