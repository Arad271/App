package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChapterEntity::class,
        SectionEntity::class,
        AiClassEntity::class,
        StudentEntity::class,
        AttendanceRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hozoornegar_ai_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object SeedDataProvider {

    private val firstNames = listOf(
        "امیرحسین", "فاطمه", "محمدمهدی", "زهرا", "علیرضا", "سارا", "پارسا", "مریم",
        "کیان", "نگار", "رضا", "هستی", "آرمین", "نیلوفر", "سبحان", "یاسمن",
        "حسین", "مهسا", "عرشیا", "ریحانه", "طاها", "آوا", "متین", "پریسا",
        "سروش", "ترانه", "پویا", "نازنین", "دانیال", "شقایق", "سینا", "الهه",
        "ماهان", "کیمیا", "رامتین", "عسل", "مبین", "بیتا", "شایان", "غزل"
    )

    private val lastNames = listOf(
        "ابراهیمی", "محمدی", "احمدی", "حسینی", "رضایی", "کریمی", "موسوی", "جعفری",
        "صادقی", "حیدری", "مرادی", "رحیمی", "اکبری", "قاسمی", "نجفی", "باقری",
        "نوری", "کاظمی", "یوسفی", "شریفی", "طاهری", "سلیمانی", "ملکی", "امینی",
        "فلاحی", "زمانی", "پورمند", "رادمنش", "نیک‌نژاد", "فرهادی"
    )

    private val groups = listOf("گروه الف", "گروه ب", "گروه ج", "گروه د")

    suspend fun seedIfNeeded(dao: AttendanceDao) {
        if (dao.getChapterCount() == 0) {
            seedCurriculum(dao)
        }
        if (dao.getStudentCount() == 0) {
            seed120Students(dao)
        }
    }

    private suspend fun seedCurriculum(dao: AttendanceDao) {
        val ch1 = dao.insertChapter(
            ChapterEntity(
                title = "فصل اول: مبانی هوش مصنوعی",
                subtitle = "منطق هوشمند، جستجو و پایتون کاربردی",
                orderIndex = 1
            )
        )
        val ch1s1 = dao.insertSection(SectionEntity(chapterId = ch1, title = "قسمت ۱: آشنایی و الگوریتم‌ها", orderIndex = 1))
        dao.insertClass(AiClassEntity(sectionId = ch1s1, title = "کلاس مقدمات هوش مصنوعی", instructor = "استاد کاظمی", scheduleLabel = "شنبه‌ها ۱۶:۰۰"))
        dao.insertClass(AiClassEntity(sectionId = ch1s1, title = "کلاس پایتون برای AI", instructor = "استاد نوری", scheduleLabel = "یکشنبه‌ها ۱۶:۰۰"))

        val ch1s2 = dao.insertSection(SectionEntity(chapterId = ch1, title = "قسمت ۲: داده‌پردازی و ریاضیات AI", orderIndex = 2))
        dao.insertClass(AiClassEntity(sectionId = ch1s2, title = "کلاس کار با NumPy و Pandas", instructor = "استاد رحیمی", scheduleLabel = "دوشنبه‌ها ۱۷:۰۰"))
        dao.insertClass(AiClassEntity(sectionId = ch1s2, title = "کلاس جبر خطی و آمار هوشمند", instructor = "استاد شریفی", scheduleLabel = "سه‌شنبه‌ها ۱۶:۳۰"))

        val ch2 = dao.insertChapter(
            ChapterEntity(
                title = "فصل دوم: یادگیری ماشین",
                subtitle = "مدل‌های نظارت‌شده، خوشه‌بندی و ارزیابی",
                orderIndex = 2
            )
        )
        val ch2s1 = dao.insertSection(SectionEntity(chapterId = ch2, title = "قسمت ۱: یادگیری با نظارت", orderIndex = 1))
        dao.insertClass(AiClassEntity(sectionId = ch2s1, title = "کلاس رگرسیون و طبقه‌بندی", instructor = "استاد حسینی", scheduleLabel = "شنبه‌ها ۱۸:۰۰"))
        dao.insertClass(AiClassEntity(sectionId = ch2s1, title = "کلاس درخت تصمیم و جنگل تصادفی", instructor = "استاد حسینی", scheduleLabel = "دوشنبه‌ها ۱۸:۳۰"))

        val ch2s2 = dao.insertSection(SectionEntity(chapterId = ch2, title = "قسمت ۲: یادگیری بدون نظارت", orderIndex = 2))
        dao.insertClass(AiClassEntity(sectionId = ch2s2, title = "کلاس خوشه‌بندی K-Means", instructor = "استاد مرادی", scheduleLabel = "چهارشنبه‌ها ۱۶:۰۰"))

        val ch3 = dao.insertChapter(
            ChapterEntity(
                title = "فصل سوم: شبکه‌های عصبی و بینایی",
                subtitle = "یادگیری عمیق، CNN و تشخیص تصویر",
                orderIndex = 3
            )
        )
        val ch3s1 = dao.insertSection(SectionEntity(chapterId = ch3, title = "قسمت ۱: یادگیری عمیق", orderIndex = 1))
        dao.insertClass(AiClassEntity(sectionId = ch3s1, title = "کلاس معماری شبکه‌های عصبی", instructor = "استاد اکبری", scheduleLabel = "یکشنبه‌ها ۱۸:۰۰"))
        dao.insertClass(AiClassEntity(sectionId = ch3s1, title = "کلاس کارگاه عملی PyTorch", instructor = "استاد اکبری", scheduleLabel = "سه‌شنبه‌ها ۱۸:۰۰"))

        val ch3s2 = dao.insertSection(SectionEntity(chapterId = ch3, title = "قسمت ۲: بینایی ماشین", orderIndex = 2))
        dao.insertClass(AiClassEntity(sectionId = ch3s2, title = "کلاس پردازش تصویر و YOLO", instructor = "استاد سلیمانی", scheduleLabel = "پنج‌شنبه‌ها ۱۰:۰۰"))

        val ch4 = dao.insertChapter(
            ChapterEntity(
                title = "فصل چهارم: هوش مصنوعی مولد و LLM",
                subtitle = "مدل‌های زبانی بزرگ، پرامپت‌نویسی و ایجنت‌ها",
                orderIndex = 4
            )
        )
        val ch4s1 = dao.insertSection(SectionEntity(chapterId = ch4, title = "قسمت ۱: مهندسی پرامپت و RAG", orderIndex = 1))
        dao.insertClass(AiClassEntity(sectionId = ch4s1, title = "کلاس مهندسی پرامپت حرفه‌ای", instructor = "استاد فرهادی", scheduleLabel = "چهارشنبه‌ها ۱۸:۰۰"))
        dao.insertClass(AiClassEntity(sectionId = ch4s1, title = "کلاس ساخت ایجنت هوشمند", instructor = "استاد فرهادی", scheduleLabel = "پنج‌شنبه‌ها ۱۴:۰۰"))
    }

    private suspend fun seed120Students(dao: AttendanceDao) {
        val students = (1..120).map { index ->
            val padded = index.toString().padStart(3, '0')
            val first = firstNames[(index - 1) % firstNames.size]
            val last = lastNames[((index - 1) / firstNames.size * 7 + (index - 1)) % lastNames.size]
            val group = groups[(index - 1) / 30]
            StudentEntity(
                studentCode = "AI-$padded",
                qrPayload = "AI-STU:$padded",
                fullName = "$first $last",
                groupName = group,
                phone = ""
            )
        }
        dao.insertStudents(students)
    }
}
