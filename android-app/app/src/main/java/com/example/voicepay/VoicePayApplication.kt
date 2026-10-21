package com.example.voicepay

import android.app.Application
import android.content.Context
import com.example.voicepay.data.ContactRepository
import com.example.voicepay.data.VoicePayDatabase
import com.example.voicepay.network.PayApi
import com.example.voicepay.network.PayBackend
import com.example.voicepay.settings.SettingsStore

class VoicePayApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** App-wide singletons, created once. */
class AppContainer(context: Context) {
    val settings = SettingsStore(context)
    val contacts = ContactRepository(VoicePayDatabase.create(context).contactDao())
    val payBackend: PayBackend = PayApi(BuildConfig.BACKEND_URL)
}
