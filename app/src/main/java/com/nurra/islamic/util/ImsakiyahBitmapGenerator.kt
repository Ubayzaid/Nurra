package com.nurra.islamic.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.nurra.islamic.model.ImsakiyahDetailData
import java.io.File
import java.io.FileOutputStream

object ImsakiyahBitmapGenerator {

    private fun formatHijriFullDate(rawTanggal: String, data: ImsakiyahDetailData?): String {
        val clean = rawTanggal.trim()
        if (clean.isBlank()) {
            val hijriNow = HijriCalendarUtils.toHijriDateString(java.time.LocalDate.now())
            return "Ramadan $hijriNow"
        }

        if (clean.contains("Ramadan", ignoreCase = true) ||
            clean.contains("Ramadhan", ignoreCase = true) ||
            clean.contains("144") ||
            clean.endsWith("H", ignoreCase = true)) {
            return clean
        }

        val dayNum = clean.toIntOrNull() ?: clean

        var hijriYear = ""
        val periodSources = listOfNotNull(data?.hijriah, data?.tahun, data?.keterangan, data?.displayPeriod)
        for (src in periodSources) {
            val yearMatch = Regex("(14\\d{2})").find(src)?.value
            if (!yearMatch.isNullOrBlank()) {
                hijriYear = yearMatch
                break
            }
        }
        if (hijriYear.isBlank()) {
            val hijriNow = HijriCalendarUtils.toHijriDateString(java.time.LocalDate.now())
            val yearMatch = Regex("(14\\d{2})").find(hijriNow)?.value
            hijriYear = yearMatch ?: "1446"
        }

        return "$dayNum Ramadan $hijriYear H"
    }

    suspend fun generateAndSaveImsakiyahJpg(
        context: Context,
        data: ImsakiyahDetailData
    ): Result<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val width = 1080
            val headerHeight = 280
            val rowHeight = 44
            val tableHeaderHeight = 50
            val footerHeight = 120
            val rowCount = if (data.jadwal.isEmpty()) 1 else data.jadwal.size
            val totalHeight = headerHeight + tableHeaderHeight + (rowCount * rowHeight) + footerHeight

            val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Background Fill (Dark Slate Theme)
            val bgPaint = Paint().apply { color = Color.parseColor("#0F172A") }
            canvas.drawRect(0f, 0f, width.toFloat(), totalHeight.toFloat(), bgPaint)

            // Header Banner Card Box
            val headerCardPaint = Paint().apply { color = Color.parseColor("#1E293B") }
            val cardRect = RectF(40f, 30f, (width - 40).toFloat(), (headerHeight - 20).toFloat())
            canvas.drawRoundRect(cardRect, 24f, 24f, headerCardPaint)

            // Title Paint
            val titlePaint = Paint().apply {
                color = Color.parseColor("#10B981") // Emerald Green
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("JADWAL IMSAKIYAH RAMADAN", (width / 2).toFloat(), 95f, titlePaint)

            // Location Paint
            val locPaint = Paint().apply {
                color = Color.WHITE
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val locText = "${data.kabkota ?: ""}, PROVINSI ${data.provinsi ?: ""}".uppercase()
            canvas.drawText(locText, (width / 2).toFloat(), 150f, locPaint)

            // Period Subtitle Paint
            val subPaint = Paint().apply {
                color = Color.parseColor("#94A3B8")
                textSize = 24f
                textAlign = Paint.Align.CENTER
            }
            val periodText = "Tahun ${data.tahun ?: data.hijriah ?: "1446 H / 2025 M"} • Kemenag RI"
            canvas.drawText(periodText, (width / 2).toFloat(), 195f, subPaint)

            // Table Columns layout (Total width = 1000px inside 40px margins)
            val colWidths = floatArrayOf(180f, 90f, 90f, 90f, 90f, 90f, 90f, 90f, 90f, 100f) // Sum = 1000
            val colTitles = arrayOf("Tanggal", "Hari", "Imsak", "Subuh", "Terbit", "Dhuha", "Dzuhur", "Ashar", "Maghrib", "Isya")

            var startY = headerHeight.toFloat()

            // Table Header Background Row
            val headerRowPaint = Paint().apply { color = Color.parseColor("#0F766E") }
            canvas.drawRect(40f, startY, (width - 40).toFloat(), startY + tableHeaderHeight, headerRowPaint)

            val headerTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            var currX = 40f
            for (i in colTitles.indices) {
                val cellCenterX = currX + colWidths[i] / 2f
                canvas.drawText(colTitles[i], cellCenterX, startY + 33f, headerTextPaint)
                currX += colWidths[i]
            }

            startY += tableHeaderHeight

            // Table Data Rows
            val dataTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = 19f
                textAlign = Paint.Align.CENTER
            }
            val highlightTextPaint = Paint().apply {
                color = Color.parseColor("#34D399")
                textSize = 19f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val evenRowPaint = Paint().apply { color = Color.parseColor("#1E293B") }
            val oddRowPaint = Paint().apply { color = Color.parseColor("#0F172A") }

            if (data.jadwal.isNotEmpty()) {
                data.jadwal.forEachIndexed { index, row ->
                    val rowBg = if (index % 2 == 0) evenRowPaint else oddRowPaint
                    canvas.drawRect(40f, startY, (width - 40).toFloat(), startY + rowHeight, rowBg)

                    currX = 40f
                    val formattedTanggal = formatHijriFullDate(row.tanggal, data)
                    val vals = arrayOf(formattedTanggal, row.hari, row.imsak, row.subuh, row.terbit, row.dhuha, row.dzuhur, row.ashar, row.maghrib, row.isya)

                    for (i in vals.indices) {
                        val cellCenterX = currX + colWidths[i] / 2f
                        val paintToUse = if (i == 2 || i == 8) highlightTextPaint else dataTextPaint
                        canvas.drawText(vals[i], cellCenterX, startY + 28f, paintToUse)
                        currX += colWidths[i]
                    }
                    startY += rowHeight
                }
            } else {
                canvas.drawRect(40f, startY, (width - 40).toFloat(), startY + rowHeight, evenRowPaint)
                canvas.drawText("Jadwal belum dirilis untuk lokasi ini.", (width / 2).toFloat(), startY + 28f, dataTextPaint)
                startY += rowHeight
            }

            // Footer Section
            val footerPaint = Paint().apply {
                color = Color.parseColor("#64748B")
                textSize = 20f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Nurra - Teman Ibadah Muslim Modern • Sumber: Bimas Islam Kemenag RI (via EQuran.id)",
                (width / 2).toFloat(),
                totalHeight - 45f,
                footerPaint
            )

            // Save via MediaStore to Pictures/Nurra
            val fileName = "Jadwal_Imsakiyah_${data.kabkota?.replace(" ", "_") ?: "Wilayah"}_${System.currentTimeMillis()}.jpg"

            val savedPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Nurra")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return@withContext Result.failure(Exception("Gagal membuat URI MediaStore"))

                resolver.openOutputStream(imageUri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }

                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(imageUri, contentValues, null, null)

                "Pictures/Nurra/$fileName"
            } else {
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val nurraDir = File(picturesDir, "Nurra")
                if (!nurraDir.exists()) nurraDir.mkdirs()
                val imageFile = File(nurraDir, fileName)

                FileOutputStream(imageFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }

                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(imageFile.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )

                imageFile.absolutePath
            }

            Result.success(savedPath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
