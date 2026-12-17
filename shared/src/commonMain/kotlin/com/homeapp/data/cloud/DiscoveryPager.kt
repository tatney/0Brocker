package com.homeapp.data.cloud

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.*

data class DiscoveryPage<T>(val items: List<T>,val nextCursor: String?)
data class DiscoveryState<T>(val items: List<T> = emptyList(),val nextCursor: String?=null,val loading: Boolean=false,val error: String?=null,val started: Boolean=false)

/** Each screen owns a pager. New searches/account/area changes cancel and discard old responses. */
class DiscoveryPager<T>(private val scope: CoroutineScope,private val id: (T)->Long) {
    private val mutable=MutableStateFlow(DiscoveryState<T>())
    val state=mutable.asStateFlow()
    private var job: Job?=null
    private var generation=0
    private var fetch: (suspend (String?)->DiscoveryPage<T>)?=null
    fun reset(loader: suspend (String?)->DiscoveryPage<T>) {
        generation++;job?.cancel();job=null;fetch=loader;mutable.value=DiscoveryState();loadMore()
    }
    fun refresh() {fetch?.let {reset(it)}}
    fun loadMore() {
        val loader=fetch?:return;val before=mutable.value
        if(before.loading||(before.started&&before.nextCursor==null))return
        val version=generation;mutable.value=before.copy(loading=true,error=null)
        job=scope.launch {
            try {
                val page=loader(before.nextCursor)
                check(page.nextCursor==null||page.nextCursor!=before.nextCursor) {"Search could not advance. Refresh and try again."}
                if(version==generation)mutable.value=DiscoveryState((before.items+page.items).distinctBy(id),page.nextCursor,started=true)
            }catch(e:CancellationException){throw e}
            catch(e:Exception){if(version==generation)mutable.value=before.copy(error=e.message?:"Search unavailable. Please retry.")}
        }
    }
}

internal suspend fun <T> discoveryPage(kind:String,query:String,filters:JsonObject,cursor:String?,map:(JsonObject)->T):DiscoveryPage<T> {
    val response=SupabaseGateway.discoveryPage(kind,query,filters,cursor)
    val rows=response["items"] as? JsonArray ?: error("Invalid search response. Please retry.")
    return DiscoveryPage(rows.map{map(it.jsonObject)},response["next_cursor"]?.takeUnless{it is JsonNull}?.toString())
}
