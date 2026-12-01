package cz.axiom.vega.mind

import cz.axiom.vega.calc.Quick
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

    @Test fun orderIsSingleAndDescribed() = assertEquals(listOf("vysvětlení", "výpis v měně", "výsledek v měně", "výpis s výpočtem", "výpis", "export", "paměť", "věk z paměti", "navazující otázka", "navazující výpočet", "důkazy", "samoúprava", "rozšíření", "telefon", "výtah", "výpočet v měně", "kurz", "součin", "bod zvratu", "tarif", "dokument", "export výsledku", "přehled zpráv", "rychlé výpočty", "malé řeči", "záměr"), Mind.skills.map { it.name })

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

    /** K3: kurz ČNB je dovednost jádra (dřív samostatný reflex currencyOnline v Ops); tabulka se stahuje líně, jen u převodu měn. */
    @Test fun rateSkillUsesLazyTable() {
        val tab = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\n")
        var fetched = 0
        val rates = { fetched++; tab }
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("100 eur na koruny", now, rates = rates)))
        assertEquals("kurz", a.skill); assertEquals(Mind.Source.KURZ, a.source)
        assertTrue(a.text.startsWith("100 EUR = 2"), a.text); assertTrue(a.text.contains("kurz ČNB k 27.11.2026"), a.text)
        Mind.decide(Mind.Turn("2 + 2", now, rates = rates))
        assertEquals(1, fetched, "u výpočtu, který není převod měn, se kurz nestahuje")
        // Bez sítě: tabulka není → poctivě „kurz offline neznám“ s návodem
        val off = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("100 eur na koruny", now, airgap = true, rates = { null })))
        assertTrue(off.text.startsWith("Kurz offline neznám (EUR, režim Bez sítě)"), off.text)
        // bez zdroje kurzů (jiná cesta než rozhovor) dovednost mlčí a rozhoduje kalkulačka jako dřív
        assertTrue((Mind.decide(Mind.Turn("100 eur na koruny", now)) as? Mind.Answer)?.skill != "kurz")
    }

    /** K3: „ulož pohyby do Excelu“ – jádro ROZHODNE (akce s tabulkou a názvem), aplikace jen VYKONÁ uložení; dřív celé v Ops.exportFollowUp. */
    @Test fun exportIsDecidedByCoreExecutedByApp() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("1. 11. 2026", "-250,00", "Albert"), listOf("3. 11. 2026", "-99,00", "Netflix")))
        val act = assertIs<Mind.Act>(Mind.decide(Mind.Turn("ulož pohyby do Excelu", now, table = tb)))
        assertEquals("export", act.skill); assertEquals(Mind.Source.EXPORT, act.source)
        assertEquals("vypis", (act.action as Mind.Action.SaveTable).base); assertEquals(tb, act.action.table)
        assertEquals("kategorie", ((Mind.decide(Mind.Turn("exportuj kategorie do csv", now, table = tb)) as Mind.Act).action as Mind.Action.SaveTable).base)
        // obecné „ulož mi to do Excelu“ = zobrazený výsledek (jiná cesta), tabulka bez částek = není to výpis, bez tabulky nic
        assertTrue(Mind.decide(Mind.Turn("ulož mi to do Excelu", now, table = tb), only = setOf("export")) == Mind.Pass)
        val noAmounts = cz.axiom.vega.core.Value.Table(listOf("Jméno", "Město"), listOf(listOf("Pavel", "Brno")))
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("ulož pohyby do Excelu", now, table = noAmounts), only = setOf("export")))
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("ulož pohyby do Excelu", now), only = setOf("export")))
        // prázdná tabulka: rovnou poctivá odpověď, nic se neukládá
        val empty = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka"), emptyList())
        assertIs<Mind.Answer>(Mind.decide(Mind.Turn("ulož pohyby do Excelu", now, table = empty))).let { assertTrue(it.text.contains("prázdná"), it.text) }
    }

    /** K4: jeden obrat se VŠÍM kontextem (tabulka + paměť + předchozí zpráva + poslední rozhodnutí) – dovednosti si navzájem nepřekážejí. */
    @Test fun sharedTurnContextKeepsEachSkillInItsLane() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("1. 11. 2026", "-250,00", "Albert")))
        val recall: (String) -> String? = { q -> if (q.contains("bydlím")) "Podle paměti: „Bydlím v Brně“." else null }
        val last = Mind.Answer("", "export", Mind.Source.EXPORT, "pokyn uložit „vypis“")
        val pre = setOf("vysvětlení", "výpis", "export", "paměť", "navazující otázka")
        fun t(x: String) = Mind.Turn(x, now, prev = "Kdo má dnes svátek?", table = tb, recall = recall, last = last)
        assertEquals("vysvětlení", (Mind.decide(t("proč?"), pre) as Mind.Answer).skill)
        assertEquals("paměť", (Mind.decide(t("kde bydlím?"), pre) as Mind.Answer).skill)
        assertEquals("export", (Mind.decide(t("ulož pohyby do Excelu"), pre) as Mind.Act).skill)
        assertEquals("navazující otázka", (Mind.decide(t("a zítra?"), pre) as Mind.Answer).skill)
        assertEquals(Mind.Pass, Mind.decide(t("napiš mi básničku o podzimu"), pre))
    }

    /** K3: tarif „roční vs. měsíční“ rozhoduje jádro (dřív reflex v Ops.decide); uložená kalkulace je kontext obratu s věkem, uložení = akce. */
    @Test fun tariffDecidedByCoreWithSavedContext() {
        val a = assertIs<Mind.Act>(Mind.decide(Mind.Turn("Vyplatí se roční tarif za 2 400 Kč oproti 250 Kč měsíčně?", now)))
        assertEquals("tarif", a.skill); assertEquals(Mind.Source.KALKULACE, a.source)
        val r = a.action as Mind.Action.Remember
        assertEquals("tarif", r.slot); assertTrue(r.text.startsWith("Roční tarif se vyplatí, pokud budeš platit aspoň 10 měsíců"), r.text)
        val saved = cz.axiom.vega.core.Econ.Tariff.parse(r.json)!!
        // navázání na čerstvou kalkulaci: „a když jde roční vrátit poměrnou částí?“
        val fresh = Mind.Saved(saved, ageMs = 5 * 60_000L)
        val b = assertIs<Mind.Act>(Mind.decide(Mind.Turn("A co když jde roční tarif vrátit s poměrnou částí?", now, tariff = fresh)))
        assertTrue((b.action as Mind.Action.Remember).text.startsWith("Roční tarif vychází levněji"))
        // za dvě hodiny už „jak vrátit zboží za 300 Kč?“ není dotaz na tarif
        assertTrue((Mind.decide(Mind.Turn("Jak vrátit zboží za 300 Kč?", now, tariff = Mind.Saved(saved, ageMs = 2 * 3_600_000L))) as? Mind.Act)?.skill != "tarif")
    }

    /** K3: bod zvratu / zisk z kusů rozhoduje jádro (dřív 4 větve v Ops.decide); uložená kalkulace platí jen ve stejné konverzaci nebo čerstvě. */
    @Test fun breakEvenDecidedByCoreWithSavedContext() {
        val a = assertIs<Mind.Act>(Mind.decide(Mind.Turn("cena 250, náklad na kus 150, fixní náklady 8000, 60 kusů", now)))
        assertEquals("bod zvratu", a.skill); assertEquals(Mind.Source.KALKULACE, a.source)
        val c = a.action as Mind.Action.EconCalc
        assertEquals(Mind.Save.FULL, c.save); assertTrue(c.result != null && c.text == c.result!!.text)
        // oprava ve stejné konverzaci i po dni: „Přepočteno s opravou (fixní náklady 8 000 → 7 000)“
        val same = Mind.Saved(c.unit, ageMs = 24 * 3_600_000L, sameChat = true)
        val fix = (Mind.decide(Mind.Turn("Spletl jsem se, fixní náklady jsou jen 7 000 Kč.", now, econ = same)) as Mind.Act).action as Mind.Action.EconCalc
        assertTrue(fix.text.startsWith("Přepočteno s opravou (fixní náklady 8 000 → 7 000)"), fix.text)
        // stará kalkulace z jiné konverzace se neopravuje
        val other = Mind.Saved(c.unit, ageMs = 24 * 3_600_000L, sameChat = false)
        assertTrue((Mind.decide(Mind.Turn("Spletl jsem se, fixní náklady jsou jen 7 000 Kč.", now, econ = other)) as? Mind.Act)?.skill != "bod zvratu")
        // tabulka zisku pro počty kusů = akce, kterou vykoná aplikace
        assertIs<Mind.Action.EconTable>((Mind.decide(Mind.Turn("udělej mi tabulku pro 50, 100 a 200 kusů", now, econ = same)) as Mind.Act).action)
        // neúplné zadání: uloží se jen to, co je, a jádro řekne, co chybí
        val part = (Mind.decide(Mind.Turn("cena 250 Kč za kus, kolik musím prodat kusů?", now)) as? Mind.Act)?.action as? Mind.Action.EconCalc
        if (part != null) { assertEquals(Mind.Save.PARTIAL, part.save); assertTrue(part.text.startsWith("Chybí mi"), part.text) }
    }

    /** K3: samoúprava („vylepši se: …“) a uložení projektu jako rozšíření – jádro rozhodne, aplikace vykoná (dřív reflexy v Ops.decide, bez testu). */
    @Test fun selfUpdateAndExtensionAreCoreDecisions() {
        val ask = "vylepši se: tlačítko Odeslat ať je větší"
        assertTrue((Mind.decide(Mind.Turn(ask, now)) as? Mind.Act)?.skill != "samoúprava", "bez nastaveného GitHubu se samoúprava nespouští")
        val a = assertIs<Mind.Act>(Mind.decide(Mind.Turn(ask, now, canSelfUpdate = true)))
        assertEquals("samoúprava", a.skill); assertEquals(Mind.Source.APLIKACE, a.source)
        assertEquals("tlačítko Odeslat ať je větší", (a.action as Mind.Action.SelfUpdate).task)
        assertEquals("ať je modré", ((Mind.decide(Mind.Turn("Uprav aplikaci, ať je modré", now, canSelfUpdate = true)) as Mind.Act).action as Mind.Action.SelfUpdate).task)
        // běžné prosby nejsou samoúprava
        for (q in listOf("Vylepši se v psaní e-mailů", "Uprav aplikaci Word, aby ukládala do PDF"))
            assertTrue((Mind.decide(Mind.Turn(q, now, canSelfUpdate = true)) as? Mind.Act)?.skill != "samoúprava", q)
        // holé „vylepši se“ = poradit, co napsat, nic se nespustí
        assertIs<Mind.Answer>(Mind.decide(Mind.Turn("vylepši se", now, canSelfUpdate = true))).let { assertTrue(it.text.contains("co mám na sobě změnit"), it.text) }
        // rozšíření jen v otevřeném projektu
        assertIs<Mind.Action.SaveExtension>((Mind.decide(Mind.Turn("ulož to jako rozšíření", now, inProject = true)) as Mind.Act).action)
        assertTrue((Mind.decide(Mind.Turn("ulož to jako rozšíření", now)) as? Mind.Act)?.skill != "rozšíření")
    }

    /** K3: „ulož to do Wordu / jako PDF“ po textové odpovědi – jádro rozhodne o akci (formát), aplikace najde odpověď a uloží (dřív reflex v Ops.decide). */
    @Test fun saveAnswerAsDocumentIsCoreDecision() {
        val w = assertIs<Mind.Act>(Mind.decide(Mind.Turn("ulož to do Wordu", now)))
        assertEquals("dokument", w.skill); assertEquals(false, (w.action as Mind.Action.SaveDocument).pdf)
        assertEquals(true, ((Mind.decide(Mind.Turn("převeď to jako PDF", now)) as Mind.Act).action as Mind.Action.SaveDocument).pdf)
        // tabulka / výpis jdou exportem tabulky, ne dokumentem
        for (q in listOf("ulož tabulku do pdf", "dej mi výpis do wordu")) assertTrue((Mind.decide(Mind.Turn(q, now)) as? Mind.Act)?.skill != "dokument", q)
    }

    /** K3: export zobrazeného výsledku (tabulky TÉTO konverzace) do CSV / Excelu – jádro rozhodne, aplikace uloží (dřív reflex v Ops.decide). */
    @Test fun resultExportIsCoreDecision() {
        assertIs<Mind.Action.ExportResult>((Mind.decide(Mind.Turn("ulož výsledek do excelu", now, resultIsTable = true)) as Mind.Act).action)
        assertTrue((Mind.decide(Mind.Turn("ulož výsledek do excelu", now)) as? Mind.Act)?.skill != "export výsledku", "bez tabulky v této konverzaci se nic neexportuje")
        // „vytvoř mi tabulku na svatbu“ je nová tabulka, ne export výsledku
        assertTrue((Mind.decide(Mind.Turn("vytvoř mi tabulku na plánování svatby", now, resultIsTable = true)) as? Mind.Act)?.skill != "export výsledku")
        // v projektu „ulož funkci do souboru app.js jako export“ je práce s kódem
        assertTrue((Mind.decide(Mind.Turn("ulož export do souboru app.js", now, resultIsTable = true, inProject = true)) as? Mind.Act)?.skill != "export výsledku")
    }

    /** K3: hodnocení důkazů (≥ 2 texty + otázka na pravdivost, nebo další doklad k rozpracovanému) – jádro rozhodne a sestaví doklady, aplikace ohodnotí a uloží. */
    @Test fun evidenceIsCoreDecision() {
        val q = "Je to pravdivé?\n---\nZpráva A: most se zřítil v pondělí.\n---\nZpráva B: most se zřítil v úterý."
        val a = assertIs<Mind.Act>(Mind.decide(Mind.Turn(q, now)))
        assertEquals("důkazy", a.skill)
        val e = a.action as Mind.Action.Evidence
        assertEquals(null, e.previous); assertEquals(listOf("text 1", "text 2"), e.added.map { it.name })
        // jediný text bez rozpracovaného hodnocení = nic
        assertTrue((Mind.decide(Mind.Turn("Je to pravdivé?\n---\nZpráva A", now)) as? Mind.Act)?.skill != "důkazy")
        // další doklad k rozpracovanému hodnocení: číslování navazuje, předchozí doklady zůstávají
        val prev = e.added
        val add = (Mind.decide(Mind.Turn("Přidávám další doklad\n---\nZpráva C: policie potvrdila pondělí.", now, evidence = prev)) as Mind.Act).action as Mind.Action.Evidence
        assertEquals(prev, add.previous); assertEquals(listOf("text 3"), add.added.map { it.name })
        // přílohy se čtou až když je jasné, že jde o důkazy (čtení PDF je drahé)
        var read = 0
        val att = Mind.Turn("Nakolik je to doložené?", now, attachedDocs = 2 to { read++; listOf(cz.axiom.vega.core.Evidence.Doc("a.pdf", "x"), cz.axiom.vega.core.Evidence.Doc("b.pdf", "y")) })
        assertEquals(listOf("a.pdf", "b.pdf"), ((Mind.decide(att) as Mind.Act).action as Mind.Action.Evidence).added.map { it.name })
        Mind.decide(Mind.Turn("shrň mi to", now, attachedDocs = 2 to { read++; emptyList() }))
        assertEquals(1, read)
    }

    /** K6 – kombinace dovedností: „kolik jsem utratil za jídlo v eurech?“ = útraty z výpisu (výpis) + převod podle lístku ČNB (kurz). Dřív „v eurech“ tiše ignorováno. */
    @Test fun statementInForeignCurrencyCombinesTwoSkills() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-01", "-250,00", "Albert Praha"), listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\nUSA|dolar|1|USD|20,000\n")
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik jsem utratil za jídlo v eurech?", now, table = tb, rates = { cnb })))
        assertEquals("výpis v měně", a.skill)
        val sp = { x: String -> x.replace('\u00A0', ' ').replace('\u202F', ' ') }
        assertTrue(sp(a.text).contains("1 250,00 Kč ≈ **50 EUR**") && a.text.contains("kurz ČNB k 27.11.2026"), a.text)
        assertTrue(a.why.contains("výpis") && a.why.contains("kurz"), a.why)
        // bez měny → obyčejný výpis; bez lístku (Bez sítě) poctivě řekne, že kurz nezná, a částku nechá v Kč
        assertEquals("výpis", (Mind.decide(Mind.Turn("kolik jsem utratil za jídlo?", now, table = tb, rates = { cnb })) as Mind.Answer).skill)
        val off = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik jsem utratil v dolarech?", now, table = tb, airgap = true, rates = { null })))
        assertTrue(sp(off.text).contains("1 250,00 Kč") && off.text.contains("Kurz offline neznám (USD, režim Bez sítě)"), off.text)
    }

    /** K6 + K4: krátké „a v eurech?“ po otázce na útraty navazuje na předchozí otázku (sdílený kontext obratu) a převede ji – dřív „v eurech“ ztraceno, odpověď jen v Kč. */
    @Test fun currencyFollowUpOnStatementQuestion() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-01", "-250,00", "Albert Praha"), listOf("2026-11-03", "-1 000,00", "Lidl")))
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\n")
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("a v eurech?", now, prev = "kolik jsem utratil za jídlo?", table = tb, rates = { cnb })))
        assertEquals("výpis v měně", a.skill)
        assertTrue(a.text.replace('\u00A0', ' ').contains("≈ **50 EUR**"), a.text)
    }

    /** K5: pád dovednosti obrat nezabije (rozhodne další dovednost), ale už se neztratí – jádro ho ohlásí (deník), dřív tiché spolknutí. */
    @Test fun skillCrashIsReportedNotSwallowed() {
        val seen = mutableListOf<String>()
        val d = Mind.decide(Mind.Turn("100 eur na koruny", now, rates = { error("výpadek sítě") }), onError = { skill, e -> seen += "$skill: ${e.message}" })
        assertEquals(listOf("kurz: výpadek sítě"), seen)
        assertTrue((d as? Mind.Answer)?.skill != "kurz", "po pádu rozhodne další dovednost")
    }

    /** Sonda 30. 11. (laické dotazy přes jádro): „20 dolarů je kolik korun“ – slovosled „X měny JE kolik korun“ kurz nepoznal (Pass → model). */
    @Test fun rateWordOrderIsKolik() {
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nUSA|dolar|1|USD|20,000\nEMU|euro|1|EUR|25,000\n")
        for ((q, want) in listOf("20 dolarů je kolik korun" to "20 USD = 400 CZK", "50 eur to je kolik v korunách?" to "50 EUR = 1 250 CZK", "10 eur dělá kolik Kč" to "10 EUR = 250 CZK"))
            assertTrue((Mind.decide(Mind.Turn(q, now, rates = { cnb })) as? Mind.Answer)?.text?.replace('\u00A0', ' ')?.startsWith(want) == true, q)
    }

    /** Sonda 30. 11.: čísla slovy – jeden společný převod (Text.numberWords) před stávající kalkulačkou, žádná nová dovednost. */
    @Test fun numberWordsGoThroughTheSameCalculator() {
        for ((q, want) in listOf("dvanáct krát dvanáct" to "144", "sto děleno čtyřmi" to "25", "kolik je polovina z tisíce" to "500", "dvacet pět plus pět" to "30", "kolik je tři sta mínus padesát" to "250"))
            assertTrue((Mind.decide(Mind.Turn(q, now, noModel = true)) as? Mind.Answer)?.let { it.skill == "rychlé výpočty" && it.text.contains(want) } == true,
                "$q → ${(Mind.decide(Mind.Turn(q, now, noModel = true)) as? Mind.Answer)?.text}")
        // běžná věta se slovem „jedna“ / „sto“ není výpočet
        for (q in listOf("jedna paní mi řekla, že to nejde", "sto let samoty je dobrá kniha"))
            assertTrue((Mind.decide(Mind.Turn(q, now)) as? Mind.Answer)?.skill != "rychlé výpočty", q)
        assertEquals("12 krát 12", cz.axiom.vega.base.Text.numberWords("dvanáct krát dvanáct"))
    }

    /** K6: „kolik je 25 eur plus 10 eur v korunách“ = výpočet (součet v měně) + kurz ČNB – dřív Pass (šlo k modelu). */
    @Test fun arithmeticInForeignCurrencyCombinesCalcAndRate() {
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\nUSA|dolar|1|USD|20,000\n")
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik je 25 eur plus 10 eur v korunách", now, rates = { cnb })))
        assertEquals("výpočet v měně", a.skill)
        val sp = a.text.replace('\u00A0', ' ')
        assertTrue(sp.contains("25 EUR + 10 EUR = 35 EUR") && sp.contains("875 CZK") && sp.contains("kurz ČNB k 27.11.2026"), a.text)
        assertTrue(a.why.contains("výpočet") && a.why.contains("kurz"), a.why)
        // různé měny se nesčítají naslepo; bez lístku poctivě „kurz neznám“
        assertTrue((Mind.decide(Mind.Turn("kolik je 25 eur plus 10 dolarů v korunách", now, rates = { cnb })) as? Mind.Answer)?.skill != "výpočet v měně")
        val off = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("100 eur minus 20 eur na koruny", now, airgap = true, rates = { null })))
        assertTrue(off.text.replace('\u00A0', ' ').contains("80 EUR") && off.text.contains("neznám"), off.text)
    }

    /** K3 dokončeno: router je poslední dovednost jádra – co žádná dovednost nevyřídí, jádro pošle záměrem (akce Route) s původem; bez kontextu routeru mlčí. */
    @Test fun routerIsTheLastSkill() {
        val ctx = cz.axiom.vega.core.Router.Ctx(false, null, false, false, null)
        val a = assertIs<Mind.Act>(Mind.decide(Mind.Turn("najdi v mých souborech smlouva", now, routerCtx = ctx)))
        assertEquals("záměr", a.skill); assertEquals(Mind.Source.ZAMER, a.source)
        assertIs<Mind.Action.Route>(a.action)
        // přesná odpověď jádra má přednost před routerem
        assertEquals("rychlé výpočty", (Mind.decide(Mind.Turn("kolik je 2 + 2", now, routerCtx = ctx)) as Mind.Answer).skill)
        // volná otázka = záměr rozhovor (jádro ho předá modelu přes aplikaci)
        assertIs<cz.axiom.vega.core.Router.Intent.Talk>(((Mind.decide(Mind.Turn("napiš mi básničku", now, routerCtx = ctx)) as Mind.Act).action as Mind.Action.Route).intent)
        assertEquals(Mind.Pass, Mind.decide(Mind.Turn("napiš mi básničku", now)))
    }

    /** K6 + K4: „a v eurech?“ po výpočtu v korunách (nejen po výpisu) – předchozí otázka ze sdíleného kontextu, výpočet + kurz ČNB. */
    @Test fun currencyFollowUpAfterCalculation() {
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\n")
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("a v eurech?", now, prev = "kolik je 15 % z 2 400 Kč", rates = { cnb })))
        assertEquals("výsledek v měně", a.skill)
        assertTrue(a.text.replace('\u00A0', ' ').contains("360 Kč ≈ **14,4 EUR**"), a.text)
        // předchozí výsledek bez korun = nic se nevymýšlí
        assertTrue((Mind.decide(Mind.Turn("a v eurech?", now, prev = "kolik je 7 krát 8", rates = { cnb })) as? Mind.Answer)?.skill != "výsledek v měně")
    }

    /** K6 – paměť jako vstup pro výpočet: „kolik mi bude v roce 2040?“ z uloženého „Je mi 36 let“ / „Narodil jsem se 1990“ (dřív Pass → model, který věk nezná). */
    @Test fun ageFromMemoryCombinesMemoryAndCalc() {
        val age: (String) -> String? = { q -> if (q.contains("kolik je mi")) "Podle paměti: „Je mi 36 let“. Změníš to větou „pamatuj si, že …“." else null }
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik mi bude v roce 2040?", now, recall = age)))
        assertEquals("věk z paměti", a.skill); assertTrue(a.text.contains("50") && a.text.contains("Je mi 36 let"), a.text)
        assertTrue((Mind.decide(Mind.Turn("kolik mi bude za 5 let", now, recall = age)) as Mind.Answer).text.contains("41"))
        val born: (String) -> String? = { q -> if (q.contains("kolik je mi")) "Podle paměti: „Narodil jsem se v roce 1990“." else null }
        assertTrue((Mind.decide(Mind.Turn("kolik mi bude v roce 2040", now, recall = born)) as Mind.Answer).text.contains("50"))
        // věk neuložen → poctivě, jak ho uložit (nic se nevymýšlí)
        val none: (String) -> String? = { "To zatím nevím – neřekl/a jsi mi to. Stačí napsat třeba „pamatuj si, že je mi … let“ a budu to vědět." }
        assertTrue((Mind.decide(Mind.Turn("kolik mi bude za 5 let", now, recall = none)) as Mind.Answer).text.startsWith("To zatím nevím"))
    }

    /** Sonda routeru 30. 11. (hlavní cesta „Moje dokumenty“): hledání v dokumentech jinými slovy šlo do rozhovoru, „zpracuj výpis z banky“ do webové rešerše. */
    @Test fun routerMyDocumentsPhrasings() {
        val ctx = cz.axiom.vega.core.Router.Ctx(false, null, false, false, null)
        fun intent(q: String) = ((Mind.decide(Mind.Turn(q, now, routerCtx = ctx)) as Mind.Act).action as Mind.Action.Route).intent
        for (q in listOf("najdi mi v dokumentech nájemní smlouvu", "kde mám tu fakturu od Alzy", "najdi v souborech potvrzení o studiu"))
            assertEquals("index.search", (intent(q) as? cz.axiom.vega.core.Router.Intent.Tool)?.id, q)
        assertEquals(cz.axiom.vega.core.Router.Intent.BuildStatementTool, intent("zpracuj výpis z banky"))
        // běžné věty se slovem „kde mám“ nejsou hledání v souborech
        assertTrue(intent("kde mám koupit dobrý kávovar") !is cz.axiom.vega.core.Router.Intent.Tool)
    }

    /** Sonda routeru 30. 11.: „pusť nějakou hudbu“ (rada k akci telefonu – dřív rozhovor) a „kolik zaplatím za elektřinu 3000 kWh po 6 Kč“ (součin – dřív rozhovor). */
    @Test fun phoneMusicAndUnitPriceProduct() {
        assertEquals("telefon", (Mind.decide(Mind.Turn("pusť nějakou hudbu", now)) as? Mind.Answer)?.skill)
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik zaplatím za elektřinu 3000 kWh po 6 Kč", now)))
        assertTrue(a.text.replace('\u00A0', ' ').contains("3 000 kWh × 6 Kč = 18 000 Kč"), a.text)
        assertTrue((Mind.decide(Mind.Turn("kolik stojí 12 litrů po 38,90 Kč", now)) as Mind.Answer).text.replace('\u00A0', ' ').contains("466,8 Kč"))
    }

    /** Soudržnost 30. 11.: „kurz neznám“ má v celé VEGA jedno znění (kalkulačka bez zdroje kurzů i dovednosti jádra) – CnbRates.unknown. */
    @Test fun rateUnknownHasOneWordingEverywhere() {
        assertTrue(Quick.answer("100 eur na koruny", now)!!.startsWith("Kurz offline neznám (EUR) – "))
        assertTrue((Mind.decide(Mind.Turn("100 eur na koruny", now, airgap = true, rates = { null })) as Mind.Answer).text.startsWith("Kurz offline neznám (EUR, režim Bez sítě) – "))
    }

    /** K6 / hlavní cesta „Každý den“: „co je nového“, „ukaž ranní přehled“ = akce přehledu zpráv (RSS bez modelu), dřív rozhovor s modelem bez živých dat. */
    @Test fun newsRequestIsCoreAction() {
        for (q in listOf("co je nového", "ukaž ranní přehled", "jaké jsou dnešní zprávy", "zprávy", "pošli mi přehled zpráv"))
            assertEquals(Mind.Action.ShowNews, (Mind.decide(Mind.Turn(q, now)) as? Mind.Act)?.action, q)
        assertTrue((Mind.decide(Mind.Turn("napiš zprávu šéfovi", now)) as? Mind.Act)?.action != Mind.Action.ShowNews)
    }

    /** K4: krátké navazování po výpočtu („a 20 %?“, „a na 20 let?“, „a 200?“, „a krát 9?“, „a 3 kg?“) – dřív fungovalo jen u jmenin; jádro nahradí změněný údaj v předchozí otázce. */
    @Test fun followUpCalculationReplacesTheChangedValue() {
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\n")
        fun a(prev: String, q: String) = (Mind.decide(Mind.Turn(q, now, prev = prev, rates = { cnb })) as? Mind.Answer)
        fun sp(x: String?) = x?.replace('\u00A0', ' ').orEmpty()
        assertTrue(sp(a("kolik je 15 % z 2400", "a 20 %?")?.text).contains("480"))
        assertTrue(sp(a("kolik je 15 % z 2400", "a z 3000?")?.text).contains("450"))
        assertTrue(sp(a("100 eur na koruny", "a 200?")?.text).contains("5 000"))
        assertTrue(sp(a("kolik je 7 krát 8", "a krát 9?")?.text).contains("63"))
        assertTrue(sp(a("2,5 kg na gramy", "a 3 kg?")?.text).contains("3 000 g"))
        val h = a("hypotéka 3 mil. na 30 let, 5 %", "a na 20 let?"); assertTrue(sp(h?.text).contains("20 let"), sp(h?.text))
        assertEquals("navazující výpočet", h?.skill)
        assertTrue(h!!.why.contains("hypotéka 3 mil. na 20 let"), h.why)
        // nic se nedomýšlí: bez předchozí otázky nebo bez čísla předchozí otázky
        assertTrue(a("napiš mi básničku", "a 20 %?")?.skill != "navazující výpočet")
        assertTrue((Mind.decide(Mind.Turn("a 20 %?", now)) as? Mind.Answer)?.skill != "navazující výpočet")
    }

    /** K4 + K5: řetěz navazování („a 20 %?“ → „a 25 %?“) – předchozí otázka je sama navazující, jádro vezme přepočítanou otázku z posledního rozhodnutí. */
    @Test fun followUpCalculationChains() {
        val last = Mind.Answer("", "navazující výpočet", Mind.Source.VYPOCET, "krátká otázka navazuje na předchozí výpočet: „kolik je 20 % z 2400“")
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("a 25 %?", now, prev = "a 20 %?", last = last)))
        assertTrue(a.text.replace('\u00A0', ' ').contains("600"), a.text)
        // bez posledního navazujícího rozhodnutí se nic nedomýšlí
        assertTrue((Mind.decide(Mind.Turn("a 25 %?", now, prev = "a 20 %?")) as? Mind.Answer)?.skill != "navazující výpočet")
    }

    /** K4: „a v dolarech?“ po „100 eur na koruny“ – změna cílové měny (poslední kandidát sondy navazování). */
    @Test fun followUpCalculationSwapsTargetCurrency() {
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\nUSA|dolar|1|USD|20,000\n")
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("a v dolarech?", now, prev = "100 eur na koruny", rates = { cnb })))
        assertTrue(a.text.replace('\u00A0', ' ').startsWith("100 EUR = 125 USD"), a.text)
    }

    /** K6 – výpis + výpočet: „kolik procent z příjmů jsem utratil za jídlo“ vracelo PŘÍJMY (tichá chybná odpověď), „za den v průměru“ / „za rok“ jen součet. */
    @Test fun statementWithCalculation() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-01", "-250,00", "Albert Praha"), listOf("2026-11-03", "-1 000,00", "Lidl"),
            listOf("2026-11-10", "-300,00", "Shell"), listOf("2026-11-05", "30 000,00", "Výplata")))
        fun a(q: String) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, now, table = tb))).also { assertEquals("výpis s výpočtem", it.skill, q) }.text.replace('\u00A0', ' ')
        assertTrue(a("kolik procent z příjmů jsem utratil za jídlo").contains("4,17 % příjmů"))
        assertTrue(a("kolik jsem utratil za jídlo za den v průměru").contains("125 Kč za den"))
        assertTrue(a("kolik jsem utratil za jídlo za rok, když to tak půjde dál").contains("45 625 Kč za rok"))
        // bez úpravy dotazu zůstává obyčejný výpis
        assertEquals("výpis", (Mind.decide(Mind.Turn("kolik jsem utratil za jídlo", now, table = tb)) as Mind.Answer).skill)
    }

    /** K6: „kolik mi zbylo po zaplacení jídla“ vracelo úsporu po VŠECH výdajích; „kolik by to bylo za rok?“ po otázce na útraty bez odpovědi. */
    @Test fun statementRemainderAndFollowUpProjection() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-01", "-250,00", "Albert Praha"), listOf("2026-11-03", "-1 000,00", "Lidl"),
            listOf("2026-11-10", "-300,00", "Shell"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val r = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik mi zbylo po zaplacení jídla", now, table = tb)))
        assertTrue(r.text.replace('\u00A0', ' ').contains("zbude **28 750 Kč**"), r.text)
        val y = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik by to bylo za rok?", now, table = tb, prev = "kolik jsem utratil za jídlo?")))
        assertTrue(y.text.replace('\u00A0', ' ').contains("45 625 Kč za rok"), y.text)
    }
    /** Noc 1. 12.: „kolik je to procent z příjmů?“ po „kolik jsem utratil o víkendu“ zapomnělo předchozí otázku (počítalo z celého výpisu). */
    @Test fun percentFollowUpKeepsPreviousQuestion() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-10-02", "-400,00", "Albert"), listOf("2026-11-01", "-250,00", "Albert Praha"),
            listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik je to procent z příjmů?", now, prev = "kolik jsem utratil o víkendu", table = tb)))
        val x = a.text.replace('\u00A0', ' ').replace('\u202F', ' ')
        assertTrue(x.contains("o víkendu") && x.contains("**−250,00 Kč**") && x.contains("0,83 % příjmů"), x)
        assertEquals("výpis s výpočtem", a.skill)
        // přímá otázka beze změny
        val b = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik procent z příjmů jsem utratil za jídlo", now, table = tb)))
        assertTrue(b.text.replace('\u00A0', ' ').replace('\u202F', ' ').contains("5,50 % příjmů"), b.text)
    }
    /** Noc 1. 12.: „kolik mi zbylo po zaplacení nájmu“ bez nájmu ve výpisu odpovědělo celkovým saldem („Ušetřil jsi …“) – jako by to byla odpověď. */
    @Test fun remainderWithoutSuchPaymentSaysSo() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik mi zbylo po zaplacení nájmu", now, table = tb)))
        assertTrue(a.text.contains("nenašel") && !a.text.contains("Ušetřil"), a.text)
        assertEquals("výpis s výpočtem", a.skill)
    }
    /** Noc 1. 12.: výpis s výpočtem bral u dvou měsíců jen první částku a průměr na den dělil dny CELÉHO výpisu i u jednoho měsíce. */
    @Test fun statementCalcUsesTheSamePeriodAsTheQuestion() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-10-02", "-400,00", "Albert"), listOf("2026-11-01", "-250,00", "Albert Praha"),
            listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata"), listOf("2026-10-20", "-259,00", "Netflix")))
        fun ask(q: String) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, now, table = tb))).text.replace('\u00A0', ' ').replace('\u202F', ' ')
        ask("kolik procent z příjmů jsem utratil v říjnu a v listopadu").let { assertTrue(it.contains("6,36 % příjmů") && it.contains("1 909 Kč z 30 000 Kč"), it) }
        ask("kolik jsem utratil v listopadu za den v průměru").let { assertTrue(it.contains("**250 Kč za den**") && it.contains("5 dní"), it) }
    }
    /** Noc 1. 12. (K5): „proč?“ u výpisu říkalo jen obecné „dotaz na útraty nad výpisem“ – teď i JAK otázku pochopila (filtry slovy uživatele). */
    @Test fun statementWhyNamesTheFiltersItUsed() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-10-02", "-400,00", "Albert"), listOf("2026-11-01", "-250,00", "Albert Praha"),
            listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata")))
        fun why(q: String, prev: String? = null) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, now, table = tb, prev = prev))).why
        why("kolik jsem utratil mimo jídlo").let { assertTrue(it.contains("„mimo jídlo“"), it) }
        why("o kolik víc jsem utratil v listopadu než v říjnu").let { assertTrue(it.contains("„v listopadu“") && it.contains("„v říjnu“"), it) }
        why("a o víkendu?", "kolik jsem utratil v říjnu").let { assertTrue(it.contains("„o víkendu“") && it.contains("„v říjnu“") && it.contains("navazuje"), it) }
        why("kolik jsem utratil").let { assertTrue(it.startsWith("dotaz na útraty") && !it.contains("„"), it) }
    }
    /** Noc 1. 12. (K5): i kombinované dovednosti nad výpisem (výpočet, měna) řeknou v „proč?“, jak otázku pochopily – jedno místo (understoodNote). */
    @Test fun combinedStatementSkillsNameFiltersToo() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-10-02", "-400,00", "Albert"), listOf("2026-11-01", "-250,00", "Albert Praha"),
            listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\n")
        fun ans(q: String, prev: String? = null) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, now, table = tb, prev = prev, rates = { cnb })))
        ans("kolik jsem utratil o víkendu v eurech").let { assertEquals("výpis v měně", it.skill); assertTrue(it.why.contains("„o víkendu“"), it.why) }
        ans("a v eurech?", "kolik jsem utratil o víkendu").let { assertTrue(it.why.contains("„o víkendu“"), it.why) }
        ans("kolik procent z příjmů jsem utratil mimo jídlo").let { assertEquals("výpis s výpočtem", it.skill); assertTrue(it.why.contains("„mimo jídlo“"), it.why) }
        ans("kolik je to procent z příjmů?", "kolik jsem utratil v říjnu").let { assertTrue(it.why.contains("„v říjnu“"), it.why) }
    }
    /** Den 1. 12. (soudržnost): výběr měsíce byl ve výpisu dvakrát – druhá kopie (Statement.monthsIn) neznala „minulý / tento měsíc“. */
    @Test fun relativeMonthUsesTheSamePeriodInCalculation() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-10-02", "-400,00", "Albert"), listOf("2026-10-20", "-259,00", "Netflix"),
            listOf("2026-11-01", "-250,00", "Albert Praha"), listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik jsem utratil minulý měsíc za den v průměru", now, table = tb))).text.replace('\u00A0', ' ').replace('\u202F', ' ')
        assertTrue(a.contains("říjen 2026") && a.contains("**34,68 Kč za den**") && a.contains("19 dní"), a)
        val b = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik jsem utratil tento měsíc za den v průměru", now, table = tb))).text.replace('\u00A0', ' ').replace('\u202F', ' ')
        assertTrue(b.contains("listopad 2026") && b.contains("5 dní"), b)
    }
    /** Den 1. 12. (návrh z noci): „kolik mi zbylo po zaplacení ponožek“ (věc, kterou výpis nezná) propadlo do celkového salda („Ušetřil jsi …“). */
    @Test fun remainderOfUnknownThingIsHonest() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val a = assertIs<Mind.Answer>(Mind.decide(Mind.Turn("kolik mi zbylo po zaplacení ponožek", now, table = tb)))
        assertTrue(!a.text.contains("Ušetřil") && a.text.contains("ponož"), a.text)
        assertEquals("výpis s výpočtem", a.skill)
    }
    /** Den 1. 12. (návrh z noci): procento z příjmů za měsíc dělilo příjmy CELÉHO výpisu – teď příjmy téhož období; bez nich celý výpis a řekne to. */
    @Test fun percentOfIncomeUsesTheSamePeriod() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-10-02", "-400,00", "Albert"), listOf("2026-10-05", "20 000,00", "Výplata"),
            listOf("2026-11-03", "-1 000,00", "Lidl"), listOf("2026-11-05", "30 000,00", "Výplata"), listOf("2026-12-01", "-500,00", "Lidl")))
        fun ask(q: String) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, now, table = tb))).text.replace('\u00A0', ' ').replace('\u202F', ' ')
        ask("kolik procent z příjmů jsem utratil v listopadu").let { assertTrue(it.contains("3,33 % příjmů") && it.contains("1 000 Kč z 30 000 Kč"), it) }
        ask("kolik procent z příjmů jsem utratil v prosinci").let { assertTrue(it.contains("1,00 % příjmů") && it.contains("Za prosinec nejsou příjmy"), it) }
        ask("kolik procent z příjmů jsem utratil").let { assertTrue(it.contains("3,80 % příjmů") && it.contains("1 900 Kč z 50 000 Kč"), it) }
    }
    /** Den 1. 12.: průměr na den / přepočet na rok u „minulý týden“, „včera“ dělil dny CELÉHO výpisu – teď dny téhož období. */
    @Test fun perDayUsesRelativeDayRange() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-02", "-700,00", "Lidl"), listOf("2026-11-28", "-1 000,00", "Lidl"),
            listOf("2026-11-29", "-400,00", "Shell"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val n = java.time.ZonedDateTime.of(2026, 11, 30, 10, 0, 0, 0, java.time.ZoneId.of("Europe/Prague"))
        fun ask(q: String) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, n, table = tb))).text.replace('\u00A0', ' ').replace('\u202F', ' ')
        ask("kolik jsem utratil minulý týden za den v průměru").let { assertTrue(it.contains("**200 Kč za den**") && it.contains("7 dní"), it) }
        ask("kolik jsem utratil včera za rok stejným tempem").let { assertTrue(it.contains("**146 000 Kč za rok**"), it) }
    }
    /** Den 1. 12. (soudržnost): jedno OBDOBÍ pro výpočty nad výpisem – procento z příjmů u „minulý týden“ bralo tiše příjmy celého výpisu. */
    @Test fun percentForRelativeDaysSaysWhenPeriodHasNoIncome() {
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-28", "-1 000,00", "Lidl"), listOf("2026-11-29", "-400,00", "Shell"), listOf("2026-11-05", "30 000,00", "Výplata"), listOf("2026-11-27", "5 000,00", "Prodej kola")))
        val n = java.time.ZonedDateTime.of(2026, 11, 30, 10, 0, 0, 0, java.time.ZoneId.of("Europe/Prague"))
        fun ask(q: String) = assertIs<Mind.Answer>(Mind.decide(Mind.Turn(q, n, table = tb))).text.replace('\u00A0', ' ').replace('\u202F', ' ')
        ask("kolik procent z příjmů jsem utratil minulý týden").let { assertTrue(it.contains("28,00 % příjmů") && it.contains("1 400 Kč z 5 000 Kč"), it) }
        ask("kolik procent z příjmů jsem utratil včera").let { assertTrue(it.contains("1,14 % příjmů") && it.contains("Za včera nejsou příjmy"), it) }
    }
}
