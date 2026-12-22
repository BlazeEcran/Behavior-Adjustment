package com.blazeecran.behavioradjustment

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri

object QrSheet {
    private const val W = 595 // A4 in points
    private const val H = 842
    private const val COLS = 3
    private const val ROWS = 4
    private const val MARGIN = 36f

    fun write(c: Context, tasks: List<Task>, uri: Uri): Boolean = try {
        val doc = PdfDocument()
        val cellW = (W - 2 * MARGIN) / COLS
        val cellH = (H - 2 * MARGIN - 30f) / ROWS
        val qrSize = minOf(cellW, cellH) - 40f
        val title = Paint().apply { textSize = 14f; isFakeBoldText = true; color = Color.BLACK; isAntiAlias = true }
        val label = Paint().apply { textSize = 11f; color = Color.BLACK; textAlign = Paint.Align.CENTER; isAntiAlias = true }
        val small = Paint().apply { textSize = 7f; color = Color.GRAY; textAlign = Paint.Align.CENTER; isAntiAlias = true }
        val cut = Paint().apply {
            style = Paint.Style.STROKE; color = Color.LTGRAY; strokeWidth = 0.5f
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }
        val sharp = Paint().apply { isFilterBitmap = false }

        tasks.chunked(COLS * ROWS).forEachIndexed { p, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, p + 1).create())
            val cv = page.canvas
            cv.drawText("Behavior Adjustment · Quest codes", MARGIN, MARGIN + 4f, title)
            chunk.forEachIndexed { i, t ->
                val x = MARGIN + (i % COLS) * cellW
                val y = MARGIN + 30f + (i / COLS) * cellH
                cv.drawRect(x, y, x + cellW, y + cellH, cut)
                val left = x + (cellW - qrSize) / 2
                cv.drawBitmap(Qr.bitmap(t.code), null, RectF(left, y + 10f, left + qrSize, y + 10f + qrSize), sharp)
                cv.drawText(t.name.take(28), x + cellW / 2, y + qrSize + 26f, label)
                cv.drawText(t.code, x + cellW / 2, y + qrSize + 36f, small)
            }
            doc.finishPage(page)
        }
        c.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
        doc.close()
        true
    } catch (e: Exception) { false }
}