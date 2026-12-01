package cz.axiom.vega.core
import org.junit.Assert.assertTrue
import org.junit.Test
/** Den 24. 11., kolo 14: útrata u konkrétního obchodníka („v Lidlu“, „za Netflix“) a největší jednotlivé platby – bez modelu. */
class MerchantQueryTest {
    private val t = Statement.process("Datum;Částka;Popis\n02.10.2026;-1 000,00;Platba kartou LIDL PRAHA 5\n15.10.2026;-259,00;NETFLIX.COM\n20.10.2026;30 000,00;Mzda\n" +
        "02.11.2026;-200,50;LIDL DEKUJEME\n05.11.2026;-12 500,00;Najem byt\n15.11.2026;-259,00;NETFLIX.COM\n18.11.2026;-3 400,00;ALZA.CZ\n", Statement.detect("Datum;Částka;Popis\n02.11.2026;-1,00;x\n03.11.2026;-1,00;x\n").spec!!).table
    private fun a(q: String) = Statement.spendQuery(t, q)?.replace(' ', ' ')?.replace(' ', ' ') ?: "null"
    @Test fun merchantsAndBiggest() {
        a("kolik jsem utratil v Lidlu?").let { assertTrue(it, it.contains("**−1 200,50 Kč**") && it.contains("2 platby") && it.contains("LIDL")) }
        a("kolik jsem zaplatil za Netflix").let { assertTrue(it, it.contains("**−518,00 Kč**") && it.contains("2 platby")) }
        a("kolik jsem v listopadu utratil v lidlu").let { assertTrue(it, it.contains("listopad 2026") && it.contains("**−200,50 Kč**")) }
        a("jaká byla moje největší platba?").let { assertTrue(it, it.contains("Najem byt") && it.contains("−12 500,00") && it.indexOf("Najem") < it.indexOf("ALZA")) }
        a("co jsem nejvíc zaplatil v říjnu").let { assertTrue(it, it.contains("LIDL") && !it.contains("Najem")) }
        // neznámé zůstává modelu
        org.junit.Assert.assertEquals("null", a("kolik jsem utratil za ponožky"))
    }
    /** Noc 30. 11.: „mimo jídlo / kromě Netflixu / bez nájmu“ vracelo právě tu VYLOUČENOU část (opačný význam). */
    @Test fun exclusionMeansEverythingElse() {
        a("kolik jsem utratil mimo jídlo").let { assertTrue(it, it.contains("**−16 418,00 Kč**") && it.contains("4 platby") && !it.contains("−1 200,50 Kč**")) }
        a("kolik jsem utratil kromě Netflixu").let { assertTrue(it, it.contains("**−17 100,50 Kč**") && it.contains("4 platby")) }
        a("kolik jsem v listopadu utratil bez nájmu").let { assertTrue(it, it.contains("listopad 2026") && it.contains("**−3 859,50 Kč**") && it.contains("3 platby")) }
        // bez vyloučení beze změny
        a("kolik jsem utratil za jídlo").let { assertTrue(it, it.contains("−1 200,50 Kč**")) }
    }
    /** Noc 30. 11.: dva měsíce v jedné otázce vracely jen první měsíc (tichá chybná odpověď). */
    @Test fun twoMonthsAnswerBothAndCompare() {
        a("kolik jsem utratil za jídlo v říjnu a v listopadu").let { assertTrue(it, it.contains("říjen 2026") && it.contains("−1 000,00") && it.contains("listopad 2026") && it.contains("−200,50")) }
        a("o kolik víc jsem utratil v listopadu než v říjnu").let { assertTrue(it, it.contains("−1 259,00") && it.contains("−16 359,50") && it.contains("15 100,50 Kč** víc")) }
        // jeden měsíc beze změny
        a("kolik jsem utratil v říjnu").let { assertTrue(it, it.contains("**−1 259,00 Kč**") && !it.contains("listopad")) }
    }
    /** Noc 30. 11.: „o víkendu / ve všední dny“ se ignorovalo a vracela se útrata za celé období. */
    @Test fun weekendAndWeekdays() {
        a("kolik jsem utratil o víkendu").let { assertTrue(it, it.contains("o víkendu") && it.contains("**−259,00 Kč**") && it.contains("1 platba")) }
        a("kolik jsem utratil ve všední dny").let { assertTrue(it, it.contains("ve všední dny") && it.contains("**−17 359,50 Kč**") && it.contains("5 plateb")) }
        a("kolik jsem v říjnu utratil o víkendu").let { assertTrue(it, it.contains("Ve výpisu") && it.contains("říjen 2026")) }
    }
    /** Noc 30. 11.: krátká navazující otázka převezme z předchozí filtry, které sama nemění (měsíc, víkend, vyloučení, předmět). */
    @Test fun followUpKeepsEarlierFilters() {
        fun f(q: String, prev: String) = Statement.spendQuery(t, q, prev)?.replace('\u00A0', ' ')?.replace('\u202F', ' ') ?: "null"
        f("a o víkendu?", "kolik jsem utratil v listopadu").let { assertTrue(it, it.contains("listopad 2026 o víkendu") && it.contains("**−259,00 Kč**")) }
        f("a mimo jídlo?", "kolik jsem utratil za jídlo").let { assertTrue(it, it.contains("**−16 418,00 Kč**")) }
        f("a v listopadu?", "kolik jsem utratil kromě Netflixu").let { assertTrue(it, it.contains("listopad 2026") && it.contains("**−16 100,50 Kč**") && it.contains("3 platby")) }
        f("a minulý měsíc?", "kolik jsem utratil v listopadu").let { assertTrue(it, it.contains("říjen 2026") && it.contains("**−1 259,00 Kč**")) }
        f("a v říjnu?", "kolik jsem utratil za jídlo").let { assertTrue(it, it.contains("říjen 2026") && it.contains("**−1 000,00 Kč**")) }
        // nový filtr téhož druhu nahrazuje starý
        f("a v říjnu?", "kolik jsem utratil v listopadu").let { assertTrue(it, it.contains("říjen 2026") && !it.contains("listopad")) }
    }
    /** Noc 1. 12.: měna („v eurech“) není předmět útraty – nepatří do „jak jsem pochopila“ ani do přenášených filtrů. */
    @Test fun currencyIsNotASubject() {
        org.junit.Assert.assertEquals("„o víkendu“", Statement.understood("kolik jsem utratil o víkendu v eurech"))
        org.junit.Assert.assertEquals("„v říjnu“, „o víkendu“ (navazuje na předchozí otázku)", Statement.understood("a v říjnu?", "kolik jsem utratil o víkendu v dolarech"))
        org.junit.Assert.assertEquals("„za jídlo“", Statement.understood("kolik jsem utratil za jídlo"))
    }
    /** Den 1. 12.: relativní dny („včera“, „v neděli“, „tento / minulý týden“, „posledních 7 dní“) – dřív celý výpis nebo nic. */
    @Test fun relativeDaysUseToday() {
        val today = java.time.LocalDate.of(2026, 11, 19)  // čtvrtek
        fun f(q: String) = Statement.spendQuery(t, q, null, today)?.replace('\u00A0', ' ')?.replace('\u202F', ' ') ?: "null"
        f("kolik jsem utratil včera").let { assertTrue(it, it.contains("včera (18. 11.)") && it.contains("**−3 400,00 Kč**")) }
        f("kolik jsem utratil tento týden").let { assertTrue(it, it.contains("tento týden") && it.contains("**−3 400,00 Kč**")) }
        f("kolik jsem utratil minulý týden").let { assertTrue(it, it.contains("minulý týden") && it.contains("**−259,00 Kč**")) }
        f("kolik jsem utratil v neděli").let { assertTrue(it, it.contains("v neděli (15. 11.)") && it.contains("**−259,00 Kč**")) }
        f("kolik jsem utratil za posledních 7 dní").let { assertTrue(it, it.contains("posledních 7 dní") && it.contains("**−3 659,00 Kč**")) }
        f("kolik jsem utratil dnes").let { assertTrue(it, it.contains("Ve výpisu nejsou žádné pohyby") && it.contains("dnes (19. 11.)")) }
        // bez dnešního data (volání bez kontextu) beze změny
        org.junit.Assert.assertEquals("null", Statement.spendQuery(t, "kolik jsem utratil za posledních 7 dní")?.let { "x" } ?: "null")
    }
    /** Den 1. 12. (K4/K5): relativní dny jsou OBDOBÍ jako měsíc – „proč?“ je jmenuje, navazující otázka je převezme, nový měsíc / den je nahradí. */
    @Test fun relativeDaysAreAPeriodInFollowUpAndWhy() {
        org.junit.Assert.assertEquals("„včera“", Statement.understood("kolik jsem utratil včera"))
        org.junit.Assert.assertEquals("„minulý týden“, „za jídlo“ (navazuje na předchozí otázku)", Statement.understood("a za jídlo?", "kolik jsem utratil minulý týden"))
        org.junit.Assert.assertEquals("„v říjnu“ (navazuje na předchozí otázku)", Statement.understood("a v říjnu?", "kolik jsem utratil včera"))
        val today = java.time.LocalDate.of(2026, 11, 19)
        Statement.spendQuery(t, "a za jídlo?", "kolik jsem utratil minulý týden", today)!!.let { assertTrue(it, it.contains("minulý týden")) }
    }
    /** Den 1. 12.: explicitní rozsah dat („od 15. listopadu“, „od 1. 11. do 15. 11.“) – dřív číslo v otázce výpis vypnulo (bez modelu nic). */
    @Test fun explicitDateRange() {
        val today = java.time.LocalDate.of(2026, 11, 19)
        fun f(q: String) = Statement.spendQuery(t, q, null, today)?.replace('\u00A0', ' ')?.replace('\u202F', ' ') ?: "null"
        f("kolik jsem utratil od 15. listopadu").let { assertTrue(it, it.contains("od 15. 11. do 19. 11.") && it.contains("**−3 659,00 Kč**")) }
        f("kolik jsem utratil od 1. 11. do 15. 11.").let { assertTrue(it, it.contains("od 1. 11. do 15. 11.") && it.contains("**−12 959,50 Kč**")) }
        f("kolik jsem utratil do 10. 11.").let { assertTrue(it, it.contains("do 10. 11.") && it.contains("**−13 959,50 Kč**")) }
        // výpočet s vlastním číslem dál není dotaz na výpis
        org.junit.Assert.assertEquals("null", f("kolik bych utratil, kdybych platil 500 Kč denně"))
    }
    /** Den 1. 12.: v pondělí „tento týden (16. 11.–16. 11.)“ – jednodenní rozsah jen jedním datem. */
    @Test fun oneDayRangeLabel() {
        val r = Statement.spendQuery(t, "kolik jsem utratil tento týden", null, java.time.LocalDate.of(2026, 11, 16))!!
        assertTrue(r, r.contains("tento týden (16. 11.)") && !r.contains("16. 11.–16. 11."))
        assertTrue(Statement.spendQuery(t, "kolik jsem utratil za posledních 1 dní", null, java.time.LocalDate.of(2026, 11, 16))!!.contains("(16. 11.)"))
    }
}
