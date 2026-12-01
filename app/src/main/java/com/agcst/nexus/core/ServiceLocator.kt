package com.agcst.nexus.core

import android.content.Context
import com.agcst.nexus.data.repository.AiRepository
import com.agcst.nexus.data.repository.AuthRepository
import com.agcst.nexus.data.repository.GuideRepository
import com.agcst.nexus.data.repository.HazardRepository
import com.agcst.nexus.data.repository.LocationRepository
import com.agcst.nexus.data.repository.RequestRepository
import com.agcst.nexus.data.repository.ShelterRepository
import com.agcst.nexus.data.repository.UserRepository

/**
 * Lightweight dependency container. Manual injection keeps the build fast and avoids
 * annotation processors while still giving one source of truth for repositories.
 */
object ServiceLocator {

    private lateinit var appContext: Context

    lateinit var prefs: Prefs
        private set

    fun init(context: Context, preferences: Prefs) {
        appContext = context.applicationContext
        prefs = preferences
    }

    val context: Context
        get() = appContext

    val authRepository: AuthRepository by lazy { AuthRepository() }
    val userRepository: UserRepository by lazy { UserRepository() }
    val requestRepository: RequestRepository by lazy { RequestRepository() }
    val guideRepository: GuideRepository by lazy { GuideRepository() }
    val shelterRepository: ShelterRepository by lazy { ShelterRepository() }
    val aiRepository: AiRepository by lazy { AiRepository(context) }
    val locationRepository: LocationRepository by lazy { LocationRepository(context) }
    val hazardRepository: HazardRepository by lazy { HazardRepository() }
    val avatarStore: AvatarStore by lazy { AvatarStore(context) }

    fun currentUid(): String? = authRepository.currentUser?.uid
}
