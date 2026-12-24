package com.example.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.core.i18n.AppLanguage
import com.example.core.network.NetworkMonitor
import com.example.core.ui.UiState
import com.example.data.repository.SafetyRepository
import com.example.data.repository.UserRepository
import com.example.domain.model.UserPrivateSettings
import com.example.domain.model.UserProfile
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

class SessionViewModel(
    private val userRepository: UserRepository,
    private val safetyRepository: SafetyRepository,
    private val preferencesManager: PreferencesManager,
    networkMonitor: NetworkMonitor,
    private val currentUserId: String
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val language: StateFlow<AppLanguage> = preferencesManager.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.HINDI)

    val profileState: StateFlow<UiState<UserProfile?>> = userRepository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val privateSettings: StateFlow<UserPrivateSettings?> = userRepository.observePrivateSettings(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    init {
        viewModelScope.launch {
            _isAdmin.value = userRepository.checkIsAdmin(currentUserId)
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setLanguage(lang)
            userRepository.updateLanguage(lang.code)
        }
    }

    fun completeRegistration(
        displayName: String,
        handle: String,
        avatarKey: String,
        bio: String,
        bioVisible: Boolean,
        ageConfirmed: Boolean,
        interests: List<String>,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = userRepository.createOrCompleteProfile(
                displayName = displayName,
                handle = handle,
                avatarKey = avatarKey,
                bio = bio,
                bioVisible = bioVisible,
                ageConfirmed = ageConfirmed,
                languageCode = language.value.code,
                interests = interests
            )
            _isSubmitting.value = false
            res.fold(
                onSuccess = {
                    safetyRepository.createWelcomeNotificationIfNeeded()
                    onSuccess()
                },
                onFailure = { e -> _actionMessage.value = e.localizedMessage }
            )
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        avatarKey: String,
        bio: String,
        bioVisible: Boolean,
        interests: List<String>,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = userRepository.updateProfile(displayName, handle, avatarKey, bio, bioVisible, interests)
            _isSubmitting.value = false
            res.fold(
                onSuccess = { onSuccess() },
                onFailure = { e -> _actionMessage.value = e.localizedMessage }
            )
        }
    }

    fun updatePrivateSettings(
        notifyCommunities: Boolean,
        notifyMessages: Boolean,
        notifyModeration: Boolean,
        allowVoiceInvites: Boolean,
        discoverableInCommunities: Boolean
    ) {
        viewModelScope.launch {
            val res = userRepository.updatePrivateSettings(
                notifyCommunities, notifyMessages, notifyModeration, allowVoiceInvites, discoverableInCommunities
            )
            res.onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun blockUser(targetUserId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            userRepository.blockUser(targetUserId).fold(
                onSuccess = { onDone() },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun unblockUser(targetUserId: String) {
        viewModelScope.launch {
            userRepository.unblockUser(targetUserId).onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit, onError: (String) -> Unit) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = userRepository.deleteCurrentUserAccount()
            _isSubmitting.value = false
            res.fold(
                onSuccess = { onDeleted() },
                onFailure = { onError(it.localizedMessage ?: "Failed to delete account") }
            )
        }
    }
}
