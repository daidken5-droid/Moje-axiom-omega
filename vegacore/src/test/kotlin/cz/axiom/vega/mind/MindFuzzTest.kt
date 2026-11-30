package cz.axiom.vega.mind

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * K5 – prokazatelná spolehlivost jádra (noc 29./30. 11.): 4 000 náhodných i hraničních obratů s PLNÝM kontextem (tabulka, kurzy, kalkulace,
 * doklady, přílohy, paměť). Žádná dovednost nesmí spadnout (Mind.decide pád schová – tady se volají přímo), každé rozhodnutí má dovednost
 * a důvod, nejpomalejší obrat pod 500 ms.
 */
class MindFuzzTest {
    private val now = java.time.ZonedDateTime.of(2026, 11, 30, 10, 0, 0, 0, java.time.ZoneId.of("Europe/Prague"))
    private val words = listOf("kolik", "je", "proč", "ulož", "do", "excelu", "v", "eurech", "a", "zítra", "cena", "250", "náklad", "fixní", "8000", "kusů",
        "roční", "tarif", "měsíčně", "2 400", "Kč", "vylepši", "se", ":", "pravdivé", "---", "\n---\n", "utratil", "za", "jídlo", "×", "17", "*", "%", "?", "!",
        "shrň", "to", "kde", "bydlím", "dvanáct", "krát", "sto", "tisíc", "kWh", "po", "mi", "bude", "v roce", "2040", "a v eurech", "zprávy", "a 20 %", "a z 3000", "a na 20 let", "a krát 9", "a do Silvestra", "a v dolarech", "co je nového", "najdi", "dokumentech", "pusť", "hudbu", "jako", "rozšíření", "PDF", "Wordu", "tabulku", "na", "svatbu", "spletl", "jsem", "-", "‮", " ", "😀", "0", "-1", "1e999")

    @Test fun noSkillCrashesAndEveryDecisionIsExplained() {
        val rnd = kotlin.random.Random(30_11)
        val tb = cz.axiom.vega.core.Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-01", "-250,00", "Albert"), listOf("2026-11-05", "30 000,00", "Výplata")))
        val cnb = cz.axiom.vega.calc.CnbRates.parse("27.11.2026 #230\nzemě|měna|množství|kód|kurz\nEMU|euro|1|EUR|25,000\n")
        val crashes = mutableListOf<String>(); var slowest = 0L; var slowText = ""
        repeat(4_000) { i ->
            val text = when (i % 4) { 0 -> List(rnd.nextInt(1, 9)) { words.random(rnd) }.joinToString(" ")
                1 -> String(CharArray(rnd.nextInt(0, 60)) { (rnd.nextInt(32, 0x2FF)).toChar() })
                2 -> words.random(rnd).repeat(rnd.nextInt(1, 400))
                else -> List(rnd.nextInt(1, 5)) { words.random(rnd) }.joinToString("") }
            val t = Mind.Turn(text, now, noModel = rnd.nextBoolean(), airgap = rnd.nextBoolean(), prev = listOf(null, "kolik jsem utratil za jídlo?", "kolik je 15 % z 2400", "hypotéka 3 mil. na 30 let, 5 %", "100 eur na koruny", "8000".repeat(200), "a 20 %?").random(rnd),
                recall = { q -> if (rnd.nextBoolean() && q.contains("kolik je mi")) "Podle paměti: „Je mi 36 let“." else null }, table = if (rnd.nextBoolean()) tb else null, last = Mind.Answer("", "rychlé výpočty", Mind.Source.VYPOCET, "test"),
                rates = { if (rnd.nextBoolean()) cnb else null },
                tariff = Mind.Saved(cz.axiom.vega.core.Econ.Tariff(2400.0, 250.0), 60_000L),
                econ = Mind.Saved(cz.axiom.vega.core.Econ.Unit(250.0, 150.0, 8000.0), 60_000L, sameChat = true),
                inProject = rnd.nextBoolean(), canSelfUpdate = rnd.nextBoolean(), resultIsTable = rnd.nextBoolean(),
                evidence = if (rnd.nextBoolean()) listOf(cz.axiom.vega.core.Evidence.Doc("text 1", "A")) else null,
                attachedDocs = if (rnd.nextBoolean()) 2 to { listOf(cz.axiom.vega.core.Evidence.Doc("a", "x"), cz.axiom.vega.core.Evidence.Doc("b", "y")) } else null,
                // 30. 11.: router je poslední dovednost jádra – fuzz i s jeho kontextem (přílohy, projekt, poslední výsledek)
                routerCtx = if (rnd.nextBoolean()) cz.axiom.vega.core.Router.Ctx(rnd.nextBoolean(), if (rnd.nextBoolean()) "vypis.csv" else null, rnd.nextBoolean(), rnd.nextBoolean(), null) else null)
            for (s in Mind.skills) {
                val t0 = System.nanoTime()
                val d = runCatching { s.answer(t) }.onFailure { crashes += "${s.name}: ${it::class.simpleName} ${it.message?.take(80)} ← „${text.take(60)}“" }.getOrNull()
                val ms = (System.nanoTime() - t0) / 1_000_000
                if (ms > slowest) { slowest = ms; slowText = "${s.name}: ${text.take(40)}" }
                when (d) { is Mind.Answer -> assertTrue(d.skill.isNotBlank() && d.why.isNotBlank() && d.text.isNotBlank(), "${s.name} bez důvodu/textu: $text")
                    is Mind.Act -> assertTrue(d.skill.isNotBlank() && d.why.isNotBlank(), "${s.name} akce bez důvodu: $text"); else -> {} }
            }
        }
        assertTrue(crashes.isEmpty(), "pády dovedností (${crashes.size}):\n" + crashes.distinctBy { it.substringBefore(" ←") }.take(15).joinToString("\n"))
        assertTrue(slowest < 500, "nejpomalejší dovednost $slowest ms ($slowText)")
    }
}
