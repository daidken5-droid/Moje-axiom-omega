package cz.axiom.vega.mind

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** K2 (29. 11.): jádro rozhoduje na jednom místě a každé rozhodnutí nese dovednost, zdroj a důvod. */
class MindTest {
    private val now = java.time.ZonedDateTime.of(2026, 11, 29, 13, 0, 0, 0, java.time.ZoneId.of("Europe/Prague"))
    private fun a(q: String) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, now)), q)

    @Test fun decisionsCarrySkillSourceAndReason() {
        a("kolik je 15 % z 2400").let { assertEquals(Mind.Source.VYPOCET, it.source); assertTrue(it.text.contains("360") && it.why.isNotBlank()) }
        a("kdo má dnes svátek").let { assertEquals(Mind.Source.KALENDAR, it.source); assertTrue(it.text.contains("Zina")) }
        a("je 17. 11. státní svátek").let { assertEquals(Mind.Source.KALENDAR, it.source) }
        a("hoď kostkou").let { assertEquals(Mind.Source.NAHODA, it.source) }
        a("zavolej mámě").let { assertEquals(Mind.Source.RADA, it.source); assertEquals("telefon", it.skill) }
    }

    @Test fun passWhenNoSkillKnows() {
        listOf("napiš mi e-mail šéfovi", "co je CV", "Operation Prato").forEach { assertEquals(Mind.Pass, Mind.decide(Mind.Turn(it, now)), it) }
    }

    @Test fun orderIsSingleAndDescribed() = assertEquals(listOf("vysvětlení", "výpis", "paměť", "navazující otázka", "telefon", "výtah", "rychlé výpočty", "malé řeči"), Mind.skills.map { it.name })

    /** K3: malé řeči jen bez modelu – s modelem „ahoj“ patří rozhovoru s modelem. */
    @Test fun smallTalkOnlyWithoutModel() {
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("ahoj", now, noModel = false)))
        assertIs<Mind.Answer>(Mind.decide(Mind.Turn("ahoj", now, noModel = true, airgap = true))).let { assertEquals(Mind.Source.MALE_RECI, it.source) }
    }

    /** K3 + K4: navazující otázka z kontextu obratu; bez předchozí zprávy nic nedomýšlí; [only] omezí dovednosti. */
    @Test fun followUpUsesTurnContext() {
        val d = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("a zítra?", now, prev = "kdo má dnes svátek?"), only = setOf("navazující otázka")))
        assertEquals("navazující otázka", d.skill); assertTrue(d.text.contains("René") || d.text.contains("svátek"), d.text)
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("a zítra?", now), only = setOf("navazující otázka")))
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("kolik je 2 + 2", now), only = setOf("navazující otázka")))
    }

    /** K3: výtah v jádru – s přílohou jen na pokyn, příloha se čte až při potřebě, „shrň to“ z kontextu obratu. */
    @Test fun digestSkill() {
        val art = "Vláda dnes schválila rozpočet na příští rok. Schodek rozpočtu má být 230 miliard korun. Ministr financí řekl, že rozpočet počítá s růstem ekonomiky. Opozice kritizuje výdaje na dopravu a vysoký schodek rozpočtu. Rozpočet ještě musí schválit sněmovna, hlasování je v prosinci."
        var read = 0
        val att = Mind.Attachment("clanek.txt") { read++; art }
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("děkuju", now, noModel = false, attachment = att)))
        assertEquals(0, read, "bez pokynu ke shrnutí se příloha nečte")
        assertIs<Mind.Answer>(Mind.decide(Mind.Turn("shrň", now, noModel = true, attachment = att))).let { assertEquals(Mind.Source.VYTAH, it.source); assertTrue(it.text.contains("clanek.txt")) }
        assertIs<Mind.Answer>(Mind.decide(Mind.Turn("shrň to", now, noModel = true, prev = art))).let { assertTrue(it.why.contains("předchozí"), it.why) }
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("shrň to", now, noModel = false, prev = art)))   // s modelem shrnuje model
    }

    /** K3: paměť jako schopnost obratu – bez ní dovednost mlčí, s ní odpoví a označí zdroj. */
    @Test fun memorySkill() {
        val recall: (String) -> String? = { q -> if (q.contains("bydlím")) "Podle paměti: „Bydlím v Brně“." else null }
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("kde bydlím?", now), only = setOf("paměť")))
        assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kde bydlím?", now, recall = recall))).let { assertEquals(Mind.Source.PAMET, it.source); assertTrue(it.text.contains("Brně")) }
        assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik je 2 + 2", now, recall = recall))).let { assertEquals(Mind.Source.VYPOCET, it.source) }
    }

    /** K3 + K4: útraty jen nad výpisem z této konverzace – bez tabulky dovednost „výpis“ mlčí (nic se nedomýšlí). */
    @Test fun statementNeedsThisChatsTable() =
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("kolik jsem utratil za jídlo?", now), only = setOf("výpis")))
}
