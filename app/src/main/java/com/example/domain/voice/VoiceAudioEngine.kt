package com.example.domain.voice

import kotlinx.coroutines.flow.StateFlow

enum class VoiceEngineStatus {
    IDLE,
    CONNECTING,
    ACTIVE_MUTED,
    ACTIVE_SPEAKING,
    ERROR
}

data class VoiceTransportConfig(
    val providerName: String = "AndroidLocalPcmTransport",
    val sampleRateHz: Int = 16000,
    val noiseSuppressionEnabled: Boolean = true,
    val echoCancellationEnabled: Boolean = true,
    val remoteMediaEndpoint: String? = null
)

interface VoiceAudioEngine {
    val statusFlow: StateFlow<VoiceEngineStatus>
    val micLevelFlow: StateFlow<Float>
    val lastErrorFlow: StateFlow<String?>
    val transportConfig: VoiceTransportConfig

    fun startSession(roomId: String, allowMicCapture: Boolean)
    fun setMuted(muted: Boolean)
    fun setSpeakerphone(enabled: Boolean)
    fun stopSession()
}
