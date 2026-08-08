package com.musicon.util

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File

object ChordSoundPlayer {

    private var mediaPlayer: MediaPlayer? = null

    /**
     * 코드 진행 재생 — 각 코드를 아르페지오로 연주 후 intervalBeats 박자 유지
     */
    fun playProgression(
        context: Context,
        chords: List<Pair<String, String>>,  // (root, quality)
        intervalSeconds: Float = 2.5f
    ) {
        stop()
        if (chords.isEmpty()) return

        val midiBytes = generateProgressionMidi(chords, intervalSeconds)
        val tempFile = File(context.cacheDir, "chord_progression.mid")
        tempFile.writeBytes(midiBytes)

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, Uri.fromFile(tempFile))
                prepare()
                start()
                // 재생이 끝나면 해제하고 참조도 비운다.
                // 참조를 남겨두면 다음 stop()이 이미 해제된 플레이어를 건드린다.
                setOnCompletionListener { player ->
                    player.release()
                    if (mediaPlayer === player) mediaPlayer = null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** 단일 코드 재생 */
    fun playChord(context: Context, pitchClasses: Set<Int>, rootPitchClass: Int) {
        playProgressionRaw(context, listOf(pitchClasses to rootPitchClass))
    }

    fun stop() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    // ── MIDI 생성: 코드 진행 ────────────────────────────────────────────────

    private fun generateProgressionMidi(
        chords: List<Pair<String, String>>,
        intervalSeconds: Float
    ): ByteArray {
        val ticksPerBeat = 480
        val bpm = 120
        val tempo = 60_000_000 / bpm   // 마이크로초/박자
        val secondsPerBeat = 60f / bpm
        val totalBeats = intervalSeconds / secondsPerBeat
        val chordTicks = (totalBeats * ticksPerBeat).toInt()
        val arpDelay = ticksPerBeat / 4   // 16분음표 간격으로 아르페지오
        val velocity = 88
        val channel = 0

        val track = ByteArrayOutputStream()

        // 템포
        track.writeMidiEvent(0, byteArrayOf(
            0xFF.toByte(), 0x51, 0x03,
            (tempo shr 16).toByte(), (tempo shr 8).toByte(), tempo.toByte()
        ))
        // Acoustic Grand Piano
        track.writeMidiEvent(0, byteArrayOf((0xC0 or channel).toByte(), 0x00))

        chords.forEach { (root, quality) ->
            val pitchClasses = PianoChordDatabase.pitchClasses(root, quality)
            val rootPc = PianoChordDatabase.rootToPitchClass[root] ?: 0
            val notes = buildArpeggioNotes(pitchClasses, rootPc)
            if (notes.isEmpty()) return@forEach

            val arpTotalTicks = arpDelay * (notes.size - 1)
            val holdTicks = maxOf(chordTicks - arpTotalTicks, ticksPerBeat)

            // Note On — 아르페지오
            notes.forEachIndexed { i, note ->
                track.writeMidiEvent(
                    if (i == 0) 0 else arpDelay,
                    byteArrayOf((0x90 or channel).toByte(), note.toByte(), velocity.toByte())
                )
            }
            // Note Off — 홀드 후 동시 오프
            notes.forEachIndexed { i, note ->
                track.writeMidiEvent(
                    if (i == 0) holdTicks else 0,
                    byteArrayOf((0x80 or channel).toByte(), note.toByte(), 0x00)
                )
            }
        }

        // 트랙 종료
        track.writeMidiEvent(0, byteArrayOf(0xFF.toByte(), 0x2F, 0x00))

        val trackData = track.toByteArray()
        return ByteArrayOutputStream().apply {
            write("MThd".toByteArray())
            writeInt32(6)
            writeInt16(0); writeInt16(1); writeInt16(ticksPerBeat)
            write("MTrk".toByteArray())
            writeInt32(trackData.size)
            write(trackData)
        }.toByteArray()
    }

    private fun playProgressionRaw(context: Context, items: List<Pair<Set<Int>, Int>>) {
        stop()
        val ticksPerBeat = 480
        val tempo = 500_000
        val arpDelay = ticksPerBeat / 4
        val chordTicks = ticksPerBeat * 5
        val velocity = 88
        val channel = 0

        val track = ByteArrayOutputStream()
        track.writeMidiEvent(0, byteArrayOf(0xFF.toByte(), 0x51, 0x03,
            (tempo shr 16).toByte(), (tempo shr 8).toByte(), tempo.toByte()))
        track.writeMidiEvent(0, byteArrayOf((0xC0 or channel).toByte(), 0x00))

        items.forEach { (pitchClasses, rootPc) ->
            val notes = buildArpeggioNotes(pitchClasses, rootPc)
            if (notes.isEmpty()) return@forEach
            val holdTicks = maxOf(chordTicks - arpDelay * (notes.size - 1), ticksPerBeat)
            notes.forEachIndexed { i, note ->
                track.writeMidiEvent(if (i == 0) 0 else arpDelay,
                    byteArrayOf((0x90 or channel).toByte(), note.toByte(), velocity.toByte()))
            }
            notes.forEachIndexed { i, note ->
                track.writeMidiEvent(if (i == 0) holdTicks else 0,
                    byteArrayOf((0x80 or channel).toByte(), note.toByte(), 0x00))
            }
        }
        track.writeMidiEvent(0, byteArrayOf(0xFF.toByte(), 0x2F, 0x00))

        val trackData = track.toByteArray()
        val midiBytes = ByteArrayOutputStream().apply {
            write("MThd".toByteArray()); writeInt32(6)
            writeInt16(0); writeInt16(1); writeInt16(ticksPerBeat)
            write("MTrk".toByteArray()); writeInt32(trackData.size); write(trackData)
        }.toByteArray()

        val tempFile = File(context.cacheDir, "chord_preview.mid")
        tempFile.writeBytes(midiBytes)
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, Uri.fromFile(tempFile))
                prepare(); start()
                setOnCompletionListener { release() }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    // ── 음 배열 ─────────────────────────────────────────────────────────────

    private fun buildArpeggioNotes(pitchClasses: Set<Int>, rootPc: Int): List<Int> {
        val baseNote = 60 + rootPc
        return pitchClasses
            .map { pc -> var n = 60 + pc; while (n < baseNote) n += 12; n }
            .sorted()
    }

    // ── MIDI 유틸 ────────────────────────────────────────────────────────────

    private fun ByteArrayOutputStream.writeMidiEvent(delta: Int, data: ByteArray) {
        writeVarLen(delta); write(data)
    }

    private fun ByteArrayOutputStream.writeVarLen(value: Int) {
        var v = value
        val bytes = mutableListOf((v and 0x7F).toByte())
        v = v shr 7
        while (v > 0) { bytes.add(0, ((v and 0x7F) or 0x80).toByte()); v = v shr 7 }
        bytes.forEach { write(it.toInt()) }
    }

    private fun ByteArrayOutputStream.writeInt32(v: Int) {
        write((v shr 24) and 0xFF); write((v shr 16) and 0xFF)
        write((v shr 8) and 0xFF); write(v and 0xFF)
    }

    private fun ByteArrayOutputStream.writeInt16(v: Int) {
        write((v shr 8) and 0xFF); write(v and 0xFF)
    }
}
