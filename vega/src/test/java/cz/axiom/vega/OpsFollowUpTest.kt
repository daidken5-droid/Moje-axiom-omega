package cz.axiom.vega

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Sobota 28. 11. R12 – „a zítra?“ po „kdo má dnes svátek?“ odpoví v režimu Bez sítě (dřív „potřebuji model v cloudu“). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpsFollowUpTest {
    @Test fun followUpInSameChat() {
        val h = OpsHarness(airgap = true); val c = h.o.newChat()
        h.say(c, "kdy má svátek Petr?")
        val r = h.say(c, "a Pavel?").text
        assertTrue(r, r.contains("Pavel má svátek 29. 6."))
        val r2 = h.say(h.o.newChat(), "a Pavel?").text                     // bez předchozí otázky nic nevymýšlí
        assertTrue(r2, !r2.contains("má svátek"))
    }
}
