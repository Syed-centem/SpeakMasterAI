package com.speakmaster.ai.data.audio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

expect class AudioEngine {
    val isCapturing: StateFlow<Boolean>
    val isPlaying: StateFlow<Boolean>

    fun hasMicrophonePermission(): Boolean
    fun startCapture(onPcm16kChunk: (ByteArray) -> Unit)
    fun stopCapture()

    fun enqueuePlaybackPcm24k(pcmBytes: ByteArray, playbackSpeed: Float = 1.0f)
    fun clearPlaybackBuffer()

    fun startRingtone()
    fun stopRingtone()

    fun release()
}
