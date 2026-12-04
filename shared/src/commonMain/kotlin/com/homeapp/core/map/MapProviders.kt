package com.homeapp.core.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.homeapp.features.services.map.TileMath

enum class BasemapProvider(val label: String) { OPENSTREETMAP("OpenStreetMap"), MAPBOX("Mapbox") }

/** Public client configuration only. Never embed Mapbox secret (sk.) tokens. */
data class MapProviderConfig(
    val mapboxToken: String = "",
    val mapboxStyle: String = "mapbox/streets-v12",
    val osmTileTemplate: String = TileMath.OSM_TILE_URL,
    val valhallaBaseUrl: String = "https://valhalla1.openstreetmap.de",
) {
    init {
        require(mapboxToken.isBlank() || mapboxToken.startsWith("pk.")) { "Use a public Mapbox token" }
        require(mapboxStyle.matches(Regex("[A-Za-z0-9_-]+/[A-Za-z0-9_-]+"))) { "Invalid Mapbox style" }
        require(osmTileTemplate.startsWith("https://") && listOf("{z}","{x}","{y}").all { it in osmTileTemplate })
        require(valhallaBaseUrl.isBlank() || valhallaBaseUrl.startsWith("https://"))
    }
    fun tileTemplate(provider: BasemapProvider): String = when(provider) {
        BasemapProvider.OPENSTREETMAP -> osmTileTemplate
        BasemapProvider.MAPBOX -> {
            require(mapboxToken.isNotBlank()) { "Mapbox needs a public access token" }
            "https://api.mapbox.com/styles/v1/$mapboxStyle/tiles/256/{z}/{x}/{y}?access_token=$mapboxToken"
        }
    }
}

object MapProviders {
    var config by mutableStateOf(MapProviderConfig())
        private set
    var selected by mutableStateOf(BasemapProvider.OPENSTREETMAP)
        private set
    fun configure(config: MapProviderConfig) { this.config=config; selected=BasemapProvider.OPENSTREETMAP }
    fun select(provider: BasemapProvider) {
        require(provider != BasemapProvider.MAPBOX || config.mapboxToken.isNotBlank()) { "Mapbox is not configured" }
        selected=provider
    }
}
