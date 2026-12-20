package app.calmly.study.ui.screens.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.calmly.study.data.repository.ExamWithTopics
import app.calmly.study.data.repository.StudyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExamsViewModel(private val repository: StudyRepository) : ViewModel() {

    val exams: StateFlow<List<ExamWithTopics>> = repository.examsWithTopicsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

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

    fun deleteExam(examId: Long) {
        viewModelScope.launch { repository.deleteExam(examId) }
    }

    fun addTopic(examId: Long, title: String) {
        viewModelScope.launch { repository.addTopic(examId, title) }
    }

    fun toggleTopic(topicId: Long, completed: Boolean) {
        viewModelScope.launch { repository.setTopicCompleted(topicId, completed) }
    }

    fun deleteTopic(topicId: Long) {
        viewModelScope.launch { repository.deleteTopic(topicId) }
    }

    companion object {
        fun factory(repository: StudyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ExamsViewModel(repository) as T
                }
            }
    }
}
