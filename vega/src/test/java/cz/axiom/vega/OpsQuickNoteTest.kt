package cz.axiom.vega

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Sobota 28. 11. R10 – přijímací test přes Ops: poznámka pod rychlou odpovědí musí sedět (jmeniny se nepočítají, kostka není „přesně“). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpsQuickNoteTest {
    private val calc = "spočítáno přesně v telefonu"

    @Test fun notesMatchTheAnswer() {
        val h = OpsHarness(airgap = true)
        val nd = h.say(h.o.newChat(), "kdy má svátek Petr?").text
        assertTrue(nd, nd.contains("Wikipedie") && !nd.contains(calc))
        assertEquals(nd, 1, Regex("_\\(").findAll(nd).count())          // jediná poznámka, ne dvě pod sebou
        val dice = h.say(h.o.newChat(), "hoď kostkou").text
        assertTrue(dice, dice.contains("náhodně") && !dice.contains(calc))
        val pct = h.say(h.o.newChat(), "kolik je 15 % z 2400").text
        assertTrue(pct, pct.contains("360") && pct.contains(calc))
    }
}
