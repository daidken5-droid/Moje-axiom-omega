package cz.axiom.vega.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Den 24. 11., kolo 1: výpis z banky v PDF (text z PdfBox) → tabulka. Dřív „PDF spočítat neumím, stáhni CSV“. */
class PdfStatementTest {
    private fun run(txt: String): Statement.Result { val c = Statement.fromPdfText(txt)!!; return Statement.process(c.csv, Statement.detect(c.csv).spec!!) }

    @Test fun signedAmountsOneColumn() {
        val txt = """Komerční banka, a.s.      Výpis z účtu č. 123-456789/0100
            |Období: 01.11.2026 – 30.11.2026
            |Datum  Popis transakce                     Částka
            |02.11.2026  Platba kartou ALBERT PRAHA 4   -489,90 CZK
            |05.11.2026  Příchozí platba ZAMESTNAVATEL S.R.O.   35 000,00 CZK
            |07.11.2026  Trvalý příkaz NÁJEM BYT      -12 500,00 CZK
            |Strana 1/1""".trimMargin()
        val r = run(txt)
        assertEquals(3, r.ok); assertEquals(35000.0, r.income, 0.001); assertEquals(-12989.9, r.expense, 0.001)
        assertTrue(r.table.rows[0][3].contains("ALBERT"))
    }

    @Test fun amountAndRunningBalanceColumns() {
        // pohyb + průběžný zůstatek: bez kontroly návaznosti by se sčítal zůstatek
        val txt = """Datum   Popis   Částka   Zůstatek
            |01.11.2026  Počáteční zůstatek
            |03.11.2026  ČEZ záloha   -1 250,00   8 750,00
            |10.11.2026  Mzda   30 000,00   38 750,00
            |12.11.2026  Lidl   -312,40   38 437,60
            |20.11.2026  Výběr z bankomatu   -2 000,00   36 437,60""".trimMargin()
        val c = Statement.fromPdfText(txt)!!
        assertTrue(c.notes.toString(), c.notes.any { it.contains("návazností sedí") })
        val r = run(txt); assertEquals(4, r.ok); assertEquals(30000.0, r.income, 0.001); assertEquals(-3562.4, r.expense, 0.001)
    }

    @Test fun unsignedAmountsSignFromBalance() {
        val txt = """02.11.2026  Albert  -500,00  9 500,00
            |04.11.2026  Vratka  200,00  9 700,00
            |06.11.2026  Benzina  1 100,00  8 600,00
            |08.11.2026  Lékárna  300,00  8 300,00""".trimMargin()
        val r = run(txt); assertEquals(200.0, r.income, 0.001); assertEquals(-1900.0, r.expense, 0.001)
    }

    @Test fun refusesWhenUnsure() {
        // samé kladné částky bez znaménka i bez zůstatku: nevím, co je výdaj → nic (ne špatné součty)
        assertNull(Statement.fromPdfText("02.11.2026 Albert 500,00\n04.11.2026 Benzina 1 100,00\n06.11.2026 Lékárna 300,00"))
        assertNull(Statement.fromPdfText("Smlouva o nájmu bytu\nPronajímatel: Jan Novák\nNájemné 12 500,00 Kč měsíčně"))
    }

    /** Kolo 2: datum bez roku (rok ze záhlaví) a popis na dvou řádcích. */
    @Test fun dayMonthOnlyAndTwoLineDescriptions() {
        val txt = """Výpis z účtu   Období: 01.11.2026 – 30.11.2026
            |02.11.  Platba kartou            -489,90
            |        ALBERT HYPERMARKET PRAHA 4
            |05.11.  Příchozí platba        35 000,00
            |        Zpráva: MZDA 10/2026
            |07.11.  Trvalý příkaz         -12 500,00
            |Strana 1/2
            |Celkem obrat                  22 010,10""".trimMargin()
        val c = Statement.fromPdfText(txt)!!
        val r = Statement.process(c.csv, Statement.detect(c.csv).spec!!)
        assertEquals(3, r.ok); assertEquals(35000.0, r.income, 0.001); assertEquals(-12989.9, r.expense, 0.001)
        assertEquals("2026-11-02", r.table.rows[0][0])
        assertTrue(r.table.rows[0][3], r.table.rows[0][3].contains("ALBERT HYPERMARKET"))
        assertTrue(r.table.rows[1][3], r.table.rows[1][3].contains("MZDA 10/2026"))
        assertTrue("patička se nepřipojí", r.table.rows.none { it[3].contains("Strana") || it[3].contains("Celkem") })
        // bez roku kdekoli v textu → nepřevádět (nevím, jaký je rok)
        assertNull(Statement.fromPdfText("02.11.  Albert  -489,90\n05.11.  Mzda  35 000,00"))
    }
}

/** Den 1. 12.: PDF výpis s platbou v cizí měně („LIDL BERLIN −12,50 EUR −312,50“) – vzala se původní částka v EUR jako koruny. */
class PdfForeignAmountTest {
    @org.junit.Test fun foreignOriginalThenAccountAmount() {
        val c = Statement.fromPdfText("02.11.2026 LIDL BERLIN -12,50 EUR -312,50\n05.11.2026 MZDA 30 000,00\n")!!
        val r = Statement.process(c.csv, Statement.detect(c.csv).spec!!)
        org.junit.Assert.assertEquals(-312.5, r.expense, 0.001)
        org.junit.Assert.assertTrue(r.table.rows[0].toString(), r.table.rows[0].joinToString().contains("12,50 EUR"))
        // se zůstatkem (3 čísla) beze změny: pohyb = předposlední, zůstatek = poslední
        val b = Statement.fromPdfText("02.11.2026 LIDL BERLIN -12,50 EUR -312,50 4 687,50\n05.11.2026 MZDA 30 000,00 34 687,50\n03.11.2026 BILLA -100,00 34 587,50\n")!!
        org.junit.Assert.assertEquals(-412.5, Statement.process(b.csv, Statement.detect(b.csv).spec!!).expense, 0.001)
    }
}

/** Den 1. 12.: PDF se sloupci Debet / Kredit (částky bez znaménka) – výdaj se počítal jako příjem a k tomu „sedí ✓“. Znaménko z počátečního zůstatku. */
class PdfUnsignedWithOpeningBalanceTest {
    private fun sums(t: String) = Statement.fromPdfText(t)?.let { c -> Statement.process(c.csv, Statement.detect(c.csv).spec!!).let { it.income to it.expense } }
    @org.junit.Test fun openingBalanceGivesSigns() {
        org.junit.Assert.assertEquals(30000.0 to -2000.0, sums("Počáteční zůstatek 5 000,00\nDatum Popis Debet Kredit Zůstatek\n02.11.2026 ALBERT 1 250,00 3 750,00\n05.11.2026 MZDA 30 000,00 33 750,00\n06.11.2026 BILLA 750,00 33 000,00\n"))
        org.junit.Assert.assertEquals(30000.0 to -1250.0, sums("Počáteční zůstatek 5 000,00\n02.11.2026 ALBERT 1 250,00 3 750,00\n05.11.2026 MZDA 30 000,00 33 750,00\n"))
        // bez počátečního zůstatku a bez znamének první řádek ověřit nejde → raději nic, než tiše špatně
        org.junit.Assert.assertNull(sums("02.11.2026 ALBERT 1 250,00 3 750,00\n05.11.2026 MZDA 30 000,00 33 750,00\n"))
        // znaménka v PDF a návaznost beze změny
        org.junit.Assert.assertEquals(30000.0 to -1250.0, sums("02.11.2026 ALBERT -1 250,00 3 750,00\n05.11.2026 MZDA 30 000,00 33 750,00\n"))
    }
}
