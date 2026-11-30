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

    private val NUM_WORDS: Map<String, Int> = mapOf(
        "nula" to 0, "jedna" to 1, "jeden" to 1, "jedno" to 1, "dva" to 2, "dve" to 2, "dvema" to 2, "dvou" to 2, "tri" to 3, "tremi" to 3, "trech" to 3,
        "ctyri" to 4, "ctyrmi" to 4, "ctyrech" to 4, "pet" to 5, "peti" to 5, "sest" to 6, "sesti" to 6, "sedm" to 7, "sedmi" to 7, "osm" to 8, "osmi" to 8,
        "devet" to 9, "deviti" to 9, "deset" to 10, "deseti" to 10, "jedenact" to 11, "dvanact" to 12, "trinact" to 13, "ctrnact" to 14, "patnact" to 15,
        "sestnact" to 16, "sedmnact" to 17, "osmnact" to 18, "devatenact" to 19, "dvacet" to 20, "tricet" to 30, "ctyricet" to 40, "padesat" to 50,
        "sedesat" to 60, "sedmdesat" to 70, "osmdesat" to 80, "devadesat" to 90, "sto" to 100, "sta" to -100, "ste" to -100, "set" to -100,
        "tisic" to -1000, "tisice" to -1000, "tisicu" to -1000, "tisici" to -1000)

    /**
     * Čísla slovy na číslice (30. 11., návrh soudržnosti ze sondy): „dvanáct krát dvanáct“ → „12 krát 12“, „tři sta“ → „300“,
     * „dvacet pět“ → „25“, „sto děleno čtyřmi“ → „100 děleno 4“. Jeden společný převod pro kalkulačku – ne nová dovednost; ostatní slova beze změny.
     */
    fun numberWords(raw: String): String {
        val words = Regex("\\p{L}+").findAll(raw).toList()
        if (words.isEmpty()) return raw
        val out = StringBuilder(); var pos = 0; var i = 0
        while (i < words.size) {
            if (fold(words[i].value).lowercase() !in NUM_WORDS) { i++; continue }
            var j = i; var total = 0L; var cur = 0L
            while (j < words.size) {
                val v = NUM_WORDS[fold(words[j].value).lowercase()] ?: break
                if (j > i && raw.substring(words[j - 1].range.last + 1, words[j].range.first).isNotBlank()) break  // jen slova oddělená mezerou
                when { v == -100 -> cur = (if (cur == 0L) 1 else cur) * 100
                    v == -1000 -> { total += (if (cur == 0L) 1 else cur) * 1000; cur = 0 }
                    else -> cur += v }
                j++
            }
            out.append(raw, pos, words[i].range.first).append(total + cur); pos = words[j - 1].range.last + 1; i = j
        }
        return out.append(raw.substring(pos)).toString()
    }
}
