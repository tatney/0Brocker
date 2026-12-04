package com.homeapp.features.services.map

import com.homeapp.core.model.matches
import com.homeapp.core.model.serviceCategoryOf
import com.homeapp.data.model.*
import com.homeapp.features.verification.VerificationPolicy

/** Service aliases take precedence over literal names: plumber resolves to PLUMBING. */
internal fun serviceQueryMatches(provider: ServiceProvider, query: String): Boolean {
    val text=query.trim()
    if(text.isBlank()) return true
    val keywordCategories = ServiceSearchCatalogue.categories(text)
    if (keywordCategories.isNotEmpty()) return serviceCategoryOf(provider.category) in keywordCategories
    val category=serviceCategoryOf(text)
    return if(category.matches(text)) serviceCategoryOf(provider.category)==category
    else listOf(provider.name,provider.category,provider.headline).any {it.contains(text,true)}
}

internal fun serviceMapResults(providers: List<ServiceProvider>,query: String,category: ServiceCategory,
    ratingOnly: Boolean,sort: SortOption): List<ServiceProvider> {
    if(query.isBlank()) return emptyList()
    val matching=providers.filter {it.status==ProviderStatus.AVAILABLE && category.matches(it.category) && serviceQueryMatches(it,query) && (!ratingOnly || it.rating>=4.5)}
    return if(sort==SortOption.LOWEST_PRICE) matching.sortedWith(compareBy<ServiceProvider>{it.priceFrom}.thenBy{it.distanceKm})
    else matching.sortedWith(compareBy<ServiceProvider>{it.distanceKm}.thenBy{it.id})
}

/** Location matching is deterministic; the server repeats eligibility at request/acceptance. */
fun nearbyMatches(providers: List<ServiceProvider>, location: GeoPoint?, category: ServiceCategory,
    query: String, sort: SortOption, now: Long, publicCatalogue: Boolean = false): List<ServiceProvider> {
    if(location==null) return emptyList()
    val matches=providers.filter {p->(if(publicCatalogue) p.isVerified && p.qualificationValidUntil>now else VerificationPolicy.eligible(p,now))&&p.status==ProviderStatus.AVAILABLE&&category.matches(p.category)&&
        serviceQueryMatches(p,query)
    }.map {p->
        val distance=if(p.distanceOriginLat==location.lat && p.distanceOriginLng==location.lng) p.distanceKm else haversineKm(location,GeoPoint(p.lat,p.lng))
        p.copy(distanceKm=distance,etaMinutes=(distance/30.0*60.0).toInt().coerceAtLeast(5))
    }.filter {it.distanceKm<=it.coverageRadiusKm}
    return when(sort) {
        SortOption.NEAREST -> matches.sortedWith(compareBy<ServiceProvider> {it.distanceKm}.thenBy {it.id})
        SortOption.HIGHEST_RATED,SortOption.RECOMMENDED -> matches.sortedWith(compareByDescending<ServiceProvider> {VerificationPolicy.reliableRating(it)}.thenBy {it.distanceKm})
        SortOption.LOWEST_PRICE -> matches.sortedWith(compareBy<ServiceProvider> {it.priceFrom}.thenBy {it.distanceKm})
        SortOption.FASTEST -> matches.sortedWith(compareBy<ServiceProvider> {it.etaMinutes}.thenBy {it.distanceKm})
    }
}
