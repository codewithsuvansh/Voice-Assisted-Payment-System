package com.example.voicepay.settings

data class AppSettings(
    /** Null until the user picks a language on first launch. */
    val language: AppLanguage?,
    val demo: DemoSettings,
)

/**
 * Demo Mode lets the whole flow be tested without a real UPI transaction.
 * When enabled, payments are always simulated and every result is labelled as such.
 */
data class DemoSettings(
    val enabled: Boolean = true,
    val voiceReply: DemoVoiceReply = DemoVoiceReply.CONFIRM,
    val paymentOutcome: DemoPaymentOutcome = DemoPaymentOutcome.SUCCESS,
)

/** Which /pay reply to simulate after recording, or use the real backend. */
enum class DemoVoiceReply { REAL_BACKEND, CONFIRM, NEED_INFO, CONTACT_NOT_FOUND, NOT_UNDERSTOOD }

/** Which result the simulated payment reports. */
enum class DemoPaymentOutcome { SUCCESS, FAILURE, NO_RESPONSE }
