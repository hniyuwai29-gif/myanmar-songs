package com.myanmarsongs.player.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myanmarsongs.player.core.data.local.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class FavoritesViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    private val favoriteDao = database.favoriteDao()
    val error = MutableStateFlow(false)
    private val favoritesLoaded = MutableStateFlow(false)
    private val recentLoaded = MutableStateFlow(false)
    val loading = combine(favoritesLoaded, recentLoaded) { a, b -> !a || !b }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val favorites = favoriteDao.observeFavorites()
        .onEach { favoritesLoaded.value = true }
        .catch { if (it is CancellationException) throw it; favoritesLoaded.value = true; error.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recent = database.recentlyPlayedDao().observeRecentlyPlayed(100)
        .onEach { recentLoaded.value = true }
        .catch { if (it is CancellationException) throw it; recentLoaded.value = true; error.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
 
    fun toggle(audioId: Long) {
        viewModelScope.launch {
            try {
                favoriteDao.toggleFavorite(audioId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error.value = true
            }
        }
    }
}
