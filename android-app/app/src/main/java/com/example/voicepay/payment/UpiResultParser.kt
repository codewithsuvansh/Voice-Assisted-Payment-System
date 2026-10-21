package com.example.voicepay.payment

/**
 * Parses the response string a UPI app hands back after a `upi://pay` intent, e.g.
 * `txnId=AXI123&responseCode=00&Status=SUCCESS&txnRef=987654`.
 *
 * Apps differ in key casing and are not fully reliable, so anything other than an
 * explicit SUCCESS or FAILURE is treated as unconfirmed. Never as success.
 */
object UpiResultParser {
    fun parse(response: String?): PaymentOutcome {
        if (response.isNullOrBlank()) return PaymentOutcome.Unconfirmed

        val fields = response.split('&')
            .mapNotNull { part ->
                val index = part.indexOf('=')
                if (index <= 0) null else part.substring(0, index).trim().lowercase() to part.substring(index + 1).trim()
            }
            .toMap()

        return when (fields["status"]?.uppercase()) {
            "SUCCESS" -> PaymentOutcome.Success(
                transactionId = fields["txnid"]?.takeIf { it.isNotBlank() },
                referenceId = (fields["approvalrefno"] ?: fields["txnref"])?.takeIf { it.isNotBlank() },
            )
            "FAILURE", "FAILED" -> PaymentOutcome.Failed
            else -> PaymentOutcome.Unconfirmed // includes SUBMITTED / PENDING
        }
    }
}
