package com.homeapp.features.payments

/** Whole UGX only. Never turn punctuation, negative signs or pasted text into another amount. */
internal fun walletAmountMinorUnits(text: String): Long? {
    val value = text.trim()
    if (value.isEmpty()) return 0L
    if (value.any { it !in '0'..'9' }) return null
    return value.toLongOrNull()?.takeIf { it in 0..1_000_000_000L }?.times(100L)
}
