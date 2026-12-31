package com.example.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.repository.ProjectRepository
import com.example.data.repository.RecentImagesRepository
import com.example.data.repository.SettingsRepository
import com.example.data.update.UpdateCheckResult
import com.example.data.update.UpdateChecker
import com.example.domain.model.AppSettings
import com.example.domain.model.ContrastMode
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimeLapseQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class UpdateAvailable(val version: String, val downloadUrl: String) : UpdateUiState
    data object Unavailable : UpdateUiState
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository.getInstance(application)
    private val recentImagesRepository = RecentImagesRepository.getInstance(application)
    private val projectRepository = ProjectRepository.getInstance(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setContrastMode(mode: ContrastMode) {
        viewModelScope.launch {
            settingsRepository.setContrastMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDynamicColor(enabled)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setKeepScreenOn(enabled)
        }
    }

    fun setDefaultOpacity(opacity: Float) {
        viewModelScope.launch {
            settingsRepository.setDefaultOpacity(opacity)
        }
    }

    fun setHideControlsOnStart(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHideControlsOnStart(enabled)
        }
    }

    fun setTimeLapseIntervalSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsRepository.setTimeLapseIntervalSeconds(seconds)
        }
    }

    fun setTimeLapseQuality(quality: TimeLapseQuality) {
        viewModelScope.launch {
            settingsRepository.setTimeLapseQuality(quality)
        }
    }

    fun setTimeLapseIncludeOverlay(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTimeLapseIncludeOverlay(enabled)
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoCheckUpdates(enabled)
        }
    }

    fun checkForUpdates() {
        if (BuildConfig.GITHUB_REPO.isBlank()) return
        if (_updateState.value is UpdateUiState.Checking) return
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            settingsRepository.setLastUpdateCheckEpochMs(System.currentTimeMillis())
            val result = UpdateChecker.checkForUpdate(
                githubRepo = BuildConfig.GITHUB_REPO,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            _updateState.value = when (result) {
                is UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate
                is UpdateCheckResult.UpdateAvailable -> UpdateUiState.UpdateAvailable(
                    version = result.version,
                    downloadUrl = result.downloadUrl
                )
                is UpdateCheckResult.Unavailable -> UpdateUiState.Unavailable
            }
        }
    }

    fun clearRecentImages() {
        viewModelScope.launch {
            recentImagesRepository.clearAllRecentImages()
        }
    }

    fun deleteAllProjects() {
        viewModelScope.launch {
            projectRepository.deleteAllProjects()
        }
    }
}
