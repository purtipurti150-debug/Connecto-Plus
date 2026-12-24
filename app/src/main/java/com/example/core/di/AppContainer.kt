package com.example.core.di

import android.content.Context
import com.example.R
import com.example.core.datastore.PreferencesManager
import com.example.core.network.NetworkMonitor
import com.example.data.repository.ChatRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.SafetyRepository
import com.example.data.repository.UserRepository
import com.example.data.repository.VoiceRoomRepository
import com.example.data.voice.AndroidAudioRecordVoiceEngine
import com.example.domain.voice.VoiceAudioEngine
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val databaseId: String = appContext.getString(R.string.firestore_database_id)
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    val preferencesManager = PreferencesManager(appContext)
    val networkMonitor = NetworkMonitor(appContext)
    val voiceAudioEngine: VoiceAudioEngine = AndroidAudioRecordVoiceEngine(appContext)

    val userRepository = UserRepository(firestore)
    val communityRepository = CommunityRepository(firestore)
    val chatRepository = ChatRepository(firestore)
    val voiceRoomRepository = VoiceRoomRepository(firestore)
    val safetyRepository = SafetyRepository(firestore)
}
