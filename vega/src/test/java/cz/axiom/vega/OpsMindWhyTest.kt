package cz.axiom.vega

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** K5 (29. 11.): prokazatelná spolehlivost – na „proč?“ VEGA řekne, KTERÁ dovednost jádra odpověděla, z jakého zdroje a proč. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpsMindWhyTest {
    @Test fun explainsLastCoreDecision() {
        val h = OpsHarness(airgap = true); val c = h.o.newChat()
        h.say(c, "kolik je 15 % z 2400")
        val why = h.say(c, "proč?").text
        assertTrue(why, why.contains("rychlé výpočty") && why.contains("výpočet") && why.contains("bez modelu"))
        h.say(c, "kdo má dnes svátek")
        val why2 = h.say(c, "odkud to víš?").text
        assertTrue(why2, why2.contains("kalendář"))
        h.say(c, "napiš mi e-mail šéfovi")                                 // jiná odpověď (ne z jádra) mezi tím
        val stale = h.say(c, "proč?").text
        assertTrue("„proč?“ nesmí vysvětlovat starší odpověď: $stale", !stale.contains("Odpověděla dovednost"))
        val fresh = h.say(h.o.newChat(), "proč?").text                     // bez předchozí odpovědi jádra nic nevymýšlí
        assertTrue(fresh, !fresh.contains("dovednost"))
    }
}
