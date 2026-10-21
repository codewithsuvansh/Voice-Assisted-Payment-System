package com.example.voicepay.demo

import com.example.voicepay.payment.PaymentOutcome
import com.example.voicepay.settings.DemoPaymentOutcome

/**
 * Demo Mode only: produces a payment outcome without contacting any UPI app.
 * Results from here are always shown with a "simulated, no money was sent" label.
 * The real path is payment/UpiPayment, which this object never calls.
 */
object DemoPaymentSimulator {
    fun outcome(setting: DemoPaymentOutcome): PaymentOutcome = when (setting) {
        DemoPaymentOutcome.SUCCESS -> PaymentOutcome.Success(transactionId = "DEMO-0000", referenceId = null)
        DemoPaymentOutcome.FAILURE -> PaymentOutcome.Failed
        DemoPaymentOutcome.NO_RESPONSE -> PaymentOutcome.Unconfirmed
    }
}
