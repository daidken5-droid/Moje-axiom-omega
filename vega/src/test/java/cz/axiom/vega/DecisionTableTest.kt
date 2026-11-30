package cz.axiom.vega

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Kognitivní jádro K1 (29. 11., docs/vega/SOUDRZNOST.md): ROZHODOVACÍ TABULKA – kdo na zprávu odpoví, přes celou cestu Ops
 * v režimu Bez sítě. Zachycuje dnešní chování 17 rozptýlených rozhodovacích míst, aby šlo jádro (K2–K3) stavět bez rozbití.
 * Změna řádku = vědomé rozhodnutí s důvodem v commitu, ne vedlejší účinek. Kategorie se dnes poznají jen z výstupu
 * (deník píše u většiny „záměr:Talk“) – jádro je bude nést přímo (K5).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DecisionTableTest {
    enum class Who { VYPOCET, KALENDAR, NAHODA, VYTAH, PAMET, PAMET_ZAPIS, ZAPOMENOUT, RADA_TELEFON, KURZ, MALE_RECI, POTREBUJE_MODEL, WEB, NASTROJ, NFC, JINE }

    private fun who(r: OpsHarness.Reply): Who {
        val t = r.text; val card = r.card?.optString("type").orEmpty()
        return when {
            card == "memClear" -> Who.ZAPOMENOUT
            card == "nfcWait" -> Who.NFC
            card == "run" -> Who.NASTROJ
            t.contains("rešerši na webu nedělám") -> Who.WEB
            t.contains("potřebuji model v cloudu") -> Who.POTREBUJE_MODEL
            t.contains("seznam jmenin") || t.contains("státní svátek") || t.contains("den volna") -> Who.KALENDAR
            t.contains("náhodně v telefonu") -> Who.NAHODA
            t.contains("spočítáno přesně v telefonu") -> Who.VYPOCET
            t.contains("Výtah bez modelu") -> Who.VYTAH
            t.startsWith("Zapamatováno") -> Who.PAMET_ZAPIS
            t.startsWith("Podle paměti") -> Who.PAMET
            t.contains("Kurz offline neznám") -> Who.KURZ
            Regex("neumím – (VEGA nemá|otevři)").containsMatchIn(t) -> Who.RADA_TELEFON
            card == "netOff" -> Who.MALE_RECI
            else -> Who.JINE
        }
    }

    private val art = "Vláda dnes schválila rozpočet na příští rok. Schodek rozpočtu má být 230 miliard korun. Ministr financí řekl, že rozpočet " +
        "počítá s růstem ekonomiky o dvě procenta. Opozice kritizuje výdaje na dopravu a vysoký schodek rozpočtu. Rozpočet ještě musí schválit sněmovna, hlasování je naplánováno na prosinec."

    /** Pořadí záleží jen u paměti (zápis před dotazem). Každý řádek v novém chatu. */
    private val table = listOf(
        "kolik je 15 % z 2400" to Who.VYPOCET, "kolik dní do Vánoc" to Who.VYPOCET, "5²" to Who.VYPOCET, "10 – 3" to Who.VYPOCET,
        "kdo má dnes svátek" to Who.KALENDAR, "kdy má svátek Petr" to Who.KALENDAR, "je 17. 11. státní svátek" to Who.KALENDAR,
        "hoď kostkou" to Who.NAHODA,
        "Shrň mi tohle: $art" to Who.VYTAH, art to Who.VYTAH,
        "pamatuj si, že bydlím v Brně" to Who.PAMET_ZAPIS, "kde bydlím?" to Who.PAMET, "zapomeň všechno" to Who.ZAPOMENOUT,
        "zavolej mámě" to Who.RADA_TELEFON, "nastav budík na 7" to Who.RADA_TELEFON,
        "100 eur na koruny" to Who.KURZ,
        "ahoj" to Who.MALE_RECI, "díky" to Who.MALE_RECI, "co umíš" to Who.MALE_RECI, "/new" to Who.MALE_RECI, "proč mi neodpovídáš" to Who.MALE_RECI,
        "napiš mi e-mail šéfovi" to Who.POTREBUJE_MODEL, "co je CV" to Who.POTREBUJE_MODEL, "jaké bude počasí" to Who.POTREBUJE_MODEL,
        "Operation Prato" to Who.WEB,
        "najdi v mých souborech smlouva" to Who.NASTROJ,
        "zapiš na štítek Ahoj" to Who.NFC, "přečti NFC štítek" to Who.NFC,
        // 30. 11.: dnešní rozhodnutí jádra (sonda laických dotazů a routeru)
        "dvanáct krát dvanáct" to Who.VYPOCET, "kolik zaplatím za elektřinu 3000 kWh po 6 Kč" to Who.VYPOCET, "pusť nějakou hudbu" to Who.RADA_TELEFON,
        "20 dolarů je kolik korun" to Who.KURZ, "kolik je 25 eur plus 10 eur v korunách" to Who.KURZ, "najdi mi v dokumentech nájemní smlouvu" to Who.NASTROJ,
    )

    @Test fun whoAnswersOffline() {
        val h = OpsHarness(airgap = true)
        val wrong = table.mapNotNull { (q, exp) -> who(h.say(h.o.newChat(), q)).takeIf { it != exp }?.let { "„${q.take(40)}“: čekáno $exp, je $it" } }
        assertEquals("rozhodovací tabulka se změnila:\n" + wrong.joinToString("\n"), 0, wrong.size)
    }

    @Test fun tableCoversEveryCategoryButOther() =
        assertEquals((Who.values().toSet() - Who.JINE), table.map { it.second }.toSet())
}
