package cz.axiom.vega.calc

import cz.axiom.vega.base.Text
import cz.axiom.vega.core.TextDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Sobota 28. 11. odpoledne R8 – typografie z autokorekce a kopírování: pomlčka jako minus, neviditelné znaky, uvozovky kolem dotazu. */
class TypographyInputTest {
    @Test fun dashIsMinus() {
        assertTrue(Quick.answer("10 – 3")!!.contains("= 7"))
        assertTrue(Quick.answer("10 − 3")!!.contains("= 7"))
        assertTrue(Quick.answer("100 — 40")!!.contains("= 60"))
    }

    @Test fun invisibleCharsAndQuotes() {
        assertTrue(Quick.answer("kolik je 15­ % z 2​400")!!.contains("360"))
        assertTrue(Quick.answer("„kolik je 2+2“")!!.contains("4"))
        assertTrue(Quick.answer("\"kolik je 2+2\"")!!.contains("4"))
        assertNotNull(SmallTalk.answer("co​umíš", true))
        assertTrue(TextDigest.followUp("shrň­to".replace("­", "​ ")))
    }

    @Test fun cleanKeepsInnerQuotes() {
        assertEquals("Je „Petr“ doma?", Text.clean("Je „Petr“ doma?"))
        assertEquals("ahoj", Text.clean("﻿„ahoj“"))
    }
}
