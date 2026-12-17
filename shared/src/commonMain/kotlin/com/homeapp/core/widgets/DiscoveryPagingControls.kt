package com.homeapp.core.widgets

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homeapp.data.cloud.DiscoveryState

@Composable
fun DiscoveryPagingControls(state: DiscoveryState<*>,onMore:()->Unit,onRefresh:()->Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=4.dp)) {
        state.error?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            if(state.loading)CircularProgressIndicator(Modifier.size(24.dp))
            else if(state.nextCursor!=null||state.error!=null)TextButton(onClick=onMore){Text(if(state.error!=null)"Retry" else "Load more")}
            else Text("${state.items.size} results",style=MaterialTheme.typography.bodySmall)
            TextButton(enabled=!state.loading,onClick=onRefresh){Text("Refresh")}
        }
    }
}
