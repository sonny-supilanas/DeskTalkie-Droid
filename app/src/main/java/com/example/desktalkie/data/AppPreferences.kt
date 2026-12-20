package com.example.desktalkie.data

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEulaAccepted(): Boolean = prefs.getBoolean(KEY_EULA_ACCEPTED, false)

    fun setEulaAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_EULA_ACCEPTED, accepted).apply()
    }

    private companion object {
        const val PREFS_NAME = "app_settings"
        const val KEY_EULA_ACCEPTED = "eula_accepted"
    }
}