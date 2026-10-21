package com.example.voicepay.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentTest {
    @Test
    fun `upi uri keeps the at sign and percent-encodes spaces`() {
        val uri = UpiUri.build(PaymentDetails(payeeName = "Ramesh Kumar", vpa = "ramesh@okaxis", amountPaise = 50_000))
        assertEquals("upi://pay?pa=ramesh@okaxis&pn=Ramesh%20Kumar&am=500.00&cu=INR", uri)
    }

    @Test
    fun `upi uri encodes characters that would break the query`() {
        val uri = UpiUri.build(PaymentDetails(payeeName = "A&B=C", vpa = "ab@ybl", amountPaise = 150))
        assertEquals("upi://pay?pa=ab@ybl&pn=A%26B%3DC&am=1.50&cu=INR", uri)
    }

    @Test
    fun `money formats with Indian grouping`() {
        assertEquals("₹0", Money.format(0))
        assertEquals("₹500", Money.format(50_000))
        assertEquals("₹1,500.50", Money.format(150_050))
        assertEquals("₹1,00,000", Money.format(10_000_000))
        assertEquals("₹12,34,567", Money.format(123_456_700))
    }

    @Test
    fun `amount limits`() {
        assertFalse(Money.isValidAmount(0))
        assertTrue(Money.isValidAmount(1))
        assertTrue(Money.isValidAmount(Money.MAX_PAISE))
        assertFalse(Money.isValidAmount(Money.MAX_PAISE + 1))
        assertEquals(50_050L, Money.rupeesToPaise(500.5))
        assertNull(Money.rupeesToPaise(Double.NaN))
    }

    @Test
    fun `vpa validation`() {
        assertTrue(Vpa.isValid("ramesh@okaxis"))
        assertTrue(Vpa.isValid("ramesh.k-1@ybl"))
        assertTrue(Vpa.isValid("ramesh@example"))
        assertFalse(Vpa.isValid("ramesh"))
        assertFalse(Vpa.isValid("@okaxis"))
        assertFalse(Vpa.isValid("ramesh@"))
        assertFalse(Vpa.isValid("ram esh@okaxis"))
        assertTrue(Vpa.isSample("ramesh@example"))
        assertFalse(Vpa.isSample("ramesh@okaxis"))
    }
}
