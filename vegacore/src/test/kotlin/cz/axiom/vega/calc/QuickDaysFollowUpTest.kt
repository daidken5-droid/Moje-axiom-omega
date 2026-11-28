package cz.axiom.vega.calc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Sobota 28. 11. R12 – navazující otázka jako v ChatGPT: „kdo má dnes svátek?“ → „a zítra?“. */
class QuickDaysFollowUpTest {
    @Test fun rewrites() {
        assertEquals("kdo ma zitra svatek", QuickDays.followUp("Kdo má dnes svátek?", "a zítra?"))
        assertEquals("kdo ma vcera svatek", QuickDays.followUp("kdo má zítra svátek", "A včera"))
        assertEquals("statni svatky v kvetnu", QuickDays.followUp("státní svátky v prosinci", "a v květnu?"))
        assertEquals("kdy ma svatek pavel", QuickDays.followUp("kdy má svátek Petr?", "a Pavel?"))
    }

    @Test fun onlyAfterMatchingQuestion() {
        assertNull(QuickDays.followUp("kolik je 2 + 2", "a zítra?"))
        assertNull(QuickDays.followUp("jaké bude počasí", "a v květnu?"))
        assertNull(QuickDays.followUp("kdy má svátek Petr", "a co ty?"))      // „co“ není jméno v kalendáři
        assertNull(QuickDays.followUp("kdo má dnes svátek", "zítra mám zkoušku a bojím se"))
    }
}
