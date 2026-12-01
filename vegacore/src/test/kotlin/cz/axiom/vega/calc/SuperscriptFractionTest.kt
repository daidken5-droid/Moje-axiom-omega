package cz.axiom.vega.calc

import kotlin.test.Test
import kotlin.test.assertTrue

/** Sobota 28. 11. odpoledne R9 – horní indexy a zlomkové znaky z klávesnice / receptů. */
class SuperscriptFractionTest {
    private fun has(q: String, part: String) { val r = Quick.answer(q); assertTrue(r != null && r.contains(part), "„$q“ → $r (chybí „$part“)") }

    @Test fun superscripts() {
        has("5²", "25")
        has("kolik je 10³", "1 000")
        has("2¹⁰", "1 024")
        has("3² + 4²", "25")
    }

    @Test fun fractionChars() {
        has("kolik je ½ z 300", "150")
        has("1½ l na ml", "1 500")
        has("¾ z 200", "150")
        has("¼ + ½", "0,75")
    }
}
