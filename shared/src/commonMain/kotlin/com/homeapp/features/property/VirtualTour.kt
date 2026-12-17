package com.homeapp.features.property

/** Keep in sync with public.valid_property_tour_url. Links open in the system browser. */
fun validVirtualTourUrl(value: String): Boolean = value.length <= 2048 && Regex("^https://(my[.]matterport[.]com|kuula[.]co|tours[.]cloudpano[.]com)/[-A-Za-z0-9/?#=&._~%+]+$").matches(value)
fun virtualTourError(value: String): String? = if (value.isBlank() || validVirtualTourUrl(value.trim())) null else "Use a public HTTPS tour link from my.matterport.com, kuula.co or tours.cloudpano.com (up to 2048 characters)."
