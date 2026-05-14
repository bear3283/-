package com.musicon.util

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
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
 * Replaces iText-based PdfGenerator to avoid AGPL licensing issues.
 * Uses Android's built-in PdfDocument API for license-free PDF generation.
 */
object PdfDocumentGenerator {

    // PDF Configuration (A4 in points: 1 point = 1/72 inch)
    // Landscape
    private const val LANDSCAPE_WIDTH = 842
    private const val LANDSCAPE_HEIGHT = 595
    // Portrait
    private const val PORTRAIT_WIDTH = 595
    private const val PORTRAIT_HEIGHT = 842

    private const val MARGIN = 30
    private const val COLUMN_GAP = 30

    // Colors
    private val ACCENT_GOLD_COLOR = Color.rgb(217, 165, 33)
    private val DARK_GRAY_COLOR = Color.rgb(85, 85, 85)
    private val LIGHT_GRAY_COLOR = Color.rgb(180, 180, 180)
    private val RED_COLOR = Color.rgb(220, 53, 69)

    private val dateFormat = SimpleDateFormat("yyyy.MM.dd (E)", Locale.getDefault())

    // Slot data class
    private data class Slot(
        val songIndex: Int,
        val songTitle: String,
        val songInfo: SongInfo?,
        val imageData: ByteArray?,
        val isFirstSlot: Boolean
    )

    private data class SongInfo(
        val tempo: String?,
        val key: String?,
        val timeSignature: String?,
        val structure: String,
        val notes: String?
    )

    /**
     * Generate setlist PDF with selected layout
     */
    fun generateSetlistPdf(
        context: Context,
        setlist: Setlist,
        songImages: Map<String, List<ByteArray>>,
        songs: Map<String, Song> = emptyMap(),
        customizations: List<SectionCustomization> = emptyList(),
        layout: PdfLayout = PdfLayout.LANDSCAPE_2_COLUMN
    ): File {
        val fileName = "${setlist.title.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
        val file = File(context.cacheDir, fileName)

        // Create PDF Document
        val pdfDocument = PdfDocument()

        // Create customization map
        val customizationMap = customizations.associateBy { it.type }

        // Step 1: Create slots
        val slots = createSlots(setlist, songImages, songs, customizationMap)

        // Step 2: Render pages based on layout
        when (layout) {
            PdfLayout.LANDSCAPE_2_COLUMN -> renderLandscape2Column(pdfDocument, setlist, slots)
            PdfLayout.PORTRAIT_1_COLUMN -> renderPortrait1Column(pdfDocument, setlist, slots)
        }

        // Write to file
        FileOutputStream(file).use { outputStream ->
            pdfDocument.writeTo(outputStream)
        }
        pdfDocument.close()

        return file
    }

    /**
     * Step 1: Create slots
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

            // Create structure string with customizations
            val structureString = item.sections.sortedBy { it.order }
                .joinToString(" → ") { section ->
                    customizationMap[section.type]?.displayText ?: section.displayLabel
                }

            // Fallback: use original song notes if setlist item has no notes
            val effectiveNotes = item.notes ?: songs[item.originalSongId.toString()]?.notes

            if (images.isEmpty()) {
                // No sheet music - info only slot
                val songInfo = SongInfo(
                    tempo = item.tempo?.let { "$it bpm" },
                    key = item.key,
                    timeSignature = item.timeSignature,
                    structure = structureString,
                    notes = effectiveNotes
                )

                slots.add(
                    Slot(
                        songIndex = index + 1,
                        songTitle = item.title,
                        songInfo = songInfo,
                        imageData = null,
                        isFirstSlot = true
                    )
                )
            } else {
                // First slot: info + first sheet music
                val songInfo = SongInfo(
                    tempo = item.tempo?.let { "$it bpm" },
                    key = item.key,
                    timeSignature = item.timeSignature,
                    structure = structureString,
                    notes = effectiveNotes
                )

                slots.add(
                    Slot(
                        songIndex = index + 1,
                        songTitle = item.title,
                        songInfo = songInfo,
                        imageData = images[0],
                        isFirstSlot = true
                    )
                )

                // Additional slots: remaining sheet music only
                for (i in 1 until images.size) {
                    slots.add(
                        Slot(
                            songIndex = index + 1,
                            songTitle = item.title,
                            songInfo = null,
                            imageData = images[i],
                            isFirstSlot = false
                        )
                    )
                }
            }
        }

        return slots
    }

    /**
     * Render landscape 2-column layout
     */
    private fun renderLandscape2Column(
        pdfDocument: PdfDocument,
        setlist: Setlist,
        slots: List<Slot>
    ) {
        val pageWidth = LANDSCAPE_WIDTH
        val pageHeight = LANDSCAPE_HEIGHT
        val columnWidth = (pageWidth - MARGIN * 3) / 2

        var slotIndex = 0
        var pageNumber = 1

        while (slotIndex < slots.size) {
            // Create new page
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            // Draw page header
            drawPageHeader(canvas, setlist, pageWidth, pageHeight)

            // Draw left slot
            if (slotIndex < slots.size) {
                drawSlot(
                    canvas = canvas,
                    slot = slots[slotIndex],
                    x = MARGIN.toFloat(),
                    y = 50f,
                    width = columnWidth.toFloat(),
                    pageHeight = pageHeight
                )
                slotIndex++
            }

            // Draw right slot
            if (slotIndex < slots.size) {
                drawSlot(
                    canvas = canvas,
                    slot = slots[slotIndex],
                    x = (MARGIN * 2 + columnWidth).toFloat(),
                    y = 50f,
                    width = columnWidth.toFloat(),
                    pageHeight = pageHeight
                )
                slotIndex++
            }

            pdfDocument.finishPage(page)
            pageNumber++
        }
    }

    /**
     * Render portrait 1-column layout
     */
    private fun renderPortrait1Column(
        pdfDocument: PdfDocument,
        setlist: Setlist,
        slots: List<Slot>
    ) {
        val pageWidth = PORTRAIT_WIDTH
        val pageHeight = PORTRAIT_HEIGHT
        val contentWidth = pageWidth - MARGIN * 2

        var slotIndex = 0
        var pageNumber = 1

        while (slotIndex < slots.size) {
            // Create new page
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            // Draw page header
            drawPageHeader(canvas, setlist, pageWidth, pageHeight)

            // Draw single slot
            if (slotIndex < slots.size) {
                drawSlot(
                    canvas = canvas,
                    slot = slots[slotIndex],
                    x = MARGIN.toFloat(),
                    y = 50f,
                    width = contentWidth.toFloat(),
                    pageHeight = pageHeight
                )
                slotIndex++
            }

            pdfDocument.finishPage(page)
            pageNumber++
        }
    }

    /**
     * Draw page header
     */
    private fun drawPageHeader(canvas: Canvas, setlist: Setlist, pageWidth: Int, pageHeight: Int) {
        val headerParts = mutableListOf<String>()
        headerParts.add(setlist.title)

        setlist.performanceDate?.let {
            headerParts.add(dateFormat.format(it))
        }

        if (!setlist.notes.isNullOrBlank()) {
            headerParts.add("메모: ${setlist.notes}")
        }

        val headerText = headerParts.joinToString(" | ")

        val paint = Paint().apply {
            textSize = 11f
            color = DARK_GRAY_COLOR
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val headerY = pageHeight - 20f
        canvas.drawText(headerText, pageWidth / 2f, headerY, paint)
    }

    /**
     * Draw slot content
     */
    private fun drawSlot(
        canvas: Canvas,
        slot: Slot,
        x: Float,
        y: Float,
        width: Float,
        pageHeight: Int
    ) {
        var currentY = pageHeight - y

        // First slot: render song info
        if (slot.isFirstSlot && slot.songInfo != null) {
            // Line 1: Song number + title + basic info
            val infoItems = mutableListOf<String>()
            slot.songInfo.key?.let { infoItems.add(it) }
            slot.songInfo.tempo?.let { infoItems.add(it) }
            slot.songInfo.timeSignature?.let { infoItems.add(it) }

            val infoString = if (infoItems.isNotEmpty()) {
                "  (${infoItems.joinToString(" / ")})"
            } else {
                ""
            }

            val titleLine = "${slot.songIndex}. ${slot.songTitle}${infoString}"

            // Draw title with text wrapping
            val titlePaint = Paint().apply {
                textSize = 12f
                color = Color.BLACK
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val titleLines = wrapText(titleLine, titlePaint, width)
            titleLines.forEachIndexed { index, line ->
                val lineY = currentY - 15f - (index * 16f)
                canvas.drawText(line, x, lineY, titlePaint)
            }

            currentY -= (15f + titleLines.size * 16f + 7f)

            // Line 2: Song structure with text wrapping
            if (slot.songInfo.structure.isNotEmpty()) {
                // Replace arrow character for better compatibility
                val structureText = slot.songInfo.structure.replace(" → ", " > ")

                val structurePaint = Paint().apply {
                    textSize = 10f
                    color = DARK_GRAY_COLOR
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }

                val structureLines = wrapText(structureText, structurePaint, width)
                structureLines.forEachIndexed { index, line ->
                    val lineY = currentY - 12f - (index * 14f)
                    canvas.drawText(line, x, lineY, structurePaint)
                }

                currentY -= (12f + structureLines.size * 14f)
            }

            currentY -= 3f // Gap
        }

        // Render sheet music image
        if (slot.imageData != null) {
            try {
                // Reserve space for notes
                val notesHeight = if (slot.isFirstSlot && !slot.songInfo?.notes.isNullOrBlank()) {
                    40f
                } else {
                    0f
                }

                val availableHeight = currentY - MARGIN - notesHeight

                // Decode image
                val bitmap = BitmapFactory.decodeByteArray(slot.imageData, 0, slot.imageData.size)

                if (bitmap != null) {
                    // Scale image maintaining aspect ratio
                    val imageWidth = bitmap.width.toFloat()
                    val imageHeight = bitmap.height.toFloat()
                    val imageAspect = imageWidth / imageHeight
                    val rectAspect = width / availableHeight

                    val drawWidth: Float
                    val drawHeight: Float

                    if (imageAspect > rectAspect) {
                        // Image is wider → fit to width
                        drawWidth = width
                        drawHeight = width / imageAspect
                    } else {
                        // Image is taller → fit to height
                        drawHeight = availableHeight
                        drawWidth = availableHeight * imageAspect
                    }

                    // Center image horizontally
                    val imageX = x + (width - drawWidth) / 2
                    val imageY = currentY - drawHeight

                    val destRect = RectF(imageX, imageY, imageX + drawWidth, imageY + drawHeight)
                    canvas.drawBitmap(bitmap, null, destRect, null)

                    bitmap.recycle()

                    currentY = imageY

                    // Render notes
                    if (slot.isFirstSlot && !slot.songInfo?.notes.isNullOrBlank()) {
                        val notesPaint = Paint().apply {
                            textSize = 11f
                            color = Color.GRAY
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                            isAntiAlias = true
                        }

                        val notesText = "메모: ${slot.songInfo!!.notes}"
                        val notesLines = wrapText(notesText, notesPaint, width)
                        notesLines.forEachIndexed { index, line ->
                            val lineY = currentY - 10f - (index * 13f)
                            canvas.drawText(line, x, lineY, notesPaint)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Error message on failure
                val errorPaint = Paint().apply {
                    textSize = 11f
                    color = RED_COLOR
                    isAntiAlias = true
                }
                canvas.drawText("악보 로드 실패", x, currentY - 20f, errorPaint)
            }
        } else if (slot.isFirstSlot) {
            // No sheet music message
            val noImagePaint = Paint().apply {
                textSize = 11f
                color = LIGHT_GRAY_COLOR
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }
            canvas.drawText("악보 없음", x, currentY - 20f, noImagePaint)
        }
    }

    /**
     * Wrap text to fit within maximum width
     */
    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            val width = paint.measureText(testLine)

            if (width > maxWidth && currentLine.isNotEmpty()) {
                // Current line is too long, save it and start new line
                lines.add(currentLine)
                currentLine = word
            } else {
                currentLine = testLine
            }
        }

        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }

        return lines
    }
}
