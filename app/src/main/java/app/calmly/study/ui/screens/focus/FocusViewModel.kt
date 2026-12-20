package app.calmly.study.ui.screens.focus

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.calmly.study.data.prefs.ActiveFocusState
import app.calmly.study.data.prefs.UserSettings
import app.calmly.study.data.repository.StudyRepository
import app.calmly.study.data.repository.TodaySnapshot
import app.calmly.study.focus.AppBlockMonitor
import app.calmly.study.focus.FocusTimerService
import app.calmly.study.focus.InstalledAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FocusViewModel(
    private val context: Context,
    private val repository: StudyRepository,
) : ViewModel() {

    val activeFocus: StateFlow<ActiveFocusState> = repository.prefs.activeFocusFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActiveFocusState(),
    )

    val settings: StateFlow<UserSettings> = repository.prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings(),
    )

    val todaySnapshot: StateFlow<TodaySnapshot> = repository.todaySnapshotFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodaySnapshot(null, emptyList(), emptyList(), 0),
    )

    private val _selectedPresetMin = MutableStateFlow(25)
    val selectedPresetMin: StateFlow<Int> = _selectedPresetMin.asStateFlow()

    private val _strictLockChoice = MutableStateFlow(false)
    val strictLockChoice: StateFlow<Boolean> = _strictLockChoice.asStateFlow()

    private val _selectedTaskKey = MutableStateFlow<String?>(null)
    val selectedTaskKey: StateFlow<String?> = _selectedTaskKey.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    init {
        viewModelScope.launch {
            _strictLockChoice.value = repository.prefs.getSettingsOnce().strictLockDefaultOn
        }
    }

    fun selectPreset(minutes: Int) {
        _selectedPresetMin.value = minutes
    }

    fun selectTaskKey(key: String?) {
        _selectedTaskKey.value = key
    }

    fun setStrictLockChoice(enabled: Boolean) {
        _strictLockChoice.value = enabled
        viewModelScope.launch {
            repository.prefs.setStrictLockDefault(enabled)
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { AppBlockMonitor.listBlockableApps(context) }
            _installedApps.value = apps
        }
    }

    fun saveLockedApps(packages: Set<String>) {
        viewModelScope.launch {
            repository.prefs.setLockedAppPackages(packages)
        }
    }

    fun startSession(
        taskTitle: String,
        examId: Long?,
        topicId: Long?,
        strictLock: Boolean,
    ) {
        FocusTimerService.start(
            context = context,
            durationMinutes = _selectedPresetMin.value,
            taskTitle = taskTitle,
            examId = examId,
            topicId = topicId,
            strictLock = strictLock,
        )
    }

    fun stopUnlockedSession() {
        FocusTimerService.stopIfUnlocked(context)
    }

    companion object {
        fun factory(context: Context, repository: StudyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FocusViewModel(context.applicationContext, repository) as T
                }
            }
    }
}
