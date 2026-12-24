package com.example.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ui.UiState
import com.example.data.repository.ChatRepository
import com.example.data.repository.SafetyRepository
import com.example.data.repository.SendMessageStatus
import com.example.domain.model.ChatMessage
import com.example.domain.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val safetyRepository: SafetyRepository,
    private val communityId: String
) : ViewModel() {

    private val _olderMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _exhaustedOlder = MutableStateFlow(false)
    private val _isLoadingOlder = MutableStateFlow(false)
    val isLoadingOlder: StateFlow<Boolean> = _isLoadingOlder.asStateFlow()

    private val liveMessagesFlow = chatRepository.observeCommunityMessages(communityId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            throw error
        }

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        combine(liveMessagesFlow, _olderMessages) { live, older ->
            val merged = (older + live)
                .distinctBy { it.id }
                .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            UiState.Success(merged) as UiState<List<ChatMessage>>
        }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load chat messages"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val hasMoreOlder: StateFlow<Boolean> =
        combine(messagesState, _olderMessages, _exhaustedOlder) { state, older, exhausted ->
            val count = (state as? UiState.Success)?.data?.size ?: 0
            !exhausted && (count >= ChatRepository.CHAT_PAGE_SIZE || older.isNotEmpty())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _feedback = MutableStateFlow<SendMessageStatus?>(null)
    val feedback: StateFlow<SendMessageStatus?> = _feedback.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
        _errorMessage.value = null
    }

    fun loadOlderMessages() {
        if (_isLoadingOlder.value || _exhaustedOlder.value) return
        val currentList = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val earliestTs = currentList.firstOrNull { it.createdAt != null }?.createdAt ?: return

        viewModelScope.launch {
            _isLoadingOlder.value = true
            val res = chatRepository.fetchOlderMessages(
                communityId = communityId,
                beforeCreatedAt = earliestTs,
                limit = ChatRepository.CHAT_PAGE_SIZE
            )
            _isLoadingOlder.value = false
            res.fold(
                onSuccess = { fetchedOlder ->
                    if (fetchedOlder.size < ChatRepository.CHAT_PAGE_SIZE) {
                        _exhaustedOlder.value = true
                    }
                    if (fetchedOlder.isNotEmpty()) {
                        _olderMessages.value = (fetchedOlder + _olderMessages.value).distinctBy { it.id }
                    }
                },
                onFailure = { e ->
                    _errorMessage.value = e.localizedMessage
                }
            )
        }
    }

    fun sendMessage(text: String, profile: UserProfile, onSent: () -> Unit) {
        if (_isSending.value) return
        val nonce = UUID.randomUUID().toString().replace("-", "").take(24)
        viewModelScope.launch {
            _isSending.value = true
            val res = chatRepository.sendMessage(communityId, text, profile, nonce)
            _isSending.value = false
            res.fold(
                onSuccess = { status ->
                    if (status == SendMessageStatus.SENT) {
                        onSent()
                    } else {
                        _feedback.value = status
                    }
                },
                onFailure = { e -> _errorMessage.value = e.localizedMessage }
            )
        }
    }

    fun removeMessage(messageId: String, moderatorName: String) {
        viewModelScope.launch {
            chatRepository.removeMessage(messageId).onSuccess {
                safetyRepository.recordModerationAction(
                    moderatorName = moderatorName,
                    targetType = "message",
                    targetId = messageId,
                    communityId = communityId,
                    actionType = "remove_message",
                    reason = "Removed by community moderator"
                )
            }.onFailure {
                _errorMessage.value = it.localizedMessage
            }
        }
    }
}
