package com.musicon.util

import android.content.Context
import android.graphics.Bitmap
import com.itextpdf.io.image.ImageDataFactory
import com.itextpdf.kernel.colors.ColorConstants
import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Image
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Text
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import com.itextpdf.kernel.pdf.canvas.PdfCanvas
import com.itextpdf.layout.Canvas

object PdfGenerator {

    private val accentGoldColor = DeviceRgb(217, 165, 33)
    private val dateFormat = SimpleDateFormat("yyyy.MM.dd (E)", Locale.getDefault())

    // PDF 설정 (A4 Landscape)
    private const val PAGE_WIDTH = 842f
    private const val PAGE_HEIGHT = 595f
    private const val MARGIN = 30f
    private const val COLUMN_GAP = 30f
    private val COLUMN_WIDTH = (PAGE_WIDTH - MARGIN * 3) / 2f // 391px

    // 슬롯 데이터 클래스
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
     * 세트리스트를 2단 레이아웃 PDF로 생성
     */
    fun generateSetlistPdf(
        context: Context,
        setlist: Setlist,
        songImages: Map<String, List<ByteArray>>,
        customizations: List<SectionCustomization> = emptyList()
    ): File {
        val fileName = "${setlist.title.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
        val file = File(context.cacheDir, fileName)

        val pdfWriter = PdfWriter(FileOutputStream(file))
        val pdfDocument = PdfDocument(pdfWriter)

        // A4 가로 설정
        pdfDocument.defaultPageSize = PageSize(PAGE_WIDTH, PAGE_HEIGHT)

        // 메타데이터
        pdfDocument.documentInfo.title = setlist.title
        pdfDocument.documentInfo.creator = "Musicon"

        // 커스터마이징 맵 생성
        val customizationMap = customizations.associateBy { it.type }

        // 1단계: 슬롯 생성
        val slots = createSlots(setlist, songImages, customizationMap)

        // 2단계: 페이지별 렌더링
        renderPages(pdfDocument, setlist, slots)

        pdfDocument.close()
        return file
    }

    /**
     * 1단계: 슬롯 생성
     */
    private fun createSlots(
        setlist: Setlist,
        songImages: Map<String, List<ByteArray>>,
        customizationMap: Map<SectionType, SectionCustomization>
    ): List<Slot> {
        val slots = mutableListOf<Slot>()

        setlist.items.sortedBy { it.order }.forEachIndexed { index, item ->
            val images = songImages[item.originalSongId.toString()] ?: emptyList()

            // 커스터마이징을 반영한 구조 문자열 생성
            val structureString = item.sections.sortedBy { it.order }
                .joinToString(" → ") { section ->
                    customizationMap[section.type]?.displayText ?: section.displayLabel
                }

            if (images.isEmpty()) {
                // 악보 없음 - 정보만 있는 슬롯
                val songInfo = SongInfo(
                    tempo = item.tempo?.let { "♩ = $it" },
                    key = item.key,
                    timeSignature = item.timeSignature,
                    structure = structureString,
                    notes = item.notes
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
                // 첫 번째 슬롯: 정보 + 첫 악보
                val songInfo = SongInfo(
                    tempo = item.tempo?.let { "♩ = $it" },
                    key = item.key,
                    timeSignature = item.timeSignature,
                    structure = structureString,
                    notes = item.notes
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

                // 나머지 슬롯: 추가 악보만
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
     * 2단계: 페이지별 렌더링
     */
    private fun renderPages(
        pdfDocument: PdfDocument,
        setlist: Setlist,
        slots: List<Slot>
    ) {
        var slotIndex = 0

        while (slotIndex < slots.size) {
            // 새 페이지 시작
            val page = pdfDocument.addNewPage()
            val pdfCanvas = PdfCanvas(page)
            val canvas = Canvas(pdfCanvas, page.pageSize)

            // 페이지 헤더
            drawPageHeader(canvas, setlist)

            // 왼쪽 슬롯
            if (slotIndex < slots.size) {
                drawSlot(
                    canvas = canvas,
                    slot = slots[slotIndex],
                    x = MARGIN,
                    y = 50f,
                    width = COLUMN_WIDTH
                )
                slotIndex++
            }

            // 오른쪽 슬롯
            if (slotIndex < slots.size) {
                drawSlot(
                    canvas = canvas,
                    slot = slots[slotIndex],
                    x = MARGIN * 2 + COLUMN_WIDTH,
                    y = 50f,
                    width = COLUMN_WIDTH
                )
                slotIndex++
            }

            canvas.close()
        }
    }

    /**
     * 페이지 헤더 그리기
     */
    private fun drawPageHeader(canvas: Canvas, setlist: Setlist) {
        val headerParts = mutableListOf<String>()
        headerParts.add(setlist.title)

        setlist.performanceDate?.let {
            headerParts.add(dateFormat.format(it))
        }

        if (!setlist.notes.isNullOrBlank()) {
            headerParts.add("메모: ${setlist.notes}")
        }

        val headerText = headerParts.joinToString(" | ")

        val headerParagraph = Paragraph(headerText)
            .setFontSize(11f)
            .setFontColor(ColorConstants.DARK_GRAY)
            .setTextAlignment(TextAlignment.CENTER)
            .setFixedPosition(MARGIN, PAGE_HEIGHT - 30f, PAGE_WIDTH - MARGIN * 2)

        canvas.add(headerParagraph)
    }

    /**
     * 슬롯 내용 렌더링
     */
    private fun drawSlot(
        canvas: Canvas,
        slot: Slot,
        x: Float,
        y: Float,
        width: Float
    ) {
        var currentY = PAGE_HEIGHT - y

        // 첫 번째 슬롯: 곡 정보 렌더링
        if (slot.isFirstSlot && slot.songInfo != null) {
            // 1행: 곡 번호 + 제목 + 정보
            val infoItems = mutableListOf<String>()
            slot.songInfo.key?.let { infoItems.add("코드: $it") }
            slot.songInfo.tempo?.let { infoItems.add("템포: $it") }
            slot.songInfo.timeSignature?.let { infoItems.add(it) }

            val titleLine = if (infoItems.isNotEmpty()) {
                "${slot.songIndex}. ${slot.songTitle} (${infoItems.joinToString(" | ")})"
            } else {
                "${slot.songIndex}. ${slot.songTitle}"
            }

            val titleParagraph = Paragraph(titleLine)
                .setFontSize(13f)
                .setBold()
                .setFixedPosition(x, currentY - 18f, width)

            canvas.add(titleParagraph)
            currentY -= 18f

            // 2행: 구조 (수동 줄바꿈)
            if (slot.songInfo.structure.isNotEmpty()) {
                // 구조 문자열을 적절한 길이로 나누기
                val maxCharsPerLine = 50 // 한 줄에 들어갈 최대 문자 수
                val structureLines = mutableListOf<String>()
                val parts = slot.songInfo.structure.split(" → ")

                var currentLine = "구조: "
                parts.forEachIndexed { index, part ->
                    val addition = if (index == 0) part else " → $part"
                    if ((currentLine + addition).length > maxCharsPerLine && currentLine != "구조: ") {
                        structureLines.add(currentLine)
                        currentLine = "      $part" // 들여쓰기
                    } else {
                        currentLine += addition
                    }
                }
                if (currentLine.isNotEmpty()) {
                    structureLines.add(currentLine)
                }

                // 각 줄을 렌더링
                structureLines.forEach { line ->
                    val lineParagraph = Paragraph(line)
                        .setFontSize(11f)
                        .setFixedPosition(x, currentY - 14f, width)
                    canvas.add(lineParagraph)
                    currentY -= 14f
                }
            }

            currentY -= 3f // 간격
        }

        // 악보 이미지 렌더링
        if (slot.imageData != null) {
            try {
                // 메모 공간 예약
                val notesHeight = if (slot.isFirstSlot && !slot.songInfo?.notes.isNullOrBlank()) {
                    40f
                } else {
                    0f
                }

                val availableHeight = currentY - MARGIN - notesHeight

                val imageDataFactory = ImageDataFactory.create(slot.imageData)
                val image = Image(imageDataFactory)

                // 비율 유지하며 크기 조정
                val imageWidth = image.imageWidth
                val imageHeight = image.imageHeight
                val imageAspect = imageWidth / imageHeight
                val rectAspect = width / availableHeight

                val drawWidth: Float
                val drawHeight: Float

                if (imageAspect > rectAspect) {
                    // 이미지가 더 넓음 → 너비에 맞춤
                    drawWidth = width
                    drawHeight = width / imageAspect
                } else {
                    // 이미지가 더 높음 → 높이에 맞춤
                    drawHeight = availableHeight
                    drawWidth = availableHeight * imageAspect
                }

                // 이미지 중앙 정렬
                val imageX = x + (width - drawWidth) / 2
                val imageY = currentY - drawHeight

                image.setFixedPosition(imageX, imageY)
                image.scaleToFit(drawWidth, drawHeight)
                canvas.add(image)

                currentY = imageY

                // 메모 렌더링
                if (slot.isFirstSlot && !slot.songInfo?.notes.isNullOrBlank()) {
                    val notesParagraph = Paragraph("메모: ${slot.songInfo!!.notes}")
                        .setFontSize(11f)
                        .setFontColor(ColorConstants.GRAY)
                        .setItalic()
                        .setFixedPosition(x, currentY - 25f, width)

                    canvas.add(notesParagraph)
                }

            } catch (e: Exception) {
                e.printStackTrace()
                // 에러 발생 시 에러 메시지 표시
                val errorParagraph = Paragraph("악보 로드 실패")
                    .setFontSize(11f)
                    .setFontColor(ColorConstants.RED)
                    .setFixedPosition(x, currentY - 20f, width)
                canvas.add(errorParagraph)
            }
        } else if (slot.isFirstSlot) {
            // 악보 없음 메시지
            val noImageParagraph = Paragraph("악보 없음")
                .setFontSize(11f)
                .setFontColor(ColorConstants.LIGHT_GRAY)
                .setItalic()
                .setFixedPosition(x, currentY - 20f, width)
            canvas.add(noImageParagraph)
        }
    }
}
