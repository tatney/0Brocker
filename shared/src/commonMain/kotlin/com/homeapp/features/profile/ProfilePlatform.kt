package com.homeapp.features.profile

import com.homeapp.data.cloud.ServicePhoto

object ProfilePlatform {
    var pickPhoto: ((ServicePhoto?, String?) -> Unit) -> Unit = { it(null,"Photo selection is available in the Android app.") }
    var savePhoto: suspend (Long, ServicePhoto) -> String = { _, _ -> error("Photo storage is unavailable on this device") }
    var removePhoto: suspend (String) -> Unit = {}
    var saveNin: suspend (Long, String) -> Unit = { _, _ -> error("Secure identity storage is unavailable on this device") }
    var removePrivateFiles: suspend (List<String>) -> Unit = {}
    var clearAccount: suspend (Long) -> Unit = {}
    var openAccessibility: () -> Unit = {}
}

object ProfileValidation {
    fun name(value: String): String = value.trim().also { require(it.length in 2..80) { "Enter a name between 2 and 80 characters" } }
    fun phone(value: String): String = value.trim().also { require(it.isBlank() || Regex("[+0-9 ()-]{7,24}").matches(it)) { "Enter a valid phone number" } }
    fun nin(value: String): String = value.trim().uppercase().also { require(Regex("[A-Z0-9]{14}").matches(it)) { "Enter the 14 letters and numbers on your Ugandan National ID" } }
}
