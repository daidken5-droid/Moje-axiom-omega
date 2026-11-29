package cz.axiom.vega.mind

import cz.axiom.vega.calc.NameDays
import cz.axiom.vega.calc.Quick
import cz.axiom.vega.calc.SmallTalk

/**
 * KOGNITIVNÍ JÁDRO VEGA (K2, 29. 11. – docs/vega/SOUDRZNOST.md). Jediné místo, které z obratu rozhovoru rozhodne, kdo odpoví bez modelu.
 * Dřív: samostatné reflexy rozeseté v Ops (17 rozhodovacích míst, pořadí nikde nepopsané). Teď: uspořádaný seznam dovedností,
 * každé rozhodnutí nese zdroj a důvod (pro deník i test), pád jedné dovednosti obrat nezabije. Další dovednosti přibývají přesunem
 * z Ops (K3), ne vedle něj.
 */
object Mind {
    /** Obrat rozhovoru, jak ho vidí jádro (K4 ho rozšíří o předchozí otázku, poslední výsledek a přílohu). */
    data class Turn(val text: String, val now: java.time.ZonedDateTime = java.time.ZonedDateTime.now(),
                    /** Není čím odpovědět modelem (Bez sítě / žádný klíč) – zapne dovednosti, které jinak nechávají řeč modelu. */
                    val noModel: Boolean = false, val airgap: Boolean = false,
                    /** Předchozí zpráva uživatele v této konverzaci (K4) – pro navazující otázky „a zítra?“, „a Pavel?“. */
                    val prev: String? = null)

    /** Odkud odpověď pochází – uživatel i deník vidí, proč VEGA odpověděla zrovna takhle. */
    enum class Source(val label: String) { VYPOCET("výpočet"), KALENDAR("kalendář"), NAHODA("náhoda"), RADA("rada – akce mimo VEGA"), MALE_RECI("malé řeči a otázky na VEGA") }

    sealed interface Decision
    /** Odpověď bez modelu: [text] k zobrazení (i s poznámkou o původu), [skill] kdo odpověděl, [why] proč právě on. */
    data class Answer(val text: String, val skill: String, val source: Source, val why: String) : Decision
    /** Jádro nerozhodlo – pokračuje dosavadní cesta v Ops (do dokončení K3). */
    data object Pass : Decision

    interface Skill { val name: String; fun answer(t: Turn): Answer? }

    /** Telefonní akce, které VEGA nedělá (volat, budík, hudba…) – poctivá rada, nic se nespustí. */
    private val phone = object : Skill {
        override val name = "telefon"
        override fun answer(t: Turn) = SmallTalk.phoneAction(t.text)?.let { Answer(it, name, Source.RADA, "požadavek na akci telefonu, kterou VEGA neumí") }
    }

    /** Přesné výpočty, data, převody, kalendář a jmeniny, náhoda (Quick, QuickDays, QuickMore). */
    private val quick = object : Skill {
        override val name = "rychlé výpočty"
        override fun answer(t: Turn): Answer? {
            val a = Quick.answer(t.text, t.now) ?: return null
            val text = Quick.withNote(a)
            val src = when { a.contains(NameDays.SOURCE) || a.contains("den volna") || a.contains("státní svátek") -> Source.KALENDAR
                text.contains("náhodně v telefonu") -> Source.NAHODA; else -> Source.VYPOCET }
            return Answer(text, name, src, "přesná odpověď vlastním kódem, bez modelu")
        }
    }

    /** „a zítra?“ / „a v květnu?“ / „a Pavel?“ po otázce na jmeniny či svátky – doplní ji na plný dotaz a spočítá. */
    private val followUp = object : Skill {
        override val name = "navazující otázka"
        override fun answer(t: Turn): Answer? {
            val prev = t.prev ?: return null
            if (t.text.length > 30) return null
            val full = cz.axiom.vega.calc.QuickDays.followUp(prev, t.text) ?: return null
            val a = Quick.answer(full, t.now) ?: return null
            return Answer(Quick.withNote(a), name, Source.KALENDAR, "krátká otázka navazuje na předchozí: „${full}“")
        }
    }

    /** Pozdravy, poděkování, otázky na VEGA, povely („/new“, „co umíš“) – jen bez modelu; s modelem je to jeho rozhovor. */
    private val smallTalk = object : Skill {
        override val name = "malé řeči"
        override fun answer(t: Turn) = if (!t.noModel) null else SmallTalk.answer(t.text, t.airgap)?.let { Answer(it, name, Source.MALE_RECI, "bez modelu: známá věta nebo otázka na VEGA") }
    }

    /** Pořadí je jediné a popsané: navazující otázka (jen s předchozí zprávou), rada k akci telefonu (jinak by „zavolej v 7“ šlo do výpočtu času), pak výpočty, nakonec malé řeči (jen bez modelu). */
    val skills: List<Skill> = listOf(followUp, phone, quick, smallTalk)

    /** [only] = jen vybrané dovednosti (před routerem běží jen „navazující otázka“, ať se nemění směrování ostatních zpráv). */
    fun decide(t: Turn, only: Set<String>? = null): Decision {
        for (s in skills) if (only == null || s.name in only) runCatching { s.answer(t) }.getOrNull()?.let { return it } // pád dovednosti = další dovednost, ne pád obratu
        return Pass
    }
}
