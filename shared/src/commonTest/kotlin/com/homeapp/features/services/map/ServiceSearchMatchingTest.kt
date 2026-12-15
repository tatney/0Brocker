package com.homeapp.features.services.map

import com.homeapp.data.model.*
import kotlin.test.*

class ServiceSearchMatchingTest {
    @Test fun serviceIconsAreIndependentAndUnknownIconsUseCategoryDefaults() {
        val drain=SearchService("Drain unblocking",ServiceCategory.PLUMBING,listOf("basin"),"water")
        val pipe=SearchService("Pipe repairs",ServiceCategory.PLUMBING,listOf("pipe"),"wrench")
        assertEquals("water",serviceIconKey(drain.iconKey,drain.category))
        assertEquals("wrench",serviceIconKey(pipe.iconKey,pipe.category))
        assertEquals("bolt",serviceIconKey(null,ServiceCategory.ELECTRICAL))
        assertEquals("wrench",serviceIconKey("unrecognized-new-icon",ServiceCategory.PLUMBING))
        assertNotEquals(drain.icon,pipe.icon)
    }
    @Test fun customIconUrlsOnlyUseAssetIdsAndTheConfiguredBackend() {
        val id="11111111-1111-4111-8111-111111111111"
        assertEquals("https://example.supabase.co/storage/v1/object/public/service-icons/$id.png",serviceIconAssetUrl("https://example.supabase.co/",id))
        assertNull(serviceIconAssetUrl("https://example.supabase.co","../../private-file"))
        assertNull(serviceIconAssetUrl("https://example.supabase.co","https://attacker.invalid/icon.png"))
        assertNull(serviceIconAssetUrl("http://example.supabase.co",id))
        assertNull(serviceIconAssetUrl("https://example.supabase.co",null))
    }
    @Test fun serviceKeywordsMatchWholeWordsAndPhrases() {
        val electrical = plumber.copy(category="ELECTRICAL", name="Electric team")
        for (query in listOf("electricity", "power", "electrician", "Need POWER today", "fix the socket")) {
            assertTrue(serviceQueryMatches(electrical, query), query)
            assertFalse(serviceQueryMatches(plumber, query), query)
        }
        for (query in listOf("water", "sink", "pipe", "plumber", "my sink is leaking")) assertTrue(serviceQueryMatches(plumber, query), query)
        assertFalse(serviceQueryMatches(plumber, "pipeline"))
        assertFalse(serviceQueryMatches(electrical, "powerful"))
    }

    @Test fun adminKeywordsCanChangeWithoutChangingProviderRecords() {
        val original = ServiceSearchCatalogue.services
        try {
            ServiceSearchCatalogue.services = listOf(SearchService("Drain unblocking", ServiceCategory.PLUMBING, listOf("blocked basin")))
            assertTrue(serviceQueryMatches(plumber, "help with a blocked basin"))
            assertEquals(setOf(ServiceCategory.PLUMBING), ServiceSearchCatalogue.categories("drain unblocking"))
            ServiceSearchCatalogue.services = emptyList()
            assertFalse(serviceQueryMatches(plumber, "blocked basin"))
        } finally { ServiceSearchCatalogue.services = original }
    }
    private val plumber=ServiceProvider(1,"Water Works","","PLUMBING",4.8,5,10,2,"Repairs",0.0,0.001,
        ProviderStatus.AVAILABLE,500,true,10.0,qualificationValidUntil=1000)

    @Test fun emptySearchShowsAvailableProvidersWithoutRequiringTyping() {
        val rows=listOf(plumber,plumber.copy(id=2,status=ProviderStatus.OFFLINE))
        for(query in listOf("","  ")) assertEquals(listOf(1L),serviceMapResults(rows,query,ServiceCategory.ALL,false,SortOption.NEAREST).map{it.id})
        assertTrue(serviceMapResults(rows,"",ServiceCategory.ELECTRICAL,false,SortOption.NEAREST).isEmpty())
    }

    @Test fun openingMapWithoutQueryStillRequiresLocationAndCurrentQualification() {
        val rows=listOf(plumber,plumber.copy(id=2,qualificationValidUntil=100),plumber.copy(id=3,lng=2.0))
        val eligible=nearbyMatches(rows,GeoPoint(0.0,0.0),ServiceCategory.ALL,"",SortOption.NEAREST,100,publicCatalogue=true)
        assertEquals(listOf(1L),serviceMapResults(eligible,"",ServiceCategory.ALL,false,SortOption.NEAREST).map{it.id})
        assertTrue(nearbyMatches(rows,null,ServiceCategory.ALL,"",SortOption.NEAREST,100,publicCatalogue=true).isEmpty())
    }

    @Test fun tradeAliasesFindOnlyTheRequestedService() {
        val electrician=plumber.copy(id=2,category="ELECTRICAL",name="Wiring Works",headline="Plumber recommended us")
        assertTrue(serviceQueryMatches(plumber,"plumber"))
        assertTrue(serviceQueryMatches(plumber,"need a plumber near me"))
        assertFalse(serviceQueryMatches(electrician,"plumber"))
        assertTrue(serviceQueryMatches(electrician,"electrician"))
        assertFalse(serviceQueryMatches(plumber,"zzznomatch"))
    }

    @Test fun unavailableExpiredAndOutOfCoverageProvidersNeverReachNearbySearch() {
        val rows=listOf(plumber,plumber.copy(id=2,status=ProviderStatus.BUSY),
            plumber.copy(id=3,qualificationValidUntil=100),plumber.copy(id=4,lng=2.0),plumber.copy(id=5,isVerified=false))
        val nearby=nearbyMatches(rows,GeoPoint(0.0,0.0),ServiceCategory.ALL,"plumber",SortOption.NEAREST,100,publicCatalogue=true)
        assertEquals(listOf(1L),serviceMapResults(nearby,"plumber",ServiceCategory.ALL,false,SortOption.NEAREST).map {it.id})
        assertTrue(nearby.single().distanceKm in 0.10..0.12)
        assertTrue(nearbyMatches(rows,null,ServiceCategory.ALL,"plumber",SortOption.NEAREST,100,publicCatalogue=true).isEmpty())
    }

    @Test fun mapResultsStayAvailableAndNearestFirstWithRatingFilter() {
        val rows=listOf(plumber.copy(id=2,distanceKm=3.0),plumber.copy(id=1,distanceKm=0.4),
            plumber.copy(id=3,rating=4.2),plumber.copy(id=4,status=ProviderStatus.OFFLINE))
        assertEquals(listOf(1L,2L),serviceMapResults(rows,"plumber",ServiceCategory.ALL,true,SortOption.NEAREST).map {it.id})
    }
}
