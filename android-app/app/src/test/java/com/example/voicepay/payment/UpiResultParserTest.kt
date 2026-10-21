package com.example.voicepay.payment

import org.junit.Assert.assertEquals
import org.junit.Test

class UpiResultParserTest {
    @Test
    fun `explicit SUCCESS is success with ids`() {
        val outcome = UpiResultParser.parse("txnId=AXI123&responseCode=00&Status=SUCCESS&txnRef=987")
        assertEquals(PaymentOutcome.Success(transactionId = "AXI123", referenceId = "987"), outcome)
    }

    @Test
    fun `keys and status are case-insensitive`() {
        val outcome = UpiResultParser.parse("TXNID=1&status=success&ApprovalRefNo=55")
        assertEquals(PaymentOutcome.Success(transactionId = "1", referenceId = "55"), outcome)
    }

    @Test
    fun `explicit failure is failed`() {
        assertEquals(PaymentOutcome.Failed, UpiResultParser.parse("Status=FAILURE&responseCode=ZD"))
        assertEquals(PaymentOutcome.Failed, UpiResultParser.parse("Status=FAILED"))
    }

    @Test
    fun `missing or unclear response is never success`() {
        assertEquals(PaymentOutcome.Unconfirmed, UpiResultParser.parse(null))
        assertEquals(PaymentOutcome.Unconfirmed, UpiResultParser.parse(""))
        assertEquals(PaymentOutcome.Unconfirmed, UpiResultParser.parse("Status=SUBMITTED"))
        assertEquals(PaymentOutcome.Unconfirmed, UpiResultParser.parse("txnId=1&responseCode=00"))
        assertEquals(PaymentOutcome.Unconfirmed, UpiResultParser.parse("SUCCESS"))
        assertEquals(PaymentOutcome.Unconfirmed, UpiResultParser.parse("note=Status=SUCCESS"))
    }
}
