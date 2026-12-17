package com.homeapp.features.privacy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.data.cloud.*
import com.homeapp.features.chat.VoiceCalls
import com.homeapp.features.services.map.UserLocation
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*

object PrivacyRuntime {
    const val noticeVersion="2026-12-03-draft"
    const val operatingCountry="Uganda"
    var openPermissions: ()->Unit = {}
    var saveExport: (String, (String?)->Unit)->Unit = {_,done->done("File export is available in the Android app.")}
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun PrivacyCentre(onBack: ()->Unit) {
    androidx.compose.ui.backhandler.BackHandler(onBack=onBack)
    val identity by SupabaseGateway.identity.collectAsState()
    val signedIn=identity!=null && !CloudRuntime.preview
    val scope=rememberCoroutineScope()
    var requests by remember(identity){mutableStateOf<List<JsonObject>>(emptyList())}
    var message by remember{mutableStateOf<String?>(null)}
    var busy by remember{mutableStateOf(false)}
    var requestKind by remember{mutableStateOf<String?>(null)}
    var detail by remember{mutableStateOf("")}
    suspend fun refresh() {requests=SupabaseGateway.read("data_subject_requests?select=id,kind,status,response,created_at,due_at&order=created_at.desc").rows()}
    LaunchedEffect(identity) {if(signedIn) try {refresh()} catch(_: Exception){message="Privacy requests need the updated server. No request has been submitted."}}
    fun action(block:suspend ()->Unit) {scope.launch {busy=true;message=null;try{block()}catch(e: Exception){message=e.message?:"Unable to complete this action"}finally{busy=false}}}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        TextButton(onClick=onBack){Text("Back")}
        Text("Privacy & permissions",style=MaterialTheme.typography.headlineSmall)
        Text("Draft privacy notice · ${PrivacyRuntime.noticeVersion}",color=MaterialTheme.colorScheme.error)
        Text("Operating country: ${PrivacyRuntime.operatingCountry}. The responsible operator's name and privacy contact are pending. This notice is incomplete and does not declare compliance with Uganda's data-protection law or GDPR. Optional AI document processing and marketing are unavailable until a complete notice is published.")
        Text("What the app uses",style=MaterialTheme.typography.titleMedium)
        Text("Account details support sign-in and your profile. Listings, bookings, verification evidence, messages and payment/workspace records support the services you use. Public listings and provider profiles are visible to other users; private records are restricted by account and role.")
        Text("Microphone: requested only when you join a voice call. Audio is sent through LiveKit to the other participant. The app does not record or transcribe calls. Calls stop when the app leaves the foreground.")
        Text("Destinations: optional precise location is used only when you record a waypoint. A saved route is visible to holders of its private invitation until expiry or revocation. Indoor AR uses the camera on the AR screen to recognize your starting marker and track floor points; Hive does not record camera frames. The camera stops when that screen is backgrounded. Outdoor AR is disabled in this build; future geospatial use would involve Google ARCore positioning services.")
        Text("Approximate location: optional, for nearby results, listing pins or explicitly enabled technician sharing. You can browse without sharing it. Map/routing providers can receive your IP address and requested map area or routing coordinates. Location updates stop when the app is backgrounded.")
        Text("Photos: only files you choose are read. Android service-request photos have embedded metadata removed. Property-tour panoramas and GLB files retain their original content and may contain metadata; remove personal metadata before uploading and avoid unnecessary people or documents. Contacts, phone-call logs and background-location permissions are not requested.")
        Text("Chat: legacy messages are not end-to-end encrypted. New encrypted messages require verified devices. The server still sees communication metadata. The current initial implementation has no forward secrecy or key recovery; the stronger protocol upgrade is still being validated.")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={UserLocation.stop();message="Location sharing stopped on this device."}){Text("Stop location")}
            OutlinedButton(onClick={VoiceCalls.media?.disconnect();message="The microphone connection on this device has stopped."}){Text("Stop microphone")}
        }
        OutlinedButton(onClick=PrivacyRuntime.openPermissions){Text("Android permission settings")}
        Text("Service providers & transfers",style=MaterialTheme.typography.titleMedium)
        Text("Supabase hosts account and application data; LiveKit handles call transport. Selected map/routing providers receive map requests. Optional document assistance uses OpenAI only with recorded applicant permission. Storage regions, international transfer safeguards, processor agreements and the final retention periods still require operator review.")
        Text("Optional processing",style=MaterialTheme.typography.titleMedium)
        Text("Marketing and AI document analysis are off by default. They are separate choices, not conditions for basic browsing or messages. Android permissions are device access choices and do not establish a GDPR legal basis.")
        if(signedIn) Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled=!busy,onClick={action{SupabaseGateway.rpc("set_privacy_choice",json("p_purpose" to "DOCUMENT_AI","p_granted" to false,"p_notice_version" to PrivacyRuntime.noticeVersion));message="AI permission withdrawn for future processing."}}){Text("Withdraw AI permission")}
            OutlinedButton(enabled=!busy,onClick={action{SupabaseGateway.rpc("set_privacy_choice",json("p_purpose" to "MARKETING","p_granted" to false,"p_notice_version" to PrivacyRuntime.noticeVersion));message="Marketing permission withdrawn."}}){Text("Stop marketing")}
        }
        Text("Your data rights",style=MaterialTheme.typography.titleMedium)
        Text("You may request access, a portable copy, correction, erasure, restriction or object to processing. Erasure is subject to applicable exceptions such as legally required transaction records. Submitting a request does not mean your account has been deleted. Requests are queued for operator review with a one-calendar-month response deadline; lawful extensions and their reasons must be communicated by the operator.")
        if(signedIn) {
            Button(enabled=!busy,onClick={action{
                val data=SupabaseGateway.rpc("export_my_personal_data").toString()
                PrivacyRuntime.saveExport(data){error->message=error?:"Data copy saved to the file you selected."}
            }}){Text("Download my data copy")}
            Text("The self-service copy contains your own supported records. Encrypted messages remain encrypted; private encryption keys and authentication tokens are excluded. Submit an access request for a complete operator-reviewed response.")
            listOf("ACCESS" to "Request access","PORTABILITY" to "Request portable copy","RECTIFICATION" to "Request correction","ERASURE" to "Request account/data deletion","RESTRICTION" to "Restrict processing","OBJECTION" to "Object to processing").forEach{(kind,label)->
                OutlinedButton(enabled=!busy,onClick={requestKind=kind;detail=""},modifier=Modifier.fillMaxWidth()){Text(label)}
            }
            requests.forEach{r->OutlinedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
                Text(r.string("kind")+" · "+r.string("status"));Text("Response due: "+r.string("due_at").take(10))
                if(r.string("response").isNotBlank())Text(r.string("response"))
            }}}
        } else Text(if(CloudRuntime.preview)"Offline Preview does not submit data-rights requests. Use the live app to manage a live account." else "Sign in to download your supported records or submit and track a privacy request.")
        Text("Retention & complaints",style=MaterialTheme.typography.titleMedium)
        Text("Operational location sharing expires after two minutes. Other account, booking, verification, chat and backup retention periods are not finalized; the operator must publish purpose-specific periods and run deletion procedures. In Uganda, complaints can be submitted to the Personal Data Protection Office through pdpo.go.ug. Other competent authorities may apply depending on your location. The operator's identity and contact must be supplied before public release.")
        message?.let{Text(it,color=MaterialTheme.colorScheme.primary)}
    }
    if(requestKind!=null) AlertDialog(onDismissRequest={if(!busy)requestKind=null},title={Text("Submit privacy request")},text={Column{
        Text("This sends a request to the operator; it does not immediately delete or change your account. Do not include passwords, ID documents or unnecessary sensitive information.")
        OutlinedTextField(detail,{detail=it.take(1000)},label={Text("Details (optional)")},minLines=3)
    }},confirmButton={TextButton(enabled=!busy,onClick={val kind=requestKind!!;action{
        SupabaseGateway.rpc("submit_privacy_request",json("p_kind" to kind,"p_detail" to detail));refresh();requestKind=null;message="Request received for operator review. Your account has not been deleted."
    }}){Text("Submit request")}},dismissButton={TextButton(enabled=!busy,onClick={requestKind=null}){Text("Cancel")}})
}
