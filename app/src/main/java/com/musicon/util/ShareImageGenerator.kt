package com.musicon.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.Song
import com.musicon.ui.theme.BadgeKeyColor
import com.musicon.ui.theme.BadgeTempoColor
import com.musicon.ui.theme.BadgeTimeColor
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

/**
 * 곡/콘티를 카카오톡 등에 공유하기 위한 "카드 이미지"(세로로 긴 단일 PNG)를 생성.
 *
 * - 다크 테마, 상단 "Musicon" 브랜드 + 날짜, 제목/곡수
 * - 각 곡: 번호·제목, 코드/템포/박자 색상 배지, 구조(색상 배지 + → + ×N), 악보 이미지(가로 꽉 채움), 메모
 * - 서버 불필요: 순수 렌더링. 실제 데이터 전달은 함께 첨부하는 .musicon 파일이 담당.
 *
 * 측정→그리기 2패스: canvas==null이면 높이만 계산, canvas!=null이면 실제로 그림.
 */
object ShareImageGenerator {

    private const val WIDTH = 1080
    private const val MARGIN = 48f
    private const val CONTENT_W = WIDTH - MARGIN * 2

    private val BG = Color.rgb(20, 20, 24)
    private val CARD = Color.rgb(32, 32, 38)
    private val TEXT_PRIMARY = Color.WHITE
    private val TEXT_SECONDARY = Color.rgb(170, 170, 178)
    private val DIVIDER = Color.rgb(55, 55, 62)
    private val ACCENT = androidx.compose.ui.graphics.Color(0xFFD9A521).toArgb() // AccentGold
    private val ARROW = Color.rgb(130, 130, 138)

    private val dateFormat = SimpleDateFormat("yyyy. M. d.", Locale.getDefault())

    private data class StructureBadge(val label: String, val count: Int, val color: Int)

    private data class Block(
        val number: Int?,
        val title: String,
        val key: String?,
        val tempo: String?,
        val timeSignature: String?,
        val badges: List<StructureBadge>,
        val images: List<ByteArray>,
        val notes: String?
    )

    // ── Public API ───────────────────────────────────────────────

    fun generateSetlistImage(
        context: Context,
        setlist: Setlist,
        songImages: Map<UUID, List<ByteArray>>,
        songs: Map<UUID, Song>,
        customizations: List<SectionCustomization>
    ): File {
        val map = customizations.associateBy { it.type }
        val blocks = setlist.items.sortedBy { it.order }.mapIndexed { idx, item ->
            Block(
                number = idx + 1,
                title = item.title,
                key = item.key,
                tempo = item.tempo?.toString(),
                timeSignature = item.timeSignature,
                badges = buildBadges(item.sections.sortedBy { it.order }.map { it.type to (map[it.type]?.displayText ?: it.displayLabel) }, map),
                images = songImages[item.originalSongId] ?: emptyList(),
                notes = item.notes ?: songs[item.originalSongId]?.notes
            )
        }
        val title = setlist.title
        val subtitle = "${setlist.items.size}곡"
        val dateText = setlist.performanceDate?.let { dateFormat.format(it) }
        return render(context, title, subtitle, dateText, blocks, setlist.title)
    }

    fun generateSongImage(
        context: Context,
        song: Song,
        customizations: List<SectionCustomization>
    ): File {
        val map = customizations.associateBy { it.type }
        val block = Block(
            number = null,
            title = song.title,
            key = song.key,
            tempo = song.tempo?.toString(),
            timeSignature = song.timeSignature,
            badges = buildBadges(song.sections.sortedBy { it.order }.map { it.type to (map[it.type]?.displayText ?: it.displayLabel) }, map),
            images = song.sheetMusicImages,
            notes = song.notes
        )
        return render(context, song.title, null, null, listOf(block), song.title, headerAsBlockTitle = true)
    }

    // ── Rendering ────────────────────────────────────────────────

    private fun render(
        context: Context,
        headerTitle: String,
        headerSubtitle: String?,
        dateText: String?,
        blocks: List<Block>,
        fileBaseName: String,
        headerAsBlockTitle: Boolean = false
    ): File {
        val height = draw(null, headerTitle, headerSubtitle, dateText, blocks, headerAsBlockTitle).toInt().coerceAtLeast(2)
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(BG)
        draw(canvas, headerTitle, headerSubtitle, dateText, blocks, headerAsBlockTitle)

        val safeName = fileBaseName.replace(Regex("[^a-zA-Z0-9가-힣]"), "_").take(40)
        val file = File(context.cacheDir, "share_${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file
    }

    /** canvas==null → 높이 측정만. 반환값 = 최종 Y(측정 시 전체 높이). */
    private fun draw(
        canvas: Canvas?,
        headerTitle: String,
        headerSubtitle: String?,
        dateText: String?,
        blocks: List<Block>,
        headerAsBlockTitle: Boolean
    ): Float {
        val x = MARGIN
        var y = MARGIN

        // 브랜드 + 날짜
        val brandPaint = textPaint(30f, ACCENT, bold = true)
        val datePaint = textPaint(26f, TEXT_SECONDARY)
        y += 30f
        canvas?.drawText("♫ Musicon", x, y, brandPaint)
        dateText?.let {
            canvas?.drawText(it, WIDTH - MARGIN - datePaint.measureText(it), y, datePaint)
        }
        y += 20f
        canvas?.let { drawDivider(it, x, y) }
        y += 24f

        // 제목
        val titlePaint = textPaint(48f, TEXT_PRIMARY, bold = true)
        for (line in wrap(headerTitle, titlePaint, CONTENT_W)) {
            y += 54f
            canvas?.drawText(line, x, y, titlePaint)
        }
        headerSubtitle?.let {
            y += 34f
            canvas?.drawText(it, x, y, textPaint(26f, TEXT_SECONDARY))
        }
        y += 20f

        blocks.forEachIndexed { index, block ->
            y += 18f

            // 번호·제목 (단일 곡 공유는 상단 제목과 중복이므로 생략)
            if (!headerAsBlockTitle) {
                val numTitle = (block.number?.let { "$it. " } ?: "") + block.title
                val songTitlePaint = textPaint(34f, TEXT_PRIMARY, bold = true)
                for (line in wrap(numTitle, songTitlePaint, CONTENT_W)) {
                    y += 42f
                    canvas?.drawText(line, x, y, songTitlePaint)
                }
                y += 10f
            }

            // 코드/템포/박자 배지
            y = drawInfoBadges(canvas, block.key, block.tempo, block.timeSignature, x, y)

            // 구조 배지
            if (block.badges.isNotEmpty()) {
                y += 8f
                y = drawStructureBadges(canvas, block.badges, x, y)
            }
            y += 14f

            // 악보 이미지 (가로 꽉 채움, 흰 배경 카드)
            for (img in block.images) {
                val (iw, ih) = decodeSize(img)
                if (iw > 0 && ih > 0) {
                    val drawH = CONTENT_W * ih / iw
                    if (canvas != null) {
                        val bgPaint = Paint().apply { color = Color.WHITE; isAntiAlias = true }
                        canvas.drawRoundRect(RectF(x, y, x + CONTENT_W, y + drawH), 12f, 12f, bgPaint)
                        val bmp = BitmapFactory.decodeByteArray(img, 0, img.size)
                        if (bmp != null) {
                            canvas.drawBitmap(bmp, null, RectF(x, y, x + CONTENT_W, y + drawH), null)
                            bmp.recycle()
                        }
                    }
                    y += drawH + 12f
                }
            }

            // 메모
            if (!block.notes.isNullOrBlank()) {
                val notesPaint = textPaint(24f, TEXT_SECONDARY, italic = true)
                for (line in wrap("메모: ${block.notes}", notesPaint, CONTENT_W)) {
                    y += 32f
                    canvas?.drawText(line, x, y, notesPaint)
                }
            }

            y += 20f
            if (index < blocks.size - 1) {
                canvas?.let { drawDivider(it, x, y) }
                y += 8f
            }
        }

        // 푸터
        y += 24f
        canvas?.let { drawDivider(it, x, y) }
        y += 30f
        canvas?.drawText("♫ Musicon", x, y, textPaint(24f, TEXT_SECONDARY))
        y += MARGIN
        return y
    }

    private fun drawDivider(canvas: Canvas, x: Float, y: Float) {
        val p = Paint().apply { color = DIVIDER; strokeWidth = 2f; isAntiAlias = true }
        canvas.drawLine(x, y, WIDTH - MARGIN, y, p)
    }

    /** 코드/템포/박자 색상 알약 배지. 반환값 = 배지 행 하단 Y. */
    private fun drawInfoBadges(canvas: Canvas?, key: String?, tempo: String?, timeSignature: String?, x: Float, topY: Float): Float {
        val items = buildList {
            key?.let { add(it to BadgeKeyColor.toArgb()) }
            tempo?.let { add("$it BPM" to BadgeTempoColor.toArgb()) }
            timeSignature?.let { add(it to BadgeTimeColor.toArgb()) }
        }
        if (items.isEmpty()) return topY

        val h = 46f
        val pad = 18f
        val gap = 12f
        val measurePaint = textPaint(26f, TEXT_PRIMARY, bold = true)
        var bx = x
        val y = topY + h
        for ((text, color) in items) {
            val w = measurePaint.measureText(text) + pad * 2
            if (canvas != null) {
                val bg = Paint().apply { this.color = withAlpha(color, 0.22f); isAntiAlias = true }
                canvas.drawRoundRect(RectF(bx, topY, bx + w, topY + h), 10f, 10f, bg)
                val tp = textPaint(26f, color, bold = true)
                val baseline = topY + h / 2f - (tp.fontMetrics.ascent + tp.fontMetrics.descent) / 2f
                canvas.drawText(text, bx + pad, baseline, tp)
            }
            bx += w + gap
        }
        return y
    }

    /** 구조: 색상 배지 + → + ×N, width 초과 시 래핑. 반환값 = 마지막 행 하단 Y. */
    private fun drawStructureBadges(canvas: Canvas?, badges: List<StructureBadge>, x: Float, topY: Float): Float {
        val h = 44f
        val pad = 16f
        val arrowSpace = 8f
        val arrowW = 22f
        val rowGap = 10f
        val boxPaint = textPaint(24f, Color.WHITE, bold = true)
        val arrowPaint = textPaint(26f, ARROW)

        var rowY = topY
        var bx = x
        for ((index, badge) in badges.withIndex()) {
            val text = if (badge.count > 1) "${badge.label} ×${badge.count}" else badge.label
            val w = boxPaint.measureText(text) + pad * 2
            val arrow = if (index < badges.size - 1) arrowW else 0f
            val total = w + arrowSpace + arrow + arrowSpace
            if (bx + total > x + CONTENT_W && bx > x) {
                rowY += h + rowGap
                bx = x
            }
            if (canvas != null) {
                val bg = Paint().apply { color = badge.color; isAntiAlias = true }
                canvas.drawRoundRect(RectF(bx, rowY, bx + w, rowY + h), 10f, 10f, bg)
                val baseline = rowY + h / 2f - (boxPaint.fontMetrics.ascent + boxPaint.fontMetrics.descent) / 2f
                canvas.drawText(text, bx + pad, baseline, boxPaint)
            }
            bx += w + arrowSpace
            if (index < badges.size - 1) {
                if (canvas != null) {
                    val ab = rowY + h / 2f - (arrowPaint.fontMetrics.ascent + arrowPaint.fontMetrics.descent) / 2f
                    canvas.drawText("›", bx, ab, arrowPaint)
                }
                bx += arrow + arrowSpace
            }
        }
        return rowY + h
    }

    // ── Helpers ──────────────────────────────────────────────────

    private fun buildBadges(
        typeAndLabels: List<Pair<SectionType, String>>,
        map: Map<SectionType, SectionCustomization>
    ): List<StructureBadge> {
        val out = mutableListOf<StructureBadge>()
        for ((type, label) in typeAndLabels) {
            val color = (map[type]?.color ?: type.color).toArgb()
            val last = out.lastOrNull()
            if (last != null && last.label == label) {
                out[out.size - 1] = last.copy(count = last.count + 1)
            } else {
                out.add(StructureBadge(label, 1, color))
            }
        }
        return out
    }

    private fun decodeSize(data: ByteArray): Pair<Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, opts)
        return opts.outWidth to opts.outHeight
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        Color.argb((alpha * 255).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    private fun textPaint(size: Float, color: Int, bold: Boolean = false, italic: Boolean = false): Paint =
        Paint().apply {
            textSize = size
            this.color = color
            isAntiAlias = true
            typeface = Typeface.create(
                Typeface.DEFAULT,
                when {
                    bold && italic -> Typeface.BOLD_ITALIC
                    bold -> Typeface.BOLD
                    italic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
            )
        }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var cur = ""
        for (word in words) {
            val test = if (cur.isEmpty()) word else "$cur $word"
            if (paint.measureText(test) > maxWidth && cur.isNotEmpty()) {
                lines.add(cur); cur = word
            } else cur = test
        }
        if (cur.isNotEmpty()) lines.add(cur)
        return lines
    }
}
