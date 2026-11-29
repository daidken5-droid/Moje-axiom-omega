package cz.axiom.vega

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Kognitivní jádro K4 (29. 11.): kontext obratu patří konverzaci. Nález K1 – „udělej z toho tlačítko“ v NOVÉM chatu nabídlo
 * tlačítko z hledání v jiném chatu (poslední výsledek byl globální). Teď „tenhle výsledek“ = poslední výsledek TÉTO konverzace.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpsRunScopeTest {
    @Test fun buttonAndFollowUpUseOnlyThisChatsResult() {
        val h = OpsHarness(airgap = true)
        val a = h.o.newChat()
        h.say(a, "najdi v mých souborech smlouva")
        val other = h.say(h.o.newChat(), "udělej z toho tlačítko")
        assertTrue("jiný chat nesmí vidět výsledek z chatu A: ${other.text}", other.text.contains("Zatím nemám hotový výsledek") && other.card?.optString("type") != "buttonDraft")
        val same = h.say(a, "udělej z toho tlačítko")
        assertTrue("ve stejném chatu tlačítko jde: ${same.text}", same.card?.optString("type") == "buttonDraft")
    }
}
