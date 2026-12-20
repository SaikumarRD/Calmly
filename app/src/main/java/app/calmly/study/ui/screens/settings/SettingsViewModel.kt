package app.calmly.study.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.calmly.study.data.prefs.UserSettings
import app.calmly.study.data.repository.StudyRepository
import app.calmly.study.focus.AppBlockMonitor
import app.calmly.study.focus.InstalledAppItem
import app.calmly.study.notifications.NotificationChannels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val context: Context,
    private val repository: StudyRepository,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings(),
    )

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setUseDynamicColor(enabled) }
    }

    fun setPastelPalette(index: Int) {
        viewModelScope.launch { repository.prefs.setPastelPalette(index) }
    }

    fun setMorningSummaryEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setMorningSummaryEnabled(enabled) }
    }

    fun setMorningTime(hour: Int, minute: Int) {
        viewModelScope.launch { repository.prefs.setMorningTime(hour, minute) }
    }

    fun setMilestoneRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setMilestoneRemindersEnabled(enabled) }
    }

    fun setTimerSoundUri(uri: String) {
        viewModelScope.launch {
            repository.prefs.setTimerSoundUri(uri)
            NotificationChannels.ensureTimerDoneChannel(context, uri)
        }
    }

    fun setReminderSoundUri(uri: String) {
        viewModelScope.launch {
            repository.prefs.setReminderSoundUri(uri)
            NotificationChannels.ensureRemindersChannel(context, uri)
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = withContext(Dispatchers.IO) {
                AppBlockMonitor.listBlockableApps(context)
            }
        }
    }

    fun saveLockedApps(packages: Set<String>) {
        viewModelScope.launch { repository.prefs.setLockedAppPackages(packages) }
    }

    companion object {
        fun factory(context: Context, repository: StudyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(context.applicationContext, repository) as T
                }
            }
    }
}
