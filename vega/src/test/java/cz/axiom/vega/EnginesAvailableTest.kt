package cz.axiom.vega

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Refaktoring 29. 11.: podmínka „je čím odpovědět“ byla v Ops 4× ručně (pick() == null && pendingPaid().isEmpty()) – teď Engines.available(). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EnginesAvailableTest {
    private val ctx get() = RuntimeEnvironment.getApplication()

    @Test fun availableMatchesPickOrPendingPaid() {
        val mem = HashMap<String, String>()
        val v = object : Vault(ctx) { override fun save(name: String, secret: String) { mem[name] = secret }; override fun read(name: String) = mem[name]; override fun has(name: String) = name in mem }
        val s = Settings(ctx); val e = Engines(s, v)
        assertFalse("bez klíčů není čím odpovědět", e.available())
        v.save("deepseek", "sk-abc1234567890123456")                  // placený bez povolení: čeká na schválení ceny
        assertTrue(e.pick() == null && e.pendingPaid().isNotEmpty() && e.available())
        v.save("gemini", "AIzaSyD-abcdefghijklmnopqrstuvwxyz12345")   // zdarma
        assertTrue(e.pick() != null && e.available())
    }
}
