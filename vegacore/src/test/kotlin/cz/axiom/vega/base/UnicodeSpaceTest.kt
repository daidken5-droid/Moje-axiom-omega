package cz.axiom.vega.base

import cz.axiom.vega.calc.Quick
import cz.axiom.vega.calc.SmallTalk
import cz.axiom.vega.core.TextDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Sobota 28. 11. odpoledne R7 (red team: vývojář) – pevná mezera z klávesnice / webu nesmí vypnout odpovědi bez modelu. */
class UnicodeSpaceTest {
    private val nb = " "

    @Test fun foldMapsSpacesOneToOne() {
        val s = "Příliš${nb}žluťoučký kůň"
        assertEquals("Prilis zlutoucky kun", Text.fold(s))
        assertEquals(s.length, Text.fold(s).length)
    }

    @Test fun answersWithNbsp() {
        listOf("kolik je 15 %${nb}z 2400", "kdo má${nb}dnes svátek", "kolik dní do${nb}Vánoc", "převeď 5${nb}mil na km", "1${nb}500 + 300", "hoď${nb}kostkou")
            .forEach { assertNotNull(Quick.answer(it), it.replace(nb, "⍽")) }
        assertTrue(Quick.answer("1${nb}500 + 300")!!.contains("1 800"))
        assertNotNull(SmallTalk.answer("co${nb}umíš", true))
        assertTrue(TextDigest.followUp("shrň${nb}to"))
    }
}
