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
                    val prev: String? = null,
                    /** Příloha zprávy: název a text čtený až při potřebě (PDF/OCR je drahé) – pro „shrň“ / „o čem to je?“. */
                    val attachment: Attachment? = null,
                    /** Paměť uživatele jako schopnost obratu (instance žije v aplikaci): otázka → odpověď z uloženého údaje, nebo null. */
                    val recall: ((String) -> String?)? = null,
                    /** Tabulka posledního výsledku TÉTO konverzace (zpracovaný výpis) – pro „kolik jsem utratil za jídlo?“. */
                    val table: cz.axiom.vega.core.Value.Table? = null,
                    /** Předchozí rozhodnutí jádra v TÉTO konverzaci (K5) – na „proč?“ ho VEGA vysvětlí. */
                    val last: Answer? = null,
                    /** Kurzovní lístek ČNB jako schopnost obratu (stahuje aplikace, líně – jen když jde o převod měn); null = bez zdroje kurzů. */
                    val rates: (() -> cz.axiom.vega.calc.CnbRates.Table?)? = null,
                    /** Uložená kalkulace tarifu (roční vs. měsíční) s věkem – navázat jen na čerstvou („a když jde vrátit?“). */
                    val tariff: Saved<cz.axiom.vega.core.Econ.Tariff>? = null,
                    /** Uložená kalkulace zisku / bodu zvratu – navázat jen ve stejné konverzaci nebo čerstvě (30 min). */
                    val econ: Saved<cz.axiom.vega.core.Econ.Unit>? = null,
                    /** Obrat patří otevřenému projektu (kalkulace platí pro projekt, ne globálně). */
                    val inProject: Boolean = false,
                    /** Samoúpravy jsou nastavené (GitHub) – jen pak „vylepši se: …“ spustí úpravu aplikace. */
                    val canSelfUpdate: Boolean = false,
                    /** Poslední výsledek TÉTO konverzace je tabulka (export do CSV / Excelu má co uložit). */
                    val resultIsTable: Boolean = false,
                    /** Doklady rozpracovaného hodnocení pravdivosti v této konverzaci (null = žádné). */
                    val evidence: List<cz.axiom.vega.core.Evidence.Doc>? = null,
                    /** Přílohy zprávy jako doklady: počet hned, text až při potřebě (čtení PDF / OCR je drahé). */
                    val attachedDocs: Pair<Int, () -> List<cz.axiom.vega.core.Evidence.Doc>>? = null,
                    /** Kontext routeru záměrů (přílohy, projekt, poslední výsledek…) – s ním je router poslední dovedností jádra. */
                    val routerCtx: cz.axiom.vega.core.Router.Ctx? = null)
    /** Stav uložený aplikací (kalkulace) a jak je starý – jádro samo rozhodne, zda na něj ještě navázat. */
    data class Saved<T>(val value: T, val ageMs: Long, val sameChat: Boolean = false)
    /** Jak aplikace uloží kalkulaci: NONE = nic, PARTIAL = jen údaje (bez zrcadla v paměti), FULL = údaje + konverzace + zrcadlo v Paměti. */
    enum class Save { NONE, PARTIAL, FULL }
    class Attachment(val name: String, val text: () -> String?)

    /** Odkud odpověď pochází – uživatel i deník vidí, proč VEGA odpověděla zrovna takhle. */
    enum class Source(val label: String) { VYPOCET("výpočet"), KALENDAR("kalendář"), NAHODA("náhoda"), RADA("rada – akce mimo VEGA"), MALE_RECI("malé řeči a otázky na VEGA"), VYTAH("výtah z textu"), PAMET("paměť – uložený údaj"), VYPIS("výpis z banky"), VYSVETLENI("vysvětlení předchozí odpovědi"), KURZ("kurz ČNB"), EXPORT("export tabulky do souboru"), KALKULACE("kalkulace uložená v této práci"), MODEL("jazykový model – volná odpověď"), APLIKACE("úprava aplikace VEGA"), DUKAZY("hodnocení doložení z tvých dokladů"), ZAMER("záměr rozpoznaný routerem"), PREHLED("ranní přehled zpráv – RSS bez modelu") }

    sealed interface Decision
    /** Odpověď bez modelu: [text] k zobrazení (i s poznámkou o původu), [skill] kdo odpověděl, [why] proč právě on. */
    data class Answer(val text: String, val skill: String, val source: Source, val why: String) : Decision
    /** Rozhodnutí o AKCI (uložit soubor…): jádro rozhodne co a proč, aplikace jen vykoná a ohlásí skutečný výsledek. */
    data class Act(val action: Action, val skill: String, val source: Source, val why: String) : Decision
    sealed interface Action {
        /** Uložit [table] jako CSV pro český Excel; [base] = základ názvu souboru (vypis / kategorie / pravidelne-platby). */
        data class SaveTable(val table: cz.axiom.vega.core.Value.Table, val base: String) : Action
        /** Uložit stav [json] do přihrádky [slot] (např. „tarif“ pro navázání) a ukázat [text]. */
        data class Remember(val slot: String, val json: String, val text: String) : Action
        /** Kalkulace zisku: ukázat [text] (a kartu z [result]), uložit [unit] podle [save]. */
        data class EconCalc(val unit: cz.axiom.vega.core.Econ.Unit, val result: cz.axiom.vega.core.Econ.UnitResult?, val text: String, val save: Save) : Action
        /** Tabulka zisku pro počty kusů [qtys] z uložené kalkulace (CSV, ověřené zpětným čtením). */
        /** Samoúprava aplikace podle zadání [task] (GitHub větev → CI → podepsané APK). */
        data class SelfUpdate(val task: String) : Action
        /** Uložit otevřený projekt jako rozšíření. */
        data object SaveExtension : Action
        /** Uložit poslední textovou odpověď konverzace jako dokument Word, nebo PDF ([pdf]); bez vhodné odpovědi aplikace pokračuje dál. */
        data class SaveDocument(val pdf: Boolean) : Action
        /** Uložit poslední výsledek (tabulku) této konverzace jako CSV pro Excel. */
        data object ExportResult : Action
        /** Ukázat dnešní ranní přehled zpráv (hotový, jinak ho sestavit stejným kódem jako ráno – RSS bez modelu). */
        data object ShowNews : Action
        /** Záměr rozpoznaný routerem (hledání, rešerše, nástroj, projekt, rozhovor…) – aplikace ho vykoná. */
        data class Route(val intent: cz.axiom.vega.core.Router.Intent) : Action
        /** Hodnocení pravdivosti: [previous] = doklady rozpracovaného hodnocení (null = nové), [added] = nové doklady; aplikace ohodnotí, uloží a ukáže změnu. */
        data class Evidence(val previous: List<cz.axiom.vega.core.Evidence.Doc>?, val added: List<cz.axiom.vega.core.Evidence.Doc>) : Action
        data class EconTable(val unit: cz.axiom.vega.core.Econ.Unit, val qtys: List<Double>) : Action
    }
    /** Jádro nerozhodlo – pokračuje dosavadní cesta v Ops (do dokončení K3). */
    data object Pass : Decision

    interface Skill { val name: String; fun answer(t: Turn): Decision? }

    /** Jediné znění „kurz neznám“ pro všechny dovednosti s kurzem (30. 11.: byla čtyři různá – rozhodovací tabulka i uživatel je brali jinak). */
    internal fun rateUnknown(code: String, airgap: Boolean, tail: String) = cz.axiom.vega.calc.CnbRates.unknown(code, airgap, tail)

    /** Pořadí je jediné a popsané: vysvětlení (jen na „proč?“ po odpovědi jádra), výpis v měně (kombinace výpis + kurz, K6), výpis (jen s tabulkou z této konverzace), export výpisu (akce, vykoná aplikace), paměť (vlastní údaj má přednost), navazující otázka a navazující výpočet (jen s předchozí zprávou), důkazy (≥ 2 doklady), samoúprava a rozšíření (akce, jen s GitHubem / v projektu), výtah (jen bez modelu, před výpočty – „shrň: 2 + 2 …“ je výtah), výpočet v měně (K6: součet + kurz), rada k akci telefonu (jinak by „zavolej v 7“ šlo do výpočtu času), kurz ČNB (jen se zdrojem kurzů, před kalkulačkou), součin, bod zvratu, tarif, uložení odpovědi jako dokumentu a export výsledku (před routerem), pak výpočty, pak malé řeči (jen bez modelu), nakonec router záměrů (jen s kontextem routeru) – i rozhovor s modelem je jeho záměr. */
    val skills: List<Skill> = listOf(explain, statementInCurrency, resultInCurrency, statementCalc, statement, export, memory, ageFromMemory, followUp, followUpCalc, evidence, selfUpdate, extension, phone, digest, calcInCurrency, rate, product, breakEven, tariff, document, resultExport, news, quick, smallTalk, router)

    /** [only] = jen vybrané dovednosti (před routerem běží jen „navazující otázka“, ať se nemění směrování ostatních zpráv). */
    /** [onError] = pád dovednosti (K5): obrat pokračuje další dovedností, ale pád se ohlásí (deník), neztratí se. */
    fun decide(t: Turn, only: Set<String>? = null, onError: ((String, Throwable) -> Unit)? = null): Decision {
        for (s in skills) if (only == null || s.name in only)
            runCatching { s.answer(t) }.onFailure { e -> runCatching { onError?.invoke(s.name, e) } }.getOrNull()?.let { return it } // pád dovednosti = další dovednost, ne pád obratu
        return Pass
    }
}
