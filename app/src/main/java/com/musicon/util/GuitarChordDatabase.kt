package com.musicon.util

import com.musicon.domain.model.GuitarChordVoicing

object GuitarChordDatabase {

    // ── Helper shapes (ported from iOS GuitarChordDatabase.swift) ──────────────

    // E-shape barre chord at fret n (e.g. n=1 → F major)
    private fun eM(n: Int) = GuitarChordVoicing(
        frets = listOf(n, n + 2, n + 2, n + 1, n, n),
        fingers = listOf(1, 3, 4, 2, 1, 1),
        baseFret = n
    )

    // A-shape barre chord at fret n (e.g. n=3 → C major)
    private fun aM(n: Int) = GuitarChordVoicing(
        frets = listOf(null, n, n + 2, n + 2, n + 2, n),
        fingers = listOf(null, 1, 3, 3, 3, 1),
        baseFret = n
    )

    // E-shape minor barre at fret n
    private fun em(n: Int) = GuitarChordVoicing(
        frets = listOf(n, n + 2, n + 2, n, n, n),
        fingers = listOf(1, 3, 4, 1, 1, 1),
        baseFret = n
    )

    // A-shape minor barre at fret n
    private fun am(n: Int) = GuitarChordVoicing(
        frets = listOf(null, n, n + 2, n + 2, n + 1, n),
        fingers = listOf(null, 1, 3, 4, 2, 1),
        baseFret = n
    )

    // E-shape dominant 7 at fret n
    private fun e7(n: Int) = GuitarChordVoicing(
        frets = listOf(n, n + 2, n + 2, n + 1, n, n + 1),  // -1 open not valid in barre; adjusted
        fingers = listOf(1, 3, 4, 2, 1, 1),
        baseFret = n
    )

    // A-shape dominant 7 at fret n
    private fun a7(n: Int) = GuitarChordVoicing(
        frets = listOf(null, n, n + 2, n, n + 2, n),
        fingers = listOf(null, 1, 3, 1, 2, 1),
        baseFret = n
    )

    // E-shape minor 7 at fret n
    private fun em7(n: Int) = GuitarChordVoicing(
        frets = listOf(n, n + 2, n + 2, n, n, n),
        fingers = listOf(1, 3, 4, 1, 1, 1),
        baseFret = n
    )

    // A-shape minor 7 at fret n
    private fun am7(n: Int) = GuitarChordVoicing(
        frets = listOf(null, n, n + 2, n, n + 1, n),
        fingers = listOf(null, 1, 3, 1, 2, 1),
        baseFret = n
    )

    // E-shape maj7 at fret n
    private fun emaj7(n: Int) = GuitarChordVoicing(
        frets = listOf(n, n + 2, n + 1, n + 1, n, n),
        fingers = listOf(1, 4, 2, 3, 1, 1),
        baseFret = n
    )

    // A-shape maj7 at fret n
    private fun amaj7(n: Int) = GuitarChordVoicing(
        frets = listOf(null, n, n + 2, n + 1, n + 2, null),
        fingers = listOf(null, 1, 3, 2, 4, null),
        baseFret = n
    )

    // ── Database ──────────────────────────────────────────────────────────────

    private val database: Map<String, Map<String, List<GuitarChordVoicing>>> by lazy { buildDatabase() }

    private fun buildDatabase(): Map<String, Map<String, List<GuitarChordVoicing>>> {
        val d = mutableMapOf<String, MutableMap<String, MutableList<GuitarChordVoicing>>>()

        fun add(root: String, quality: String, vararg voicings: GuitarChordVoicing) {
            d.getOrPut(root) { mutableMapOf() }
                .getOrPut(quality) { mutableListOf() }
                .addAll(voicings)
        }

        // ── C ──
        add("C", "", GuitarChordVoicing(listOf(null,3,2,0,1,0), listOf(null,3,2,null,1,null)), aM(3), eM(8))
        add("C", "m", GuitarChordVoicing(listOf(null,3,5,5,4,3), listOf(null,1,3,4,2,1), 3), am(3), em(8))
        add("C", "7", GuitarChordVoicing(listOf(null,3,2,3,1,0), listOf(null,3,2,4,1,null)), a7(3))
        add("C", "maj7", GuitarChordVoicing(listOf(null,3,2,0,0,0), listOf(null,3,2,null,null,null)), amaj7(3))
        add("C", "m7", GuitarChordVoicing(listOf(null,3,5,3,4,3), listOf(null,1,3,1,2,1), 3), am7(3))
        add("C", "dim", GuitarChordVoicing(listOf(null,3,4,5,4,null), listOf(null,1,2,4,3,null), 3))
        add("C", "aug", GuitarChordVoicing(listOf(null,3,2,1,1,0), listOf(null,4,3,1,2,null)))
        add("C", "sus2", GuitarChordVoicing(listOf(null,3,0,0,1,3), listOf(null,2,null,null,1,4)))
        add("C", "sus4", GuitarChordVoicing(listOf(null,3,3,0,1,1), listOf(null,3,4,null,1,1)))
        add("C", "m7b5", GuitarChordVoicing(listOf(null,3,4,3,4,null), listOf(null,1,3,2,4,null), 3))
        add("C", "dim7", GuitarChordVoicing(listOf(null,3,4,2,4,null), listOf(null,2,3,1,4,null), 3))
        add("C", "mM7", GuitarChordVoicing(listOf(null,3,5,4,4,3), listOf(null,1,4,2,3,1), 3))
        // Extended
        add("C", "add9", GuitarChordVoicing(listOf(null,3,2,0,3,0), listOf(null,2,1,null,4,null)))
        add("C", "6", GuitarChordVoicing(listOf(null,3,2,2,1,0), listOf(null,3,2,4,1,null)))
        add("C", "m6", GuitarChordVoicing(listOf(null,3,5,5,4,5), listOf(null,1,3,3,2,4), 3))
        add("C", "9", GuitarChordVoicing(listOf(null,3,2,3,3,3), listOf(null,1,null,2,3,4), 3))
        add("C", "maj9", GuitarChordVoicing(listOf(null,3,0,0,0,0), listOf(null,2,null,null,null,null)))
        add("C", "m9", GuitarChordVoicing(listOf(null,3,5,3,4,5), listOf(null,1,3,1,2,4), 3))
        add("C", "7sus4", GuitarChordVoicing(listOf(null,3,3,3,1,1), listOf(null,3,3,3,1,1), 3))
        add("C", "7b9", GuitarChordVoicing(listOf(null,3,2,3,2,3), listOf(null,2,1,4,1,3), 3))
        add("C", "7#9", GuitarChordVoicing(listOf(null,3,2,3,4,null), listOf(null,1,null,2,4,null), 3))
        add("C", "13", GuitarChordVoicing(listOf(null,3,2,2,3,0), listOf(null,2,1,1,3,null)))

        // ── C# / Db ──
        add("C#", "", eM(1), aM(4))
        add("C#", "m", em(1), am(4))
        add("C#", "7", e7(1), a7(4))
        add("C#", "maj7", emaj7(1), amaj7(4))
        add("C#", "m7", em7(1), am7(4))
        add("C#", "dim", GuitarChordVoicing(listOf(null,4,5,6,5,null), listOf(null,1,2,4,3,null), 4))
        add("C#", "aug", GuitarChordVoicing(listOf(null,4,3,2,2,1), listOf(null,4,3,2,1,null), 1))
        add("C#", "sus2", GuitarChordVoicing(listOf(null,4,1,1,2,4), listOf(null,3,null,null,1,4), 1))
        add("C#", "sus4", GuitarChordVoicing(listOf(null,4,4,1,2,2), listOf(null,3,4,null,1,1), 1))
        add("C#", "m7b5", GuitarChordVoicing(listOf(null,4,5,4,5,null), listOf(null,1,3,2,4,null), 4))
        add("C#", "dim7", GuitarChordVoicing(listOf(null,4,5,3,5,null), listOf(null,2,3,1,4,null), 4))
        add("C#", "mM7", GuitarChordVoicing(listOf(null,4,6,5,5,4), listOf(null,1,4,2,3,1), 4))
        add("C#", "add9", GuitarChordVoicing(listOf(null,4,3,1,4,1), listOf(null,3,2,1,4,1), 1))
        add("C#", "6", GuitarChordVoicing(listOf(null,4,3,3,2,1), listOf(null,4,2,3,1,null), 1))
        add("C#", "m6", GuitarChordVoicing(listOf(null,4,6,6,5,6), listOf(null,1,3,3,2,4), 4))
        add("C#", "9", GuitarChordVoicing(listOf(null,4,3,4,4,4), listOf(null,1,null,2,3,4), 4))
        add("C#", "maj9", GuitarChordVoicing(listOf(null,4,1,1,1,1), listOf(null,3,null,null,null,null), 1))
        add("C#", "m9", GuitarChordVoicing(listOf(null,4,6,4,5,6), listOf(null,1,3,1,2,4), 4))
        add("C#", "7sus4", GuitarChordVoicing(listOf(null,4,4,4,2,2), listOf(null,3,3,3,1,1), 4))
        add("C#", "7b9", GuitarChordVoicing(listOf(null,4,3,4,3,4), listOf(null,2,1,4,1,3), 4))
        add("C#", "7#9", GuitarChordVoicing(listOf(null,4,3,4,5,null), listOf(null,1,null,2,4,null), 4))
        add("C#", "13", GuitarChordVoicing(listOf(null,4,3,3,4,1), listOf(null,3,1,2,4,null), 1))
        // Db alias
        d.getOrDefault("C#", emptyMap()).forEach { (q, v) ->
            v.forEach { add("Db", q, it) }
        }

        // ── D ──
        add("D", "", GuitarChordVoicing(listOf(null,null,0,2,3,2), listOf(null,null,null,1,3,2)), aM(5), eM(10))
        add("D", "m", GuitarChordVoicing(listOf(null,null,0,2,3,1), listOf(null,null,null,2,3,1)), am(5), em(10))
        add("D", "7", GuitarChordVoicing(listOf(null,null,0,2,1,2), listOf(null,null,null,2,1,3)), a7(5))
        add("D", "maj7", GuitarChordVoicing(listOf(null,null,0,2,2,2), listOf(null,null,null,1,2,3)), amaj7(5))
        add("D", "m7", GuitarChordVoicing(listOf(null,null,0,2,1,1), listOf(null,null,null,2,1,1)), am7(5))
        add("D", "dim", GuitarChordVoicing(listOf(null,null,0,1,3,1), listOf(null,null,null,1,3,2)))
        add("D", "aug", GuitarChordVoicing(listOf(null,null,0,3,3,2), listOf(null,null,null,2,3,1)))
        add("D", "sus2", GuitarChordVoicing(listOf(null,null,0,2,3,0), listOf(null,null,null,1,3,null)))
        add("D", "sus4", GuitarChordVoicing(listOf(null,null,0,2,3,3), listOf(null,null,null,1,2,3)))
        add("D", "m7b5", GuitarChordVoicing(listOf(null,null,0,1,3,1), listOf(null,null,null,1,3,2)))
        add("D", "dim7", GuitarChordVoicing(listOf(null,null,0,1,0,1), listOf(null,null,null,1,null,2)))
        add("D", "mM7", GuitarChordVoicing(listOf(null,null,0,2,2,1), listOf(null,null,null,2,3,1)))
        add("D", "add9", GuitarChordVoicing(listOf(null,null,0,2,3,0), listOf(null,null,null,1,3,null)))
        add("D", "6", GuitarChordVoicing(listOf(null,null,0,2,0,2), listOf(null,null,null,1,null,2)))
        add("D", "m6", GuitarChordVoicing(listOf(null,null,0,2,0,1), listOf(null,null,null,2,null,1)))
        add("D", "9", GuitarChordVoicing(listOf(null,null,0,2,1,0), listOf(null,null,null,2,1,null)))
        add("D", "maj9", GuitarChordVoicing(listOf(null,null,4,2,2,2), listOf(null,null,4,1,1,1), 2))
        add("D", "m9", GuitarChordVoicing(listOf(null,null,0,2,1,0), listOf(null,null,null,2,1,null)))
        add("D", "7sus4", GuitarChordVoicing(listOf(null,null,0,2,1,3), listOf(null,null,null,1,null,3)))
        add("D", "7b9", GuitarChordVoicing(listOf(null,null,0,2,1,1), listOf(null,null,null,2,1,1)))
        add("D", "7#9", GuitarChordVoicing(listOf(null,5,4,5,6,null), listOf(null,1,null,2,4,null), 5))
        add("D", "13", GuitarChordVoicing(listOf(null,null,0,2,0,0), listOf(null,null,null,1,null,null)))

        // ── D# / Eb ──
        add("D#", "", eM(3), aM(6))
        add("D#", "m", em(3), am(6))
        add("D#", "7", e7(3), a7(6))
        add("D#", "maj7", emaj7(3), amaj7(6))
        add("D#", "m7", em7(3), am7(6))
        add("D#", "dim", GuitarChordVoicing(listOf(null,6,7,8,7,null), listOf(null,1,2,4,3,null), 6))
        add("D#", "aug", GuitarChordVoicing(listOf(null,6,5,4,4,3), listOf(null,4,3,2,1,null), 3))
        add("D#", "sus2", GuitarChordVoicing(listOf(null,6,3,3,4,6), listOf(null,3,null,null,1,4), 3))
        add("D#", "sus4", GuitarChordVoicing(listOf(null,6,6,3,4,4), listOf(null,3,4,null,1,1), 3))
        add("D#", "m7b5", GuitarChordVoicing(listOf(null,6,7,6,7,null), listOf(null,1,3,2,4,null), 6))
        add("D#", "dim7", GuitarChordVoicing(listOf(null,6,7,5,7,null), listOf(null,2,3,1,4,null), 6))
        add("D#", "mM7", GuitarChordVoicing(listOf(null,6,8,7,7,6), listOf(null,1,4,2,3,1), 6))
        add("D#", "add9", eM(3))
        add("D#", "6", GuitarChordVoicing(listOf(null,6,5,5,4,3), listOf(null,4,2,3,1,null), 3))
        add("D#", "m6", GuitarChordVoicing(listOf(null,6,8,8,7,8), listOf(null,1,3,3,2,4), 6))
        add("D#", "9", GuitarChordVoicing(listOf(null,6,5,6,6,6), listOf(null,1,null,2,3,4), 6))
        add("D#", "maj9", GuitarChordVoicing(listOf(null,6,3,3,3,3), listOf(null,3,null,null,null,null), 3))
        add("D#", "m9", GuitarChordVoicing(listOf(null,6,8,6,7,8), listOf(null,1,3,1,2,4), 6))
        add("D#", "7sus4", GuitarChordVoicing(listOf(null,6,6,6,4,4), listOf(null,3,3,3,1,1), 6))
        add("D#", "7b9", GuitarChordVoicing(listOf(null,6,5,6,5,6), listOf(null,2,1,4,1,3), 6))
        add("D#", "7#9", GuitarChordVoicing(listOf(null,6,5,6,7,null), listOf(null,1,null,2,4,null), 6))
        add("D#", "13", GuitarChordVoicing(listOf(null,6,5,5,6,3), listOf(null,3,1,2,4,null), 3))
        d.getOrDefault("D#", emptyMap()).forEach { (q, v) ->
            v.forEach { add("Eb", q, it) }
        }

        // ── E ──
        add("E", "", GuitarChordVoicing(listOf(0,2,2,1,0,0), listOf(null,2,3,1,null,null)), eM(12))
        add("E", "m", GuitarChordVoicing(listOf(0,2,2,0,0,0), listOf(null,2,3,null,null,null)))
        add("E", "7", GuitarChordVoicing(listOf(0,2,0,1,0,0), listOf(null,2,null,1,null,null)))
        add("E", "maj7", GuitarChordVoicing(listOf(0,2,1,1,0,0), listOf(null,3,1,2,null,null)))
        add("E", "m7", GuitarChordVoicing(listOf(0,2,0,0,0,0), listOf(null,2,null,null,null,null)))
        add("E", "dim", GuitarChordVoicing(listOf(0,1,2,3,2,null), listOf(null,1,2,4,3,null)))
        add("E", "aug", GuitarChordVoicing(listOf(0,3,2,1,1,0), listOf(null,4,3,2,1,null)))
        add("E", "sus2", GuitarChordVoicing(listOf(0,2,2,4,0,0), listOf(null,1,2,4,null,null)))
        add("E", "sus4", GuitarChordVoicing(listOf(0,2,2,2,0,0), listOf(null,1,2,3,null,null)))
        add("E", "m7b5", GuitarChordVoicing(listOf(0,1,2,0,2,null), listOf(null,1,2,null,3,null)))
        add("E", "dim7", GuitarChordVoicing(listOf(0,1,2,0,2,null), listOf(null,1,2,null,3,null)))
        add("E", "mM7", GuitarChordVoicing(listOf(0,2,1,0,0,0), listOf(null,3,2,null,null,null)))
        add("E", "add9", GuitarChordVoicing(listOf(0,2,2,1,0,2), listOf(null,2,3,1,null,4)))
        add("E", "6", GuitarChordVoicing(listOf(0,2,2,1,2,0), listOf(null,2,3,1,4,null)))
        add("E", "m6", GuitarChordVoicing(listOf(0,2,2,0,2,0), listOf(null,2,3,null,4,null)))
        add("E", "9", GuitarChordVoicing(listOf(0,2,0,1,0,2), listOf(null,2,null,1,null,3)))
        add("E", "maj9", GuitarChordVoicing(listOf(0,2,1,1,0,2), listOf(null,2,1,1,null,3), 1))
        add("E", "m9", GuitarChordVoicing(listOf(0,2,0,0,0,2), listOf(null,1,null,null,null,2)))
        add("E", "7sus4", GuitarChordVoicing(listOf(0,2,0,2,0,0), listOf(null,2,null,3,null,null)))
        add("E", "7b9", GuitarChordVoicing(listOf(0,2,0,1,3,0), listOf(null,1,null,null,3,null)))
        add("E", "7#9", GuitarChordVoicing(listOf(0,2,0,1,3,null), listOf(null,1,null,null,4,null)))
        add("E", "13", GuitarChordVoicing(listOf(0,2,0,1,2,2), listOf(null,2,null,1,3,4)))

        // ── F ──
        add("F", "", eM(1), GuitarChordVoicing(listOf(1,3,3,2,1,1), listOf(1,3,4,2,1,1), 1))
        add("F", "m", em(1), GuitarChordVoicing(listOf(1,3,3,1,1,1), listOf(1,3,4,1,1,1), 1))
        add("F", "7", GuitarChordVoicing(listOf(1,3,1,2,1,1), listOf(1,3,1,2,1,1), 1), a7(8))
        add("F", "maj7", GuitarChordVoicing(listOf(null,null,3,2,1,0), listOf(null,null,3,2,1,null)), emaj7(1))
        add("F", "m7", GuitarChordVoicing(listOf(1,3,3,1,1,1), listOf(1,3,4,1,1,1), 1), am7(8))
        add("F", "dim", GuitarChordVoicing(listOf(null,null,0,1,0,1), listOf(null,null,null,1,null,2)))
        add("F", "aug", GuitarChordVoicing(listOf(null,null,3,2,2,1), listOf(null,null,4,3,1,null)))
        add("F", "sus2", GuitarChordVoicing(listOf(1,3,3,0,1,1), listOf(1,3,4,null,1,1), 1))
        add("F", "sus4", GuitarChordVoicing(listOf(1,3,3,3,1,1), listOf(1,3,4,4,1,1), 1))
        add("F", "m7b5", GuitarChordVoicing(listOf(null,null,0,1,0,1), listOf(null,null,null,1,null,2)))
        add("F", "dim7", GuitarChordVoicing(listOf(null,null,0,1,3,1), listOf(null,null,null,1,3,2)))
        add("F", "mM7", GuitarChordVoicing(listOf(1,3,3,1,2,1), listOf(1,3,4,1,2,1), 1))
        add("F", "add9", GuitarChordVoicing(listOf(null,null,3,2,1,3), listOf(null,null,3,2,1,4)))
        add("F", "6", GuitarChordVoicing(listOf(null,null,3,2,3,1), listOf(null,null,3,2,4,1)))
        add("F", "m6", GuitarChordVoicing(listOf(1,3,3,1,3,1), listOf(1,3,4,1,4,1), 1))
        add("F", "9", GuitarChordVoicing(listOf(1,3,1,2,1,3), listOf(1,3,1,2,1,4), 1))
        add("F", "maj9", GuitarChordVoicing(listOf(null,null,3,2,1,3), listOf(null,null,3,2,1,4)))
        add("F", "m9", GuitarChordVoicing(listOf(1,3,3,1,1,3), listOf(1,3,4,1,1,4), 1))
        add("F", "7sus4", GuitarChordVoicing(listOf(1,3,1,3,1,1), listOf(1,2,1,3,1,1), 1))
        add("F", "7b9", GuitarChordVoicing(listOf(1,3,1,2,3,1), listOf(1,3,1,2,4,1), 1))
        add("F", "7#9", GuitarChordVoicing(listOf(1,3,1,2,4,null), listOf(1,2,1,3,4,null), 1))
        add("F", "13", GuitarChordVoicing(listOf(1,3,1,2,3,3), listOf(1,2,1,3,4,4), 1))

        // ── F# / Gb ──
        add("F#", "", eM(2), aM(9))
        add("F#", "m", em(2), am(9))
        add("F#", "7", e7(2), a7(9))
        add("F#", "maj7", emaj7(2), amaj7(9))
        add("F#", "m7", em7(2), am7(9))
        add("F#", "dim", GuitarChordVoicing(listOf(null,null,4,2,4,2), listOf(null,null,3,1,4,2), 2))
        add("F#", "aug", GuitarChordVoicing(listOf(null,null,4,3,3,2), listOf(null,null,4,3,1,null), 2))
        add("F#", "sus2", eM(2))
        add("F#", "sus4", GuitarChordVoicing(listOf(2,4,4,4,2,2), listOf(1,3,4,4,1,1), 2))
        add("F#", "m7b5", GuitarChordVoicing(listOf(null,null,1,2,1,2), listOf(null,null,1,3,1,4), 2))
        add("F#", "dim7", GuitarChordVoicing(listOf(null,null,1,2,1,2), listOf(null,null,1,3,1,4), 2))
        add("F#", "mM7", GuitarChordVoicing(listOf(2,4,4,2,3,2), listOf(1,3,4,1,2,1), 2))
        add("F#", "add9", eM(2))
        add("F#", "6", GuitarChordVoicing(listOf(null,null,4,3,4,2), listOf(null,null,3,2,4,1), 2))
        add("F#", "m6", GuitarChordVoicing(listOf(2,4,4,2,4,2), listOf(1,3,4,1,4,1), 2))
        add("F#", "9", GuitarChordVoicing(listOf(2,4,2,3,2,4), listOf(1,3,1,2,1,4), 2))
        add("F#", "maj9", GuitarChordVoicing(listOf(null,null,4,3,2,4), listOf(null,null,3,2,1,4), 2))
        add("F#", "m9", GuitarChordVoicing(listOf(2,4,4,2,2,4), listOf(1,3,4,1,1,4), 2))
        add("F#", "7sus4", GuitarChordVoicing(listOf(2,4,2,4,2,2), listOf(1,2,1,3,1,1), 2))
        add("F#", "7b9", GuitarChordVoicing(listOf(2,4,2,3,4,2), listOf(1,3,1,2,4,1), 2))
        add("F#", "7#9", GuitarChordVoicing(listOf(2,4,2,3,5,null), listOf(1,2,1,3,4,null), 2))
        add("F#", "13", GuitarChordVoicing(listOf(2,4,2,3,4,4), listOf(1,2,1,3,4,4), 2))
        d.getOrDefault("F#", emptyMap()).forEach { (q, v) ->
            v.forEach { add("Gb", q, it) }
        }

        // ── G ──
        add("G", "", GuitarChordVoicing(listOf(3,2,0,0,0,3), listOf(2,1,null,null,null,3)), eM(3))
        add("G", "m", em(3), GuitarChordVoicing(listOf(3,5,5,3,3,3), listOf(1,3,4,1,1,1), 3))
        add("G", "7", GuitarChordVoicing(listOf(3,2,0,0,0,1), listOf(3,2,null,null,null,1)))
        add("G", "maj7", GuitarChordVoicing(listOf(3,2,0,0,0,2), listOf(2,1,null,null,null,3)))
        add("G", "m7", em7(3), GuitarChordVoicing(listOf(3,5,3,3,3,3), listOf(1,3,1,1,1,1), 3))
        add("G", "dim", GuitarChordVoicing(listOf(null,null,5,3,5,3), listOf(null,null,3,1,4,1), 3))
        add("G", "aug", GuitarChordVoicing(listOf(3,2,1,0,0,3), listOf(3,2,1,null,null,4)))
        add("G", "sus2", GuitarChordVoicing(listOf(3,2,0,0,0,5), listOf(2,1,null,null,null,4)))
        add("G", "sus4", GuitarChordVoicing(listOf(3,3,0,0,1,3), listOf(2,3,null,null,1,4)))
        add("G", "m7b5", GuitarChordVoicing(listOf(3,4,5,3,null,null), listOf(1,2,4,1,null,null), 3))
        add("G", "dim7", GuitarChordVoicing(listOf(3,4,2,3,null,null), listOf(2,3,1,4,null,null), 3))
        add("G", "mM7", GuitarChordVoicing(listOf(3,5,4,3,3,3), listOf(1,4,2,1,1,1), 3))
        add("G", "add9", GuitarChordVoicing(listOf(3,2,0,2,0,3), listOf(2,1,null,3,null,4)))
        add("G", "6", GuitarChordVoicing(listOf(3,2,0,0,0,0), listOf(2,1,null,null,null,null)))
        add("G", "m6", GuitarChordVoicing(listOf(3,5,5,3,5,3), listOf(1,3,4,1,4,1), 3))
        add("G", "9", GuitarChordVoicing(listOf(3,2,0,2,0,1), listOf(3,2,null,4,null,1)))
        add("G", "maj9", GuitarChordVoicing(listOf(3,2,0,2,0,2), listOf(3,2,null,4,null,3)))
        add("G", "m9", GuitarChordVoicing(listOf(3,5,3,3,3,5), listOf(1,3,1,1,1,4), 3))
        add("G", "7sus4", GuitarChordVoicing(listOf(3,3,0,0,1,1), listOf(2,3,null,null,1,1)))
        add("G", "7b9", GuitarChordVoicing(listOf(3,2,0,1,0,1), listOf(3,2,null,1,null,1)))
        add("G", "7#9", GuitarChordVoicing(listOf(3,2,0,1,4,null), listOf(2,1,null,null,4,null)))
        add("G", "13", GuitarChordVoicing(listOf(3,2,0,0,0,0), listOf(2,1,null,null,null,null)))

        // ── G# / Ab ──
        add("G#", "", eM(4), aM(11))
        add("G#", "m", em(4), am(11))
        add("G#", "7", e7(4), a7(11))
        add("G#", "maj7", emaj7(4), amaj7(11))
        add("G#", "m7", em7(4), am7(11))
        add("G#", "dim", GuitarChordVoicing(listOf(null,null,1,2,1,2), listOf(null,null,1,3,1,4), 4))
        add("G#", "aug", GuitarChordVoicing(listOf(null,null,1,0,0,4), listOf(null,null,1,null,null,4), 4))
        add("G#", "sus2", eM(4))
        add("G#", "sus4", GuitarChordVoicing(listOf(4,6,6,6,4,4), listOf(1,3,4,4,1,1), 4))
        add("G#", "m7b5", GuitarChordVoicing(listOf(null,null,1,2,1,2), listOf(null,null,1,3,1,4), 4))
        add("G#", "dim7", GuitarChordVoicing(listOf(null,null,1,2,1,2), listOf(null,null,1,3,1,4), 4))
        add("G#", "mM7", GuitarChordVoicing(listOf(4,6,6,4,5,4), listOf(1,3,4,1,2,1), 4))
        add("G#", "add9", eM(4))
        add("G#", "6", GuitarChordVoicing(listOf(null,null,1,0,1,4), listOf(null,null,1,null,2,4), 4))
        add("G#", "m6", GuitarChordVoicing(listOf(4,6,6,4,6,4), listOf(1,3,4,1,4,1), 4))
        add("G#", "9", GuitarChordVoicing(listOf(4,6,4,5,4,6), listOf(1,3,1,2,1,4), 4))
        add("G#", "maj9", GuitarChordVoicing(listOf(null,null,1,0,0,3), listOf(null,null,1,null,null,4), 4))
        add("G#", "m9", GuitarChordVoicing(listOf(4,6,6,4,4,6), listOf(1,3,4,1,1,4), 4))
        add("G#", "7sus4", GuitarChordVoicing(listOf(4,6,4,6,4,4), listOf(1,2,1,3,1,1), 4))
        add("G#", "7b9", GuitarChordVoicing(listOf(4,6,4,5,6,4), listOf(1,3,1,2,4,1), 4))
        add("G#", "7#9", GuitarChordVoicing(listOf(4,6,4,5,7,null), listOf(1,2,1,3,4,null), 4))
        add("G#", "13", GuitarChordVoicing(listOf(4,6,4,5,6,6), listOf(1,2,1,3,4,4), 4))
        d.getOrDefault("G#", emptyMap()).forEach { (q, v) ->
            v.forEach { add("Ab", q, it) }
        }

        // ── A ──
        add("A", "", GuitarChordVoicing(listOf(null,0,2,2,2,0), listOf(null,null,1,2,3,null)), aM(12), eM(5))
        add("A", "m", GuitarChordVoicing(listOf(null,0,2,2,1,0), listOf(null,null,2,3,1,null)))
        add("A", "7", GuitarChordVoicing(listOf(null,0,2,0,2,0), listOf(null,null,2,null,3,null)))
        add("A", "maj7", GuitarChordVoicing(listOf(null,0,2,1,2,0), listOf(null,null,2,1,3,null)))
        add("A", "m7", GuitarChordVoicing(listOf(null,0,2,0,1,0), listOf(null,null,2,null,1,null)))
        add("A", "dim", GuitarChordVoicing(listOf(null,0,1,2,1,null), listOf(null,null,1,3,2,null)))
        add("A", "aug", GuitarChordVoicing(listOf(null,0,3,2,2,1), listOf(null,null,4,3,1,null)))
        add("A", "sus2", GuitarChordVoicing(listOf(null,0,2,2,0,0), listOf(null,null,1,2,null,null)))
        add("A", "sus4", GuitarChordVoicing(listOf(null,0,2,2,3,0), listOf(null,null,1,2,3,null)))
        add("A", "m7b5", GuitarChordVoicing(listOf(null,0,1,2,1,null), listOf(null,null,1,3,2,null)))
        add("A", "dim7", GuitarChordVoicing(listOf(null,0,1,2,1,null), listOf(null,null,1,3,2,null)))
        add("A", "mM7", GuitarChordVoicing(listOf(null,0,2,1,1,0), listOf(null,null,3,1,2,null)))
        add("A", "add9", GuitarChordVoicing(listOf(null,0,2,2,2,2), listOf(null,null,1,1,1,1), 2))
        add("A", "6", GuitarChordVoicing(listOf(null,0,2,2,2,2), listOf(null,null,1,1,1,1), 2))
        add("A", "m6", GuitarChordVoicing(listOf(null,0,2,2,1,2), listOf(null,null,2,3,1,4)))
        add("A", "9", GuitarChordVoicing(listOf(null,0,2,0,2,2), listOf(null,null,2,null,3,4)))
        add("A", "maj9", GuitarChordVoicing(listOf(null,0,2,1,0,2), listOf(null,null,2,1,null,3)))
        add("A", "m9", GuitarChordVoicing(listOf(null,0,2,0,1,2), listOf(null,null,2,null,1,3)))
        add("A", "7sus4", GuitarChordVoicing(listOf(null,0,2,0,3,0), listOf(null,null,2,null,3,null)))
        add("A", "7b9", GuitarChordVoicing(listOf(null,0,2,0,2,1), listOf(null,null,2,null,3,1)))
        add("A", "7#9", GuitarChordVoicing(listOf(null,0,2,0,2,3), listOf(null,null,2,null,3,4)))
        add("A", "13", GuitarChordVoicing(listOf(null,0,2,0,2,2), listOf(null,null,2,null,3,4)))

        // ── A# / Bb ──
        add("A#", "", aM(1), eM(6))
        add("A#", "m", am(1), em(6))
        add("A#", "7", a7(1), e7(6))
        add("A#", "maj7", amaj7(1), emaj7(6))
        add("A#", "m7", am7(1), em7(6))
        add("A#", "dim", GuitarChordVoicing(listOf(null,1,2,3,2,null), listOf(null,1,2,4,3,null), 1))
        add("A#", "aug", GuitarChordVoicing(listOf(null,1,0,3,3,2), listOf(null,1,null,4,3,2), 1))
        add("A#", "sus2", GuitarChordVoicing(listOf(null,1,3,3,1,1), listOf(null,1,3,4,1,1), 1))
        add("A#", "sus4", GuitarChordVoicing(listOf(null,1,3,3,4,1), listOf(null,1,2,3,4,1), 1))
        add("A#", "m7b5", GuitarChordVoicing(listOf(null,1,2,1,2,null), listOf(null,1,3,2,4,null), 1))
        add("A#", "dim7", GuitarChordVoicing(listOf(null,1,2,0,2,null), listOf(null,2,3,null,4,null), 1))
        add("A#", "mM7", GuitarChordVoicing(listOf(null,1,3,2,2,1), listOf(null,1,4,2,3,1), 1))
        add("A#", "add9", GuitarChordVoicing(listOf(null,1,3,3,3,3), listOf(null,1,2,2,2,2), 1))
        add("A#", "6", GuitarChordVoicing(listOf(null,1,3,3,3,3), listOf(null,1,2,2,2,2), 1))
        add("A#", "m6", GuitarChordVoicing(listOf(null,1,3,3,2,3), listOf(null,1,3,3,2,4), 1))
        add("A#", "9", GuitarChordVoicing(listOf(null,1,3,1,3,3), listOf(null,1,3,1,4,4), 1))
        add("A#", "maj9", GuitarChordVoicing(listOf(null,1,3,2,1,3), listOf(null,1,3,2,1,4), 1))
        add("A#", "m9", GuitarChordVoicing(listOf(null,1,3,1,2,3), listOf(null,1,3,1,2,4), 1))
        add("A#", "7sus4", GuitarChordVoicing(listOf(null,1,3,1,4,1), listOf(null,1,2,1,3,1), 1))
        add("A#", "7b9", GuitarChordVoicing(listOf(null,1,3,1,3,2), listOf(null,1,3,1,4,2), 1))
        add("A#", "7#9", GuitarChordVoicing(listOf(null,1,3,1,3,4), listOf(null,1,2,1,3,4), 1))
        add("A#", "13", GuitarChordVoicing(listOf(null,1,3,1,3,3), listOf(null,1,2,1,3,4), 1))
        d.getOrDefault("A#", emptyMap()).forEach { (q, v) ->
            v.forEach { add("Bb", q, it) }
        }

        // ── B ──
        add("B", "", GuitarChordVoicing(listOf(null,2,4,4,4,2), listOf(null,1,3,3,3,1), 2), eM(7))
        add("B", "m", GuitarChordVoicing(listOf(null,2,4,4,3,2), listOf(null,1,3,4,2,1), 2), em(7))
        add("B", "7", GuitarChordVoicing(listOf(null,2,1,2,0,2), listOf(null,2,1,3,null,4)), a7(2))
        add("B", "maj7", GuitarChordVoicing(listOf(null,2,4,3,4,null), listOf(null,1,3,2,4,null), 2), emaj7(7))
        add("B", "m7", GuitarChordVoicing(listOf(null,2,4,2,3,2), listOf(null,1,3,1,2,1), 2), em7(7))
        add("B", "dim", GuitarChordVoicing(listOf(null,2,3,4,3,null), listOf(null,1,2,4,3,null), 2))
        add("B", "aug", GuitarChordVoicing(listOf(null,2,1,0,0,null), listOf(null,3,2,null,null,null)))
        add("B", "sus2", GuitarChordVoicing(listOf(null,2,4,4,2,2), listOf(null,1,3,4,1,1), 2))
        add("B", "sus4", GuitarChordVoicing(listOf(null,2,4,4,5,2), listOf(null,1,2,3,4,1), 2))
        add("B", "m7b5", GuitarChordVoicing(listOf(null,2,3,2,3,null), listOf(null,1,3,2,4,null), 2))
        add("B", "dim7", GuitarChordVoicing(listOf(null,2,3,1,3,null), listOf(null,2,3,1,4,null), 2))
        add("B", "mM7", GuitarChordVoicing(listOf(null,2,4,3,3,2), listOf(null,1,4,2,3,1), 2))
        add("B", "add9", GuitarChordVoicing(listOf(null,2,4,4,4,4), listOf(null,1,2,2,2,2), 2))
        add("B", "6", GuitarChordVoicing(listOf(null,2,4,4,4,4), listOf(null,1,2,2,2,2), 2))
        add("B", "m6", GuitarChordVoicing(listOf(null,2,4,4,3,4), listOf(null,1,3,3,2,4), 2))
        add("B", "9", GuitarChordVoicing(listOf(null,2,1,2,2,2), listOf(null,2,1,3,3,3)))
        add("B", "maj9", GuitarChordVoicing(listOf(null,2,4,3,2,4), listOf(null,1,3,2,1,4), 2))
        add("B", "m9", GuitarChordVoicing(listOf(null,2,4,2,3,4), listOf(null,1,3,1,2,4), 2))
        add("B", "7sus4", GuitarChordVoicing(listOf(null,2,2,2,0,2), listOf(null,1,1,1,null,2)))
        add("B", "7b9", GuitarChordVoicing(listOf(null,2,1,2,3,2), listOf(null,2,1,3,4,2)))
        add("B", "7#9", GuitarChordVoicing(listOf(null,2,1,2,4,null), listOf(null,2,1,3,4,null)))
        add("B", "13", GuitarChordVoicing(listOf(null,2,1,2,3,4), listOf(null,2,1,3,4,4)))

        return d
    }

    /**
     * Returns voicings for the given root note and quality.
     * Quality strings match the iOS ChordQuality display names.
     * Quality "" = Major.
     */
    fun voicings(root: String, quality: String): List<GuitarChordVoicing> {
        return database[root]?.get(quality) ?: emptyList()
    }

    fun firstVoicing(root: String, quality: String): GuitarChordVoicing? {
        return voicings(root, quality).firstOrNull()
    }

    val allRoots = listOf("C","C#","D","D#","E","F","F#","G","G#","A","A#","B")

    val basicQualities = listOf(
        "" to "Major",
        "m" to "minor",
        "7" to "7",
        "maj7" to "maj7",
        "m7" to "m7",
        "dim" to "dim",
        "aug" to "aug",
        "sus2" to "sus2",
        "sus4" to "sus4",
        "m7b5" to "m7♭5",
        "dim7" to "dim7",
        "mM7" to "mM7"
    )

    val extendedQualities = listOf(
        "add9" to "add9",
        "6" to "6",
        "m6" to "m6",
        "9" to "9",
        "maj9" to "maj9",
        "m9" to "m9",
        "7sus4" to "7sus4",
        "7b9" to "7♭9",
        "7#9" to "7♯9",
        "13" to "13"
    )

    val allQualities = basicQualities + extendedQualities
}
