package app.calmly.study.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.calmly.study.data.repository.StudyRepository
import app.calmly.study.data.repository.TodaySnapshot
import app.calmly.study.data.repository.TodayTaskItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodayViewModel(private val repository: StudyRepository) : ViewModel() {

    val snapshot: StateFlow<TodaySnapshot> = repository.todaySnapshotFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodaySnapshot(
            nextExam = null,
            todayTasks = emptyList(),
            candidateTasks = emptyList(),
            focusedMinutesToday = 0,
        ),
    )

    fun toggleTask(item: TodayTaskItem) {
        val topicId = item.topicId ?: return
        viewModelScope.launch {
            repository.setTopicCompleted(topicId, !item.isCompleted)
        }
    }

    fun swapTask(slotIndex: Int, replacement: TodayTaskItem) {
        viewModelScope.launch {
            repository.swapTodayTask(slotIndex, replacement.key)
        }
    }

    fun addExam(
        title: String,
        subjectTag: String,
        epochDay: Long,
        accentIndex: Int,
        topics: List<String>,
    ) {
        viewModelScope.launch {
            repository.addExam(title, subjectTag, epochDay, accentIndex, topics)
        }
    }

    companion object {
        fun factory(repository: StudyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TodayViewModel(repository) as T
                }
            }
    }
}
