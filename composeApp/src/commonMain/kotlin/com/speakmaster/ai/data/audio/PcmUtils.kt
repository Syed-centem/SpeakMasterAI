package com.speakmaster.ai.data.audio

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.sqrt

object PcmUtils {

    @OptIn(ExperimentalEncodingApi::class)
    fun toBase64(bytes: ByteArray): String = Base64.encode(bytes)

    @OptIn(ExperimentalEncodingApi::class)
    fun fromBase64(encoded: String): ByteArray = Base64.decode(encoded)

    /**
     * Computes normalized RMS energy in [0f, 1f] for little-endian 16-bit signed mono PCM.
     */
    fun computeNormalizedRms(pcm16Le: ByteArray): Float {
        if (pcm16Le.size < 2) return 0f
        val samples = pcm16Le.size / 2
        var sumSquares = 0.0
        var i = 0
        while (i + 1 < pcm16Le.size) {
            val lo = pcm16Le[i].toInt() and 0xFF
            val hi = pcm16Le[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val norm = sample / 32768.0
            sumSquares += norm * norm
            i += 2
        }
        val rms = sqrt(sumSquares / samples).toFloat()
        // Boost conversational voice levels gently into [0f, 1f]
        return (rms * 4.5f).coerceIn(0f, 1f)
    }

    /**
     * Wraps raw PCM16 LE mono bytes into a standard 44-byte RIFF/WAVE container for REST STT APIs.
     */
    fun wrapPcm16AsWav(pcmBytes: ByteArray, sampleRate: Int = 16000, channels: Int = 1): ByteArray {
        val byteRate = sampleRate * channels * 2
        val blockAlign = channels * 2
        val totalDataLen = pcmBytes.size + 36
        val out = ByteArray(44 + pcmBytes.size)

        // RIFF header
        out[0] = 'R'.code.toByte(); out[1] = 'I'.code.toByte(); out[2] = 'F'.code.toByte(); out[3] = 'F'.code.toByte()
        writeIntLe(out, 4, totalDataLen)
        out[8] = 'W'.code.toByte(); out[9] = 'A'.code.toByte(); out[10] = 'V'.code.toByte(); out[11] = 'E'.code.toByte()

        // fmt subchunk
        out[12] = 'f'.code.toByte(); out[13] = 'm'.code.toByte(); out[14] = 't'.code.toByte(); out[15] = ' '.code.toByte()
        writeIntLe(out, 16, 16) // PCM chunk size
        writeShortLe(out, 20, 1) // AudioFormat = 1 (PCM)
        writeShortLe(out, 22, channels)
        writeIntLe(out, 24, sampleRate)
        writeIntLe(out, 28, byteRate)
        writeShortLe(out, 32, blockAlign)
        writeShortLe(out, 34, 16) // BitsPerSample

        // data subchunk
        out[36] = 'd'.code.toByte(); out[37] = 'a'.code.toByte(); out[38] = 't'.code.toByte(); out[39] = 'a'.code.toByte()
        writeIntLe(out, 40, pcmBytes.size)

        pcmBytes.copyInto(out, destinationOffset = 44)
        return out
    }

    /**
     * Resamples 16-bit LE mono PCM by linear interpolation to adjust playback speed cleanly
     * without changing AudioTrack/SourceDataLine hardware rate mid-stream.
     * Note: speed < 1.0 stretches duration (e.g. 0.75x); speed > 1.0 compresses duration (e.g. 1.25x).
     */
    fun resampleForSpeed(pcm16Le: ByteArray, speed: Float): ByteArray {
        val clampedSpeed = speed.coerceIn(0.65f, 1.5f)
        if (clampedSpeed in 0.98f..1.02f || pcm16Le.size < 4) return pcm16Le
        val inputSamples = pcm16Le.size / 2
        val outputSamples = (inputSamples / clampedSpeed).toInt().coerceAtLeast(1)
        val out = ByteArray(outputSamples * 2)

        for (outIdx in 0 until outputSamples) {
            val srcPos = outIdx * clampedSpeed
            val idx0 = srcPos.toInt().coerceIn(0, inputSamples - 1)
            val idx1 = (idx0 + 1).coerceIn(0, inputSamples - 1)
            val frac = srcPos - idx0

            val s0 = readSample(pcm16Le, idx0)
            val s1 = readSample(pcm16Le, idx1)
            val interp = (s0 + (s1 - s0) * frac).toInt().coerceIn(-32768, 32767)
            out[outIdx * 2] = (interp and 0xFF).toByte()
            out[outIdx * 2 + 1] = ((interp shr 8) and 0xFF).toByte()
        }
        return out
    }

    private fun readSample(pcm: ByteArray, sampleIndex: Int): Int {
        val byteIdx = sampleIndex * 2
        val lo = pcm[byteIdx].toInt() and 0xFF
        val hi = pcm[byteIdx + 1].toInt()
        return (hi shl 8) or lo
    }

    private fun writeIntLe(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
    }

    private fun writeShortLe(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
    }
}
