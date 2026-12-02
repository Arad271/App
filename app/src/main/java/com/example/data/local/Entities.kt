package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val orderIndex: Int = 0
)

@Entity(
    tableName = "sections",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chapterId")]
)
data class SectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chapterId: Long,
    val title: String,
    val orderIndex: Int = 0
)

@Entity(
    tableName = "ai_classes",
    foreignKeys = [
        ForeignKey(
            entity = SectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sectionId")]
)
data class AiClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sectionId: Long,
    val title: String,
    val instructor: String = "",
    val scheduleLabel: String = "",
    val capacity: Int = 120
)

@Entity(
    tableName = "students",
    indices = [
        Index(value = ["studentCode"], unique = true),
        Index(value = ["qrPayload"], unique = true)
    ]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentCode: String,
    val qrPayload: String,
    val fullName: String,
    val groupName: String = "گروه الف",
    val phone: String = ""
)

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = AiClassEntity::class,
            parentColumns = ["id"],
            childColumns = ["classId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("classId"),
        Index("studentId"),
        Index("dateKey"),
        Index(value = ["classId", "studentId", "dateKey"], unique = true)
    ]
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val studentId: Long,
    val dateKey: String, // yyyy-MM-dd (Gregorian ISO key for fast range queries)
    val scannedAtMillis: Long = System.currentTimeMillis(),
    val status: String = "حاضر"
)

data class AttendanceWithDetails(
    val recordId: Long,
    val classId: Long,
    val classTitle: String,
    val sectionTitle: String,
    val chapterTitle: String,
    val studentId: Long,
    val studentCode: String,
    val studentName: String,
    val groupName: String,
    val dateKey: String,
    val scannedAtMillis: Long,
    val status: String
)

data class ClassAttendanceCount(
    val classId: Long,
    @ColumnInfo(name = "cnt") val count: Int
)

data class DailyScanCount(
    val dateKey: String,
    @ColumnInfo(name = "cnt") val count: Int
)

data class ClassFullInfo(
    val classId: Long,
    val classTitle: String,
    val instructor: String,
    val scheduleLabel: String,
    val capacity: Int,
    val sectionId: Long,
    val sectionTitle: String,
    val chapterId: Long,
    val chapterTitle: String
)
