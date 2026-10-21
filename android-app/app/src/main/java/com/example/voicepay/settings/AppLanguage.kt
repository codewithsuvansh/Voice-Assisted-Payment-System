package com.example.voicepay.settings

import java.util.Locale

/** Mirrors SUPPORTED_LANGUAGES in backend/src/constants.ts. The STT provider needs one; it does not auto-detect. */
enum class AppLanguage(val code: String, val nativeName: String, val englishName: String) {
    BENGALI("bn-IN", "বাংলা", "Bengali"),
    ENGLISH("en-IN", "English", "English"),
    GUJARATI("gu-IN", "ગુજરાતી", "Gujarati"),
    HINDI("hi-IN", "हिन्दी", "Hindi"),
    KANNADA("kn-IN", "ಕನ್ನಡ", "Kannada"),
    MALAYALAM("ml-IN", "മലയാളം", "Malayalam"),
    MARATHI("mr-IN", "मराठी", "Marathi"),
    PUNJABI("pa-IN", "ਪੰਜਾਬੀ", "Punjabi"),
    TAMIL("ta-IN", "தமிழ்", "Tamil"),
    TELUGU("te-IN", "తెలుగు", "Telugu");

    val locale: Locale get() = Locale.forLanguageTag(code)

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }
    }
}
