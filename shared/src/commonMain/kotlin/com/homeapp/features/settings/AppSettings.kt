package com.homeapp.features.settings

import androidx.compose.runtime.*
import com.homeapp.data.database.DatabaseProvider

enum class ThemeChoice { SYSTEM, LIGHT, DARK }
object AppSettings {
    var theme by mutableStateOf(ThemeChoice.SYSTEM); private set
    var textScale by mutableFloatStateOf(1f); private set
    var reduceMotion by mutableStateOf(false); private set
    var highContrast by mutableStateOf(false); private set
    var dark by mutableStateOf(false)
    private var loaded = false
    fun load() {
        if (loaded) return
        val q = DatabaseProvider.database.homeAppDatabaseQueries
        fun read(key: String) = q.settingByKey(key).executeAsOneOrNull()
        theme = ThemeChoice.entries.firstOrNull { it.name == read("theme") } ?: ThemeChoice.SYSTEM
        textScale = read("textScale")?.toFloatOrNull()?.coerceIn(1f,1.5f) ?: 1f
        reduceMotion = read("reduceMotion") == "true"
        highContrast = read("highContrast") == "true"
        loaded = true
    }
    fun updateTheme(value: ThemeChoice) { save("theme",value.name); theme=value }
    fun updateTextScale(value: Float) { val v=value.coerceIn(1f,1.5f);save("textScale",v.toString());textScale=v }
    fun updateReduceMotion(value: Boolean) { save("reduceMotion",value.toString());reduceMotion=value }
    fun updateHighContrast(value: Boolean) { save("highContrast",value.toString());highContrast=value }
    private fun save(key: String,value: String) { DatabaseProvider.database.homeAppDatabaseQueries.saveSetting(key,value) }
}
