package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

    // Chapters
    @Query("SELECT * FROM chapters ORDER BY orderIndex ASC, id ASC")
    fun observeChapters(): Flow<List<ChapterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity): Long

    @Query("DELETE FROM chapters WHERE id = :chapterId")
    suspend fun deleteChapter(chapterId: Long)

    @Query("SELECT COUNT(*) FROM chapters")
    suspend fun getChapterCount(): Int

    // Sections
    @Query("SELECT * FROM sections ORDER BY orderIndex ASC, id ASC")
    fun observeAllSections(): Flow<List<SectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSection(section: SectionEntity): Long

    @Query("DELETE FROM sections WHERE id = :sectionId")
    suspend fun deleteSection(sectionId: Long)

    // AI Classes
    @Query("SELECT * FROM ai_classes ORDER BY id ASC")
    fun observeAllClasses(): Flow<List<AiClassEntity>>

    @Query(
        """
        SELECT c.id AS classId, c.title AS classTitle, c.instructor, c.scheduleLabel, c.capacity,
               s.id AS sectionId, s.title AS sectionTitle,
               ch.id AS chapterId, ch.title AS chapterTitle
        FROM ai_classes c
        INNER JOIN sections s ON c.sectionId = s.id
        INNER JOIN chapters ch ON s.chapterId = ch.id
        WHERE c.id = :classId
        LIMIT 1
        """
    )
    fun observeClassFullInfo(classId: Long): Flow<ClassFullInfo?>

    @Query(
        """
        SELECT c.id AS classId, c.title AS classTitle, c.instructor, c.scheduleLabel, c.capacity,
               s.id AS sectionId, s.title AS sectionTitle,
               ch.id AS chapterId, ch.title AS chapterTitle
        FROM ai_classes c
        INNER JOIN sections s ON c.sectionId = s.id
        INNER JOIN chapters ch ON s.chapterId = ch.id
        ORDER BY ch.orderIndex ASC, s.orderIndex ASC, c.id ASC
        """
    )
    fun observeAllClassesFullInfo(): Flow<List<ClassFullInfo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(aiClass: AiClassEntity): Long

    @Query("DELETE FROM ai_classes WHERE id = :classId")
    suspend fun deleteClass(classId: Long)

    // Students
    @Query("SELECT * FROM students ORDER BY id ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY id ASC")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Query("SELECT COUNT(*) FROM students")
    suspend fun getStudentCount(): Int

    @Query(
        """
        SELECT * FROM students
        WHERE UPPER(qrPayload) = UPPER(:code)
           OR UPPER(studentCode) = UPPER(:code)
        LIMIT 1
        """
    )
    suspend fun findStudentByQrOrCode(code: String): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(student: StudentEntity): Long

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudent(studentId: Long)

    // Attendance Records
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAttendance(record: AttendanceRecordEntity): Long

    @Query(
        """
        SELECT * FROM attendance_records
        WHERE classId = :classId AND studentId = :studentId AND dateKey = :dateKey
        LIMIT 1
        """
    )
    suspend fun findExistingAttendance(
        classId: Long,
        studentId: Long,
        dateKey: String
    ): AttendanceRecordEntity?

    @Query("DELETE FROM attendance_records WHERE id = :recordId")
    suspend fun deleteAttendanceRecord(recordId: Long)

    @Query(
        """
        SELECT classId, COUNT(*) AS cnt
        FROM attendance_records
        WHERE dateKey = :dateKey
        GROUP BY classId
        """
    )
    fun observeTodayCountsByClass(dateKey: String): Flow<List<ClassAttendanceCount>>

    @Query(
        """
        SELECT ar.id AS recordId,
               ar.classId AS classId,
               c.title AS classTitle,
               s.title AS sectionTitle,
               ch.title AS chapterTitle,
               st.id AS studentId,
               st.studentCode AS studentCode,
               st.fullName AS studentName,
               st.groupName AS groupName,
               ar.dateKey AS dateKey,
               ar.scannedAtMillis AS scannedAtMillis,
               ar.status AS status
        FROM attendance_records ar
        INNER JOIN students st ON ar.studentId = st.id
        INNER JOIN ai_classes c ON ar.classId = c.id
        INNER JOIN sections s ON c.sectionId = s.id
        INNER JOIN chapters ch ON s.chapterId = ch.id
        WHERE ar.classId = :classId AND ar.dateKey = :dateKey
        ORDER BY ar.scannedAtMillis DESC
        """
    )
    fun observeClassAttendanceForDate(classId: Long, dateKey: String): Flow<List<AttendanceWithDetails>>

    @Query(
        """
        SELECT ar.id AS recordId,
               ar.classId AS classId,
               c.title AS classTitle,
               s.title AS sectionTitle,
               ch.title AS chapterTitle,
               st.id AS studentId,
               st.studentCode AS studentCode,
               st.fullName AS studentName,
               st.groupName AS groupName,
               ar.dateKey AS dateKey,
               ar.scannedAtMillis AS scannedAtMillis,
               ar.status AS status
        FROM attendance_records ar
        INNER JOIN students st ON ar.studentId = st.id
        INNER JOIN ai_classes c ON ar.classId = c.id
        INNER JOIN sections s ON c.sectionId = s.id
        INNER JOIN chapters ch ON s.chapterId = ch.id
        WHERE ar.dateKey BETWEEN :startDateKey AND :endDateKey
          AND (:classId IS NULL OR ar.classId = :classId)
        ORDER BY ar.scannedAtMillis DESC
        """
    )
    fun observeWeeklyAttendance(
        startDateKey: String,
        endDateKey: String,
        classId: Long?
    ): Flow<List<AttendanceWithDetails>>

    @Query(
        """
        SELECT ar.dateKey AS dateKey, COUNT(*) AS cnt
        FROM attendance_records ar
        WHERE ar.dateKey BETWEEN :startDateKey AND :endDateKey
          AND (:classId IS NULL OR ar.classId = :classId)
        GROUP BY ar.dateKey
        ORDER BY ar.dateKey ASC
        """
    )
    fun observeWeeklyDailyCounts(
        startDateKey: String,
        endDateKey: String,
        classId: Long?
    ): Flow<List<DailyScanCount>>
}
