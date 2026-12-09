package com.speakmaster.ai.data.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.*
import android.os.Process
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean

actual class AudioEngine(private val context: Context) {

    private val _isCapturing = MutableStateFlow(false)
    actual val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    actual val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val captureActive = AtomicBoolean(false)
    private val playbackRunning = AtomicBoolean(false)
    private var captureThread: Thread? = null
    private var playbackThread: Thread? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private val playbackQueue = LinkedBlockingQueue<ByteArray>()
    private var activeRingtone: Ringtone? = null

    actual fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    actual fun startCapture(onPcm16kChunk: (ByteArray) -> Unit) {
        if (!hasMicrophonePermission() || captureActive.get()) return
        val sampleRate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return
        }

        audioRecord = recorder
        captureActive.set(true)
        _isCapturing.value = true

        captureThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val buffer = ByteArray(1280) // 40ms @ 16kHz 16-bit mono
            runCatching {
                recorder.startRecording()
                while (captureActive.get()) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        onPcm16kChunk(buffer.copyOf(read))
                    }
                }
            }
        }, "SpeakMaster-AudioCapture").apply { start() }
    }

    actual fun stopCapture() {
        captureActive.set(false)
        _isCapturing.value = false
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        audioRecord = null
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
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.play()
        }
        _isPlaying.value = false
    }

    private fun ensurePlaybackThread() {
        if (playbackRunning.compareAndSet(false, true)) {
            playbackThread = Thread({
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                val sampleRate = 24_000
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4800)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = track
                track.play()

                while (playbackRunning.get()) {
                    try {
                        val next = playbackQueue.take()
                        if (next.isEmpty()) continue
                        _isPlaying.value = true
                        var offset = 0
                        while (offset < next.size && playbackRunning.get()) {
                            val written = track.write(next, offset, next.size - offset)
                            if (written <= 0) break
                            offset += written
                        }
                        if (playbackQueue.isEmpty()) {
                            _isPlaying.value = false
                        }
                    } catch (_: InterruptedException) {
                        break
                    } catch (_: Exception) {
                        _isPlaying.value = false
                    }
                }

                runCatching {
                    track.stop()
                    track.release()
                }
                audioTrack = null
                _isPlaying.value = false
            }, "SpeakMaster-AudioPlayback").apply { start() }
        }
    }

    actual fun startRingtone() {
        stopRingtone()
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone?.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone?.isLooping = true
            ringtone?.play()
            activeRingtone = ringtone
        }
    }

    actual fun stopRingtone() {
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
    }

    actual fun release() {
        stopRingtone()
        stopCapture()
        playbackRunning.set(false)
        playbackQueue.clear()
        playbackThread?.interrupt()
        playbackThread = null
    }
}
