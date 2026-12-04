package com.buglist.domain.usecase

import org.junit.Assert.*
import org.junit.Test

class ImportDebtListParserTest {
    @Test fun `invalid entry cannot duplicate previous debt or steal its payments`() {
        val parsed = parseDebtList("""
            • 01.12.26 | +€ 100,00
              ↳ 01.12.26 | € 20,00
            • 02.12.26 | +€ 0,00
              ↳ 02.12.26 | € 5,00
            • 03.12.26 | -€ 50,00
        """.trimIndent())
        assertEquals(2, parsed.size)
        assertEquals(100.0, parsed[0].amount, 0.001)
        assertEquals(listOf(20.0), parsed[0].payments.map { it.amount })
        assertEquals(50.0, parsed[1].amount, 0.001)
        assertTrue(parsed[1].payments.isEmpty())
    }

    @Test fun `invalid final entry does not repeat the preceding entry`() {
        val parsed = parseDebtList("• 01.12.26 | +€ 10,00\n• 02.12.26 | +€ 0,00")
        assertEquals(1, parsed.size)
    }
}
