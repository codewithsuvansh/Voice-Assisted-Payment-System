package com.example.voicepay.payment

import kotlin.math.roundToLong

/** What the user is asked to confirm. The UPI link is always built from exactly these fields. */
data class PaymentDetails(
    val payeeName: String,
    val vpa: String,
    val amountPaise: Long,
)

object Money {
    /** Per-transaction UPI P2P limit used as a sanity cap (₹1,00,000). */
    const val MAX_PAISE = 100_000L * 100

    fun rupeesToPaise(rupees: Double): Long? {
        if (rupees.isNaN() || rupees.isInfinite()) return null
        return (rupees * 100).roundToLong()
    }

    fun isValidAmount(paise: Long): Boolean = paise in 1..MAX_PAISE

    /** "500.00" — the decimal form UPI's `am` parameter expects. */
    fun toUpiAmount(paise: Long): String = "${paise / 100}.${twoDigits(paise % 100)}"

    /** "₹1,00,000" or "₹1,500.50", with Indian digit grouping. */
    fun format(paise: Long): String {
        val rupees = groupIndian(paise / 100)
        val fraction = paise % 100
        return if (fraction == 0L) "₹$rupees" else "₹$rupees.${twoDigits(fraction)}"
    }

    // Plain string building rather than String.format, so digits never follow the device locale.
    private fun twoDigits(value: Long): String = value.toString().padStart(2, '0')

    private fun groupIndian(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val restGrouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$restGrouped,$lastThree"
    }
}

object Vpa {
    private val pattern = Regex("^[A-Za-z0-9._-]{2,256}@[A-Za-z][A-Za-z0-9.-]{1,63}$")

    /** Seeded demo contacts use this handle. It is not a real UPI provider, so it can never receive money. */
    const val SAMPLE_HANDLE = "@example"

    fun isValid(vpa: String): Boolean = pattern.matches(vpa.trim())

    fun isSample(vpa: String): Boolean = vpa.trim().endsWith(SAMPLE_HANDLE, ignoreCase = true)
}
