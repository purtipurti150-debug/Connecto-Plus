package com.example.presentation.safety

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ui.UiState
import com.example.data.repository.SafetyRepository
import com.example.domain.model.AppNotification
import com.example.domain.model.ModerationAction
import com.example.domain.model.SafetyReport
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SafetyViewModel(
    private val safetyRepository: SafetyRepository,
    private val currentUserId: String,
    private val isAdmin: Boolean
) : ViewModel() {

    private val _notificationsLimit = MutableStateFlow(SafetyRepository.DEFAULT_PAGE_SIZE)
    val notificationsLimit: StateFlow<Long> = _notificationsLimit.asStateFlow()

    private val _reportsLimit = MutableStateFlow(SafetyRepository.DEFAULT_PAGE_SIZE)
    val reportsLimit: StateFlow<Long> = _reportsLimit.asStateFlow()

    private val _actionsLimit = MutableStateFlow(SafetyRepository.DEFAULT_PAGE_SIZE)
    val actionsLimit: StateFlow<Long> = _actionsLimit.asStateFlow()

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        _notificationsLimit.flatMapLatest { limit ->
            safetyRepository.observeNotifications(currentUserId, limit)
        }
            .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load notifications"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val reportsState: StateFlow<UiState<List<SafetyReport>>> =
        _reportsLimit.flatMapLatest { limit ->
            safetyRepository.observeReports(isAdmin, currentUserId, limit)
        }
            .map<List<SafetyReport>, UiState<List<SafetyReport>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load reports"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val actionsState: StateFlow<List<ModerationAction>> =
        _actionsLimit.flatMapLatest { limit ->
            safetyRepository.observeModerationActions(isAdmin, currentUserId, limit)
        }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadMoreNotifications() {
        _notificationsLimit.value += SafetyRepository.DEFAULT_PAGE_SIZE
    }

    fun loadMoreReports() {
        _reportsLimit.value += SafetyRepository.DEFAULT_PAGE_SIZE
    }

    fun loadMoreActions() {
        _actionsLimit.value += SafetyRepository.DEFAULT_PAGE_SIZE
    }

    fun markRead(notificationId: String) {
        viewModelScope.launch {
            safetyRepository.markNotificationRead(notificationId)
        }
    }

    fun markAllRead(notifications: List<AppNotification>) {
        val unreadIds = notifications.filter { !it.read }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            safetyRepository.markAllNotificationsRead(unreadIds)
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        communityId: String?,
        reason: String,
        details: String,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = safetyRepository.submitReport(targetType, targetId, communityId, reason, details)
            _isSubmitting.value = false
            res.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun resolveReport(
        report: SafetyReport,
        moderatorName: String,
        actionType: String,
        newStatus: String,
        note: String
    ) {
        viewModelScope.launch {
            safetyRepository.recordModerationAction(
                moderatorName = moderatorName,
                targetType = report.targetType,
                targetId = report.targetId,
                communityId = report.communityId.ifBlank { null },
                actionType = actionType,
                reason = note.ifBlank { report.reason },
                reportId = report.id,
                newReportStatus = newStatus
            ).onFailure { _errorMessage.value = it.localizedMessage }
        }
    }
}
