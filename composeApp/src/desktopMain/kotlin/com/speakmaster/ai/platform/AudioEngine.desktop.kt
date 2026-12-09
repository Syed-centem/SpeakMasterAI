package com.speakmaster.ai.data.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean
import javax.sound.sampled.*
import kotlin.math.PI
import kotlin.math.sin

actual class AudioEngine {

    private val _isCapturing = MutableStateFlow(false)
    actual val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    actual val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val captureActive = AtomicBoolean(false)
    private val playbackRunning = AtomicBoolean(false)
    private val ringtoneActive = AtomicBoolean(false)

    private var captureLine: TargetDataLine? = null
    private var playbackLine: SourceDataLine? = null
    private var captureThread: Thread? = null
    private var playbackThread: Thread? = null
    private var ringtoneThread: Thread? = null
    private val playbackQueue = LinkedBlockingQueue<ByteArray>()

    actual fun hasMicrophonePermission(): Boolean {
        val format = AudioFormat(16_000f, 16, 1, true, false)
        return AudioSystem.isLineSupported(DataLine.Info(TargetDataLine::class.java, format))
    }

    actual fun startCapture(onPcm16kChunk: (ByteArray) -> Unit) {
        if (captureActive.get()) return
        val format = AudioFormat(16_000f, 16, 1, true, false)
        val info = DataLine.Info(TargetDataLine::class.java, format)
        if (!AudioSystem.isLineSupported(info)) return

        val line = runCatching {
            (AudioSystem.getLine(info) as TargetDataLine).apply {
                open(format, 6400)
                start()
            }
        }.getOrNull() ?: return

        captureLine = line
        captureActive.set(true)
        _isCapturing.value = true

        captureThread = Thread({
            val buf = ByteArray(1280) // 40ms @ 16kHz 16-bit mono
            while (captureActive.get()) {
                val read = runCatching { line.read(buf, 0, buf.size) }.getOrDefault(-1)
                if (read > 0) {
                    onPcm16kChunk(buf.copyOf(read))
                } else if (read < 0) {
                    break
                }
            }
        }, "SpeakMaster-DesktopCapture").apply {
            isDaemon = true
            start()
        }
    }

    actual fun stopCapture() {
        captureActive.set(false)
        _isCapturing.value = false
        runCatching { captureLine?.stop() }
        runCatching { captureLine?.close() }
        captureLine = null
        captureThread = null
    }

    actual fun enqueuePlaybackPcm24k(pcmBytes: ByteArray, playbackSpeed: Float) {
        if (pcmBytes.isEmpty()) return
        ensurePlaybackThread()
        val adjusted = PcmUtils.resampleForSpeed(pcmBytes, playbackSpeed)
        playbackQueue.offer(adjusted)
    }

    actual fun clearPlaybackBuffer() {
        playbackQueue.clear()
        runCatching { playbackLine?.flush() }
        _isPlaying.value = false
    }

    private fun ensurePlaybackThread() {
        if (playbackRunning.compareAndSet(false, true)) {
            playbackThread = Thread({
                val format = AudioFormat(24_000f, 16, 1, true, false)
                val info = DataLine.Info(SourceDataLine::class.java, format)
                val line = runCatching {
                    (AudioSystem.getLine(info) as SourceDataLine).apply {
                        open(format, 19_200)
                        start()
                    }
                }.getOrNull()
                playbackLine = line

                while (playbackRunning.get()) {
                    try {
                        val next = playbackQueue.take()
                        if (next.isEmpty() || line == null) continue
                        _isPlaying.value = true
                        line.write(next, 0, next.size)
                        if (playbackQueue.isEmpty()) {
                            line.drain()
                            _isPlaying.value = false
                        }
                    } catch (_: InterruptedException) {
                        break
                    } catch (_: Exception) {
                        _isPlaying.value = false
                    }
                }

                runCatching {
                    line?.stop()
                    line?.close()
                }
                playbackLine = null
                _isPlaying.value = false
            }, "SpeakMaster-DesktopPlayback").apply {
                isDaemon = true
                start()
            }
        }
    }

    actual fun startRingtone() {
        stopRingtone()
        ringtoneActive.set(true)
        ringtoneThread = Thread({
            val sampleRate = 24_000f
            val format = AudioFormat(sampleRate, 16, 1, true, false)
            val info = DataLine.Info(SourceDataLine::class.java, format)
            val line = runCatching {
                (AudioSystem.getLine(info) as SourceDataLine).apply {
                    open(format)
                    start()
                }
            }.getOrNull() ?: return@Thread

            val chimePcm = buildAuroraRingtoneBurst(sampleRate.toInt())
            while (ringtoneActive.get()) {
                line.write(chimePcm, 0, chimePcm.size)
                try {
                    Thread.sleep(900L)
                } catch (_: InterruptedException) {
                    break
                }
            }
            runCatching {
                line.stop()
                line.close()
            }
        }, "SpeakMaster-DesktopRingtone").apply {
            isDaemon = true
            start()
        }
    }

    actual fun stopRingtone() {
        ringtoneActive.set(false)
        ringtoneThread?.interrupt()
        ringtoneThread = null
    }

    actual fun release() {
        stopRingtone()
        stopCapture()
        playbackRunning.set(false)
        playbackQueue.clear()
        playbackThread?.interrupt()
        playbackThread = null
    }

    private fun buildAuroraRingtoneBurst(sampleRate: Int): ByteArray {
        val durationSec = 0.65
        val totalSamples = (sampleRate * durationSec).toInt()
        val out = ByteArray(totalSamples * 2)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val freq = if (t < 0.30) 587.33 else 880.0 // D5 -> A5 warm chime
            val env = kotlin.math.sin(PI * (i.toDouble() / totalSamples)).coerceAtLeast(0.0)
            val sample = (sin(2.0 * PI * freq * t) * 0.35 * env * 32767.0).toInt().coerceIn(-32768, 32767)
            out[i * 2] = (sample and 0xFF).toByte()
            out[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return out
    }
}
