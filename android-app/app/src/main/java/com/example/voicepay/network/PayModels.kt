package com.example.voicepay.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Mirrors the /pay contract in backend/src/types.ts and the root README.

@Serializable
data class PayRequest(
    /** Base64 WAV: PCM 16-bit little-endian, 16 kHz, mono, at most 30 s. */
    val audio: String,
    @SerialName("language_code") val languageCode: String,
)

@Serializable
data class PayResponse(
    /**
     * "confirm" | "need_info" | "not_understood" ("contact_not_found" is emitted by the app,
     * not the backend). Kept as a string so unknown values don't crash parsing.
     */
    val status: String,
    val speech: String = "",
    /** Base64 MP3 of `speech`, or "" if the backend's TTS failed. */
    @SerialName("tts_audio") val ttsAudio: String = "",
    val payment: PaymentDto? = null,
)

/**
 * The backend's ParsedPayment: only what it heard. The app looks up the UPI ID in its own
 * contacts. `vpa` is optional so a payload that does include one still works.
 */
@Serializable
data class PaymentDto(
    @SerialName("payee_name") val payeeName: String,
    /** Whole rupees. */
    val amount: Double,
    val vpa: String = "",
)

/** Error body the backend sends with 4xx/5xx responses: `{ "error": "..." }`. */
@Serializable
data class ErrorBody(val error: String = "")

object PayStatus {
    const val CONFIRM = "confirm"
    const val NEED_INFO = "need_info"
    const val CONTACT_NOT_FOUND = "contact_not_found"
    const val NOT_UNDERSTOOD = "not_understood"
}
