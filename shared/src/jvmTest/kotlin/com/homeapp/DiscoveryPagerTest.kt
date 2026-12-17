package com.homeapp

import com.homeapp.data.cloud.*
import kotlinx.coroutines.*
import kotlin.test.*

class DiscoveryPagerTest {
    @Test fun pagesAppendDeduplicateAndRetryWithoutDiscardingLoadedRows()=runBlocking {
        val pager=DiscoveryPager<Long>(this){it};var fail=true
        pager.reset {cursor->if(cursor==null)DiscoveryPage(listOf(1L,2L),"next") else {
            if(fail){fail=false;error("Temporary failure")};DiscoveryPage(listOf(2L,3L),null)
        }}
        yield();assertEquals(listOf(1L,2L),pager.state.value.items)
        pager.loadMore();yield();assertNotNull(pager.state.value.error);assertEquals(listOf(1L,2L),pager.state.value.items)
        pager.loadMore();yield();assertEquals(listOf(1L,2L,3L),pager.state.value.items);assertNull(pager.state.value.nextCursor)
    }
    @Test fun accountOrSearchResetDiscardsAnOlderInflightResponse()=runBlocking {
        val pager=DiscoveryPager<Long>(this){it};val release=CompletableDeferred<Unit>()
        pager.reset {withContext(NonCancellable){release.await()};DiscoveryPage(listOf(1L),null)}
        yield();pager.reset {DiscoveryPage(listOf(9L),null)};yield();release.complete(Unit);yield()
        assertEquals(listOf(9L),pager.state.value.items)
    }
    @Test fun repeatedCursorFailsWithoutLoopingAndRetryDelayHonoursServerBudget()=runBlocking {
        val pager=DiscoveryPager<Long>(this){it}
        pager.reset {DiscoveryPage(listOf(1L),"same")};yield();pager.loadMore();yield()
        assertNotNull(pager.state.value.error);assertEquals(listOf(1L),pager.state.value.items)
        assertEquals(20000,cloudRefreshDelay(0,0));assertEquals(60000,cloudRefreshDelay(1,60))
        assertEquals(86400000,cloudRefreshDelay(2,86400))
    }
}
