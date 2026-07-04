package com.musicon.util

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.graphics.toArgb
import com.musicon.domain.model.PdfLayout
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.Song
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * PDF Generator using Android native PdfDocument API
 *
 * iOS(SetlistPDFRenderer)와 동일한 레이아웃으로 렌더링:
 *  - 위→아래(top-down) 좌표: 헤더(상단) → 번호.제목(코드/템포/박자) → 순서(색상 뱃지 + → + ×N) → 악보 → 메모
 *  - 순서(곡 구조)는 평문이 아니라 섹션 타입 색상의 둥근 뱃지 + 화살표, 연속 동일 섹션은 ×N 묶음
 *
 * Android native PdfDocument API 사용(iText AGPL 회피).
 */
object PdfDocumentGenerator {

    // A4 in points (1pt = 1/72 inch)
    private const val LANDSCAPE_WIDTH = 842
    private const val LANDSCAPE_HEIGHT = 595
    private const val PORTRAIT_WIDTH = 595
    private const val PORTRAIT_HEIGHT = 842

    private const val MARGIN = 30

    private val DARK_GRAY_COLOR = Color.rgb(85, 85, 85)
    private val LIGHT_GRAY_COLOR = Color.rgb(180, 180, 180)
    private val ARROW_GRAY_COLOR = Color.rgb(130, 130, 130)
    private val RED_COLOR = Color.rgb(220, 53, 69)

    private val dateFormat = SimpleDateFormat("yyyy. M. d.", Locale.getDefault())

    // 전체 글자 크기 배율(PDF 설정). generateSetlistPdf에서 세팅 후 모든 textSize에 곱함.
    private var pdfTextScale: Float = 1f

    // 순서 뱃지(연속 동일 섹션 ×N 묶음)
    private data class StructureBadge(val label: String, val count: Int, val color: Int)

    private data class Slot(
        val songIndex: Int,
        val songTitle: String,
        val songInfo: SongInfo?,
        val imageData: ByteArray?,
        val isFirstSlot: Boolean
    )

    private data class SongInfo(
        val tempo: String?,          // 숫자만(예: "64") — 렌더 시 "템포: 64 BPM"
        val key: String?,
        val timeSignature: String?,
        val structureBadges: List<StructureBadge>,
        val notes: String?
    )

    fun generateSetlistPdf(
        context: Context,
        setlist: Setlist,
        songImages: Map<String, List<ByteArray>>,
        songs: Map<String, Song> = emptyMap(),
        customizations: List<SectionCustomization> = emptyList(),
        layout: PdfLayout = PdfLayout.LANDSCAPE_2_COLUMN,
        textScale: Float = 1f
    ): File {
        pdfTextScale = textScale.coerceIn(0.7f, 1.5f)
        val fileName = "${setlist.title.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
        val file = File(context.cacheDir, fileName)

        val pdfDocument = PdfDocument()
        val customizationMap = customizations.associateBy { it.type }
        val slots = createSlots(setlist, songImages, songs, customizationMap)

        when (layout) {
            PdfLayout.LANDSCAPE_2_COLUMN -> renderLandscape2Column(pdfDocument, setlist, slots)
            PdfLayout.PORTRAIT_1_COLUMN -> renderPortrait1Column(pdfDocument, setlist, slots)
        }

        FileOutputStream(file).use { outputStream ->
            pdfDocument.writeTo(outputStream)
        }
        pdfDocument.close()
        return file
    }

    /**
     * Step 1: 슬롯 생성. 각 곡의 첫 슬롯 = 정보 + 첫 악보, 이후 슬롯 = 추가 악보.
     */
    private fun createSlots(
        setlist: Setlist,
        songImages: Map<String, List<ByteArray>>,
        songs: Map<String, Song>,
        customizationMap: Map<SectionType, SectionCustomization>
    ): List<Slot> {
        val slots = mutableListOf<Slot>()

        setlist.items.sortedBy { it.order }.forEachIndexed { index, item ->
            val images = songImages[item.originalSongId.toString()] ?: emptyList()

            // 순서 뱃지: 연속 동일 섹션(표시 라벨 기준)을 ×N으로 묶음
            val badges = buildStructureBadges(item.sections.sortedBy { it.order }, customizationMap)

            val effectiveNotes = item.notes ?: songs[item.originalSongId.toString()]?.notes

            val songInfo = SongInfo(
                tempo = item.tempo?.toString(),
                key = item.key,
                timeSignature = item.timeSignature,
                structureBadges = badges,
                notes = effectiveNotes
            )

            if (images.isEmpty()) {
                slots.add(Slot(index + 1, item.title, songInfo, null, isFirstSlot = true))
            } else {
                slots.add(Slot(index + 1, item.title, songInfo, images[0], isFirstSlot = true))
                for (i in 1 until images.size) {
                    slots.add(Slot(index + 1, item.title, null, images[i], isFirstSlot = false))
                }
            }
        }
        return slots
    }

    private fun buildStructureBadges(
        sections: List<com.musicon.domain.model.SetlistItemSection>,
        customizationMap: Map<SectionType, SectionCustomization>
    ): List<StructureBadge> {
        val badges = mutableListOf<StructureBadge>()
        for (section in sections) {
            val label = customizationMap[section.type]?.displayText ?: section.displayLabel
            val color = (customizationMap[section.type]?.color ?: section.type.color).toArgb()
            val last = badges.lastOrNull()
            if (last != null && last.label == label) {
                badges[badges.size - 1] = last.copy(count = last.count + 1)
            } else {
                badges.add(StructureBadge(label, 1, color))
            }
        }
        return badges
    }

    // ── Layout renderers ─────────────────────────────────────────────

    private fun renderLandscape2Column(pdfDocument: PdfDocument, setlist: Setlist, slots: List<Slot>) {
        val pageWidth = LANDSCAPE_WIDTH
        val pageHeight = LANDSCAPE_HEIGHT
        val columnWidth = (pageWidth - MARGIN * 3) / 2
        val contentTop = MARGIN + 22f   // 상단 헤더 아래

        var slotIndex = 0
        var pageNumber = 1
        while (slotIndex < slots.size) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            drawPageHeader(canvas, setlist)

            if (slotIndex < slots.size) {
                drawSlot(canvas, slots[slotIndex], MARGIN.toFloat(), contentTop, columnWidth.toFloat(), pageHeight)
                slotIndex++
            }
            if (slotIndex < slots.size) {
                drawSlot(canvas, slots[slotIndex], (MARGIN * 2 + columnWidth).toFloat(), contentTop, columnWidth.toFloat(), pageHeight)
                slotIndex++
            }

            pdfDocument.finishPage(page)
            pageNumber++
        }
    }

    private fun renderPortrait1Column(pdfDocument: PdfDocument, setlist: Setlist, slots: List<Slot>) {
        val pageWidth = PORTRAIT_WIDTH
        val pageHeight = PORTRAIT_HEIGHT
        val contentWidth = pageWidth - MARGIN * 2
        val contentTop = MARGIN + 22f

        var slotIndex = 0
        var pageNumber = 1
        while (slotIndex < slots.size) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            drawPageHeader(canvas, setlist)

            if (slotIndex < slots.size) {
                drawSlot(canvas, slots[slotIndex], MARGIN.toFloat(), contentTop, contentWidth.toFloat(), pageHeight)
                slotIndex++
            }

            pdfDocument.finishPage(page)
            pageNumber++
        }
    }

    /**
     * 페이지 상단 헤더(콘티 제목 | 날짜 | 메모) — iOS와 동일하게 좌상단.
     */
    private fun drawPageHeader(canvas: Canvas, setlist: Setlist) {
        val headerParts = mutableListOf<String>()
        headerParts.add(setlist.title)
        setlist.performanceDate?.let { headerParts.add(dateFormat.format(it)) }
        if (!setlist.notes.isNullOrBlank()) headerParts.add("메모: ${setlist.notes}")

        val headerText = headerParts.joinToString(" | ")
        val paint = Paint().apply {
            textSize = 11f * pdfTextScale
            color = DARK_GRAY_COLOR
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        // baseline = MARGIN + textSize (좌상단)
        canvas.drawText(headerText, MARGIN.toFloat(), MARGIN + 11f, paint)
    }

    /**
     * 슬롯 렌더링 — 위→아래(top-down). y는 콘텐츠 상단.
     */
    private fun drawSlot(canvas: Canvas, slot: Slot, x: Float, y: Float, width: Float, pageHeight: Int) {
        var currentY = y                       // 다음 줄 베이스라인 기준 위치(위→아래로 증가)
        val bottomLimit = pageHeight - MARGIN.toFloat()

        if (slot.isFirstSlot && slot.songInfo != null) {
            // 1행: 번호. 제목 (코드: X | 템포: Y BPM | 박자: Z)
            var infoText = ""
            slot.songInfo.key?.let { infoText += "코드: $it" }
            slot.songInfo.tempo?.let {
                if (infoText.isNotEmpty()) infoText += " | "
                infoText += "템포: $it BPM"
            }
            slot.songInfo.timeSignature?.let {
                if (infoText.isNotEmpty()) infoText += " | "
                infoText += "박자: $it"
            }
            val titleLine = "${slot.songIndex}. ${slot.songTitle}" +
                if (infoText.isNotEmpty()) "  ($infoText)" else ""

            val titlePaint = Paint().apply {
                textSize = 12f * pdfTextScale
                color = Color.BLACK
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            for (line in wrapText(titleLine, titlePaint, width)) {
                currentY += 16f * pdfTextScale
                canvas.drawText(line, x, currentY, titlePaint)
            }
            currentY += 6f

            // 2행: 순서(색상 뱃지)
            if (slot.songInfo.structureBadges.isNotEmpty()) {
                currentY = drawStructureBadges(canvas, slot.songInfo.structureBadges, x, currentY, width)
                currentY += 6f
            }
            currentY += 3f
        }

        // 악보 이미지 (위→아래, currentY 아래에 배치)
        if (slot.imageData != null) {
            try {
                val hasNotes = slot.isFirstSlot && !slot.songInfo?.notes.isNullOrBlank()
                val notesHeight = if (hasNotes) 40f else 0f
                val availableHeight = bottomLimit - currentY - notesHeight

                val bitmap = BitmapFactory.decodeByteArray(slot.imageData, 0, slot.imageData.size)
                if (bitmap != null && availableHeight > 0f) {
                    val imageAspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                    val rectAspect = width / availableHeight

                    val drawWidth: Float
                    val drawHeight: Float
                    if (imageAspect > rectAspect) {
                        drawWidth = width
                        drawHeight = width / imageAspect
                    } else {
                        drawHeight = availableHeight
                        drawWidth = availableHeight * imageAspect
                    }

                    val imageX = x + (width - drawWidth) / 2   // 가로 중앙정렬
                    val imageY = currentY                       // 상단 정렬
                    val destRect = RectF(imageX, imageY, imageX + drawWidth, imageY + drawHeight)
                    canvas.drawBitmap(bitmap, null, destRect, null)
                    bitmap.recycle()

                    currentY = imageY + drawHeight

                    if (hasNotes) {
                        val notesPaint = Paint().apply {
                            textSize = 11f * pdfTextScale
                            color = Color.GRAY
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                            isAntiAlias = true
                        }
                        val notesText = "메모: ${slot.songInfo!!.notes}"
                        for (line in wrapText(notesText, notesPaint, width)) {
                            currentY += 13f * pdfTextScale
                            canvas.drawText(line, x, currentY, notesPaint)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                val errorPaint = Paint().apply {
                    textSize = 11f * pdfTextScale
                    color = RED_COLOR
                    isAntiAlias = true
                }
                canvas.drawText("악보 로드 실패", x, currentY + 16f, errorPaint)
            }
        } else if (slot.isFirstSlot) {
            val noImagePaint = Paint().apply {
                textSize = 11f * pdfTextScale
                color = LIGHT_GRAY_COLOR
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }
            canvas.drawText("악보 없음", x, currentY + 16f, noImagePaint)
        }
    }

    /**
     * 순서(곡 구조) 뱃지 렌더링 — "순서: " 라벨 + 섹션 타입 색상 둥근 뱃지 + "→" 화살표.
     * width 초과 시 다음 줄로 래핑. 반환값 = 마지막 뱃지 행의 하단 Y.
     */
    private fun drawStructureBadges(
        canvas: Canvas, badges: List<StructureBadge>, x: Float, topY: Float, width: Float
    ): Float {
        val boxHeight = 20f * pdfTextScale
        val boxPadding = 8f
        val arrowSpacing = 5f
        val arrowWidthConst = 12f

        val labelPaint = Paint().apply {
            textSize = 12f * pdfTextScale
            color = DARK_GRAY_COLOR
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            textSize = 11f * pdfTextScale
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val arrowPaint = Paint().apply {
            textSize = 12f * pdfTextScale
            color = ARROW_GRAY_COLOR
            isAntiAlias = true
        }

        val label = "순서: "
        val labelWidth = labelPaint.measureText(label)
        val rowStartX = x + labelWidth
        var rowY = topY            // 현재 행 상단
        var boxX = rowStartX

        // 라벨(첫 행 세로 중앙)
        val labelBaseline = rowY + boxHeight / 2f - (labelPaint.fontMetrics.ascent + labelPaint.fontMetrics.descent) / 2f
        canvas.drawText(label, x, labelBaseline, labelPaint)

        for ((index, badge) in badges.withIndex()) {
            val text = if (badge.count > 1) "${badge.label} ×${badge.count}" else badge.label
            val boxWidth = textPaint.measureText(text) + boxPadding * 2
            val arrowWidth = if (index < badges.size - 1) arrowWidthConst else 0f
            val totalItemWidth = boxWidth + arrowSpacing + arrowWidth + arrowSpacing

            if (boxX + totalItemWidth > x + width && boxX > rowStartX) {
                rowY += boxHeight + 5f
                boxX = rowStartX
            }

            val rect = RectF(boxX, rowY, boxX + boxWidth, rowY + boxHeight)
            val bgPaint = Paint().apply { color = badge.color; isAntiAlias = true; style = Paint.Style.FILL }
            canvas.drawRoundRect(rect, 5f, 5f, bgPaint)

            val textBaseline = rowY + boxHeight / 2f - (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f
            canvas.drawText(text, boxX + boxPadding, textBaseline, textPaint)
            boxX += boxWidth + arrowSpacing

            if (index < badges.size - 1) {
                val arrowBaseline = rowY + boxHeight / 2f - (arrowPaint.fontMetrics.ascent + arrowPaint.fontMetrics.descent) / 2f
                canvas.drawText("→", boxX, arrowBaseline, arrowPaint)
                boxX += arrowWidth + arrowSpacing
            }
        }
        return rowY + boxHeight
    }

    /**
     * 최대 너비에 맞춰 텍스트 래핑.
     */
    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""
        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(testLine) > maxWidth && currentLine.isNotEmpty()) {
                lines.add(currentLine)
                currentLine = word
            } else {
                currentLine = testLine
            }
        }
        if (currentLine.isNotEmpty()) lines.add(currentLine)
        return lines
    }
}
