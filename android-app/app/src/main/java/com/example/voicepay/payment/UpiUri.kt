package com.example.voicepay.payment

import java.net.URLEncoder

object UpiUri {
    /**
     * Builds `upi://pay?pa=…&pn=…&am=…&cu=INR`.
     *
     * Values are percent-encoded with `%20` for spaces (some UPI apps show `+` literally)
     * and `@` left as-is in the UPI ID, matching the format in the project README.
     */
    fun build(payment: PaymentDetails): String {
        val params = listOf(
            "pa" to payment.vpa.trim(),
            "pn" to payment.payeeName.trim(),
            "am" to Money.toUpiAmount(payment.amountPaise),
            "cu" to "INR",
        )
        return "upi://pay?" + params.joinToString("&") { (key, value) -> "$key=${encode(value)}" }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20").replace("%40", "@")
}
