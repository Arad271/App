package com.example.data.local

import com.example.util.PersianDateUtils
import kotlinx.coroutines.flow.Flow

sealed interface ScanOutcome {
    data class CheckedIn(
        val student: StudentEntity,
        val scannedAtMillis: Long
    ) : ScanOutcome

    data class AlreadyCheckedIn(
        val student: StudentEntity,
        val originalScannedAtMillis: Long
    ) : ScanOutcome

    data class UnknownCode(
        val rawValue: String
    ) : ScanOutcome
}

class AttendanceRepository(private val dao: AttendanceDao) {

    val chapters: Flow<List<ChapterEntity>> = dao.observeChapters()
    val sections: Flow<List<SectionEntity>> = dao.observeAllSections()
    val classes: Flow<List<AiClassEntity>> = dao.observeAllClasses()
    val allClassesFullInfo: Flow<List<ClassFullInfo>> = dao.observeAllClassesFullInfo()
    val students: Flow<List<StudentEntity>> = dao.observeAllStudents()

    suspend fun ensureSeeded() {
        SeedDataProvider.seedIfNeeded(dao)
    }

    fun observeClassFullInfo(classId: Long): Flow<ClassFullInfo?> =
        dao.observeClassFullInfo(classId)

    fun observeTodayCountsByClass(dateKey: String = PersianDateUtils.todayIsoKey()): Flow<Map<Long, Int>> =
        dao.observeTodayCountsByClass(dateKey).let { flow ->
            kotlinx.coroutines.flow.flow {
                flow.collect { list ->
                    emit(list.associate { it.classId to it.count })
                }
            }
        }

    fun observeClassAttendanceForDate(
        classId: Long,
        dateKey: String = PersianDateUtils.todayIsoKey()
    ): Flow<List<AttendanceWithDetails>> = dao.observeClassAttendanceForDate(classId, dateKey)

    fun observeWeeklyAttendance(
        startDateKey: String,
        endDateKey: String,
        classId: Long?
    ): Flow<List<AttendanceWithDetails>> =
        dao.observeWeeklyAttendance(startDateKey, endDateKey, classId)

    fun observeWeeklyDailyCounts(
        startDateKey: String,
        endDateKey: String,
        classId: Long?
    ): Flow<List<DailyScanCount>> =
        dao.observeWeeklyDailyCounts(startDateKey, endDateKey, classId)

    suspend fun getAllStudentsOnce(): List<StudentEntity> = dao.getAllStudentsOnce()

    suspend fun recordScanByQr(
        classId: Long,
        rawQr: String,
        dateKey: String = PersianDateUtils.todayIsoKey()
    ): ScanOutcome {
        val cleaned = rawQr.trim()
        if (cleaned.isEmpty()) return ScanOutcome.UnknownCode(rawQr)

        // Support both canonical AI-STU:001 and plain AI-001 or numeric 001/1 formats
        val student = dao.findStudentByQrOrCode(cleaned)
            ?: cleaned.toIntOrNull()?.let { num ->
                val padded = num.toString().padStart(3, '0')
                dao.findStudentByQrOrCode("AI-STU:$padded")
            }
            ?: return ScanOutcome.UnknownCode(cleaned)

        val existing = dao.findExistingAttendance(classId, student.id, dateKey)
        if (existing != null) {
            return ScanOutcome.AlreadyCheckedIn(student, existing.scannedAtMillis)
        }

        val now = System.currentTimeMillis()
        val insertedId = dao.insertAttendance(
            AttendanceRecordEntity(
                classId = classId,
                studentId = student.id,
                dateKey = dateKey,
                scannedAtMillis = now,
                status = "حاضر"
            )
        )
        return if (insertedId == -1L) {
            val dup = dao.findExistingAttendance(classId, student.id, dateKey)
            ScanOutcome.AlreadyCheckedIn(student, dup?.scannedAtMillis ?: now)
        } else {
            ScanOutcome.CheckedIn(student, now)
        }
    }

    suspend fun deleteAttendanceRecord(recordId: Long) {
        dao.deleteAttendanceRecord(recordId)
    }

    // Curriculum CRUD
    suspend fun addChapter(title: String, subtitle: String) {
        val count = dao.getChapterCount()
        dao.insertChapter(
            ChapterEntity(
                title = title.trim(),
                subtitle = subtitle.trim(),
                orderIndex = count + 1
            )
        )
    }

    suspend fun deleteChapter(chapterId: Long) {
        dao.deleteChapter(chapterId)
    }

    suspend fun addSection(chapterId: Long, title: String) {
        dao.insertSection(
            SectionEntity(
                chapterId = chapterId,
                title = title.trim(),
                orderIndex = 10
            )
        )
    }

    suspend fun deleteSection(sectionId: Long) {
        dao.deleteSection(sectionId)
    }

    suspend fun addClass(
        sectionId: Long,
        title: String,
        instructor: String,
        scheduleLabel: String,
        capacity: Int = 120
    ) {
        dao.insertClass(
            AiClassEntity(
                sectionId = sectionId,
                title = title.trim(),
                instructor = instructor.trim(),
                scheduleLabel = scheduleLabel.trim(),
                capacity = capacity
            )
        )
    }

    suspend fun deleteClass(classId: Long) {
        dao.deleteClass(classId)
    }

    // Student CRUD & Bulk Import
    suspend fun addStudent(fullName: String, groupName: String, phone: String): StudentEntity {
        val all = dao.getAllStudentsOnce()
        val maxNum = all.mapNotNull {
            it.studentCode.removePrefix("AI-").toIntOrNull()
        }.maxOrNull() ?: 0
        val nextNum = maxNum + 1
        val padded = nextNum.toString().padStart(3, '0')
        val entity = StudentEntity(
            studentCode = "AI-$padded",
            qrPayload = "AI-STU:$padded",
            fullName = fullName.trim(),
            groupName = groupName.trim().ifEmpty { "گروه الف" },
            phone = phone.trim()
        )
        val id = dao.insertStudent(entity)
        return entity.copy(id = id)
    }

    suspend fun updateStudent(student: StudentEntity) {
        dao.updateStudent(student)
    }

    suspend fun deleteStudent(studentId: Long) {
        dao.deleteStudent(studentId)
    }

    /**
     * Replaces existing student names sequentially (or adds new ones if more than existing)
     * from a newline-separated Persian list of names.
     */
    suspend fun importStudentNames(rawText: String, groupName: String): Int {
        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lines.isEmpty()) return 0

        val existing = dao.getAllStudentsOnce()
        lines.forEachIndexed { index, name ->
            if (index < existing.size) {
                dao.updateStudent(
                    existing[index].copy(
                        fullName = name,
                        groupName = if (groupName.isNotBlank()) groupName.trim() else existing[index].groupName
                    )
                )
            } else {
                addStudent(name, groupName.ifBlank { "گروه الف" }, "")
            }
        }
        return lines.size
    }
}
