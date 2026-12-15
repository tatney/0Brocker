package com.homeapp.features.payments

/** Local review only. A valid draft says nothing about an actual tenancy or a right to collect rent. */
internal class RentDraft(forAnother: Boolean, tenant: String, landlord: String, amount: String) {
    // Null means the signed-in payer. An empty ID in the other-tenant flow must never imply self.
    val tenantId = if (forAnother) tenant.trim() else null
    val landlordId = landlord.trim()
    val amountMinor = walletAmountMinorUnits(amount)?.takeIf { it > 0 }
    val tenantError = tenantId?.let { idError(it) }
    val landlordError = idError(landlordId) ?: if (landlordId.isNotEmpty() && landlordId.equals(tenantId, ignoreCase = true))
        "Enter a different ID for the landlord." else null
    val amountError = if (amount.isNotEmpty() && amountMinor == null)
        "Enter a whole amount from 1 to 1,000,000,000 UGX using digits only." else null
    val canReview = tenantId != "" && landlordId.isNotEmpty() && tenantError == null &&
        landlordError == null && amountMinor != null

    private fun idError(value: String): String? {
        if (value.isEmpty()) return null
        return if (value.length > 64 || value.none { it.isLetterOrDigit() } ||
            value.any { !it.isLetterOrDigit() && it != '-' && it != '_' })
            "Use up to 64 letters, digits, hyphens or underscores." else null
    }
}
