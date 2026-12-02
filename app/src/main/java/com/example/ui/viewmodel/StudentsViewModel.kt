package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttendanceRepository
import com.example.data.local.StudentEntity
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PdfGenerationProgress(
    val isRunning: Boolean = false,
    val current: Int = 0,
    val total: Int = 0
)

data class StudentsUiState(
    val students: List<StudentEntity> = emptyList(),
    val filteredStudents: List<StudentEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedGroup: String = "همه",
    val availableGroups: List<String> = listOf("همه", "گروه الف", "گروه ب", "گروه ج", "گروه د"),
    val pdfProgress: PdfGenerationProgress = PdfGenerationProgress(),
    val statusMessage: String? = null
)

class StudentsViewModel(
    private val repository: AttendanceRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedGroupFlow = MutableStateFlow("همه")
    private val pdfProgressFlow = MutableStateFlow(PdfGenerationProgress())
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<StudentsUiState> = combine(
        repository.students,
        searchQueryFlow,
        selectedGroupFlow,
        pdfProgressFlow,
        statusMessageFlow
    ) { allStudents, query, group, progress, message ->
        val groups = buildList {
            add("همه")
            addAll(allStudents.map { it.groupName }.filter { it.isNotBlank() }.distinct())
        }
        val trimmed = query.trim().lowercase()
        val filtered = allStudents.filter { student ->
            val matchesGroup = group == "همه" || student.groupName == group
            val matchesQuery = trimmed.isEmpty() ||
                student.fullName.lowercase().contains(trimmed) ||
                student.studentCode.lowercase().contains(trimmed) ||
                student.qrPayload.lowercase().contains(trimmed) ||
                student.groupName.lowercase().contains(trimmed)
            matchesGroup && matchesQuery
        }
        StudentsUiState(
            students = allStudents,
            filteredStudents = filtered,
            searchQuery = query,
            selectedGroup = group,
            availableGroups = groups,
            pdfProgress = progress,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudentsUiState()
    )

    fun updateSearch(query: String) {
        searchQueryFlow.value = query
    }

    fun selectGroup(group: String) {
        selectedGroupFlow.value = group
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun addStudent(fullName: String, groupName: String, phone: String) {
        if (fullName.isBlank()) return
        viewModelScope.launch {
            val created = repository.addStudent(fullName, groupName, phone)
            statusMessageFlow.value = "دانش‌آموز ${created.fullName} با کد ${created.studentCode} ثبت شد."
        }
    }

    fun updateStudent(student: StudentEntity) {
        if (student.fullName.isBlank()) return
        viewModelScope.launch {
            repository.updateStudent(student)
            statusMessageFlow.value = "مشخصات ${student.fullName} به‌روزرسانی شد."
        }
    }

    fun deleteStudent(studentId: Long) {
        viewModelScope.launch {
            repository.deleteStudent(studentId)
            statusMessageFlow.value = "دانش‌آموز حذف شد."
        }
    }

    fun importNames(rawText: String, groupName: String) {
        viewModelScope.launch {
            val count = repository.importStudentNames(rawText, groupName)
            statusMessageFlow.value = if (count > 0) {
                "$count نام با موفقیت در لیست دانش‌آموزان اعمال شد."
            } else {
                "هیچ نام معتبری برای ورود یافت نشد."
            }
        }
    }

    fun downloadSingleCardPng(context: Context, student: StudentEntity) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                QrCodeGenerator.saveCardPngToDownloads(context, student)
            }
            statusMessageFlow.value = result.fold(
                onSuccess = { path -> "تصویر کارت ذخیره شد: $path" },
                onFailure = { err -> "خطا در ذخیره کارت: ${err.localizedMessage}" }
            )
        }
    }

    fun printSingleCard(context: Context, student: StudentEntity) {
        viewModelScope.launch {
            pdfProgressFlow.value = PdfGenerationProgress(isRunning = true, current = 0, total = 1)
            val fileResult = withContext(Dispatchers.Default) {
                runCatching {
                    QrCodeGenerator.generateMultiCardPdfFile(
                        context = context,
                        students = listOf(student),
                        fileName = "QR_Card_${student.studentCode}.pdf"
                    )
                }
            }
            pdfProgressFlow.value = PdfGenerationProgress()
            fileResult.fold(
                onSuccess = { file ->
                    QrCodeGenerator.printPdfDirectly(context, file, "کارت QR ${student.fullName}")
                },
                onFailure = { err ->
                    statusMessageFlow.value = "خطا در آماده‌سازی چاپ: ${err.localizedMessage}"
                }
            )
        }
    }

    fun exportAllCardsPdf(
        context: Context,
        students: List<StudentEntity>,
        openPrintDialog: Boolean
    ) {
        if (students.isEmpty()) {
            statusMessageFlow.value = "لیست دانش‌آموزان خالی است."
            return
        }
        viewModelScope.launch {
            pdfProgressFlow.value = PdfGenerationProgress(isRunning = true, current = 0, total = students.size)
            val fileResult = withContext(Dispatchers.Default) {
                runCatching {
                    QrCodeGenerator.generateMultiCardPdfFile(
                        context = context,
                        students = students,
                        fileName = "AI_Student_QR_Cards_${students.size}.pdf"
                    ) { cur, tot ->
                        pdfProgressFlow.value = PdfGenerationProgress(isRunning = true, current = cur, total = tot)
                    }
                }
            }
            if (fileResult.isFailure) {
                pdfProgressFlow.value = PdfGenerationProgress()
                statusMessageFlow.value = "خطا در ساخت PDF کارت‌ها: ${fileResult.exceptionOrNull()?.localizedMessage}"
                return@launch
            }
            val pdfFile = fileResult.getOrThrow()
            if (openPrintDialog) {
                pdfProgressFlow.value = PdfGenerationProgress()
                QrCodeGenerator.printPdfDirectly(context, pdfFile, "کارت‌های QR دانش‌آموزان (${students.size} نفر)")
            } else {
                val saved = withContext(Dispatchers.IO) {
                    QrCodeGenerator.savePdfToDownloads(
                        context = context,
                        sourceFile = pdfFile,
                        displayName = "AI_QR_Cards_${students.size}_Students.pdf"
                    )
                }
                pdfProgressFlow.value = PdfGenerationProgress()
                statusMessageFlow.value = saved.fold(
                    onSuccess = { path -> "فایل PDF شامل ${students.size} کارت دانلود شد: $path" },
                    onFailure = { err -> "خطا در دانلود PDF: ${err.localizedMessage}" }
                )
            }
        }
    }
}
