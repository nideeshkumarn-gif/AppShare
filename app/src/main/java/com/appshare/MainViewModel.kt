package com.appshare

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingInstall(val uri: Uri, val name: String)

data class UiState(
    val loading: Boolean = true,
    val apps: List<AppInfo> = emptyList(),
    val query: String = "",
    val showSystem: Boolean = false,
    val selected: Set<String> = emptySet(),
    val busyText: String? = null,
    val message: String? = null,
    val pendingInstall: PendingInstall? = null,
    val needsInstallPermission: Boolean = false,
) {
    val visibleApps: List<AppInfo>
        get() = apps.filter { it.isSystem == showSystem }
            .filter {
                query.isBlank() ||
                    it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }

    val selectedApps: List<AppInfo> get() = apps.filter { it.packageName in selected }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = it.apps.isEmpty()) }
        val apps = AppRepository.loadApps(getApplication())
        _state.update { s -> s.copy(loading = false, apps = apps, selected = s.selected.filter { p -> apps.any { it.packageName == p } }.toSet()) }
    }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun setShowSystem(show: Boolean) = _state.update { it.copy(showSystem = show) }

    fun toggle(pkg: String) = _state.update {
        it.copy(selected = if (pkg in it.selected) it.selected - pkg else it.selected + pkg)
    }

    fun selectAllVisible() = _state.update { s -> s.copy(selected = s.selected + s.visibleApps.map { it.packageName }) }
    fun clearSelection() = _state.update { it.copy(selected = emptySet()) }
    fun consumeMessage() = _state.update { it.copy(message = null) }

    fun share(activity: Activity, target: ShareTarget) {
        val apps = _state.value.selectedApps
        if (apps.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(busyText = if (apps.size == 1) "Preparing ${apps.first().label}…" else "Preparing ${apps.size} apps…") }
            val error = try {
                val uris = ApkExporter.export(activity, apps)
                Sharer.share(activity, uris, target)
            } catch (e: Exception) {
                "Couldn't prepare the APKs: ${e.message}"
            }
            _state.update { it.copy(busyText = null, message = error) }
        }
    }

    // ---- Receiving side ----

    fun offerInstall(uri: Uri) {
        val name = runCatching { ApkInstaller.displayName(getApplication(), uri) }.getOrDefault("this app")
        _state.update { it.copy(pendingInstall = PendingInstall(uri, name)) }
    }

    fun dismissInstall() = _state.update { it.copy(pendingInstall = null, needsInstallPermission = false) }

    /** The user went to Settings to allow installs; ask again when they come back. */
    fun confirmInstallLater() = _state.update { it.copy(needsInstallPermission = false) }

    fun confirmInstall() {
        val pending = _state.value.pendingInstall ?: return
        if (!ApkInstaller.canInstall(getApplication())) {
            _state.update { it.copy(needsInstallPermission = true) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(pendingInstall = null, needsInstallPermission = false, busyText = "Reading ${pending.name}…") }
            val error = ApkInstaller.install(getApplication(), pending.uri)
            _state.update { it.copy(busyText = null, message = error) }
        }
    }
}
