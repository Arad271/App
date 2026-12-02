package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.AttendanceWithDetails
import com.example.data.local.DailyScanCount
import com.example.data.local.StudentEntity
import java.io.File
import java.nio.charset.StandardCharsets

data class TxtDownloadResult(
    val displayPath: String,
    val fileName: String,
    val shareUri: Uri
)

object WeeklyTxtExporter {

    fun buildReportFileName(weekRange: WeekRange, classFilterName: String?): String {
        val safeClass = classFilterName
            ?.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF]+"), "_")
            ?.trim('_')
            ?.take(24)
            ?.takeIf { it.isNotEmpty() }
            ?: "All_AI_Classes"
        return "AI_Weekly_Attendance_${weekRange.fileSlug}_$safeClass.txt"
    }

    fun buildWeeklyReportTxt(
        weekRange: WeekRange,
        classFilterLabel: String,
        records: List<AttendanceWithDetails>,
        dailyCounts: List<DailyScanCount>,
        allStudents: List<StudentEntity>
    ): String {
        val countByDate = dailyCounts.associate { it.dateKey to it.count }
        val presentStudentIds = records.map { it.studentId }.toSet()
        val absentStudents = allStudents.filter { it.id !in presentStudentIds }
        val totalRoster = allStudents.size.coerceAtLeast(1)
        val attendancePercent = (presentStudentIds.size * 100) / totalRoster

        val sb = StringBuilder()
        // UTF-8 BOM ensures flawless Persian display in Windows Notepad & Android text viewers
        sb.append('\uFEFF')
        sb.appendLine("================================================================")
        sb.appendLine("           گزارش هفتگی حضورغیاب کلاس‌های هوش مصنوعی (AI)")
        sb.appendLine("                  سامانه آفلاین حضورنگار AI")
        sb.appendLine("================================================================")
        sb.appendLine("بازه هفته: ${weekRange.displayTitle}")
        sb.appendLine("محدوده کلاس: $classFilterLabel")
        sb.appendLine("تاریخ خروجی: ${PersianDateUtils.todayJalaliDisplay()} - ساعت ${PersianDateUtils.formatTime(System.currentTimeMillis())}")
        sb.appendLine("----------------------------------------------------------------")
        sb.appendLine("خلاصه آماری هفته:")
        sb.appendLine("  • کل اسکن‌های ثبت‌شده: ${PersianDateUtils.toPersianDigits(records.size.toString())} مورد")
        sb.appendLine("  • تعداد دانش‌آموزان حاضر (یکتا): ${PersianDateUtils.toPersianDigits(presentStudentIds.size.toString())} از ${PersianDateUtils.toPersianDigits(allStudents.size.toString())} نفر")
        sb.appendLine("  • تعداد دانش‌آموزان غایب در این هفته: ${PersianDateUtils.toPersianDigits(absentStudents.size.toString())} نفر")
        sb.appendLine("  • نرخ حضور هفتگی: ${PersianDateUtils.toPersianDigits(attendancePercent.toString())}٪")
        sb.appendLine("----------------------------------------------------------------")
        sb.appendLine("تفکیک اسکن‌های روزانه هفته:")
        weekRange.days.forEach { day ->
            val cnt = countByDate[day.isoKey] ?: 0
            sb.appendLine("  - ${day.fullPersianName} (${day.jalaliShort}): ${PersianDateUtils.toPersianDigits(cnt.toString())} اسکن")
        }
        sb.appendLine("================================================================")
        sb.appendLine("لیست جزئیات حضور ثبت‌شده (${PersianDateUtils.toPersianDigits(records.size.toString())} رکورد):")
        sb.appendLine("----------------------------------------------------------------")
        if (records.isEmpty()) {
            sb.appendLine("  در این بازه هفتگی هیچ رکورد حضوری ثبت نشده است.")
        } else {
            records.forEachIndexed { idx, rec ->
                val num = PersianDateUtils.toPersianDigits((idx + 1).toString().padStart(3, '0'))
                val jalaliDate = PersianDateUtils.toPersianDigits(
                    PersianDateUtils.isoKeyToJalali(rec.dateKey).formatNumeric()
                )
                val scanTime = PersianDateUtils.formatTime(rec.scannedAtMillis)
                sb.appendLine(
                    "$num) [${rec.studentCode}] ${rec.studentName} (${rec.groupName}) | ${rec.chapterTitle} > ${rec.classTitle} | $jalaliDate ساعت $scanTime | ${rec.status}"
                )
            }
        }
        sb.appendLine("================================================================")
        sb.appendLine("لیست دانش‌آموزان بدون ثبت حضور در این هفته (${PersianDateUtils.toPersianDigits(absentStudents.size.toString())} نفر):")
        sb.appendLine("----------------------------------------------------------------")
        if (absentStudents.isEmpty()) {
            sb.appendLine("  همه دانش‌آموزان در این هفته حضور داشته‌اند.")
        } else {
            absentStudents.forEachIndexed { idx, st ->
                val num = PersianDateUtils.toPersianDigits((idx + 1).toString().padStart(3, '0'))
                sb.appendLine("$num) [${st.studentCode}] ${st.fullName} (${st.groupName})")
            }
        }
        sb.appendLine("================================================================")
        return sb.toString()
    }

    /**
     * Downloads the generated .txt report directly into the public Downloads/HozoorNegarAI folder
     * without requiring legacy storage permissions, and returns a shareable FileProvider URI.
     */
    fun downloadTxtToDownloads(
        context: Context,
        fileName: String,
        content: String
    ): Result<TxtDownloadResult> = runCatching {
        val bytes = content.toByteArray(StandardCharsets.UTF_8)

        // Write a cached copy for instant Share/Open via FileProvider
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cacheFile = File(cacheDir, fileName)
        cacheFile.writeBytes(bytes)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        val displayPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HozoorNegarAI")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("ایجاد فایل در پوشه دانلودها ممکن نشد")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: error("نوشتن فایل متنی ممکن نشد")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/HozoorNegarAI/$fileName"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "HozoorNegarAI"
            ).apply { mkdirs() }
            val dest = File(dir, fileName)
            dest.writeBytes(bytes)
            dest.absolutePath
        }

        TxtDownloadResult(
            displayPath = displayPath,
            fileName = fileName,
            shareUri = shareUri
        )
    }

    fun writeTxtToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        val bytes = content.toByteArray(StandardCharsets.UTF_8)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
        } ?: error("امکان نوشتن در مسیر انتخاب‌شده وجود ندارد")
    }
}
