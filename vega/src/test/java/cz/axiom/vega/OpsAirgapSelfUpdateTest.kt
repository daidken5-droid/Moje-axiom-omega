package cz.axiom.vega

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Neděle 29. 11. (dokumentace vs. skutečnost): VEGA o sobě říká „V režimu Bez sítě neodchází nic“. Ruční kontrola stavu samoúpravy
 * (tlačítko v kartě → selfUpdatePoll) Bez sítě nehlídala a sahala na GitHub (případně stahovala APK). Teď stejná hláška jako u spuštění úpravy.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpsAirgapSelfUpdateTest {
    @Test fun pollRespectsAirgap() {
        val h = OpsHarness(airgap = true)
        val n = h.mark()
        h.o.selfUpdatePoll("cokoli")
        val err = h.await(n, "error").last { it.first == "error" }.second.optString("text")
        assertTrue(err, err.contains("Bez sítě") && err.contains("GitHub"))
    }
}
