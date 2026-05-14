package com.musicon.ui.components.chord

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musicon.domain.model.GuitarChordVoicing
import kotlin.math.min

@Composable
fun GuitarChordDiagramView(
    voicing: GuitarChordVoicing?,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    dotColor: Color = MaterialTheme.colorScheme.primary,
    lineColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val dotColorArgb = dotColor
    val lineColorArgb = lineColor
    val textColorArgb = textColor

    Canvas(modifier = modifier.size(size)) {
        if (voicing == null) {
            drawEmptyDiagram(lineColorArgb)
            return@Canvas
        }
        drawGuitarDiagram(voicing, dotColorArgb, lineColorArgb, textColorArgb)
    }
}

private fun DrawScope.drawEmptyDiagram(lineColor: Color) {
    val strings = 6
    val frets = 5
    val padding = size.width * 0.15f
    val gridWidth = size.width - padding * 2
    val gridHeight = size.height * 0.75f
    val stringSpacing = gridWidth / (strings - 1)
    val fretSpacing = gridHeight / frets
    val startX = padding
    val startY = size.height * 0.2f

    // Draw frets
    for (f in 0..frets) {
        val y = startY + f * fretSpacing
        drawLine(lineColor, Offset(startX, y), Offset(startX + gridWidth, y), strokeWidth = if (f == 0) 3f else 1f)
    }
    // Draw strings
    for (s in 0 until strings) {
        val x = startX + s * stringSpacing
        drawLine(lineColor, Offset(x, startY), Offset(x, startY + gridHeight), strokeWidth = 1f)
    }
}

private fun DrawScope.drawGuitarDiagram(
    voicing: GuitarChordVoicing,
    dotColor: Color,
    lineColor: Color,
    textColor: Color
) {
    val strings = 6
    val visibleFrets = 5

    val padding = size.width * 0.15f
    val topPadding = size.height * 0.22f
    val gridWidth = size.width - padding * 2
    val gridHeight = size.height * 0.68f
    val stringSpacing = gridWidth / (strings - 1)
    val fretSpacing = gridHeight / visibleFrets
    val startX = padding
    val startY = topPadding

    val frets = voicing.frets
    val fingers = voicing.fingers
    val baseFret = voicing.baseFret

    // Determine fret window
    val windowStart = if (baseFret > 1) baseFret else 1
    val showNut = baseFret <= 1

    // Draw nut or position marker
    if (showNut) {
        drawLine(lineColor, Offset(startX, startY), Offset(startX + gridWidth, startY), strokeWidth = 4f)
    } else {
        // Draw baseFret text
        drawContext.canvas.nativeCanvas.drawText(
            "${baseFret}fr",
            startX - 2f,
            startY + fretSpacing * 0.6f,
            android.graphics.Paint().apply {
                color = android.graphics.Color.argb(
                    (textColor.alpha * 255).toInt(),
                    (textColor.red * 255).toInt(),
                    (textColor.green * 255).toInt(),
                    (textColor.blue * 255).toInt()
                )
                textSize = size.height * 0.08f
                textAlign = android.graphics.Paint.Align.RIGHT
            }
        )
        drawLine(lineColor, Offset(startX, startY), Offset(startX + gridWidth, startY), strokeWidth = 1f)
    }

    // Draw frets
    for (f in 1..visibleFrets) {
        val y = startY + f * fretSpacing
        drawLine(lineColor, Offset(startX, y), Offset(startX + gridWidth, y), strokeWidth = 1f)
    }

    // Draw strings
    for (s in 0 until strings) {
        val x = startX + s * stringSpacing
        drawLine(lineColor, Offset(x, startY), Offset(x, startY + gridHeight), strokeWidth = 1f)
    }

    // Draw string indicators (mute/open) above nut and dots on fretboard
    val indicatorY = startY - size.height * 0.08f
    val dotRadius = min(stringSpacing, fretSpacing) * 0.32f

    for (i in 0 until strings) {
        val stringIndex = strings - 1 - i  // 0=high e (right), 5=low E (left) visually
        val x = startX + i * stringSpacing
        val fretVal = frets.getOrNull(stringIndex)
        val finger = fingers.getOrNull(stringIndex)

        when {
            fretVal == null -> {
                // Muted (X)
                val xSize = dotRadius * 0.7f
                drawLine(lineColor, Offset(x - xSize, indicatorY - xSize), Offset(x + xSize, indicatorY + xSize), strokeWidth = 2f)
                drawLine(lineColor, Offset(x + xSize, indicatorY - xSize), Offset(x - xSize, indicatorY + xSize), strokeWidth = 2f)
            }
            fretVal == 0 -> {
                // Open string (O)
                drawCircle(lineColor, dotRadius * 0.7f, Offset(x, indicatorY), style = Stroke(width = 2f))
            }
            else -> {
                // Fretted note
                val relativeFret = fretVal - windowStart + 1
                if (relativeFret in 1..visibleFrets) {
                    val dotX = x
                    val dotY = startY + (relativeFret - 0.5f) * fretSpacing

                    // Check for barre
                    val isBarre = voicing.isBarre && finger == 1
                    if (isBarre) {
                        // Find barre extent
                        val barreStrings = frets.indices.filter { idx ->
                            val f2 = frets[idx]
                            val fn2 = fingers[idx]
                            f2 != null && f2 == fretVal && fn2 == 1
                        }
                        if (barreStrings.size >= 2) {
                            val leftIdx = strings - 1 - (barreStrings.maxOrNull() ?: stringIndex)
                            val rightIdx = strings - 1 - (barreStrings.minOrNull() ?: stringIndex)
                            val barreX1 = startX + leftIdx * stringSpacing
                            val barreX2 = startX + rightIdx * stringSpacing
                            drawRect(
                                dotColor,
                                topLeft = Offset(barreX1 - dotRadius, dotY - dotRadius),
                                size = Size(barreX2 - barreX1 + dotRadius * 2, dotRadius * 2)
                            )
                        }
                    } else {
                        drawCircle(dotColor, dotRadius, Offset(dotX, dotY))
                    }

                    // Finger number
                    if (finger != null && finger > 0) {
                        drawContext.canvas.nativeCanvas.drawText(
                            finger.toString(),
                            dotX,
                            dotY + size.height * 0.035f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.WHITE
                                textSize = dotRadius * 1.1f
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                        )
                    }
                }
            }
        }
    }
}
