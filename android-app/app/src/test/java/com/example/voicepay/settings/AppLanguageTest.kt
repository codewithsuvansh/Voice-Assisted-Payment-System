package com.example.voicepay.settings

import com.example.voicepay.demo.DemoPaymentSimulator
import com.example.voicepay.payment.PaymentOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {
    @Test
    fun `language codes match the backend's SUPPORTED_LANGUAGES`() {
        val backend = listOf("bn-IN", "en-IN", "gu-IN", "hi-IN", "kn-IN", "ml-IN", "mr-IN", "pa-IN", "ta-IN", "te-IN")
        assertEquals(backend, AppLanguage.entries.map { it.code })
    }

    @Test
    fun `demo defaults are safe`() {
        assertTrue(DemoSettings().enabled)
    }

    @Test
    fun `demo simulator maps each setting`() {
        assertTrue(DemoPaymentSimulator.outcome(DemoPaymentOutcome.SUCCESS) is PaymentOutcome.Success)
        assertEquals(PaymentOutcome.Failed, DemoPaymentSimulator.outcome(DemoPaymentOutcome.FAILURE))
        assertEquals(PaymentOutcome.Unconfirmed, DemoPaymentSimulator.outcome(DemoPaymentOutcome.NO_RESPONSE))
    }
}
