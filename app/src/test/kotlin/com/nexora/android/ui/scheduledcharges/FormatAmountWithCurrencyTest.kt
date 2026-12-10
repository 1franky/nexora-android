package com.nexora.android.ui.scheduledcharges

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatAmountWithCurrencyTest {

    @Test
    fun `monto con la moneda de la cuenta y centavos solo si los hay`() {
        assertEquals("\$119 MXN", formatAmountWithCurrency(119.0, "MXN"))
        assertEquals("\$119.50 MXN", formatAmountWithCurrency(119.5, "MXN"))
        assertEquals("\$1,250.99 USD", formatAmountWithCurrency(1_250.99, "USD"))
    }
}
