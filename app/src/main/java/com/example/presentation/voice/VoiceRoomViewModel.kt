package com.example.presentation.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ui.UiState
import com.example.data.repository.VoiceRoomRepository
import com.example.domain.model.UserProfile
import com.example.domain.model.VoiceParticipant
import com.example.domain.model.VoiceRoom
import com.example.domain.voice.VoiceAudioEngine
import com.example.domain.voice.VoiceEngineStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VoiceRoomViewModel(
    private val voiceRoomRepository: VoiceRoomRepository,
    private val voiceAudioEngine: VoiceAudioEngine,
    private val roomId: String,
    private val currentUserId: String
) : ViewModel() {

    val roomState: StateFlow<UiState<VoiceRoom?>> =
        voiceRoomRepository.observeVoiceRoom(roomId)
            .map<VoiceRoom?, UiState<VoiceRoom?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load voice room"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val participants: StateFlow<List<VoiceParticipant>> =
        voiceRoomRepository.observeParticipants(roomId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val audioStatus: StateFlow<VoiceEngineStatus> = voiceAudioEngine.statusFlow
    val micLevel: StateFlow<Float> = voiceAudioEngine.micLevelFlow
    val audioError: StateFlow<String?> = voiceAudioEngine.lastErrorFlow

    private val _speakerphoneEnabled = MutableStateFlow(true)
    val speakerphoneEnabled: StateFlow<Boolean> = _speakerphoneEnabled.asStateFlow()

    private val _roomActionError = MutableStateFlow<String?>(null)
    val roomActionError: StateFlow<String?> = _roomActionError.asStateFlow()

    fun joinRoomIfNeeded(profile: UserProfile, isHost: Boolean) {
        viewModelScope.launch {
            voiceRoomRepository.joinRoom(roomId, profile, isHost)
                .onFailure { _roomActionError.value = it.localizedMessage }
            voiceAudioEngine.startSession(roomId, allowMicCapture = isHost)
        }
    }

    fun syncAudioPermission(canSpeak: Boolean) {
        voiceAudioEngine.startSession(roomId, allowMicCapture = canSpeak)
    }

    fun toggleMute(currentlyMuted: Boolean, handRaised: Boolean, canSpeak: Boolean) {
        if (!canSpeak && currentlyMuted) {
            return
        }
        val targetMuted = !currentlyMuted
        voiceAudioEngine.setMuted(targetMuted)
        viewModelScope.launch {
            voiceRoomRepository.updateMyMicAndHand(
                roomId = roomId,
                muted = targetMuted,
                handRaised = handRaised,
                speaking = !targetMuted
            ).onFailure { _roomActionError.value = it.localizedMessage }
        }
    }

    fun toggleHandRaise(currentlyMuted: Boolean, currentlyRaised: Boolean) {
        viewModelScope.launch {
            voiceRoomRepository.updateMyMicAndHand(
                roomId = roomId,
                muted = currentlyMuted,
                handRaised = !currentlyRaised,
                speaking = !currentlyMuted
            ).onFailure { _roomActionError.value = it.localizedMessage }
        }
    }

    fun toggleSpeakerphone() {
        val next = !_speakerphoneEnabled.value
        _speakerphoneEnabled.value = next
        voiceAudioEngine.setSpeakerphone(next)
    }

    fun promoteToSpeaker(targetUserId: String) {
        viewModelScope.launch {
            voiceRoomRepository.moderateParticipant(roomId, targetUserId, "speaker", muted = true)
                .onFailure { _roomActionError.value = it.localizedMessage }
        }
    }

    fun demoteToListener(targetUserId: String) {
        viewModelScope.launch {
            voiceRoomRepository.moderateParticipant(roomId, targetUserId, "listener", muted = true)
                .onFailure { _roomActionError.value = it.localizedMessage }
        }
    }

    fun muteParticipant(targetUserId: String, currentRole: String) {
        viewModelScope.launch {
            voiceRoomRepository.moderateParticipant(roomId, targetUserId, currentRole, muted = true)
                .onFailure { _roomActionError.value = it.localizedMessage }
        }
    }

    fun toggleLock(locked: Boolean) {
        viewModelScope.launch {
            voiceRoomRepository.toggleRoomLock(roomId, !locked)
                .onFailure { _roomActionError.value = it.localizedMessage }
        }
    }

    fun endRoom(onEnded: () -> Unit) {
        voiceAudioEngine.stopSession()
        viewModelScope.launch {
            voiceRoomRepository.endRoom(roomId)
            onEnded()
        }
    }

    fun leaveRoom(onLeft: () -> Unit) {
        voiceAudioEngine.stopSession()
        viewModelScope.launch {
            voiceRoomRepository.leaveRoom(roomId)
            onLeft()
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceAudioEngine.stopSession()
    }
}
