package cz.axiom.vega.calc

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Sobota 28. 11. R14 – jmeniny na konkrétní datum: „kdo má svátek 24. 12.“, „kdo má svátek 3. března“. */
class NameDayDateTest {
    private val day = LocalDate.of(2026, 11, 28)
    private fun has(q: String, part: String) { val r = Quick.answer(q); assertTrue(r != null && r.contains(part), "„$q“ → $r") }

    @Test fun byDate() {
        has("kdo má svátek 24. 12.", "Adam a Eva")
        has("Kdo má svátek 3. března?", "Kamil a Vladivoj")
        has("kdo slaví jmeniny 29. 2.", "Horymír")
        has("kdo má 1. května svátek", "Svátek práce")
        assertTrue(QuickDays.answer("kdo ma svatek 24. 12.", day)!!.startsWith("24. 12. má svátek Adam a Eva"))
    }

    @Test fun invalidDate() {
        assertNull(Quick.answer("kdo má svátek 31. 2."))
        assertNull(Quick.answer("kdo má svátek 13. 13."))
    }
}
