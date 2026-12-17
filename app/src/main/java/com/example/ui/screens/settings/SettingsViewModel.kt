package com.example.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.monitoring.RuntimeMetricsMonitor
import com.example.core.monitoring.RuntimeMetricsSnapshot
import com.example.data.local.ServerHealthEntity
import com.example.data.remote.firebase.CloudSyncState
import com.example.data.repository.AnimeRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.AudioTrackType
import com.example.domain.model.UserAgentProfile
import com.example.domain.model.WatchStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConnectionDiagnosticState(
    val isTesting: Boolean = false,
    val message: String? = null,
)

class SettingsViewModel(
    private val repository: AnimeRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val stats: StateFlow<WatchStats> = repository.watchStatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WatchStats())

    val serverHealth: StateFlow<List<ServerHealthEntity>> = repository.serverHealthFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cacheSizeMb = MutableStateFlow(0.0)
    val cacheSizeMb: StateFlow<Double> = _cacheSizeMb.asStateFlow()

    val runtimeMetrics: StateFlow<RuntimeMetricsSnapshot> = RuntimeMetricsMonitor
        .observeMetrics(intervalMs = 2000L)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2000),
            initialValue = RuntimeMetricsMonitor.sampleOnce(),
        )

    private val _diagnostic = MutableStateFlow(ConnectionDiagnosticState())
    val diagnostic: StateFlow<ConnectionDiagnosticState> = _diagnostic.asStateFlow()

    val cloudSyncState: StateFlow<CloudSyncState> = repository.cloudSyncState
        ?: MutableStateFlow<CloudSyncState>(CloudSyncState.Idle).asStateFlow()

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeMb.value = repository.getCacheSizeMb()
        }
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            repository.syncCloudNow()
        }
    }

    suspend fun prepareForSignOut() {
        repository.preferences.setAuthSkipped(false)
        repository.prepareForSignOut()
    }

    suspend fun clearSkippedAuthOnSignIn() {
        repository.preferences.setAuthSkipped(false)
    }

    fun setThemePreset(id: String) {
        viewModelScope.launch {
            repository.preferences.updateThemePreset(id)
            repository.notifySettingsChanged()
        }
    }

    fun setCompactGrid(compact: Boolean) {
        viewModelScope.launch {
            repository.preferences.updateCompactGrid(compact)
            repository.notifySettingsChanged()
        }
    }

    fun setPreferredAudio(audio: AudioTrackType) {
        viewModelScope.launch {
            repository.preferences.updatePreferredAudio(audio)
            repository.notifySettingsChanged()
        }
    }

    fun setPreferredServer(server: String) {
        viewModelScope.launch {
            repository.preferences.updatePreferredServer(server)
            repository.notifySettingsChanged()
        }
    }

    fun setSeekSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.preferences.updateSeekSeconds(seconds)
            repository.notifySettingsChanged()
        }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.updateAutoPlayNext(enabled)
            repository.notifySettingsChanged()
        }
    }

    fun setUserAgentProfile(profile: UserAgentProfile) {
        viewModelScope.launch { repository.preferences.updateUserAgentProfile(profile) }
    }

    fun setBaseUrl(url: String) {
        viewModelScope.launch {
            val saved = repository.preferences.updateBaseUrl(url)
            _diagnostic.update {
                if (saved) {
                    it.copy(message = "Dominio base HTTPS guardado.")
                } else {
                    it.copy(message = "URL rechazada: exige esquema https:// y host público.")
                }
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearAllCache()
            _cacheSizeMb.value = repository.getCacheSizeMb()
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearWatchHistory() }
    }

    fun clearLibrary() {
        viewModelScope.launch { repository.clearSavedLibrary() }
    }

    fun clearServerHealth() {
        viewModelScope.launch {
            repository.clearServerHealth()
            refreshCacheSize()
        }
    }

    fun testScraperConnection() {
        viewModelScope.launch {
            _diagnostic.update { ConnectionDiagnosticState(isTesting = true, message = null) }
            val result = repository.testConnection()
            _diagnostic.update {
                result.fold(
                    onSuccess = { count ->
                        ConnectionDiagnosticState(
                            isTesting = false,
                            message = "Conexión OK: $count títulos extraídos en catálogo.",
                        )
                    },
                    onFailure = { err ->
                        ConnectionDiagnosticState(
                            isTesting = false,
                            message = err.message ?: "Error de conexión",
                        )
                    },
                )
            }
            refreshCacheSize()
        }
    }

    companion object {
        fun factory(repository: AnimeRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(repository) as T
                }
            }
    }
}
