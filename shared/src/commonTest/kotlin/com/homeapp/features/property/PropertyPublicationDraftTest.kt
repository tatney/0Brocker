package com.homeapp.features.property

import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class PropertyPublicationDraftTest {
    @Test
    fun houseDraftPreservesSelectedConfigurationAndCategory() {
        val draft = PostPropertyUiState(bedrooms = "3 BHK", category = "COMMERCIAL").publicationDraft(1200000)
        assertEquals("HOUSE", draft["asset_type"]?.jsonPrimitive?.content)
        assertEquals("COMMERCIAL", draft["property_category"]?.jsonPrimitive?.content)
        assertEquals("3 BHK", draft["bedrooms"]?.jsonPrimitive?.content)
        assertEquals("1200000", draft["price_ugx"]?.jsonPrimitive?.content)
    }

    @Test
    fun landDraftUsesLandClassificationWithoutBedrooms() {
        val draft = PostPropertyUiState(listingType = ListingTypeOption.PLOT, bedrooms = "3 BHK").publicationDraft(5000000)
        assertEquals("BUY", draft["listing_type"]?.jsonPrimitive?.content)
        assertEquals("LAND", draft["asset_type"]?.jsonPrimitive?.content)
        assertEquals("Not applicable", draft["bedrooms"]?.jsonPrimitive?.content)
    }
}
