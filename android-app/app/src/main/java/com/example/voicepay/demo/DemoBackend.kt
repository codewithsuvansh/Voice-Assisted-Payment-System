package com.example.voicepay.demo

import com.example.voicepay.data.Contact
import com.example.voicepay.network.PayResponse
import com.example.voicepay.network.PayStatus
import com.example.voicepay.network.PaymentDto
import com.example.voicepay.settings.DemoVoiceReply

/**
 * Demo Mode only: fake /pay replies in the backend's response format, so every screen
 * can be reached without a running backend or API keys.
 */
object DemoBackend {
    const val DEMO_AMOUNT_RUPEES = 500.0

    fun reply(choice: DemoVoiceReply, contacts: List<Contact>): PayResponse? = when (choice) {
        DemoVoiceReply.REAL_BACKEND -> null
        // Like the real backend, only the parsed name and amount are sent; the app then looks the
        // name up in its contacts, exactly as it does for a real reply.
        DemoVoiceReply.CONFIRM -> confirm(contacts.firstOrNull()?.name ?: "Ramesh")
        DemoVoiceReply.NEED_INFO -> PayResponse(
            status = PayStatus.NEED_INFO,
            speech = "How much do you want to send to Ramesh?",
        )
        // contact_not_found is app-emitted: simulate a parsed name that is not in the contacts.
        DemoVoiceReply.CONTACT_NOT_FOUND -> confirm(UNKNOWN_PAYEE)
        DemoVoiceReply.NOT_UNDERSTOOD -> PayResponse(
            status = PayStatus.NOT_UNDERSTOOD,
            speech = "Sorry, I could not understand that. Please try again.",
        )
    }

    private const val UNKNOWN_PAYEE = "Mohan Demo"

    private fun confirm(payee: String) = PayResponse(
        status = PayStatus.CONFIRM,
        speech = "Pay 500 rupees to $payee?",
        payment = PaymentDto(payeeName = payee, amount = DEMO_AMOUNT_RUPEES),
    )
}
