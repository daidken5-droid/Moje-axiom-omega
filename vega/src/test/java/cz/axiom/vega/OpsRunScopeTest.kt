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

    /** K4 (noc 29./30. 11.): „ulož výsledek do Excelu“ v JINÉ konverzaci exportovalo výpis z chatu A (export bral globální poslední výsledek). */
    @Test fun exportUsesOnlyThisChatsResult() {
        val h = OpsHarness(airgap = true)
        val a = h.o.newChat()
        val id = h.o.attach("vypis.csv", "text/csv", "Datum;Částka;Popis\n01.03.2026;1 000,00;Výplata\n02.03.2026;-250,00;Nákup".toByteArray()).getString("id")
        h.say(a, "spočítej příjmy a výdaje z výpisu", listOf(id))
        val other = h.say(h.o.newChat(), "ulož výsledek do excelu")
        assertTrue("jiný chat exportoval výsledek z chatu A: ${other.text}", other.card?.optString("type") != "file" && !other.text.contains(".csv"))
        val same = h.say(a, "ulož výsledek do excelu")
        assertTrue("ve stejném chatu export jde: ${same.text}", same.card?.optString("type") == "file" || same.text.contains(".csv"))
    }

    /** K5: „proč?“ i po akci, kterou rozpoznal router (hledání v souborech) – kdo rozhodl a proč; dřív bez původu (šlo do „nevím“ / modelu). */
    @Test fun whyAfterRouterDecision() {
        val h = OpsHarness(airgap = true)
        val a = h.o.newChat()
        h.say(a, "najdi v mých souborech smlouva")
        val why = h.say(a, "proč?")
        assertTrue("proč po hledání: ${why.text}", why.text.contains("router") && why.text.contains("záměr"))
    }

    /** Hlavní cesta „Každý den“: „ukaž ranní přehled“ v chatu spustí přehled zpráv (RSS bez modelu), ne „potřebuji model v cloudu“. */
    @Test fun newsFromChat() {
        val h = OpsHarness(airgap = true)
        val r = h.say(h.o.newChat(), "ukaž ranní přehled")
        assertTrue("přehled z chatu: ${r.text}", !r.text.contains("potřebuji model") && r.text.contains("přehled"))
    }

    /** K4 celou cestou: „kolik je 15 % z 2400“ → „a 20 %?“ → „a 25 %?“ (řetěz přes poslední rozhodnutí jádra uložené v konverzaci). */
    @Test fun followUpCalculationChainThroughOps() {
        val h = OpsHarness(airgap = true); val c = h.o.newChat()
        h.say(c, "kolik je 15 % z 2400")
        assertTrue(h.say(c, "a 20 %?").text.contains("480"))
        val r = h.say(c, "a 25 %?").text
        assertTrue("řetěz: $r", r.contains("600"))
    }
}
