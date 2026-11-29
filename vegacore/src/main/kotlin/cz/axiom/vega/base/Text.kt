package cz.axiom.vega.base

import java.text.Normalizer

/** Práce s českým textem: bez diakritiky pro porovnávání, slova pro vyhledávání. */
object Text {
    /** České skloňování po čísle: 1 řádek · 2–4 řádky · 0, 5+ řádků („4 pohybů“ v hlášení laik vidí jako chybu). */
    fun plural(n: Number, one: String, few: String, many: String): String = "$n " + pluralWord(n, one, few, many)
    /** Jen tvar slova (bez čísla): 1 → [one], 2–4 → [few], jinak (0, 5+, záporné) → [many]. Jediné místo pro české tvary podle počtu. */
    fun pluralWord(n: Number, one: String, few: String, many: String): String = when (n.toLong()) { 1L -> one; in 2L..4L -> few; else -> many }
    private val marks = Regex("\\p{Mn}+")
    /** „Příliš žluťoučký“ → „Prilis zlutoucky“ (stejná délka u češtiny, bezpečné pro posuny v textu). Čisté ASCII beze změny a bez normalizace (rychle). */
    // R7 (28. 11.): pevná a úzká mezera (U+00A0, U+202F… z klávesnice nebo kopírování z webu) → obyčejná mezera 1:1. Regex „\\s“ je nebere,
    // takže „co⍽umíš“, „1⍽500 + 300“ nebo „kdo má⍽dnes svátek“ dřív nedostaly žádnou odpověď.
    private fun spaces(s: String) = if (s.none { it in UNI_SPACES }) s else buildString(s.length) { s.forEach { append(if (it in UNI_SPACES) ' ' else it) } }
    private const val UNI_SPACES = "\u00A0\u1680\u2000\u2001\u2002\u2003\u2004\u2005\u2006\u2007\u2008\u2009\u200A\u202F\u205F\u3000"
    fun fold(s: String): String = if (s.all { it.code < 128 }) s else spaces(s).let { sp -> marks.replace(Normalizer.normalize(sp, Normalizer.Form.NFD), "").let { if (it.length == sp.length) it else foldByChar(sp) } }
    private fun foldByChar(s: String): String = buildString(s.length) { s.forEach { c -> append(marks.replace(Normalizer.normalize(c.toString(), Normalizer.Form.NFD), "").firstOrNull() ?: c) } }

    /**
     * Vstup od uživatele před porozuměním (R8, 28. 11.): bez neviditelných znaků z kopírování (nulová mezera, měkký spojovník z Wordu,
     * BOM) a bez uvozovek kolem celé zprávy („kolik je 2+2“). Délku nezachovává – jen na začátek zpracování, ne pro posuny v textu.
     */
    fun clean(raw: String): String {
        var s = raw.replace('\u200B', ' ').replace(INVISIBLE, "").replace(Regex(" {2,}"), " ").trim() // nulová mezera mezi slovy = mezera
        while (s.length >= 2 && s.first() in OPEN_Q && s.last() in CLOSE_Q && s.count { it in OPEN_Q || it in CLOSE_Q } == 2) s = s.substring(1, s.length - 1).trim()
        return s
    }
    private val INVISIBLE = Regex("[\u200C\u200D\u2060\uFEFF\u00AD]")
    private const val OPEN_Q = "\"'„“”‚‘«»"
    private const val CLOSE_Q = "\"'“”‘’«»"

    /**
     * DOTAZ K POROZUMĚNÍ (29. 11.): jedna normalizace pro jádro a dovednosti – bez neviditelných znaků (clean), bez diakritiky,
     * malými písmeny, bez koncové interpunkce (? . ! ,), mezery sjednocené. Dřív ruční kopie v 9 modulech, každá trochu jiná
     * (hlídá západka cohesion.cjs).
     */
    fun query(raw: String): String = fold(clean(raw)).lowercase().trim().trimEnd('?', '.', '!', ',', ' ').replace(Regex("\\s+"), " ")

    /** Klíč pro porovnání (30. 11.): bez diakritiky, malými písmeny, bez okrajových mezer – interpunkci a vnitřní mezery nechává (jména, popisy, hledání). Dřív 10 ručních kopií. */
    fun norm(raw: String): String = fold(raw).lowercase().trim()

    /** Slova (písmena a číslice) delší než [min] znaků, malými písmeny. */
    fun words(s: String, min: Int = 3): List<String> = Regex("[\\p{L}\\p{Nd}]+").findAll(s.lowercase()).map { it.value }.filter { it.length >= min }.toList()
}
