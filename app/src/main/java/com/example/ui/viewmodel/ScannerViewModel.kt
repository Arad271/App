package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttendanceRepository
import com.example.data.local.AttendanceWithDetails
import com.example.data.local.ClassFullInfo
import com.example.data.local.ScanOutcome
import com.example.data.local.StudentEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScanBannerState(
    val outcome: ScanOutcome,
    val eventId: Long = System.nanoTime()
)

data class ScannerUiState(
    val classInfo: ClassFullInfo? = null,
    val todayRecords: List<AttendanceWithDetails> = emptyList(),
    val allStudents: List<StudentEntity> = emptyList(),
    val lastBanner: ScanBannerState? = null,
    val torchEnabled: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModel(
    private val repository: AttendanceRepository
) : ViewModel() {

    private val activeClassId = MutableStateFlow<Long?>(null)
    private val lastBannerFlow = MutableStateFlow<ScanBannerState?>(null)
    private val torchEnabledFlow = MutableStateFlow(false)

    // Per-QR debounce map so 120 students can be scanned back-to-back instantly
    // while preventing the same card from spamming 30 frames/second
    private val lastScannedTimestamps = HashMap<String, Long>()

    val uiState: StateFlow<ScannerUiState> = combine(
        activeClassId.flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeClassFullInfo(id)
        },
        activeClassId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeClassAttendanceForDate(id)
        },
        repository.students,
        lastBannerFlow,
        torchEnabledFlow
    ) { classInfo, records, students, banner, torch ->
        ScannerUiState(
            classInfo = classInfo,
            todayRecords = records,
            allStudents = students,
            lastBanner = banner,
            torchEnabled = torch
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScannerUiState()
    )

    fun setActiveClass(classId: Long) {
        if (activeClassId.value != classId) {
            activeClassId.value = classId
            lastBannerFlow.value = null
            lastScannedTimestamps.clear()
        }
    }

    fun toggleTorch() {
        torchEnabledFlow.value = !torchEnabledFlow.value
    }

    /**
     * Ultra-fast camera callback entry point. Returns true if the scan was accepted for processing
     * (passes per-code 1500ms debounce so another student's QR scans with 0ms wait).
     */
    fun onQrDetectedFromCamera(rawValue: String, onOutcomeReady: (ScanOutcome) -> Unit = {}) {
        val normalized = rawValue.trim()
        if (normalized.isEmpty()) return

        val now = System.currentTimeMillis()
        val lastSeen = synchronized(lastScannedTimestamps) {
            val prev = lastScannedTimestamps[normalized]
            if (prev != null && (now - prev) < 1500L) {
                return
            }
            lastScannedTimestamps[normalized] = now
            prev
        }
        @Suppress("UNUSED_VARIABLE")
        val ignored = lastSeen

        processCodeInternal(normalized, onOutcomeReady)
    }

    fun onManualCheckIn(codeOrPayload: String, onOutcomeReady: (ScanOutcome) -> Unit = {}) {
        processCodeInternal(codeOrPayload.trim(), onOutcomeReady)
    }

    private fun processCodeInternal(code: String, onOutcomeReady: (ScanOutcome) -> Unit) {
        val classId = activeClassId.value ?: return
        viewModelScope.launch {
            val outcome = repository.recordScanByQr(classId, code)
            lastBannerFlow.value = ScanBannerState(outcome = outcome)
            onOutcomeReady(outcome)
        }
    }

    fun deleteAttendanceRecord(recordId: Long) {
        viewModelScope.launch {
            repository.deleteAttendanceRecord(recordId)
        }
    }

    fun clearBanner() {
        lastBannerFlow.value = null
    }
}
