package com.vornway.apkshare

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppsState(
    val apps: List<InstalledApp>? = null,
    val query: String = "",
    val showSystem: Boolean = false,
    val busyPackage: String? = null,
) {
    val visible: List<InstalledApp>
        get() = apps.orEmpty().filter { app ->
            (showSystem || !app.isSystem) &&
                (query.isBlank() ||
                    app.label.contains(query.trim(), ignoreCase = true) ||
                    app.packageName.contains(query.trim(), ignoreCase = true))
        }
}

sealed interface AppsEvent {
    data class Share(val intent: Intent) : AppsEvent
    data class Message(val text: Int) : AppsEvent
}

class AppsViewModel(application: Application) : AndroidViewModel(application) {
    private val state = MutableStateFlow(AppsState())
    val uiState: StateFlow<AppsState> = state.asStateFlow()
    private val eventChannel = Channel<AppsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                loadInstalledApps(getApplication<Application>().packageManager)
            }
            state.update { it.copy(apps = apps) }
        }
    }

    fun search(query: String) = state.update { it.copy(query = query) }

    fun toggleSystem() = state.update { it.copy(showSystem = !it.showSystem) }

    fun share(app: InstalledApp) = run(app) {
        AppsEvent.Share(shareIntent(getApplication(), app))
    }

    fun save(app: InstalledApp) = run(app) {
        saveToDownloads(getApplication(), app)
        AppsEvent.Message(R.string.saved)
    }

    private fun run(app: InstalledApp, work: () -> AppsEvent) {
        if (state.value.busyPackage != null) return
        state.update { it.copy(busyPackage = app.packageName) }
        viewModelScope.launch {
            val event = withContext(Dispatchers.IO) {
                runCatching(work).getOrElse { AppsEvent.Message(R.string.failed) }
            }
            state.update { it.copy(busyPackage = null) }
            eventChannel.send(event)
        }
    }
}
