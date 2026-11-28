package cz.axiom.vega.calc

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/** Sobota 28. 11. R15 – fuzz dnešních rychlých odpovědí: žádná výjimka, žádný pomalý dotaz (regex), pro opakovatelnost pevné semínko. */
class QuickFuzzTest {
    private val tokens = listOf("kdo", "má", "kdy", "slaví", "svátek", "jmeniny", "dnes", "zítra", "a", "v", "prosinci", "května", "státní", "svátky", "další",
        "BMI", "cm", "kg", "římsky", "MCMXCIV", "XL", "co je", "hoď", "kostkou", "mincí", "náhodné číslo od", "do", "DPH", "přičti", "odečti", "%", "z", "k",
        "17:30", "+", "-", "–", "−", "mínus", "plus", "h", "min", "jak dlouho pojedu", "km", "rychlostí", "km/h", "½", "¾", "²", "¹⁰", "„", "“", " ", "​",
        "­", "‮", "shrň", "Petr", "Jirka", "Míša", "0", "1", "29. 2.", "31. 2.", "99999999999", "-5", "3,5", "1 500", "?", ".", "(", ")", "/", "*", "^")

    @Test fun noCrashNoSlowQuery() {
        val rnd = Random(20261128)
        var slowest = 0L; var worst = ""
        repeat(5000) {
            val q = (1..rnd.nextInt(1, 9)).joinToString(if (rnd.nextBoolean()) " " else "") { tokens[rnd.nextInt(tokens.size)] }
            val t0 = System.nanoTime()
            try { Quick.answer(q); QuickDays.followUp(q, q.take(30)); SmallTalk.answer(q, rnd.nextBoolean()) } catch (e: Exception) { fail("„$q“ → ${e::class.simpleName}: ${e.message}") }
            val ms = (System.nanoTime() - t0) / 1_000_000
            if (ms > slowest) { slowest = ms; worst = q }
        }
        assertTrue(slowest < 500, "nejpomalejší dotaz ${slowest} ms: „$worst“")
    }
}
