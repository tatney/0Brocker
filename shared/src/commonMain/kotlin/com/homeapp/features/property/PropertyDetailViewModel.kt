package com.homeapp.features.property

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homeapp.data.AppContainer
import com.homeapp.data.model.Property
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Holds a single property loaded by id for the detail screen. */
class PropertyDetailViewModel(
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val propertyId: Long = savedStateHandle.get<Long>("propertyId") ?: 0L
    private val repo = AppContainer.propertyRepository
    val isLoading = kotlinx.coroutines.flow.MutableStateFlow(true)
    val isContacting = kotlinx.coroutines.flow.MutableStateFlow(false)
    val error = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    val property: StateFlow<Property?> =
        repo.observeById(propertyId)
            .onEach { isLoading.value = false }
            .catch { error.value = it.message ?: "Unable to load this listing"; isLoading.value = false; emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isSaved: StateFlow<Boolean> =
        repo.isFavorite(propertyId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun messageOwner(onOpen: (Long) -> Unit) {
        if (isContacting.value) return
        isContacting.value = true
        viewModelScope.launch {
            try {
            val p = property.value ?: return@launch
            val userId = (AppContainer.authRepository.observeSession().first() as? com.homeapp.data.model.AuthState.SignedIn)?.user?.id
                ?: run { error.value = "Sign in to contact the owner"; return@launch }
            runCatching {AppContainer.chatRepository.openOwnerConversation(p.id,userId,p.ownerName)}.onSuccess(onOpen).onFailure {error.value=it.message}
            } finally { isContacting.value = false }
        }
    }

    fun onToggleFavorite() {
        viewModelScope.launch {runCatching {repo.toggleFavorite(propertyId)}.onFailure {error.value=it.message}}
    }
}
