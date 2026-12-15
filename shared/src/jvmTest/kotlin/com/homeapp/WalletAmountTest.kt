package com.homeapp

import com.homeapp.features.payments.walletAmountMinorUnits
import kotlin.test.*

class WalletAmountTest {
    @Test fun wholeUgxConvertsExactly() {
        assertEquals(2_000_000L, walletAmountMinorUnits("20000"))
        assertEquals(100_000_000_000L, walletAmountMinorUnits("1000000000"))
        assertEquals(0L, walletAmountMinorUnits(""))
        assertEquals(500L, walletAmountMinorUnits(" 5 "))
    }
    @Test fun malformedAmountsAreRejectedRatherThanChanged() {
        listOf("100.50", "-100", "+100", "10,000", "UGX 100", "1e3", "1000000001", "999999999999999999999999").forEach {
            assertNull(walletAmountMinorUnits(it), it)
        }
    }
}
