package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttendanceRepository
import com.example.data.local.AttendanceWithDetails
import com.example.data.local.ClassFullInfo
import com.example.data.local.DailyScanCount
import com.example.data.local.StudentEntity
import com.example.util.PersianDateUtils
import com.example.util.TxtDownloadResult
import com.example.util.WeekRange
import com.example.util.WeeklyTxtExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReportsUiState(
    val weekOffset: Int = 0,
    val weekRange: WeekRange = PersianDateUtils.getPersianWeekRange(0),
    val allClasses: List<ClassFullInfo> = emptyList(),
    val selectedClassId: Long? = null,
    val records: List<AttendanceWithDetails> = emptyList(),
    val dailyCounts: List<DailyScanCount> = emptyList(),
    val allStudents: List<StudentEntity> = emptyList(),
    val uniquePresentCount: Int = 0,
    val attendanceRatePercent: Int = 0,
    val lastDownload: TxtDownloadResult? = null,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val repository: AttendanceRepository
) : ViewModel() {

    private val weekOffsetFlow = MutableStateFlow(0)
    private val selectedClassIdFlow = MutableStateFlow<Long?>(null)
    private val lastDownloadFlow = MutableStateFlow<TxtDownloadResult?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val queryParams = combine(weekOffsetFlow, selectedClassIdFlow) { offset, classId ->
        PersianDateUtils.getPersianWeekRange(offset) to classId
    }

    private val weeklyRecordsFlow = queryParams.flatMapLatest { (range, classId) ->
        repository.observeWeeklyAttendance(range.startIso, range.endIso, classId)
    }

    private val weeklyDailyCountsFlow = queryParams.flatMapLatest { (range, classId) ->
        repository.observeWeeklyDailyCounts(range.startIso, range.endIso, classId)
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        weekOffsetFlow,
        selectedClassIdFlow,
        repository.allClassesFullInfo,
        weeklyRecordsFlow,
        weeklyDailyCountsFlow,
        repository.students,
        lastDownloadFlow,
        statusMessageFlow
    ) { values ->
        val offset = values[0] as Int
        val selectedClassId = values[1] as Long?
        @Suppress("UNCHECKED_CAST")
        val allClasses = values[2] as List<ClassFullInfo>
        @Suppress("UNCHECKED_CAST")
        val records = values[3] as List<AttendanceWithDetails>
        @Suppress("UNCHECKED_CAST")
        val dailyCounts = values[4] as List<DailyScanCount>
        @Suppress("UNCHECKED_CAST")
        val allStudents = values[5] as List<StudentEntity>
        val lastDownload = values[6] as TxtDownloadResult?
        val statusMessage = values[7] as String?

        val range = PersianDateUtils.getPersianWeekRange(offset)
        val uniquePresent = records.map { it.studentId }.distinct().size
        val rosterSize = allStudents.size.coerceAtLeast(1)
        val rate = (uniquePresent * 100) / rosterSize

        ReportsUiState(
            weekOffset = offset,
            weekRange = range,
            allClasses = allClasses,
            selectedClassId = selectedClassId,
            records = records,
            dailyCounts = dailyCounts,
            allStudents = allStudents,
            uniquePresentCount = uniquePresent,
            attendanceRatePercent = rate,
            lastDownload = lastDownload,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportsUiState()
    )

    fun previousWeek() {
        weekOffsetFlow.value -= 1
    }

    fun nextWeek() {
        if (weekOffsetFlow.value < 0) {
            weekOffsetFlow.value += 1
        }
    }

    fun selectClassFilter(classId: Long?) {
        selectedClassIdFlow.value = classId
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun suggestedTxtFileName(): String {
        val state = uiState.value
        val className = state.allClasses.firstOrNull { it.classId == state.selectedClassId }?.classTitle
        return WeeklyTxtExporter.buildReportFileName(state.weekRange, className)
    }

    private fun buildCurrentReportText(): String {
        val state = uiState.value
        val classLabel = state.allClasses
            .firstOrNull { it.classId == state.selectedClassId }
            ?.let { "${it.chapterTitle} / ${it.sectionTitle} / ${it.classTitle}" }
            ?: "همه کلاس‌های AI"
        return WeeklyTxtExporter.buildWeeklyReportTxt(
            weekRange = state.weekRange,
            classFilterLabel = classLabel,
            records = state.records,
            dailyCounts = state.dailyCounts,
            allStudents = state.allStudents
        )
    }

    fun downloadWeeklyTxt(context: Context) {
        viewModelScope.launch {
            val fileName = suggestedTxtFileName()
            val content = buildCurrentReportText()
            val result = withContext(Dispatchers.IO) {
                WeeklyTxtExporter.downloadTxtToDownloads(context, fileName, content)
            }
            result.fold(
                onSuccess = { downloaded ->
                    lastDownloadFlow.value = downloaded
                    statusMessageFlow.value = "فایل TXT با موفقیت دانلود شد: ${downloaded.displayPath}"
                },
                onFailure = { err ->
                    statusMessageFlow.value = "خطا در دانلود فایل TXT: ${err.localizedMessage}"
                }
            )
        }
    }

    fun saveWeeklyTxtToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val content = buildCurrentReportText()
            val result = withContext(Dispatchers.IO) {
                WeeklyTxtExporter.writeTxtToUri(context, uri, content)
            }
            statusMessageFlow.value = result.fold(
                onSuccess = { "گزارش هفتگی TXT در مسیر انتخابی ذخیره شد." },
                onFailure = { err -> "خطا در ذخیره فایل: ${err.localizedMessage}" }
            )
        }
    }
}
