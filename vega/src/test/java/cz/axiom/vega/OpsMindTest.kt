package cz.axiom.vega

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** K2 + K5 (29. 11.): odpověď bez modelu jde přes jádro a deník ví, KDO odpověděl a z jakého zdroje (dřív u všeho „záměr:Talk“). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpsMindTest {
    @Test fun journalKnowsWhoAnswered() {
        val h = OpsHarness(airgap = true)
        h.say(h.o.newChat(), "kolik je 15 % z 2400").let { assertTrue(it.text, it.text.contains("360")) }
        assertEquals("jádro: rychlé výpočty (výpočet)", h.o.selftune.lastArea())
        h.say(h.o.newChat(), "kdo má dnes svátek")
        assertEquals("jádro: rychlé výpočty (kalendář)", h.o.selftune.lastArea())
        h.say(h.o.newChat(), "zavolej mámě")
        assertEquals("jádro: telefon (rada – akce mimo VEGA)", h.o.selftune.lastArea())
    }
}
