package com.musicon.util

object PianoChordDatabase {

    val rootToPitchClass: Map<String, Int> = mapOf(
        "C" to 0, "C#" to 1, "Db" to 1,
        "D" to 2, "D#" to 3, "Eb" to 3,
        "E" to 4,
        "F" to 5, "F#" to 6, "Gb" to 6,
        "G" to 7, "G#" to 8, "Ab" to 8,
        "A" to 9, "A#" to 10, "Bb" to 10,
        "B" to 11
    )

    private val intervalsByQuality: Map<String, List<Int>> = mapOf(
        "" to listOf(0, 4, 7),               // Major
        "m" to listOf(0, 3, 7),              // minor
        "7" to listOf(0, 4, 7, 10),          // dominant 7
        "maj7" to listOf(0, 4, 7, 11),       // major 7
        "m7" to listOf(0, 3, 7, 10),         // minor 7
        "dim" to listOf(0, 3, 6),            // diminished
        "aug" to listOf(0, 4, 8),            // augmented
        "sus2" to listOf(0, 2, 7),           // sus2
        "sus4" to listOf(0, 5, 7),           // sus4
        "m7b5" to listOf(0, 3, 6, 10),       // half-diminished
        "dim7" to listOf(0, 3, 6, 9),        // diminished 7
        "mM7" to listOf(0, 3, 7, 11),        // minor-major 7
        // Extended
        "add9" to listOf(0, 4, 7, 14),       // add9 (14 = 9th above)
        "6" to listOf(0, 4, 7, 9),           // major 6
        "m6" to listOf(0, 3, 7, 9),          // minor 6
        "9" to listOf(0, 4, 7, 10, 14),      // dominant 9
        "maj9" to listOf(0, 4, 7, 11, 14),   // major 9
        "m9" to listOf(0, 3, 7, 10, 14),     // minor 9
        "7sus4" to listOf(0, 5, 7, 10),      // 7sus4
        "7b9" to listOf(0, 4, 7, 10, 13),    // 7♭9
        "7#9" to listOf(0, 4, 7, 10, 15),    // 7♯9
        "13" to listOf(0, 4, 7, 10, 14, 21)  // 13
    )

    /**
     * Returns pitch classes (0-11) that are active for the given chord.
     * Extended intervals (>11) are wrapped to 0-11.
     */
    fun pitchClasses(root: String, quality: String): Set<Int> {
        val rootPc = rootToPitchClass[root] ?: 0
        val intervals = intervalsByQuality[quality] ?: listOf(0, 4, 7)
        return intervals.map { (rootPc + it) % 12 }.toSet()
    }
}
