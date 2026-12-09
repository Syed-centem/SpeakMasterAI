package com.speakmaster.ai.data.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock

/**
 * Smart Voice Activity Detector with a 1,500ms natural trailing silence threshold
 * so learners and interviewees are never cut off mid-thought while pausing.
 */
class VoiceActivityDetector(
    private val naturalPauseThresholdMs: Long = 1_500L,
    private val minSpeechDurationMs: Long = 450L,
    private val speechStartThreshold: Float = 0.11f,
    private val speechContinueThreshold: Float = 0.07f
) {
    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _isUserSpeaking = MutableStateFlow(false)
    val isUserSpeaking: StateFlow<Boolean> = _isUserSpeaking.asStateFlow()

    private var speechStartMs: Long = 0L
    private var lastVoiceMs: Long = 0L
    private var noiseFloor: Float = 0.03f
    private val segmentBuffer = ArrayList<ByteArray>(128)
    private var totalBytes = 0

    sealed class VadEvent {
        data object None : VadEvent()
        data object SpeechStarted : VadEvent()
        data class SpeechSegmentCompleted(val pcm16kBytes: ByteArray, val durationMs: Long) : VadEvent()
    }

    fun reset() {
        _audioLevel.value = 0f
        _isUserSpeaking.value = false
        speechStartMs = 0L
        lastVoiceMs = 0L
        segmentBuffer.clear()
        totalBytes = 0
    }

    fun processChunk(pcm16kChunk: ByteArray, nowMs: Long = Clock.System.now().toEpochMilliseconds()): VadEvent {
        val level = PcmUtils.computeNormalizedRms(pcm16kChunk)
        _audioLevel.value = level

        val dynamicStart = (noiseFloor * 2.2f).coerceAtLeast(speechStartThreshold)
        val dynamicKeep = (noiseFloor * 1.5f).coerceAtLeast(speechContinueThreshold)

        return if (!_isUserSpeaking.value) {
            // Adapt noise floor gently while idle
            noiseFloor = (noiseFloor * 0.95f + level * 0.05f).coerceIn(0.015f, 0.09f)
            if (level >= dynamicStart) {
                _isUserSpeaking.value = true
                speechStartMs = nowMs
                lastVoiceMs = nowMs
                segmentBuffer.clear()
                totalBytes = 0
                appendChunk(pcm16kChunk)
                VadEvent.SpeechStarted
            } else {
                VadEvent.None
            }
        } else {
            appendChunk(pcm16kChunk)
            if (level >= dynamicKeep) {
                lastVoiceMs = nowMs
                VadEvent.None
            } else {
                val silenceDuration = nowMs - lastVoiceMs
                if (silenceDuration >= naturalPauseThresholdMs) {
                    val durationMs = (lastVoiceMs - speechStartMs).coerceAtLeast(0L)
                    val combined = drainBuffer()
                    _isUserSpeaking.value = false
                    if (durationMs >= minSpeechDurationMs && combined.size >= 6400) {
                        VadEvent.SpeechSegmentCompleted(combined, durationMs)
                    } else {
                        VadEvent.None
                    }
                } else {
                    VadEvent.None
                }
            }
        }
    }

    fun flushCurrentSegment(nowMs: Long = Clock.System.now().toEpochMilliseconds()): VadEvent.SpeechSegmentCompleted? {
        if (!_isUserSpeaking.value && totalBytes == 0) return null
        val durationMs = (nowMs - speechStartMs).coerceAtLeast(0L)
        val combined = drainBuffer()
        _isUserSpeaking.value = false
        return if (combined.size >= 6400) {
            VadEvent.SpeechSegmentCompleted(combined, durationMs)
        } else {
            null
        }
    }

    private fun appendChunk(chunk: ByteArray) {
        // Cap segment at ~60s of 16kHz 16-bit mono (~1.92 MB) to protect memory
        if (totalBytes < 1_920_000) {
            segmentBuffer.add(chunk.copyOf())
            totalBytes += chunk.size
        }
    }

    private fun drainBuffer(): ByteArray {
        val result = ByteArray(totalBytes)
        var offset = 0
        for (chunk in segmentBuffer) {
            chunk.copyInto(result, destinationOffset = offset)
            offset += chunk.size
        }
        segmentBuffer.clear()
        totalBytes = 0
        return result
    }
}
