package com.example.voicepay.payment

/** The result of a payment attempt, as reported by the UPI app (or the demo simulator). */
sealed interface PaymentOutcome {
    /** Only produced when the UPI app explicitly reported `Status=SUCCESS`. */
    data class Success(val transactionId: String?, val referenceId: String?) : PaymentOutcome

    /** The UPI app explicitly reported a failure. */
    data object Failed : PaymentOutcome

    /**
     * No clear answer: the user backed out, the UPI app returned nothing, or the
     * payment is still pending. Money may or may not have moved, so the user must check.
     */
    data object Unconfirmed : PaymentOutcome
}
