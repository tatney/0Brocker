package com.homeapp.features.property
import com.homeapp.features.profile.*
import com.homeapp.features.services.booking2.*
import com.homeapp.features.services.map.GeoPoint
import kotlin.test.*
class SavedPlacesTest {
 @Test fun serviceGoesToSavedHomeWhileCustomerIsAtWork(){val work=GeoPoint(.35,32.6);val home=RequestUiState(savedPlaceLabel="Home",destinationLat=.4,destinationLng=32.7);assertEquals(GeoPoint(.4,32.7),requestDestination(home,work));assertEquals(work,requestDestination(RequestUiState(),work));assertEquals(GeoPoint(.4,32.7),requestDestination(home,null))}
 @Test fun invalidSavedPinNeverFallsBackToCurrentLocation(){assertNull(requestDestination(RequestUiState(savedPlaceLabel="Home"),GeoPoint(1.0,1.0)));assertNull(requestDestination(RequestUiState(savedPlaceLabel="Home",destinationLat=Double.NaN,destinationLng=1.0),GeoPoint(1.0,1.0)))}
 @Test fun detailsRejectBadDatesAndAddresses(){val valid=PersonalDetails("Ada","Lovelace","1990-01-01","Female","ada@example.invalid",listOf(SavedPlace("home","Home","Home address",.4,32.7)),username="ada_lovelace");PersonalDetailsStore.validate(valid);assertFailsWith<IllegalArgumentException>{PersonalDetailsStore.validate(valid.copy(emailAddress="invalid"))};assertFails{PersonalDetailsStore.validate(valid.copy(dateOfBirth="2999-01-01"))};assertFailsWith<IllegalArgumentException>{PersonalDetailsStore.validate(valid.copy(places=listOf(valid.places.first().copy(latitude=95.0))))}}
}
