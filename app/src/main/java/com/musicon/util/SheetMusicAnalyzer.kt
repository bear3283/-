package com.musicon.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 악보 한 장을 분석한 결과. 모든 좌표는 이미지 크기에 대한 0..1 비율.
 *
 * 공연 모드에서 악보를 크게 보여주기 위해 두 가지를 담는다.
 *  - [left]..[right], [top]..[bottom]: 흰 여백을 뺀 실제 내용 영역
 *  - [gaps]: 단과 단 사이 빈 줄의 위치. 페이지를 가로 띠로 자를 때 여기서 잘라야 단이 반토막 나지 않는다.
 */
data class SheetAnalysis(
    val imageWidth: Int,
    val imageHeight: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val gaps: List<Float>
) {
    private val contentWidthPx: Float get() = (right - left) * imageWidth
    private val contentHeightPx: Float get() = (bottom - top) * imageHeight

    /**
     * 화면 폭을 꽉 채우도록 악보를 확대했을 때, 세로로 몇 화면이 필요한지.
     *
     * 악보의 음표 크기는 **표시되는 페이지 폭**에만 비례한다. 그래서 폭을 화면에 맞춰 키우고
     * 넘치는 세로를 여러 장으로 나눠 넘기는 것이, 폰에서 악보를 가장 크게 보는 방법이다.
     */
    fun bandCountFor(viewportWidth: Int, viewportHeight: Int): Int {
        if (viewportWidth <= 0 || viewportHeight <= 0) return 1
        if (contentWidthPx <= 0f || contentHeightPx <= 0f) return 1
        val needed = (contentHeightPx * viewportWidth) / (contentWidthPx * viewportHeight)
        return needed.roundToInt().coerceIn(1, MAX_BANDS)
    }

    /** 내용 영역을 [bandCount]개의 가로 띠로 나눈다. 자르는 위치는 가장 가까운 단 사이 빈 줄로 스냅한다. */
    fun bandRanges(bandCount: Int): List<ClosedFloatingPointRange<Float>> =
        bandRangesOf(top, bottom, gaps, bandCount)

    companion object {
        /** 한 장을 이보다 많이 쪼개지는 않는다(넘길 횟수가 지나치게 늘어난다). */
        const val MAX_BANDS = 6
    }
}

object SheetMusicAnalyzer {

    /** 분석용으로 줄여서 디코딩할 목표 폭. 빈 줄만 찾으면 되므로 이 정도로 충분하다. */
    private const val ANALYSIS_WIDTH = 400

    /** 이 값보다 어두우면 '잉크'로 본다(0~255). */
    private const val INK_LUMA = 170

    /** 한 줄에서 잉크가 이 비율을 넘으면 내용이 있는 줄로 본다. */
    private const val ROW_INK_THRESHOLD = 0.004f
    private const val COL_INK_THRESHOLD = 0.004f

    /** 여백을 자를 때 남기는 약간의 안전 여유(내용 폭 대비). */
    private const val PADDING_RATIO = 0.01f

    /**
     * 악보 이미지를 분석한다. 실패하면 null(호출 쪽은 원본 전체를 그대로 쓰면 된다).
     *
     * 원본을 그대로 디코딩하면 메모리를 크게 쓰므로 폭 400px 정도로 줄여서 훑는다.
     */
    fun analyze(bytes: ByteArray): SheetAnalysis? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, ANALYSIS_WIDTH)
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null

            val analysis = analyzeBitmap(bitmap, bounds.outWidth, bounds.outHeight)
            bitmap.recycle()
            analysis
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    private fun analyzeBitmap(bitmap: Bitmap, originalWidth: Int, originalHeight: Int): SheetAnalysis? {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return null

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val rowInk = FloatArray(h)
        val colInk = FloatArray(w)
        for (y in 0 until h) {
            val base = y * w
            for (x in 0 until w) {
                val p = pixels[base + x]
                // 밝기(대략적인 luma). 알파가 없는 스캔 이미지 기준.
                val luma = ((p shr 16 and 0xFF) * 299 + (p shr 8 and 0xFF) * 587 + (p and 0xFF) * 114) / 1000
                if (luma < INK_LUMA) {
                    rowInk[y] += 1f
                    colInk[x] += 1f
                }
            }
        }
        for (y in 0 until h) rowInk[y] = rowInk[y] / w
        for (x in 0 until w) colInk[x] = colInk[x] / h

        val rows = contentRange(rowInk, ROW_INK_THRESHOLD) ?: return null
        val cols = contentRange(colInk, COL_INK_THRESHOLD) ?: return null

        val pad = (cols.last - cols.first + 1) * PADDING_RATIO
        val left = ((cols.first - pad) / w).coerceIn(0f, 1f)
        val right = ((cols.last + 1 + pad) / w).coerceIn(0f, 1f)
        val top = ((rows.first - pad) / h).coerceIn(0f, 1f)
        val bottom = ((rows.last + 1 + pad) / h).coerceIn(0f, 1f)
        if (right - left <= 0f || bottom - top <= 0f) return null

        val gaps = gapCenters(rowInk, ROW_INK_THRESHOLD, rows).map { it.toFloat() / h }

        return SheetAnalysis(
            imageWidth = originalWidth,
            imageHeight = originalHeight,
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            gaps = gaps
        )
    }

    /**
     * 이미지에서 한 띠만 잘라 디코딩한다.
     *
     * 전체를 디코딩한 뒤 잘라내면 큰 비트맵을 통째로 메모리에 올려야 하므로,
     * 필요한 영역만 [BitmapRegionDecoder]로 읽는다.
     */
    @Suppress("DEPRECATION")
    fun decodeBand(
        bytes: ByteArray,
        analysis: SheetAnalysis,
        band: ClosedFloatingPointRange<Float>,
        reqWidth: Int
    ): Bitmap? {
        return try {
            val rect = Rect(
                (analysis.left * analysis.imageWidth).toInt().coerceIn(0, analysis.imageWidth - 1),
                (band.start * analysis.imageHeight).toInt().coerceIn(0, analysis.imageHeight - 1),
                (analysis.right * analysis.imageWidth).toInt().coerceIn(1, analysis.imageWidth),
                (band.endInclusive * analysis.imageHeight).toInt().coerceIn(1, analysis.imageHeight)
            )
            if (rect.width() <= 0 || rect.height() <= 0) return null

            val decoder = BitmapRegionDecoder.newInstance(bytes, 0, bytes.size, false) ?: return null
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(rect.width(), reqWidth)
            }
            val bitmap = decoder.decodeRegion(rect, options)
            decoder.recycle()
            bitmap
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    private fun sampleSize(sourceWidth: Int, reqWidth: Int): Int {
        if (reqWidth <= 0 || sourceWidth <= reqWidth) return 1
        var sample = 1
        while (sourceWidth / (sample * 2) >= reqWidth) sample *= 2
        return sample
    }
}

// ── 순수 로직 (기기 없이 테스트 가능) ────────────────────────────────────────

/** 잉크가 있는 첫 줄~마지막 줄. 전부 비어 있으면 null. */
internal fun contentRange(ink: FloatArray, threshold: Float): IntRange? {
    val first = ink.indexOfFirst { it > threshold }
    if (first < 0) return null
    val last = ink.indexOfLast { it > threshold }
    return first..last
}

/** [range] 안에서 잉크가 없는 구간(=단 사이)의 중앙 위치들. */
internal fun gapCenters(ink: FloatArray, threshold: Float, range: IntRange): List<Int> {
    val centers = mutableListOf<Int>()
    var gapStart = -1
    for (i in range) {
        val blank = ink[i] <= threshold
        if (blank && gapStart < 0) gapStart = i
        if (!blank && gapStart >= 0) {
            centers += (gapStart + i - 1) / 2
            gapStart = -1
        }
    }
    return centers
}

/**
 * [top]..[bottom]을 [bandCount]개로 나눈다.
 *
 * 균등 분할 위치를 먼저 잡고, 그 근처의 단 사이 빈 줄([gaps])로 자르는 위치를 옮긴다.
 * 이렇게 하면 띠 경계에서 단이 반토막 나지 않아, 넘길 때 걸치는 단이 생기지 않는다.
 */
internal fun bandRangesOf(
    top: Float,
    bottom: Float,
    gaps: List<Float>,
    bandCount: Int
): List<ClosedFloatingPointRange<Float>> {
    if (bandCount <= 1 || bottom <= top) return listOf(top..bottom)

    val span = bottom - top
    // 띠 하나가 지나치게 얇아지지 않도록 하는 최소 높이
    val minBand = span / (bandCount * 2f)

    val cuts = mutableListOf<Float>()
    var previous = top
    for (index in 1 until bandCount) {
        val target = top + span * index / bandCount
        val lowerBound = previous + minBand
        val upperBound = bottom - minBand * (bandCount - index)
        val snapped = gaps
            .filter { it in lowerBound..upperBound }
            .minByOrNull { abs(it - target) }
            ?: target.coerceIn(lowerBound, max(lowerBound, upperBound))
        val cut = snapped.coerceIn(lowerBound, max(lowerBound, upperBound))
        cuts += cut
        previous = cut
    }

    val ranges = mutableListOf<ClosedFloatingPointRange<Float>>()
    var start = top
    for (cut in cuts) {
        ranges += start..cut
        start = cut
    }
    ranges += start..bottom
    return ranges
}
