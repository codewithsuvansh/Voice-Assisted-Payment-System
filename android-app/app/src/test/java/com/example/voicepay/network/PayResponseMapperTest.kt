package com.example.voicepay.network

import com.example.voicepay.data.Contact
import com.example.voicepay.payment.PaymentDetails
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class PayResponseMapperTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val contacts = listOf(Contact(id = 1, name = "Ramesh", vpa = "ramesh@okaxis"))

    @Test
    fun `parses the backend's current not_understood reply`() {
        // Exactly what backend/src/routes/pay.ts returns today.
        val response = json.decodeFromString(
            PayResponse.serializer(),
            """{"status":"not_understood","speech":"Sorry, I could not understand that.","tts_audio":""}""",
        )
        assertEquals(VoiceReply.NotUnderstood("Sorry, I could not understand that."), PayResponseMapper.map(response, contacts))
    }

    @Test
    fun `confirm in the current contract is resolved from local contacts`() {
        // backend/src/routes/pay.ts buildResponse(): payment is only {payee_name, amount}.
        val response = json.decodeFromString(
            PayResponse.serializer(),
            """
            {"status":"confirm","speech":"Pay 500 rupees to Ramesh?","tts_audio":"SUQz",
             "payment":{"payee_name":"Ramesh","amount":500}}
            """.trimIndent(),
        )
        assertEquals(
            VoiceReply.Confirm(PaymentDetails(payeeName = "Ramesh", vpa = "ramesh@okaxis", amountPaise = 50_000)),
            PayResponseMapper.map(response, contacts),
        )
    }

    @Test
    fun `contact lookup ignores case`() {
        val response = PayResponse(status = "confirm", payment = PaymentDto(payeeName = "ramesh", amount = 100.0))
        assertEquals(
            VoiceReply.Confirm(PaymentDetails(payeeName = "ramesh", vpa = "ramesh@okaxis", amountPaise = 10_000)),
            PayResponseMapper.map(response, contacts),
        )
    }

    @Test
    fun `a vpa in the payload is used as given`() {
        val response = PayResponse(status = "confirm", payment = PaymentDto(payeeName = "Sita", amount = 10.0, vpa = "sita@ybl"))
        assertEquals(
            VoiceReply.Confirm(PaymentDetails(payeeName = "Sita", vpa = "sita@ybl", amountPaise = 1_000)),
            PayResponseMapper.map(response, emptyList()),
        )
    }

    @Test
    fun `an unknown name is reported by the app, not with the backend's speech`() {
        val response = PayResponse(status = "confirm", speech = "Pay 100 rupees to Mohan?", payment = PaymentDto(payeeName = "Mohan", amount = 100.0))
        assertEquals(VoiceReply.UnknownContact("Mohan"), PayResponseMapper.map(response, contacts))
    }

    @Test
    fun `unsafe confirm payloads are rejected`() {
        fun map(payment: PaymentDto?) = PayResponseMapper.map(PayResponse(status = "confirm", payment = payment), contacts)
        assertEquals(VoiceReply.InvalidPayment, map(null))
        assertEquals(VoiceReply.InvalidPayment, map(PaymentDto(payeeName = "Ramesh", vpa = "ramesh@okaxis", amount = 0.0)))
        assertEquals(VoiceReply.InvalidPayment, map(PaymentDto(payeeName = "Ramesh", vpa = "ramesh@okaxis", amount = -5.0)))
        assertEquals(VoiceReply.InvalidPayment, map(PaymentDto(payeeName = "Ramesh", vpa = "ramesh@okaxis", amount = 200_000.0)))
        assertEquals(VoiceReply.InvalidPayment, map(PaymentDto(payeeName = "Ramesh", vpa = "not-a-vpa", amount = 10.0)))
        assertEquals(VoiceReply.InvalidPayment, map(PaymentDto(payeeName = " ", vpa = "ramesh@okaxis", amount = 10.0)))
    }

    @Test
    fun `other statuses`() {
        assertEquals(VoiceReply.NeedInfo("How much?"), PayResponseMapper.map(PayResponse("need_info", "How much?"), contacts))
        assertEquals(VoiceReply.ContactNotFound("Who?"), PayResponseMapper.map(PayResponse("contact_not_found", "Who?"), contacts))
        assertEquals(VoiceReply.NotUnderstood("x"), PayResponseMapper.map(PayResponse("something_new", "x"), contacts))
    }
}
