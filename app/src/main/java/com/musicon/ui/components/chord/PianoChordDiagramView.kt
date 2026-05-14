package com.musicon.ui.components.chord

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Piano chord diagram showing two octaves (C to B, 14 white keys).
 * Highlighted keys correspond to the chord's pitch classes.
 */
@Composable
fun PianoChordDiagramView(
    activePitchClasses: Set<Int>,
    modifier: Modifier = Modifier,
    height: Dp = 80.dp,
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    whiteKeyColor: Color = Color.White,
    blackKeyColor: Color = Color(0xFF222222),
    borderColor: Color = Color(0xFF888888)
) {
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        drawPianoKeys(activePitchClasses, highlightColor, whiteKeyColor, blackKeyColor, borderColor)
    }
}

// White key pitch classes per octave, in order C D E F G A B
private val whiteKeyPitchClasses = listOf(0, 2, 4, 5, 7, 9, 11)
// Black key pitch classes per octave: C# D# F# G# A#
private val blackKeyPitchClasses = listOf(1, 3, 6, 8, 10)
// Black key positions relative to white keys (0-indexed white key to the left)
// C#=between C(0) and D(1), D#=between D(1) and E(2), F#=between F(3) and G(4), G#=between G(4) and A(5), A#=between A(5) and B(6)
private val blackKeyWhitePositions = listOf(0, 1, 3, 4, 5) // white key index to the left of each black key

private fun DrawScope.drawPianoKeys(
    activePitchClasses: Set<Int>,
    highlightColor: Color,
    whiteKeyColor: Color,
    blackKeyColor: Color,
    borderColor: Color
) {
    val octaves = 2
    val whiteKeysPerOctave = 7
    val totalWhiteKeys = whiteKeysPerOctave * octaves
    val whiteKeyWidth = size.width / totalWhiteKeys
    val whiteKeyHeight = size.height
    val blackKeyWidth = whiteKeyWidth * 0.6f
    val blackKeyHeight = whiteKeyHeight * 0.62f

    // Draw white keys
    for (octave in 0 until octaves) {
        for (i in 0 until whiteKeysPerOctave) {
            val pitchClass = whiteKeyPitchClasses[i]
            val keyX = (octave * whiteKeysPerOctave + i) * whiteKeyWidth
            val isActive = activePitchClasses.contains(pitchClass)
            val fillColor = if (isActive) highlightColor.copy(alpha = 0.75f) else whiteKeyColor
            drawRect(fillColor, topLeft = Offset(keyX, 0f), size = Size(whiteKeyWidth, whiteKeyHeight))
            drawRect(borderColor, topLeft = Offset(keyX, 0f), size = Size(whiteKeyWidth, whiteKeyHeight), style = Stroke(width = 1f))
        }
    }

    // Draw black keys on top
    for (octave in 0 until octaves) {
        for (b in 0 until 5) {
            val pitchClass = blackKeyPitchClasses[b]
            val whiteKeyIdx = blackKeyWhitePositions[b]
            val keyX = (octave * whiteKeysPerOctave + whiteKeyIdx) * whiteKeyWidth + whiteKeyWidth - blackKeyWidth / 2f
            val isActive = activePitchClasses.contains(pitchClass)
            val fillColor = if (isActive) highlightColor else blackKeyColor
            drawRect(fillColor, topLeft = Offset(keyX, 0f), size = Size(blackKeyWidth, blackKeyHeight))
            drawRect(borderColor, topLeft = Offset(keyX, 0f), size = Size(blackKeyWidth, blackKeyHeight), style = Stroke(width = 0.5f))
        }
    }
}
