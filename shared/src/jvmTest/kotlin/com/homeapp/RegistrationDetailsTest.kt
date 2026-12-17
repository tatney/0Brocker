package com.homeapp.features.auth

import kotlin.test.*
class RegistrationDetailsTest {
 private val details=RegistrationDetails(" Alice "," Example ","ALICE_1","1999-04-02","Female",listOf(" Kampala ","Entebbe","Kampala"))
 @Test fun normalizesNamesUsernameAndAreas(){val clean=validateRegistration("qa@example.test","password123","password123",details);assertEquals("Alice Example",clean.fullName);assertEquals("alice_1",clean.username);assertEquals(listOf("Kampala","Entebbe"),clean.locationPreferences);assertEquals("alice_1",clean.personal("qa@example.test").username)}
 @Test fun rejectsMismatchInvalidDatesAndIncompleteRegistration(){
  assertFailsWith<IllegalArgumentException>{validateRegistration("qa@example.test","password123","different",details)}
  assertFailsWith<IllegalArgumentException>{details.copy(username="bad space").validated()}
  assertFails{details.copy(dateOfBirth="2099-01-01").validated()}
  assertFails{details.copy(dateOfBirth="1999-02-30").validated()}
  assertFails{details.copy(locationPreferences=emptyList()).validated()}
  assertFails{details.copy(sex="").validated()}
  assertFails{details.copy(sex="Other").validated()}
 }
}
