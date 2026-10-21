package com.example.voicepay.settings

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Small on-device settings: chosen language and Demo Mode options. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("voicepay_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.edit { putString(KEY_LANGUAGE, language.code) }
        _settings.value = load()
    }

    fun setDemo(demo: DemoSettings) {
        prefs.edit {
            putBoolean(KEY_DEMO_ENABLED, demo.enabled)
            putString(KEY_DEMO_REPLY, demo.voiceReply.name)
            putString(KEY_DEMO_OUTCOME, demo.paymentOutcome.name)
        }
        _settings.value = load()
    }

    private fun load(): AppSettings {
        val defaults = DemoSettings()
        return AppSettings(
            language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null)),
            demo = DemoSettings(
                enabled = prefs.getBoolean(KEY_DEMO_ENABLED, defaults.enabled),
                voiceReply = enumOrDefault(prefs.getString(KEY_DEMO_REPLY, null), defaults.voiceReply),
                paymentOutcome = enumOrDefault(prefs.getString(KEY_DEMO_OUTCOME, null), defaults.paymentOutcome),
            ),
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        const val KEY_LANGUAGE = "language_code"
        const val KEY_DEMO_ENABLED = "demo_enabled"
        const val KEY_DEMO_REPLY = "demo_voice_reply"
        const val KEY_DEMO_OUTCOME = "demo_payment_outcome"
    }
}
