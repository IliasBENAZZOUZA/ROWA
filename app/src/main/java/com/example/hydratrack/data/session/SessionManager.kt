package com.example.hydratrack.data.session

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext context: Context
) {

    private val preferences = context.getSharedPreferences(
        "hydratrack_session",
        Context.MODE_PRIVATE
    )

    private val onboardingPreferences = context.getSharedPreferences(
        "hydratrack_onboarding",
        Context.MODE_PRIVATE
    )

    fun saveSession(userId: Int) {
        preferences.edit()
            .putInt("user_id", userId)
            .putBoolean("is_logged_in", true)
            .apply()
    }

    fun getUserId(): Int {
        return preferences.getInt("user_id", -1)
    }

    fun isLoggedIn(): Boolean {
        return preferences.getBoolean("is_logged_in", false)
    }

    fun clearSession() {
        preferences.edit().clear().apply()
    }

    fun setOnboardingCompleted(completed: Boolean = true) {
        onboardingPreferences.edit()
            .putBoolean(KEY_ONBOARDING_COMPLETED, completed)
            .apply()
    }

    fun isOnboardingCompleted(): Boolean {
        return onboardingPreferences.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    }

    private companion object {
        const val KEY_ONBOARDING_COMPLETED = "is_onboarding_completed"
    }
}
