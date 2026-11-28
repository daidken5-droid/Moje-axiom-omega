package cz.axiom.vega.calc

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Sobota 28. 11. R13 – čeština odpovědí kalendáře (z přijímací sondy přes Ops). */
class QuickDaysWordingTest {
    private val day = LocalDate.of(2026, 11, 28)
    private fun a(q: String) = QuickDays.answer(q, day)!!

    @Test fun noDoubleDot() {
        listOf("kdy ma svatek petr", "kdy ma svatek jirka", "kdy ma svatek misa").forEach { assertFalse(a(it).contains("..") || a(it).contains("  "), a(it)) }
        assertTrue(a("kdy ma svatek petr").startsWith("Petr má svátek 22. 2. a 29. 6. _("), a("kdy ma svatek petr"))
    }

    @Test fun holidayWording() {
        assertEquals("Svátky (dny volna) v prosinci 2026: čtvrtek 24. 12. – Štědrý den; pátek 25. 12. – 1. svátek vánoční; sobota 26. 12. – 2. svátek vánoční.", a("statni svatky v prosinci"))
        assertEquals("V únoru 2027 není žádný státní ani jiný svátek (den volna).", a("statni svatky v unoru 2027"))
        assertEquals("Nejbližší svátek (den volna): čtvrtek 24. 12. 2026 – Štědrý den, za 26 dní.", a("kdy je dalsi statni svatek"))
    }
}
