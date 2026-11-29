package cz.axiom.vega

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Neděle 29. 11. (dokumentace vs. skutečnost): předávací dokumenty VEGA nesmí odkazovat na kód, který ve VEGA není.
 * Každý `NázevTřídy` / `Třída.metoda` v backtickách musí být deklarovaný ve vega/ nebo vegacore/. PLAN-* jsou deník (historie) – nekontrolují se.
 */
class DocsRealityTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "docs/vega").isDirectory }
    private val docs = listOf("README.md", "PHONE-CHECKLIST.md", "TEST-PLAN-LAIK.md", "AUTONOMIE.md", "SOUDRZNOST.md").map { File(root, "docs/vega/$it") }
    // záměrně neexistující: seznam odstraněného mrtvého kódu v README, názvy souborů, výstup adb
    private val allowed = setOf("configured", "forgetAll", "TempContext", "sameAs", "AUTONOMIE", "SHA256SUMS", "TotalTime")

    private val declared: Set<String> by lazy {
        val rx = Regex("(?:object|class|interface|fun|val|var|typealias)\\s+(?:<[^>]+>\\s*)?(?:[A-Za-z_][\\w.]*\\.)?([A-Za-z_]\\w*)")
        listOf("vega/src/main", "vegacore/src/main", "vega/src/test", "vegacore/src/test").flatMap { File(root, it).walkTopDown().filter { f -> f.extension in setOf("kt", "js") }.toList() }
            .flatMap { f -> f.readText().let { t -> rx.findAll(t).map { it.groupValues[1] } + Regex("function\\s+(\\w+)").findAll(t).map { it.groupValues[1] } } }.toSet()
    }

    @Test fun codeNamesInHandoverDocsExist() {
        val missing = docs.flatMap { d ->
            Regex("`([A-Z][A-Za-z0-9]+)(?:\\.([a-z][A-Za-z0-9]*))?(?:\\(\\))?`").findAll(d.readText()).mapNotNull { m ->
                val (cls, meth) = m.destructured
                when {
                    cls in allowed -> null
                    cls !in declared -> "${d.name}: `$cls`"
                    meth.isNotEmpty() && meth !in setOf("kt", "md", "js") && meth !in declared -> "${d.name}: `$cls.$meth`"
                    else -> null
                }
            }.toList()
        }.distinct()
        assertTrue(missing.isEmpty(), "dokumentace odkazuje na kód, který ve VEGA není: $missing")
    }

    @Test fun architectureMatchesBuild() {
        val build = File(root, "vega/build.gradle.kts").readText() + File(root, "vegacore/build.gradle.kts").readText()
        val readme = File(root, "docs/vega/README.md").readText()
        if (!build.contains("project(\":core\")")) assertTrue(!Regex("(?m)^:core\\s").containsMatchIn(readme) && !readme.contains("z `:core`"),
            "README tvrdí, že VEGA používá AVIOR :core, ale vega ani vegacore na :core nezávisí")
    }

    /** Ve sloupci „Očekávání“ checklistu pro telefon: text v uvozovkách = co má tester na displeji uvidět → musí ho aplikace opravdu ukázat. */
    @Test fun phoneChecklistExpectsRealTexts() {
        val ui = listOf("vega/src/main", "vegacore/src/main").flatMap { File(root, it).walkTopDown().filter { f -> f.extension in setOf("kt", "js", "html") }.toList() }
            .joinToString("\n") { it.readText() }.lowercase()
        val missing = File(root, "docs/vega/PHONE-CHECKLIST.md").readLines().filter { it.startsWith("| ") && it.count { c -> c == '|' } >= 4 }.flatMap { row ->
            val expect = row.split('|').getOrNull(3).orEmpty()
            Regex("„([^“]{3,60})“").findAll(expect).map { it.groupValues[1] }.filter { q -> q.lowercase() !in ui }
                .map { "řádek ${row.split('|')[1].trim()}: „$it“" }.toList()
        }
        assertTrue(missing.isEmpty(), "checklist čeká texty, které aplikace neukazuje: $missing")
    }

    /** AUTONOMIE.md (neděle 29. 11.): čísla v popisu signálů musí sedět s kódem (dřív „do 60 s“, kód 90 s). */
    @Test fun autonomyNumbersMatchCode() {
        val doc = File(root, "docs/vega/AUTONOMIE.md").readText()
        val s = cz.axiom.vega.core.SelfTune.REPHRASE_WINDOW_MS / 1000
        assertTrue(doc.contains("přeformulovaný dotaz do $s s"), "AUTONOMIE.md má mít „přeformulovaný dotaz do $s s“")
        assertTrue(!doc.contains("posledních 3 souborech"), "postup se po změně na 3 souborech znovu nespouští – v kódu to není")
    }
}
