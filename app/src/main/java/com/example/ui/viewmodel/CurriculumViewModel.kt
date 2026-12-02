package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiClassEntity
import com.example.data.local.AttendanceRepository
import com.example.data.local.ChapterEntity
import com.example.data.local.SectionEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CurriculumUiState(
    val chapters: List<ChapterEntity> = emptyList(),
    val selectedChapterId: Long? = null,
    val sections: List<SectionEntity> = emptyList(),
    val classesBySection: Map<Long, List<AiClassEntity>> = emptyMap(),
    val todayCountsByClass: Map<Long, Int> = emptyMap(),
    val totalStudentCount: Int = 120,
    val totalTodayScans: Int = 0
)

class CurriculumViewModel(
    private val repository: AttendanceRepository
) : ViewModel() {

    private val selectedChapterIdFlow = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<CurriculumUiState> = combine(
        repository.chapters,
        repository.sections,
        repository.classes,
        repository.observeTodayCountsByClass(),
        repository.students,
        selectedChapterIdFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val chapters = values[0] as List<ChapterEntity>
        @Suppress("UNCHECKED_CAST")
        val allSections = values[1] as List<SectionEntity>
        @Suppress("UNCHECKED_CAST")
        val allClasses = values[2] as List<AiClassEntity>
        @Suppress("UNCHECKED_CAST")
        val todayCounts = values[3] as Map<Long, Int>
        @Suppress("UNCHECKED_CAST")
        val students = values[4] as List<*>
        val chosenChapterId = values[5] as Long?

        val activeChapterId = chosenChapterId?.takeIf { id -> chapters.any { it.id == id } }
            ?: chapters.firstOrNull()?.id

        val filteredSections = if (activeChapterId != null) {
            allSections.filter { it.chapterId == activeChapterId }
        } else {
            emptyList()
        }

        val classesMap = allClasses.groupBy { it.sectionId }

        CurriculumUiState(
            chapters = chapters,
            selectedChapterId = activeChapterId,
            sections = filteredSections,
            classesBySection = classesMap,
            todayCountsByClass = todayCounts,
            totalStudentCount = students.size,
            totalTodayScans = todayCounts.values.sum()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CurriculumUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectChapter(chapterId: Long) {
        selectedChapterIdFlow.value = chapterId
    }

    fun addChapter(title: String, subtitle: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addChapter(title, subtitle)
        }
    }

    fun deleteChapter(chapterId: Long) {
        viewModelScope.launch {
            repository.deleteChapter(chapterId)
        }
    }

    fun addSection(chapterId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addSection(chapterId, title)
        }
    }

    fun deleteSection(sectionId: Long) {
        viewModelScope.launch {
            repository.deleteSection(sectionId)
        }
    }

    fun addClass(sectionId: Long, title: String, instructor: String, scheduleLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addClass(sectionId, title, instructor, scheduleLabel, capacity = 120)
        }
    }

    fun deleteClass(classId: Long) {
        viewModelScope.launch {
            repository.deleteClass(classId)
        }
    }
}
