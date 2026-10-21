package com.example.voicepay.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class RecorderException(message: String) : Exception(message)

/** Records 16 kHz, 16-bit, mono PCM: exactly what the backend's STT step accepts. */
class AudioRecorder {
    private val stopRequested = AtomicBoolean(false)

    /** Ends the current recording normally; [record] then returns what was captured. */
    fun requestStop() = stopRequested.set(true)

    /**
     * Records until [requestStop] is called or 30 seconds pass. Cancelling the coroutine
     * discards the recording. The caller must hold the RECORD_AUDIO permission.
     *
     * @param onLevel receives the peak level of each ~100 ms chunk, 0f..1f, for the UI.
     */
    @SuppressLint("MissingPermission")
    suspend fun record(onLevel: (Float) -> Unit): ByteArray = withContext(Dispatchers.IO) {
        stopRequested.set(false)
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, ENCODING)
        if (minBuffer <= 0) throw RecorderException("Recording is not supported on this device ($minBuffer)")

        val chunk = ByteArray(max(minBuffer, CHUNK_BYTES))
        val recorder = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE, CHANNEL, ENCODING, chunk.size * 2)
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw RecorderException("Microphone could not be opened")
        }

        val pcm = ByteArrayOutputStream()
        try {
            recorder.startRecording()
            while (!stopRequested.get() && pcm.size() < MAX_PCM_BYTES) {
                ensureActive()
                val read = recorder.read(chunk, 0, min(chunk.size, MAX_PCM_BYTES - pcm.size()))
                if (read < 0) throw RecorderException("Microphone read failed ($read)")
                pcm.write(chunk, 0, read)
                onLevel(peakLevel(chunk, read))
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
        pcm.toByteArray()
    }

    private fun peakLevel(buffer: ByteArray, length: Int): Float {
        var peak = 0
        var i = 0
        while (i + 1 < length) {
            // Little-endian 16-bit sample.
            val sample = (buffer[i].toInt() and 0xFF) or (buffer[i + 1].toInt() shl 8)
            peak = max(peak, abs(sample.toShort().toInt()))
            i += 2
        }
        return peak / 32768f
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        private const val BYTES_PER_SECOND = SAMPLE_RATE * 2

        /** 30 s of audio; with the 44-byte header this equals the backend's MAX_AUDIO_BYTES. */
        const val MAX_PCM_BYTES = 30 * BYTES_PER_SECOND

        /** Recordings shorter than half a second are treated as "nothing heard". */
        const val MIN_PCM_BYTES = BYTES_PER_SECOND / 2

        private const val CHUNK_BYTES = BYTES_PER_SECOND / 10
    }
}
