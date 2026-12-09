package com.homeapp.features.property

import kotlin.test.*
import kotlinx.serialization.json.*

class VirtualTourTest {
 @Test fun onlySupportedHttpsLinksAreAccepted() {
  for (url in listOf("https://my.matterport.com/show/?m=abc123", "https://kuula.co/share/collection/abc", "https://tours.cloudpano.com/abc")) assertTrue(validVirtualTourUrl(url), url)
  for (url in listOf("javascript:alert(1)", "http://kuula.co/share/abc", "https://kuula.co.evil.test/share/abc", "https://evil@kuula.co/share/abc", "https://kuula.co:443/share/abc", "https://kuula.co/", "https://kuula.co/share/a\nb", "https://kuula.co/" + "a".repeat(2048))) assertFalse(validVirtualTourUrl(url), url)
 }
 @Test fun publicationIncludesTrimmedTourAndEmptyRemovesIt() {
  val link = "https://kuula.co/share/abc"
  assertEquals(link, PostPropertyUiState(virtualTourUrl = " $link ").publicationDraft(1000)["virtual_tour_url"]?.jsonPrimitive?.content)
  assertEquals(JsonNull, PostPropertyUiState().publicationDraft(1000)["virtual_tour_url"])
  assertNull(virtualTourError(""))
  assertNotNull(virtualTourError("https://example.com/tour"))
 }
}
