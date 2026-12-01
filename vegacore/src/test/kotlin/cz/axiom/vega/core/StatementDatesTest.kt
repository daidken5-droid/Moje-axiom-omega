package cz.axiom.vega.core
import org.junit.Test
/** Noční kolo N6: 17 tvarů data z výpisů; dřív selhalo 4 („2 lis 2026“, „02-Nov-2026“, „Nov 2, 2026“, „2 Nov 2026“). */
class StatementDatesTest { @Test fun seventeenShapes() {
    listOf("02.11.2026", "2.11.2026", "2. 11. 2026", "02.11.26", "2026-11-02", "2026-11-02 10:12:33", "2026-11-02T10:12:33Z", "02-11-2026", "02/11/2026", "2026/11/02",
        "02.11.2026 10:15", "2 lis 2026", "2. listopadu 2026", "02-Nov-2026", "Nov 2, 2026", "2 Nov 2026", "02.11.2026 0:00:00").forEach { org.junit.Assert.assertEquals(it, "2026-11-02", CzNum.date(it)) }
    listOf("20261102", "20261332", "12345678", "2 xyz 2026", "Foo 2, 2026", "99999999").forEach { org.junit.Assert.assertNull(it, CzNum.date(it)) }
} }

/** Den 1. 12.: americký export (měsíc/den/rok) – „11/02/2026“ se tiše četlo jako 11. února, „11/15/2026“ selhalo. O pořadí rozhoduje celý sloupec. */
class StatementUsDatesTest {
    @Test fun monthFirstColumnIsDetectedAsWhole() {
        val csv = "Date,Description,Amount\n11/02/2026,BILLA,-1250.00\n11/15/2026,SALARY,30000.00\n"
        val d = Statement.detect(csv); val r = Statement.process(csv, d.spec!!)
        org.junit.Assert.assertEquals(listOf("2026-11-02", "2026-11-15"), r.table.rows.map { it[0] })
        org.junit.Assert.assertTrue(r.failed.toString(), r.failed.isEmpty())
        org.junit.Assert.assertTrue(d.warnings.toString(), d.warnings.any { it.contains("měsíc/den/rok") })
        // evropský tvar beze změny (15/11 = 15. listopadu), dvojznačný sloupec zůstává den/měsíc
        val eu = "Datum,Popis,Částka\n15/11/2026,BILLA,-1250.00\n02/11/2026,MZDA,30000.00\n"
        org.junit.Assert.assertEquals(listOf("2026-11-15", "2026-11-02"), Statement.process(eu, Statement.detect(eu).spec!!).table.rows.map { it[0] })
        val amb = "Datum,Popis,Částka\n02/11/2026,BILLA,-1250.00\n"
        org.junit.Assert.assertEquals(listOf("2026-11-02"), Statement.process(amb, Statement.detect(amb).spec!!).table.rows.map { it[0] })
    }
}
