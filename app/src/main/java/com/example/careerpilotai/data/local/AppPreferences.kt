package com.example.careerpilotai.data.local

import android.content.Context

/**
 * Local UI preferences for onboarding and Phase 1 preview navigation.
 * Never stores passwords, tokens, or secrets.
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isOnboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()

    var isPreviewSignedIn: Boolean
        get() = prefs.getBoolean(KEY_PREVIEW_SIGNED_IN, false)
        set(value) = prefs.edit().putBoolean(KEY_PREVIEW_SIGNED_IN, value).apply()

    var previewDisplayName: String
        get() = prefs.getString(KEY_PREVIEW_NAME, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_PREVIEW_NAME, value.trim()).apply()

    var previewEmail: String
        get() = prefs.getString(KEY_PREVIEW_EMAIL, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_PREVIEW_EMAIL, value.trim()).apply()

    fun signInPreview(name: String, email: String) {
        prefs.edit()
            .putBoolean(KEY_PREVIEW_SIGNED_IN, true)
            .putString(KEY_PREVIEW_NAME, name.trim())
            .putString(KEY_PREVIEW_EMAIL, email.trim())
            .apply()
    }

    fun signOutPreview() {
        prefs.edit()
            .putBoolean(KEY_PREVIEW_SIGNED_IN, false)
            .remove(KEY_PREVIEW_NAME)
            .remove(KEY_PREVIEW_EMAIL)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "careerpilot_ui_prefs"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_PREVIEW_SIGNED_IN = "preview_signed_in"
        const val KEY_PREVIEW_NAME = "preview_display_name"
        const val KEY_PREVIEW_EMAIL = "preview_email"
    }
}

