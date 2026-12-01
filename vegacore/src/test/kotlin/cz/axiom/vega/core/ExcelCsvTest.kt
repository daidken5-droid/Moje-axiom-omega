package cz.axiom.vega.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExcelCsvTest {
    @Test fun rules() {
        assertEquals(',', ExcelCsv.delimiterOf("vždy používej čárku jako oddělovač v CSV"))
        assertEquals('\t', ExcelCsv.delimiterOf("pro export používej tabulátor"))
        assertNull(ExcelCsv.delimiterOf("nepoužívej středník v exportu"))
        assertNull(ExcelCsv.delimiterOf("desetinná čárka v exportu"))
        assertNull(ExcelCsv.delimiterOf("piju kafe bez cukru"))
        assertEquals(';', ExcelCsv.delimiter(listOf("tady v exportu středník"), listOf("vždy používej čárku v CSV")))
        assertEquals(',', ExcelCsv.delimiter(emptyList(), listOf("vždy používej čárku v CSV")))
        assertEquals(';', ExcelCsv.delimiter(emptyList(), emptyList()))
    }

    @Test fun decimalCommaOnlyForSemicolon() {
        val t = Value.Table(listOf("a"), listOf(listOf("1.05"), listOf("−1 250,50"), listOf("v1.2")))
        assertEquals(listOf("a", "1,05", "-1250,50", "v1.2"), String(ExcelCsv.bytes(t, ';')).removePrefix("﻿").trim().lines().map { it.trim() })
        assertEquals("1.05", String(ExcelCsv.bytes(t, ',')).removePrefix("﻿").lines()[1].trim())
    }
}

/** Den 1. 12.: export s čárkou / tabulátorem nechal zobrazené částky „−1 250,50“ (typografické minus, pevná mezera) jako text – Excel je nesečte. */
class ExcelCsvAmountsTest {
    private val t = Value.Table(listOf("Datum", "Částka", "Popis"), listOf(listOf("2026-11-03", "−1 250,50", "ALBERT"), listOf("2026-11-04", "1250.5", "MZDA"), listOf("2026-11-05", "-ALBERT", "x")))
    private fun rows(d: Char) = String(ExcelCsv.bytes(t, d)).removePrefix("﻿").lines().drop(1).filter { it.isNotBlank() }.map { it.trimEnd('\r') }
    @org.junit.Test fun commaAndTabExportsKeepAmountsNumeric() {
        org.junit.Assert.assertEquals("2026-11-03,-1250.50,ALBERT", rows(',')[0])        // mezinárodní Excel: desetinná tečka
        org.junit.Assert.assertEquals("2026-11-04,1250.5,MZDA", rows(',')[1])
        org.junit.Assert.assertEquals("2026-11-03\t-1250,50\tALBERT", rows('\t')[0])     // tabulátor = český Excel jako středník
        org.junit.Assert.assertEquals("2026-11-04\t1250,5\tMZDA", rows('\t')[1])
        org.junit.Assert.assertEquals("'-ALBERT", rows(',')[2].split(',')[1])            // ochrana proti vzorcům zůstává
    }
}
