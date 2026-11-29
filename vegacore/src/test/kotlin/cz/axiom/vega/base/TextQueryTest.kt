package cz.axiom.vega.base

import kotlin.test.Test
import kotlin.test.assertEquals

/** 29. 11.: jedna normalizace „dotazu k porozumění“ místo ručních kopií v 9 modulech. */
class TextQueryTest {
    @Test fun normalizes() {
        assertEquals("kdo ma dnes svatek", Text.query("  Kdo má dnes   svátek?! "))
        assertEquals("co umis", Text.query("„Co​umíš?“"))
        assertEquals("ahoj, vego", Text.query("Ahoj, Vego,"))   // jen koncová interpunkce pryč, čárka uvnitř zůstává
    }
}
