package com.example.presentation.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ui.UiState
import com.example.data.repository.CommunityRepository
import com.example.data.repository.SafetyRepository
import com.example.data.repository.VoiceRoomRepository
import com.example.domain.model.Community
import com.example.domain.model.CommunityMember
import com.example.domain.model.UserProfile
import com.example.domain.model.VoiceRoom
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
class CommunityViewModel(
    private val communityRepository: CommunityRepository,
    private val voiceRoomRepository: VoiceRoomRepository,
    private val safetyRepository: SafetyRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _communitiesLimit = MutableStateFlow(CommunityRepository.DEFAULT_PAGE_SIZE)
    val communitiesLimit: StateFlow<Long> = _communitiesLimit.asStateFlow()

    private val memberLimitFlows = mutableMapOf<String, MutableStateFlow<Long>>()

    val communitiesState: StateFlow<UiState<List<Community>>> =
        _communitiesLimit.flatMapLatest { limit ->
            communityRepository.observePublicCommunities(limit)
        }
            .map<List<Community>, UiState<List<Community>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load communities"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myMemberships: StateFlow<List<CommunityMember>> =
        communityRepository.observeMyMemberships(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeVoiceRooms: StateFlow<List<VoiceRoom>> =
        voiceRoomRepository.observeActiveVoiceRooms()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    fun clearError() {
        _errorBanner.value = null
    }

    fun loadMoreCommunities() {
        _communitiesLimit.value += CommunityRepository.DEFAULT_PAGE_SIZE
    }

    fun memberLimitState(communityId: String): StateFlow<Long> =
        memberLimitFlows.getOrPut(communityId) {
            MutableStateFlow(CommunityRepository.DEFAULT_MEMBER_PAGE_SIZE)
        }.asStateFlow()

    fun loadMoreMembers(communityId: String) {
        val flow = memberLimitFlows.getOrPut(communityId) {
            MutableStateFlow(CommunityRepository.DEFAULT_MEMBER_PAGE_SIZE)
        }
        flow.value += CommunityRepository.DEFAULT_MEMBER_PAGE_SIZE
    }

    fun observeCommunityDetail(communityId: String): StateFlow<UiState<Community?>> =
        communityRepository.observeCommunity(communityId)
            .map<Community?, UiState<Community?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load community"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun observeMembers(communityId: String): StateFlow<List<CommunityMember>> {
        val limitFlow = memberLimitFlows.getOrPut(communityId) {
            MutableStateFlow(CommunityRepository.DEFAULT_MEMBER_PAGE_SIZE)
        }
        return limitFlow.flatMapLatest { limit ->
            communityRepository.observeCommunityMembers(communityId, limit)
        }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    fun joinCommunity(communityId: String, profile: UserProfile) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            communityRepository.joinCommunity(communityId, profile)
                .onFailure { _errorBanner.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun leaveCommunity(communityId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            communityRepository.leaveCommunity(communityId)
                .onFailure { _errorBanner.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun createCommunity(
        nameHi: String,
        nameEn: String,
        descHi: String,
        descEn: String,
        category: String,
        bannerKey: String,
        profile: UserProfile,
        onCreated: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = communityRepository.createCommunity(nameHi, nameEn, descHi, descEn, category, bannerKey, profile)
            _isBusy.value = false
            res.fold(
                onSuccess = { onCreated(it) },
                onFailure = { _errorBanner.value = it.localizedMessage }
            )
        }
    }

    fun initializeStarterSpaces(profile: UserProfile) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            communityRepository.initializeStarterSpaces(profile)
                .onFailure { _errorBanner.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun createVoiceRoom(
        communityId: String,
        titleHi: String,
        titleEn: String,
        topicHi: String,
        topicEn: String,
        profile: UserProfile,
        onCreated: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = voiceRoomRepository.createVoiceRoom(communityId, titleHi, titleEn, topicHi, topicEn, profile)
            _isBusy.value = false
            res.fold(
                onSuccess = { onCreated(it) },
                onFailure = { _errorBanner.value = it.localizedMessage }
            )
        }
    }

    fun moderateMember(
        communityId: String,
        targetUserId: String,
        newStatus: String,
        moderatorName: String,
        reason: String
    ) {
        viewModelScope.launch {
            communityRepository.updateMemberStatus(communityId, targetUserId, newStatus)
                .onSuccess {
                    safetyRepository.recordModerationAction(
                        moderatorName = moderatorName,
                        targetType = "user",
                        targetId = targetUserId,
                        communityId = communityId,
                        actionType = if (newStatus == "muted") "mute" else "ban_user",
                        reason = reason
                    )
                }
                .onFailure { _errorBanner.value = it.localizedMessage }
        }
    }
}
