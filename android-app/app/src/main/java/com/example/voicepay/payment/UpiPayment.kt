package com.example.voicepay.payment

import android.content.Intent
import androidx.core.net.toUri

/**
 * The real payment path. It only builds the intent that opens the user's own UPI app
 * (GPay, PhonePe, …). That app asks for the UPI PIN and moves the money; this app never
 * sees or stores the PIN. Demo Mode never reaches this code (see demo/DemoPaymentSimulator).
 */
object UpiPayment {
    fun intent(upiUri: String): Intent = Intent(Intent.ACTION_VIEW, upiUri.toUri())

    /** UPI apps return their result as a `response` extra; a few only set `Status`. */
    fun responseFrom(data: Intent?): String? {
        val extras = data?.extras ?: return null
        extras.getString("response")?.let { return it }
        return extras.getString("Status")?.let { "Status=$it" }
    }
}
