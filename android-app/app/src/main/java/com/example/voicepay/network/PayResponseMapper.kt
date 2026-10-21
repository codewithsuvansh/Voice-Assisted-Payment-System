package com.example.voicepay.network

import com.example.voicepay.data.Contact
import com.example.voicepay.payment.Money
import com.example.voicepay.payment.PaymentDetails
import com.example.voicepay.payment.Vpa

/** What the app should do next after a /pay reply. */
sealed interface VoiceReply {
    data class Confirm(val payment: PaymentDetails) : VoiceReply
    data class NeedInfo(val prompt: String) : VoiceReply
    data class ContactNotFound(val prompt: String) : VoiceReply

    /**
     * The backend parsed a payee name that is not in the on-device contacts. The app emits
     * this itself, so the backend's `speech` / `tts_audio` (the confirm question) must not be used.
     */
    data class UnknownContact(val payeeName: String) : VoiceReply

    data class NotUnderstood(val prompt: String) : VoiceReply

    /** The backend said "confirm" but the payment data was missing or unsafe to use. */
    data object InvalidPayment : VoiceReply
}

object PayResponseMapper {
    /**
     * @param contacts the on-device contacts. The backend returns only the parsed
     *   `{payee_name, amount}`; the app resolves the name to a UPI ID here (see the root
     *   README). A `vpa` in the payload, if a future backend sends one, is used as given.
     */
    fun map(response: PayResponse, contacts: List<Contact>): VoiceReply = when (response.status) {
        PayStatus.CONFIRM -> mapConfirm(response, contacts)
        PayStatus.NEED_INFO -> VoiceReply.NeedInfo(response.speech)
        PayStatus.CONTACT_NOT_FOUND -> VoiceReply.ContactNotFound(response.speech)
        else -> VoiceReply.NotUnderstood(response.speech)
    }

    private fun mapConfirm(response: PayResponse, contacts: List<Contact>): VoiceReply {
        val payment = response.payment ?: return VoiceReply.InvalidPayment
        val name = payment.payeeName.trim()
        if (name.isEmpty()) return VoiceReply.InvalidPayment

        val vpa = payment.vpa.trim().ifEmpty {
            contacts.firstOrNull { it.name.equals(name, ignoreCase = true) }?.vpa
                ?: return VoiceReply.UnknownContact(name)
        }
        val paise = Money.rupeesToPaise(payment.amount) ?: return VoiceReply.InvalidPayment
        if (!Vpa.isValid(vpa) || !Money.isValidAmount(paise)) return VoiceReply.InvalidPayment

        // The upi:// link is built later from exactly these fields (UpiUri.build),
        // so what is paid is what the confirmation screen showed.
        return VoiceReply.Confirm(PaymentDetails(payeeName = name, vpa = vpa, amountPaise = paise))
    }
}
