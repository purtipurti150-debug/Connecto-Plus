package com.example.data.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.domain.voice.VoiceAudioEngine
import com.example.domain.voice.VoiceEngineStatus
import com.example.domain.voice.VoiceTransportConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class AndroidAudioRecordVoiceEngine(
    private val context: Context,
    override val transportConfig: VoiceTransportConfig = VoiceTransportConfig()
) : VoiceAudioEngine {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _statusFlow = MutableStateFlow(VoiceEngineStatus.IDLE)
    override val statusFlow: StateFlow<VoiceEngineStatus> = _statusFlow.asStateFlow()

    private val _micLevelFlow = MutableStateFlow(0f)
    override val micLevelFlow: StateFlow<Float> = _micLevelFlow.asStateFlow()

    private val _lastErrorFlow = MutableStateFlow<String?>(null)
    override val lastErrorFlow: StateFlow<String?> = _lastErrorFlow.asStateFlow()

    private var captureJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var activeRoomId: String? = null
    private var canCaptureMic: Boolean = false
    private var isMutedState: Boolean = true

    override fun startSession(roomId: String, allowMicCapture: Boolean) {
        if (activeRoomId == roomId && _statusFlow.value != VoiceEngineStatus.IDLE) {
            canCaptureMic = allowMicCapture
            return
        }
        stopSession()
        activeRoomId = roomId
        canCaptureMic = allowMicCapture
        isMutedState = true
        _lastErrorFlow.value = null
        _statusFlow.value = VoiceEngineStatus.CONNECTING

        try {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = true
            _statusFlow.value = VoiceEngineStatus.ACTIVE_MUTED
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize communication audio mode", e)
            _lastErrorFlow.value = e.localizedMessage
            _statusFlow.value = VoiceEngineStatus.ERROR
        }
    }

    override fun setMuted(muted: Boolean) {
        isMutedState = muted
        if (muted) {
            stopMicCapture()
            if (_statusFlow.value != VoiceEngineStatus.IDLE) {
                _statusFlow.value = VoiceEngineStatus.ACTIVE_MUTED
            }
            _micLevelFlow.value = 0f
            stopForegroundMicService()
            return
        }

        if (!canCaptureMic) {
            _lastErrorFlow.value = "Speaker role required to unmute microphone."
            _statusFlow.value = VoiceEngineStatus.ACTIVE_MUTED
            return
        }

        val hasPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            _lastErrorFlow.value = "RECORD_AUDIO permission not granted."
            _statusFlow.value = VoiceEngineStatus.ACTIVE_MUTED
            return
        }

        startMicCapture()
    }

    override fun setSpeakerphone(enabled: Boolean) {
        try {
            audioManager.isSpeakerphoneOn = enabled
        } catch (e: Exception) {
            Log.w(TAG, "Unable to toggle speakerphone", e)
        }
    }

    private fun startMicCapture() {
        if (captureJob?.isActive == true) return
        val sampleRate = transportConfig.sampleRateHz
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            _lastErrorFlow.value = "Unsupported audio recording buffer size"
            _statusFlow.value = VoiceEngineStatus.ERROR
            return
        }

        try {
            @Suppress("MissingPermission")
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                _lastErrorFlow.value = "AudioRecord failed to initialize"
                _statusFlow.value = VoiceEngineStatus.ERROR
                return
            }

            if (transportConfig.noiseSuppressionEnabled && NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(recorder.audioSessionId)?.apply {
                    enabled = true
                }
            }
            if (transportConfig.echoCancellationEnabled && AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply {
                    enabled = true
                }
            }

            audioRecord = recorder
            recorder.startRecording()
            startForegroundMicService()
            _statusFlow.value = VoiceEngineStatus.ACTIVE_SPEAKING
            _lastErrorFlow.value = null

            captureJob = scope.launch {
                val buffer = ShortArray(minBuf / 2)
                while (isActive && !isMutedState) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumSquares = 0.0
                        for (i in 0 until read) {
                            val sample = buffer[i].toDouble()
                            sumSquares += sample * sample
                        }
                        val rms = sqrt(sumSquares / read)
                        val normalized = (rms / 6500.0).toFloat().coerceIn(0f, 1f)
                        _micLevelFlow.value = normalized
                    }
                }
            }
        } catch (se: SecurityException) {
            Log.e(TAG, "RECORD_AUDIO security exception", se)
            _lastErrorFlow.value = se.localizedMessage
            _statusFlow.value = VoiceEngineStatus.ACTIVE_MUTED
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AudioRecord", e)
            _lastErrorFlow.value = e.localizedMessage
            _statusFlow.value = VoiceEngineStatus.ERROR
        }
    }

    private fun stopMicCapture() {
        captureJob?.cancel()
        captureJob = null
        try {
            noiseSuppressor?.release()
        } catch (_: Exception) {}
        noiseSuppressor = null
        try {
            echoCanceler?.release()
        } catch (_: Exception) {}
        echoCanceler = null
        try {
            audioRecord?.let { rec ->
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
                rec.release()
            }
        } catch (_: Exception) {}
        audioRecord = null
    }

    private fun startForegroundMicService() {
        try {
            val intent = Intent(appContext, VoiceForegroundService::class.java).apply {
                putExtra(VoiceForegroundService.EXTRA_ROOM_ID, activeRoomId.orEmpty())
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Foreground mic service start skipped: ${e.message}")
        }
    }

    private fun stopForegroundMicService() {
        try {
            appContext.stopService(Intent(appContext, VoiceForegroundService::class.java))
        } catch (_: Exception) {}
    }

    override fun stopSession() {
        stopMicCapture()
        stopForegroundMicService()
        try {
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {}
        activeRoomId = null
        isMutedState = true
        _micLevelFlow.value = 0f
        _statusFlow.value = VoiceEngineStatus.IDLE
    }

    private companion object {
        const val TAG = "VoiceAudioEngine"
    }
}
