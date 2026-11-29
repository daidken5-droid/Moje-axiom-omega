package cz.axiom.vega

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

/**
 * Neděle 29. 11. (dokumentace vs. skutečnost, „Bez sítě neodchází nic“): „Zahodit úpravu“ mazala Bez sítě větev na GitHubu
 * (chyba spolknutá v runCatching = tiché spojení). Teď hlídá jedno místo – Ops.gh(): Bez sítě se GitHub nekontaktuje odnikud;
 * úprava se zahodí jen v telefonu.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpsAirgapGitHubTest {
    private fun harness(airgap: Boolean): Pair<OpsHarness, AtomicInteger> {
        val calls = AtomicInteger()
        val mem = HashMap<String, String>()
        val h = OpsHarness(airgap = airgap, make = { cb ->
            val v = object : Vault(RuntimeEnvironment.getApplication()) { override fun save(name: String, secret: String) { mem[name] = secret }; override fun read(name: String) = mem[name]; override fun has(name: String) = name in mem }
            Ops(RuntimeEnvironment.getApplication(), v, cb) })
        h.o.vault.save("github", "test-token")
        h.o.ghTransport = cz.axiom.vega.selfupdate.GitHub.Transport { _, _, _, _ -> calls.incrementAndGet(); cz.axiom.vega.net.Http.Response(204, "", "application/json", ByteArray(0)) }
        return h to calls
    }

    private fun discard(h: OpsHarness) {
        val u = h.o.selfUpdates.create("tlačítko", "vega/auto-tlacitko", listOf("a.js"), "abc1234", "uživatel")
        val n = h.mark(); h.o.selfUpdateDiscard(u.id); h.await(n, "selfupdate")
        assertEquals("DISCARDED", h.o.selfUpdates.get(u.id)!!.status)
    }

    @Test fun discardOnlineDeletesBranch() { val (h, calls) = harness(airgap = false); discard(h); assertTrue("online se větev na GitHubu maže", calls.get() >= 1) }

    @Test fun discardAirgapStaysOnPhone() { val (h, calls) = harness(airgap = true); discard(h); assertEquals("Bez sítě žádné volání GitHubu", 0, calls.get()) }
}
