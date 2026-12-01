package com.agcst.nexus

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.agcst.nexus.core.HazardNotifications
import com.agcst.nexus.core.HazardScheduler
import com.agcst.nexus.core.Prefs
import com.agcst.nexus.core.ServiceLocator

class NexusApplication : Application() {

    lateinit var prefs: Prefs
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        ServiceLocator.init(this, prefs)
        applyTheme(prefs.themeMode)
        HazardNotifications.ensureChannel(this)
        if (prefs.notificationsEnabled && prefs.lastLatitude != null) {
            HazardScheduler.schedule(this)
        }
        if (BuildConfig.DEBUG) {
            // Keep debug logging on Firestore useful while developing.
            com.google.firebase.firestore.FirebaseFirestore.setLoggingEnabled(true)
        }
    }

    private fun applyTheme(mode: Int) {
        val nightMode = when (mode) {
            Prefs.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            Prefs.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }
}
