package com.homeapp.features.auth

import com.homeapp.features.profile.PersonalDetails
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Signup preferences are areas, never inferred device coordinates. */
data class RegistrationDetails(val firstName:String,val lastName:String,val username:String,val dateOfBirth:String,val sex:String,val locationPreferences:List<String>) {
 fun validated():RegistrationDetails {
  val clean=copy(firstName=firstName.trim(),lastName=lastName.trim(),username=username.trim().lowercase(),locationPreferences=locationPreferences.map{it.trim()}.filter{it.isNotBlank()}.distinct())
  require(clean.firstName.length in 1..40 && clean.lastName.length in 1..40 && clean.fullName.length<=80){"Enter your first and last names (up to 80 characters together)"}
  require(Regex("[a-z0-9_]{3,24}").matches(clean.username)){"Username must have 3-24 letters, numbers or underscores"}
  val birth=runCatching{LocalDate.parse(clean.dateOfBirth)}.getOrNull()?:error("Enter your date of birth as YYYY-MM-DD")
  val today=kotlinx.datetime.Instant.fromEpochSeconds(com.homeapp.core.time.currentTimeEpochSeconds()).toLocalDateTime(TimeZone.UTC).date
  require(birth.year>=1900 && birth<=today){"Enter a valid date of birth"}
  require(clean.sex in listOf("Male","Female")){"Select your sex"}
  require(clean.locationPreferences.size in 1..5 && clean.locationPreferences.all{it.length in 2..80}){"Enter one to five preferred towns or areas, separated by commas"}
  return clean
 }
 val fullName get()=firstName+" "+lastName
 fun personal(email:String)=PersonalDetails(firstName=firstName,lastName=lastName,dateOfBirth=dateOfBirth,gender=sex,emailAddress=email,username=username,locationPreferences=locationPreferences)
}
internal fun validateRegistration(email:String,password:String,confirmation:String,details:RegistrationDetails):RegistrationDetails {
 require(email.length<=254 && Regex("[^ @]+@[^ @]+[.][^ @]+").matches(email)){"Enter a valid email address"}
 require(password.length>=8){"Use at least 8 characters for your password"}
 require(password==confirmation){"Passwords do not match"}
 return details.validated()
}

object RegistrationLocation {
 var areaName: suspend (Double,Double)->String? = {_,_->null}
}
