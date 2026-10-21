package com.example.voicepay.voice

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavWriterTest {
    @Test
    fun `header matches what the backend's isWav check and STT expect`() {
        val pcm = ByteArray(32_000) { (it % 7).toByte() }
        val wav = WavWriter.wrap(pcm)
        val header = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(44 + pcm.size, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals(36 + pcm.size, header.getInt(4))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals(1, header.getShort(20).toInt()) // PCM
        assertEquals(1, header.getShort(22).toInt()) // mono
        assertEquals(16_000, header.getInt(24))
        assertEquals(32_000, header.getInt(28)) // byte rate
        assertEquals(16, header.getShort(34).toInt()) // bits per sample
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
        assertEquals(pcm.size, header.getInt(40))
        assertEquals(pcm.toList(), wav.copyOfRange(44, wav.size).toList())
    }

    @Test
    fun `a full 30 second recording is exactly the backend's MAX_AUDIO_BYTES`() {
        val wav = WavWriter.wrap(ByteArray(AudioRecorder.MAX_PCM_BYTES))
        assertEquals(960_044, wav.size) // backend/src/constants.ts MAX_AUDIO_BYTES
    }
}
