package com.example.voicepay.ui

import androidx.annotation.StringRes
import com.example.voicepay.data.Contact
import com.example.voicepay.payment.PaymentDetails
import com.example.voicepay.payment.PaymentOutcome

/** Every screen the app can show. PayViewModel owns the current one; transitions happen only there. */
sealed interface Screen {
    data class LanguageSelect(val firstRun: Boolean) : Screen
    data object Idle : Screen
    data object Listening : Screen
    data class Processing(val kind: ProcessingKind) : Screen
    data class NeedInfo(val prompt: UiText) : Screen

    /** @param demo fixed when this screen is entered, so toggling Demo Mode later cannot change how this payment runs. */
    data class Confirm(val payment: PaymentDetails, val demo: Boolean) : Screen

    /** Real payments only: the user's UPI app is open. */
    data class AwaitingUpi(val payment: PaymentDetails) : Screen

    data class Result(val payment: PaymentDetails, val outcome: PaymentOutcome, val simulated: Boolean) : Screen
    data class Failure(val message: UiText, val offerContacts: Boolean = false) : Screen
    data object Contacts : Screen
    data object AddContact : Screen
    data class AmountEntry(val contact: Contact) : Screen
    data object Settings : Screen
}

enum class ProcessingKind { VOICE, DEMO_PAYMENT }

/** Text that is either a string resource or text from the backend. */
sealed interface UiText {
    data class Res(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Raw(val text: String) : UiText
}

/** One-off events the Activity must handle. */
sealed interface Effect {
    data class LaunchUpi(val upiUri: String) : Effect
}
