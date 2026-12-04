package com.homeapp.features.services.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.homeapp.data.model.ServiceCategory

internal data class SearchService(val name: String, val category: ServiceCategory, val keywords: List<String>, val iconKey: String? = null, val iconAssetId: String? = null)

internal object ServiceSearchCatalogue {
    val defaults = listOf(
        SearchService("Electrical", ServiceCategory.ELECTRICAL, listOf("electricity", "power", "electrician", "electricians", "wiring", "socket", "switch", "lighting", "solar")),
        SearchService("Plumbing", ServiceCategory.PLUMBING, listOf("plumber", "plumbers", "water", "sink", "pipe", "pipes", "leak", "leaking", "drain", "tap", "toilet")),
        SearchService("Cleaning", ServiceCategory.CLEANING, listOf("cleaner", "cleaners", "housekeeping", "mopping", "dusting", "sanitation")),
        SearchService("Painting", ServiceCategory.PAINTING, listOf("painter", "paint", "repaint", "wall paint", "decorating")),
        SearchService("Repairs", ServiceCategory.REPAIRS, listOf("handyman", "maintenance", "fixit")),
        SearchService("Moving", ServiceCategory.MOVING, listOf("movers", "relocation", "packing", "removals")),
        SearchService("Carpentry", ServiceCategory.CARPENTRY, listOf("carpenter", "woodwork", "furniture", "cabinet", "shelves")),
        SearchService("AC repair", ServiceCategory.AC_REPAIR, listOf("air conditioning", "hvac", "cooling", "air conditioner")),
        SearchService("Pest control", ServiceCategory.PEST_CONTROL, listOf("fumigation", "termite", "termites", "cockroach", "rats", "bed bugs")),
        SearchService("Gardening", ServiceCategory.GARDENING, listOf("garden", "lawn", "landscaping", "mowing", "hedge")),
        SearchService("Interior design", ServiceCategory.INTERIOR_DESIGN, listOf("interiors", "decor", "room design")),
        SearchService("Beauty", ServiceCategory.BEAUTY, listOf("barber", "salon", "hair", "spa", "nails", "makeup")),
        SearchService("Automotive", ServiceCategory.AUTOMOTIVE, listOf("mechanic", "car wash", "garage", "vehicle", "detailing")),
        SearchService("Appliance repair", ServiceCategory.APPLIANCE, listOf("fridge", "refrigerator", "washing machine", "oven", "cooker")),
        SearchService("Chef", ServiceCategory.CHEF, listOf("cook", "catering", "meal preparation")),
        SearchService("Welding", ServiceCategory.WELDING, listOf("welder", "metalwork", "steel", "metal gate")),
    )
    var services by mutableStateOf(defaults)

    private fun normalize(value: String) = value.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }
        .joinToString("").replace(Regex("\\s+"), " ").trim()

    fun categories(query: String): Set<ServiceCategory> {
        val text = " ${normalize(query)} "
        val matches = services.flatMap { service ->
            (service.keywords + service.name).map { normalize(it) }.filter { it.isNotBlank() && text.contains(" $it ") }
                .map { it.length to service.category }
        }
        val longest = matches.maxOfOrNull { it.first } ?: return emptySet()
        return matches.filter { it.first == longest }.map { it.second }.toSet()
    }
}
