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
    private fun rateUnknown(code: String, airgap: Boolean, tail: String) = cz.axiom.vega.calc.CnbRates.unknown(code, airgap, tail)

    /** Telefonní akce, které VEGA nedělá (volat, budík, hudba…) – poctivá rada, nic se nespustí. */
    private val phone = object : Skill {
        override val name = "telefon"
        override fun answer(t: Turn) = SmallTalk.phoneAction(t.text)?.let { Answer(it, name, Source.RADA, "požadavek na akci telefonu, kterou VEGA neumí") }
    }

    /** Přesné výpočty, data, převody, kalendář a jmeniny, náhoda (Quick, QuickDays, QuickMore). */
    private val quick = object : Skill {
        override val name = "rychlé výpočty"
        override fun answer(t: Turn): Answer? {
            // čísla slovy („dvanáct krát dvanáct“) jen jako záloha: stejná kalkulačka nad převedeným textem
            val a = Quick.answer(t.text, t.now) ?: cz.axiom.vega.base.Text.numberWords(t.text).takeIf { it != t.text }?.let { Quick.answer(it, t.now) } ?: return null
            val text = Quick.withNote(a)
            val src = when { a.contains(NameDays.SOURCE) || a.contains("den volna") || a.contains("státní svátek") -> Source.KALENDAR
                text.contains("náhodně v telefonu") -> Source.NAHODA; else -> Source.VYPOCET }
            return Answer(text, name, src, "přesná odpověď vlastním kódem, bez modelu")
        }
    }

    /** „cena 250, náklad na kus 150, fixní 8000, 60 kusů“, opravy („spletl jsem se, fixní jsou 7 000“), trvání na svém, tabulka pro počty kusů. */
    private val breakEven = object : Skill {
        override val name = "bod zvratu"
        private val FRESH_MS = 30 * 60_000L
        private fun act(a: Action, why: String) = Act(a, name, Source.KALKULACE, why)
        private fun diff(a: cz.axiom.vega.core.Econ.Unit, b: cz.axiom.vega.core.Econ.Unit) = listOf(
            "cena" to (a.price to b.price), "variabilní náklad" to (a.variable to b.variable), "fixní náklady" to (a.fixed to b.fixed), "kusy" to (a.qty to b.qty))
            .filter { it.second.first != it.second.second }
            .joinToString(", ") { (k, v) -> "$k ${v.first?.let { cz.axiom.vega.core.Econ.plainKc(it) } ?: "?"} → ${v.second?.let { cz.axiom.vega.core.Econ.plainKc(it) } ?: "?"}" }
        override fun answer(t: Turn): Decision? {
            val e = cz.axiom.vega.core.Econ
            // uložená kalkulace platí jen ve STEJNÉ konverzaci nebo čerstvě (dřív: za týden v jiném chatu „ne, vlastně 2 lístky za 300“ → oprava staré kalkulace)
            val econ = t.econ?.takeIf { it.sameChat || it.ageMs < FRESH_MS }?.value
            if (e.isUnitQuestion(t.text) && !(econ != null && e.isUnitCorrection(t.text) && e.parseUnit(t.text).let { listOfNotNull(it.price, it.variable, it.fixed).size < 2 })) {
                val u0 = e.parseUnit(t.text)
                // „a kdyby cena byla 150?“ s uloženou kalkulací: doplnit chybějící údaje z ní (a nikdy ji nepřepsat neúplnými daty)
                val u = if (e.unitAnswer(u0) == null && econ != null) econ.merge(u0) else u0
                val res = e.unitAnswer(u, e.claim(t.text))
                    ?: return act(Action.EconCalc(u, null, "Chybí mi ${listOfNotNull("cena".takeIf { u.price == null }, "variabilní náklad na kus".takeIf { u.variable == null }, "fixní náklady".takeIf { u.fixed == null }).joinToString(" a ")} – napiš ${if (u.price == null && u.variable == null) "je" else "ho"} a spočítám zisk i bod zvratu.", Save.PARTIAL), "výpočet zisku – chybí údaj")
                return act(Action.EconCalc(u, res, res.text, Save.FULL), "otázka na zisk / bod zvratu s cenou a náklady")
            }
            if (econ == null) return null
            if (e.isTableRequest(t.text)) return act(Action.EconTable(econ, e.qtyList(t.text)), "tabulka zisku pro počty kusů z uložené kalkulace")
            if (e.isUnitCorrection(t.text)) {
                val u = econ.merge(e.parseUnit(t.text))
                val text = e.unitAnswer(u)?.let { "Přepočteno s opravou (${diff(econ, u)}${if (t.inProject) ", platí pro tento projekt" else ""}). " + it.text } ?: "Uloženo; ještě chybí údaj pro výpočet."
                return act(Action.EconCalc(u, e.unitAnswer(u), text, Save.FULL), "oprava údaje uložené kalkulace")
            }
            if (e.isInsisting(t.text) && e.claim(t.text) != 0 || e.isInsisting(t.text) && Regex("(?iu)plus|zisk|vyděl|ztrát").containsMatchIn(t.text))
                e.unitAnswer(econ, e.claim(t.text).takeIf { it != 0 } ?: 1, insisting = true)?.let { return act(Action.EconCalc(econ, it, it.text, Save.NONE), "trvání na svém bez nových údajů – závěr se nemění") }
            return null
        }
    }

    /** „Vyplatí se roční tarif za 2 400 Kč oproti 250 Kč měsíčně?“ + navázání na čerstvou kalkulaci (30 min, s číslem / měsíci / tarifem). */
    private val tariff = object : Skill {
        override val name = "tarif"
        private val FRESH_MS = 30 * 60_000L
        override fun answer(t: Turn): Decision? {
            val e = cz.axiom.vega.core.Econ
            val q = e.isTariffQuestion(t.text)
            val saved = t.tariff?.takeIf { it.ageMs < FRESH_MS && Regex("(?iu)\\d|měsíc|tarif").containsMatchIn(t.text) }?.value
            val follow = saved != null && (Regex("(?iu)tarif|ročn|předplat|členst|vrát|refund|poměrn|závaz|výpověd").containsMatchIn(t.text) ||
                Regex("(?iu)(používat|platit|potřebovat)\\s+(ho|to|je)?\\s*\\d+\\s*měsíc").containsMatchIn(t.text))
            if (!q && !follow) return null
            val tf = e.parseTariff(t.text, if (q && Regex("\\d").containsMatchIn(t.text)) null else t.tariff?.value) ?: return null
            return Act(Action.Remember("tarif", tf.json(), e.tariffAnswer(tf)), name, Source.KALKULACE,
                if (q) "otázka roční vs. měsíční platba" else "navazuje na kalkulaci tarifu z posledních 30 minut")
        }
    }

    /** „ulož to do Wordu“, „převeď to jako PDF“ po textové odpovědi (dopis, e-mail, plán); tabulka a výpis jdou exportem tabulky. */
    private val document = object : Skill {
        override val name = "dokument"
        private val cmd = Regex("(?iu)(?<!\\p{L})(ulož|uložit|exportuj|převeď|dej|udělej|vytvoř|stáhni|chci)(?!\\p{L}).{0,30}(?<!\\p{L})(word\\p{L}*|docx|pdf\\p{L}*|dokument\\p{L}*)(?!\\p{L})")
        override fun answer(t: Turn): Decision? = if (!cmd.containsMatchIn(t.text) || Regex("(?iu)tabulk|csv|excel|výpis").containsMatchIn(t.text)) null
            else Act(Action.SaveDocument(Regex("(?i)pdf").containsMatchIn(t.text)), name, Source.EXPORT, "pokyn uložit poslední odpověď jako dokument")
    }

    /** „ulož to jako csv“, „exportuj výsledek do excelu“ – zobrazená tabulka této konverzace; „vytvoř mi tabulku na svatbu“ je nová tabulka. */
    private val resultExport = object : Skill {
        override val name = "export výsledku"
        private val cmd = Regex("(?iu)(?<!\\p{L})(ulož|exportuj|stáhni|vytvoř|dej mi|zkus)(?!\\p{L}).{0,40}(?<!\\p{L})(csv|excel|export|tabulk)")
        private val code = Regex("(?iu)\\.(js|kt|py|java|ts|json)(?!\\p{L})|funkc|soubor \\S+\\.")
        private val newTable = Regex("(?iu)tabulk\\p{L}*\\s+(na |pro |s |kde |o |do které |(?!(?:z|ze|toho|jako|do|v|ve|csv|excel)(?!\\p{L}))\\p{L}{3,})")
        private val refers = Regex("(?iu)z toho|výsled|výpis|tohle|tuhle|tu tabulk|tuto")
        override fun answer(t: Turn): Decision? {
            if (!t.resultIsTable || !cmd.containsMatchIn(t.text)) return null
            if (t.inProject && code.containsMatchIn(t.text)) return null
            if (newTable.containsMatchIn(t.text) && !refers.containsMatchIn(t.text)) return null
            return Act(Action.ExportResult, name, Source.EXPORT, "pokyn uložit tabulku zobrazenou v této konverzaci")
        }
    }

    /** „co je nového“, „ukaž ranní přehled“, „zprávy“ – hlavní cesta „Každý den“ z chatu (dřív rozhovor s modelem bez živých dat). */
    private val news = object : Skill {
        override val name = "přehled zpráv"
        private val ask = Regex("^(co je (dnes )?noveho|co se (dnes|vcera) stalo|(jake|jaky) (jsou |je )?(dnesni |ranni )?(zpravy|prehled( zprav)?)|((ukaz|posli|dej)( mi)? )?(dnesni |ranni )?(prehled zprav|ranni prehled|zpravy|prehled)|dnesni zpravy)$")
        override fun answer(t: Turn): Decision? = if (ask.matches(cz.axiom.vega.base.Text.query(t.text))) Act(Action.ShowNews, name, Source.PREHLED, "žádost o dnešní zprávy – ranní přehled z RSS, bez modelu") else null
    }

    /** „kolik je 5 × 250 Kč“, „17 * 23“ – součin (i s měnou/kusy) rozhoduje už před routerem (dřív reflex Econ.simpleProduct v Ops.decide, bez poznámky o původu). */
    private val product = object : Skill {
        override val name = "součin"
        override fun answer(t: Turn): Answer? {
            val p = cz.axiom.vega.core.Econ.simpleProduct(t.text) ?: return null
            val text = Quick.answer(t.text, t.now) ?: p  // stejné znění jako kalkulačka v jiných cestách; s jednotkou („1 250 Kč“) jen součin
            return Answer(Quick.withNote(text), name, Source.VYPOCET, "součin dvou čísel, spočítaný přesně vlastním kódem")
        }
    }

    /** „proč?“, „jak jsi na to přišel?“, „odkud to víš?“ hned po odpovědi jádra – kdo odpověděl, z jakého zdroje a proč (K5). */
    private val explain = object : Skill {
        override val name = "vysvětlení"
        private val ask = Regex("^(a )?(proc|proc to|proc zrovna tohle|jak jsi na to prisel|jak jsi na to prisla|jak jsi to spocital|odkud to vis|z ceho to mas|z ceho vychazis|jak to vis)$")
        override fun answer(t: Turn): Answer? {
            val l = t.last ?: return null
            val q = cz.axiom.vega.base.Text.query(t.text)
            if (!ask.matches(q)) return null
            // po odpovědi modelu poctivě: nic jsem nepočítala ani neověřila (dřív šlo „proč?“ znovu modelu a ten si důvod vymyslel)
            if (l.source == Source.ZAMER) return Answer("Rozhodl router záměrů: podle slov tvé zprávy (bez jazykového modelu) poznal záměr „${l.skill}“ – ${l.why}. " +
                "Samotnou práci pak udělal příslušný nástroj VEGA; když přitom použil model nebo web, uvádí to přímo ve své odpovědi.", name, Source.VYSVETLENI, "dotaz na původ předchozí akce")
            if (l.source == Source.MODEL) return Answer("Odpověděl jazykový model (${l.skill}) – ${l.why}. Vlastním kódem jsem nic nepočítala ani neověřila; " +
                "model se může mýlit, u čísel, dat a faktů si to ověř (nebo se zeptej přesně – třeba výpočet spočítám sama).", name, Source.VYSVETLENI, "dotaz na původ předchozí odpovědi modelu")
            return Answer("Odpověděla dovednost „${l.skill}“ (zdroj: ${l.source.label}) – ${l.why}. Žádný jazykový model, nic se nedomýšlelo; " +
                "když si nejsem jistá, neodpovím nebo se zeptám.", name, Source.VYSVETLENI, "dotaz na původ předchozí odpovědi")
        }
    }

    /** „kolik jsem utratil za jídlo?“, „a v říjnu?“ nad výpisem zpracovaným v této konverzaci – z tabulky pohybů, bez modelu. */
    private val statement = object : Skill {
        override val name = "výpis"
        override fun answer(t: Turn) = t.table?.let { cz.axiom.vega.core.Statement.spendQuery(it, t.text, t.prev) }
            ?.let { Answer(it, name, Source.VYPIS, "dotaz na útraty nad výpisem zpracovaným v této konverzaci") }
    }

    /** K6 – paměť jako vstup pro výpočet: „kolik mi bude v roce 2040 / za 5 let?“ z uloženého věku nebo roku narození. */
    private val ageFromMemory = object : Skill {
        override val name = "věk z paměti"
        private val ask = Regex("^kolik mi bude (?:v roce (\\d{4})|za (\\d{1,3}) (?:let|roku|rok))$")
        override fun answer(t: Turn): Answer? {
            val recall = t.recall ?: return null
            val m = ask.find(cz.axiom.vega.base.Text.query(t.text)) ?: return null
            val year = t.now.year
            val target = m.groupValues[1].toIntOrNull() ?: (year + (m.groupValues[2].toIntOrNull() ?: return null))
            val mem = recall("kolik je mi let") ?: return null
            val quote = Regex("„([^“]+)“").find(mem)?.groupValues?.get(1)
                ?: return Answer(mem, name, Source.PAMET, "věk ani rok narození nejsou v paměti")  // poctivě: jak ho uložit
            val q = cz.axiom.vega.base.Text.norm(quote)
            val born = Regex("\\b(19\\d{2}|20\\d{2})\\b").find(q)?.value?.toInt()
            val age = Regex("(\\d{1,3}) (?:let|roku|rok)").find(q)?.groupValues?.get(1)?.toInt()
            val (text, how) = when {
                born != null -> "V roce $target ti bude ${target - born} (narozen/a $born; před narozeninami o rok méně)." to "rok narození z paměti + výpočet"
                age != null -> "V roce $target ti bude asi ${age + target - year} (dnes $age + ${target - year})." to "věk z paměti + výpočet"
                else -> return null }
            return Answer("$text\n_Podle paměti: „$quote“; spočítáno v telefonu, bez modelu._", name, Source.PAMET, "kombinace dovedností: $how")
        }
    }

    /** „ulož pohyby / kategorie / pravidelné platby do Excelu“ nad výpisem z této konverzace (dřív Ops.exportFollowUp). Obecné „ulož to“ sem nepatří. */
    private val export = object : Skill {
        override val name = "export"
        private val target = Regex("\\b(do|v|na|pro|jako)\\s+(excel\\w*|xlsx|csv|tabulk\\w*)|\\b(excel\\w*|csv)\\b")
        private val verb = Regex("\\b(uloz|ulozit|exportuj|export|stahni|posli|poslat|dej|preved|prevest|chci|udelej|vytvor|potrebuju|muzes|hod)")
        override fun answer(t: Turn): Decision? {
            val tb = t.table ?: return null
            if (tb.headers.none { cz.axiom.vega.base.Text.query(it).startsWith("castk") }) return null
            val q = cz.axiom.vega.base.Text.query(t.text)
            if (!target.containsMatchIn(q) || !verb.containsMatchIn(q)) return null
            val st = cz.axiom.vega.core.Statement
            val (out, base) = when {
                Regex("kategori").containsMatchIn(q) -> st.categories(tb) to "kategorie"
                Regex("pravideln|predplatn").containsMatchIn(q) -> st.recurring(tb) to "pravidelne-platby"
                Regex("pohyb|transakc|\\bplatby|vypis|vsechn|\\bcel[yaeou]\\b|polozk|radk").containsMatchIn(q) -> tb to "vypis"
                else -> return null }
            if (out.rows.isEmpty()) return Answer("Tabulka „$base“ je prázdná – není co uložit.", name, Source.EXPORT, "pokyn k uložení prázdné tabulky")
            return Act(Action.SaveTable(out, base), name, Source.EXPORT, "pokyn uložit „$base“ z výpisu zpracovaného v této konverzaci")
        }
    }

    /** K6 – „kolik jsem utratil za jídlo v eurech?“: dovednost „výpis“ spočítá útraty v Kč, dovednost „kurz“ je převede podle lístku ČNB. */
    private val statementInCurrency = object : Skill {
        override val name = "výpis v měně"
        private val cur = Regex("\\s+(?:v|ve|na)\\s+(eur\\w*|dolar\\w*|usd|libr\\w*|gbp|frank\\w*|chf|zlot\\w*|pln)$")
        private fun code(w: String) = when { w.startsWith("eur") -> "EUR"; w.startsWith("dolar") || w == "usd" -> "USD"; w.startsWith("libr") || w == "gbp" -> "GBP"; w.startsWith("frank") || w == "chf" -> "CHF"; else -> "PLN" }
        override fun answer(t: Turn): Answer? {
            val tb = t.table ?: return null
            val src = t.rates ?: return null
            val q = cz.axiom.vega.base.Text.query(t.text)
            val m = cur.find(q) ?: return null
            val to = code(m.groupValues[1])
            // „a v eurech?“ po otázce na útraty = předchozí otázka v jiné měně (sdílený kontext obratu, K4)
            val head = q.substring(0, m.range.first).trim()
            val ask = if (head == "a" && t.prev != null) cz.axiom.vega.base.Text.query(t.prev) else head
            val base = statement.answer(t.copy(text = ask, prev = if (head == "a") null else t.prev)) ?: return null  // výpis bez měny
            val amounts = Regex("\\*\\*([−-]?\\d[\\d \\u00A0\\u202F]*(?:,\\d+)?) Kč\\*\\*").findAll(base.text).toList()  // tisíce s pevnou / úzkou mezerou
            if (amounts.isEmpty()) return null
            val tab = src()
            val note = if (tab == null) "\n_" + rateUnknown(to, t.airgap, "částky nechávám v Kč.") + "_" else {
                val conv = amounts.mapNotNull { a -> cz.axiom.vega.core.CzNum.parse(a.groupValues[1].replace('−', '-').replace(Regex("[\\s\\u00A0\\u202F]"), ""), false)?.let { v ->
                    cz.axiom.vega.calc.CnbRates.convert(tab, kotlin.math.abs(v), "CZK", to)?.let { "${a.groupValues[1].trimStart('−', '-')} Kč ≈ **${Quick.fmtPublic(Math.round(it * 100) / 100.0)} $to**" } } }
                if (conv.isEmpty()) return null
                "\n" + conv.joinToString(" · ") + "\n_(kurz ČNB k ${tab.date}; referenční fixing)_" }
            return Answer(base.text + note, name, Source.VYPIS, "kombinace dovedností: výpis spočítal útraty v Kč, kurz ČNB je převedl na $to")
        }
    }

    /** K6 + K4 – „a v eurech?“ po výpočtu v Kč („kolik je 15 % z 2 400 Kč“): předchozí otázku spočítá kalkulačka, poslední částku v Kč převede kurz ČNB. */
    private val resultInCurrency = object : Skill {
        override val name = "výsledek v měně"
        private val ask = Regex("^a (?:v|ve|na|do) (eur\\w*|dolar\\w*|usd|libr\\w*|gbp|frank\\w*|chf|zlot\\w*|pln)$")
        override fun answer(t: Turn): Answer? {
            val prev = t.prev ?: return null
            val src = t.rates ?: return null
            val m = ask.find(cz.axiom.vega.base.Text.query(t.text)) ?: return null
            val to = cz.axiom.vega.calc.CnbRates.code(m.groupValues[1]) ?: return null
            val base = Quick.answer(prev, t.now) ?: return null
            val kc = Regex("([−-]?\\d[\\d \\u00A0\\u202F]*(?:,\\d+)?) Kč").findAll(base).lastOrNull() ?: return null  // výsledek = poslední částka v Kč
            val v = cz.axiom.vega.core.CzNum.parse(kc.groupValues[1].replace('−', '-').replace(Regex("[\\s\\u00A0\\u202F]"), ""), false) ?: return null
            val tab = src() ?: return Answer("$base\n_" + rateUnknown(to, t.airgap, "výsledek nechávám v Kč.") + "_", name, Source.VYPOCET, "navazuje na předchozí výpočet, kurz není k dispozici")
            val x = cz.axiom.vega.calc.CnbRates.convert(tab, kotlin.math.abs(v), "CZK", to) ?: return null
            return Answer("$base\n${kc.groupValues[1].trimStart('−', '-')} Kč ≈ **${Quick.fmtPublic(Math.round(x * 100) / 100.0)} $to**\n_(kurz ČNB k ${tab.date}; referenční fixing)_",
                name, Source.KURZ, "kombinace dovedností: „a v …?“ navazuje na předchozí výpočet („${prev.take(40)}“), kurz ČNB převedl výsledek")
        }
    }

    /** „kde bydlím?“, „jak se jmenuju?“ – z toho, co si uživatel nechal zapamatovat (bez modelu i bez sítě). */
    private val memory = object : Skill {
        override val name = "paměť"
        override fun answer(t: Turn) = t.recall?.invoke(t.text)?.let { Answer(it, name, Source.PAMET, "otázka na údaj, který sis uložil") }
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

    /** „Je to pravdivé?“ s ≥ 2 texty (přílohy nebo bloky oddělené „---“), nebo další doklad k rozpracovanému hodnocení. */
    private val evidence = object : Skill {
        override val name = "důkazy"
        override fun answer(t: Turn): Decision? {
            val e = cz.axiom.vega.core.Evidence
            val blocks = t.text.split(Regex("\\n-{3,}\\n")).drop(1).filter { it.isNotBlank() }
            val nAtt = t.attachedDocs?.first ?: 0
            val count = nAtt + blocks.size
            val start = count >= 2 && e.isQuestion(t.text)
            val add = t.evidence != null && count > 0 && (e.isAddition(t.text) || e.isQuestion(t.text))
            if (!start && !add) return null
            val offset = t.evidence?.size ?: 0  // číslování jako dřív: navazuje na uložené doklady
            val added = (t.attachedDocs?.second?.invoke() ?: emptyList()) + blocks.mapIndexed { i, b -> cz.axiom.vega.core.Evidence.Doc("text ${offset + nAtt + i + 1}", b.trim()) }
            return Act(Action.Evidence(if (start) null else t.evidence, added), name, Source.DUKAZY,
                if (start) "otázka na pravdivost s ${count} doklady" else "další doklad k rozpracovanému hodnocení")
        }
    }

    /** „vylepši se: …“, „uprav aplikaci, aby …“, „změň sebe – …“ – jen se samoúpravami a jen když jde o VEGU („Uprav aplikaci Word…“ je běžná prosba). */
    private val selfUpdate = object : Skill {
        override val name = "samoúprava"
        private val cmd = Regex("(?s)^\\s*(vylepsi se|uprav (aplikaci|sebe|vegu)|zmen (aplikaci|sebe)|preprogramuj se|naprogramuj se)(?=\\s*($|[:,–-]|at |aby ))[\\s:,–-]*")
        override fun answer(t: Turn): Decision? {
            if (!t.canSelfUpdate) return null
            val f = cz.axiom.vega.base.Text.fold(t.text)
            if (f.length != t.text.length) return null  // zadání se bere z původního textu na stejné pozici
            val m = cmd.find(f.lowercase()) ?: return null
            val task = t.text.substring(m.range.last + 1).trim()
            if (task.isBlank()) return Answer("Napiš, co mám na sobě změnit – třeba „vylepši se: tlačítko Odeslat ať je větší“.", name, Source.APLIKACE, "pokyn k úpravě aplikace bez zadání")
            return Act(Action.SelfUpdate(task), name, Source.APLIKACE, "pokyn k úpravě aplikace VEGA (samoúpravy jsou nastavené)")
        }
    }

    /** „ulož to jako rozšíření“, „publikuj z projektu rozšíření“ – jen v otevřeném projektu. */
    private val extension = object : Skill {
        override val name = "rozšíření"
        private val cmd = Regex("(?iu)(ulož|uložit|publikuj)(?!\\p{L}).{0,30}(jako |z (toho |projektu )?)?rozšířen")
        override fun answer(t: Turn): Decision? = if (t.inProject && cmd.containsMatchIn(t.text)) Act(Action.SaveExtension, name, Source.APLIKACE, "pokyn uložit otevřený projekt jako rozšíření") else null
    }

    /** K4 – „a 20 %?“, „a z 3000?“, „a na 20 let?“, „a při 4 %?“, „a krát 9?“, „a do Silvestra?“, „a 200?“, „a 3 kg?“ po výpočtu:
     *  v předchozí otázce se nahradí změněný údaj a spočítá se znovu stávajícími dovednostmi (kurz, součin, kalkulačka). Nic se nedomýšlí:
     *  když předchozí otázka nebyla výpočet nebo náhrada nesedí, dovednost mlčí. */
    private val followUpCalc = object : Skill {
        override val name = "navazující výpočet"
        private val N = "\\d+(?:[  ]\\d{3})*(?:[.,]\\d+)?"
        private fun calc(text: String, t: Turn): Answer? = (rate.answer(t.copy(text = text, prev = null)) as? Answer)
            ?: (product.answer(t.copy(text = text, prev = null)) as? Answer) ?: (quick.answer(t.copy(text = text, prev = null)) as? Answer)
        private fun swap(prev: String, f: String, orig: String): List<String> {
            val out = ArrayList<String>()
            fun rep(rx: String, new: String) { Regex(rx, RegexOption.IGNORE_CASE).find(prev)?.let { m -> out += prev.replaceRange(m.range, new) } }
            Regex("^a (?:pri |při )?($N) ?(%|procent\\w*)$").find(f)?.let { m -> rep("$N ?(%|procent\\w*)", "${m.groupValues[1]} %") }
            Regex("^a (?:z|ze) ($N)$").find(f)?.let { m -> rep("\\b(z|ze) $N", "z ${m.groupValues[1]}") }
            Regex("^a (?:na |za )?($N) (let|roku|rok|mesic\\w*)$").find(f)?.let { m -> rep("\\b(na|za) $N (let|roku|rok|měsíc\\w*|mesic\\w*)", "na ${m.groupValues[1]} ${m.groupValues[2].replace("mesic", "měsíc")}") }
            Regex("^a (krat|deleno|plus|minus|x|\\*) ($N)$").find(f)?.let { m -> Regex("(krát|krat|×|x|\\*|děleno|deleno|/|plus|\\+|minus|−|-)\\s*($N)", RegexOption.IGNORE_CASE).findAll(prev).lastOrNull()?.let { mm ->
                out += prev.replaceRange(mm.groups[2]!!.range, m.groupValues[2]) } }
            // „a v dolarech?“ po „100 eur na koruny“: změna cílové (poslední) měny v předchozí otázce
            Regex("^a (?:v|ve|na|do) (eur\\w*|dolar\\w*|usd|libr\\w*|liber|gbp|frank\\w*|chf|zlot\\w*|pln|korun\\w*|kc|czk)$").find(f)?.let { m ->
                Regex("(eur\\w*|dolar\\w*|usd|libr\\w*|liber|gbp|frank\\w*|chf|zlot\\w*|pln|korun\\w*|kč|kc|czk)", RegexOption.IGNORE_CASE).findAll(prev).lastOrNull()?.let { mm ->
                    out += prev.replaceRange(mm.range, m.groupValues[1]) } }
            Regex("^a do (.+)$").find(f)?.let { _ -> Regex("\\bdo (.+)$", RegexOption.IGNORE_CASE).find(prev)?.let { mm -> out += prev.substring(0, mm.range.first) + orig.trim().removePrefix("a ").removePrefix("A ").trimEnd('?', '!', '.') } }
            Regex("^a ($N)(?: ?([a-z]{1,4}))?$").find(f)?.let { m -> Regex("($N)(\\s*[a-zA-Zčšžřůúýáíéěňťď]{1,4}\\b)?").find(prev)?.let { mm ->
                out += prev.replaceRange(mm.range, m.groupValues[1] + (if (m.groupValues[2].isNotEmpty()) " " + m.groupValues[2] else mm.groupValues[2])) } }
            return out.distinct().filter { it != prev }
        }
        override fun answer(t: Turn): Answer? {
            if (t.text.length > 40) return null
            val f = cz.axiom.vega.base.Text.query(t.text)
            if (!f.startsWith("a ")) return null
            // řetěz („a 20 %?“ → „a 25 %?“): předchozí zpráva je sama navazující – přepočítaná otázka je v důvodu posledního rozhodnutí (K5)
            val chained = t.last?.takeIf { it.skill == name }?.why?.let { Regex("„([^“]+)“").find(it)?.groupValues?.get(1) }
            val prev = (t.prev?.takeIf { calc(it, t) != null } ?: chained) ?: return null   // předchozí otázka nebyla výpočet → nic nedomýšlet
            for (q in swap(prev, f, t.text)) calc(q, t)?.let { r -> return Answer(r.text, name, r.source, "krátká otázka navazuje na předchozí výpočet: „$q“") }
            return null
        }
    }

    /** Výtah bez modelu (TextDigest): příloha + „shrň“, „Shrň mi tohle: …“, „shrň to“ po vloženém textu, samotný vložený článek. */
    private val digest = object : Skill {
        override val name = "výtah"
        override fun answer(t: Turn): Answer? {
            if (!t.noModel) return null
            val td = cz.axiom.vega.core.TextDigest
            t.attachment?.let { a ->  // s přílohou jen pokyn ke shrnutí přílohy; jinak nechat ostatní dovednosti
                if (!td.followUp(t.text)) return null
                val pick = a.text()?.let { td.summarize(it) } ?: return null
                return Answer(td.render(pick, a.name, pasted = false, airgap = t.airgap), name, Source.VYTAH, "pokyn ke shrnutí přílohy „${a.name}“")
            }
            val prev = if (td.followUp(t.text)) t.prev else null
            val pasted = td.isPastedText(t.text)
            val body = td.request(t.text) ?: prev?.takeIf { it.length >= 150 } ?: t.text.takeIf { pasted } ?: return null
            val pick = td.summarize(body) ?: return null
            val why = when { body === prev -> "„shrň to“ navazuje na předchozí vložený text"; pasted -> "vložený delší text bez otázky"; else -> "pokyn ke shrnutí s textem" }
            return Answer(td.render(pick, null, pasted, t.airgap), name, Source.VYTAH, why)
        }
    }

    /** „100 eur na koruny“, „kurz eura“ podle dnešního lístku ČNB (dřív reflex currencyOnline v Ops). Před výpočty: kalkulačka bez kurzu by řekla „kurz neznám“. */
    private val rate = object : Skill {
        override val name = "kurz"
        override fun answer(t: Turn): Answer? {
            val src = t.rates ?: return null
            val q = cz.axiom.vega.calc.CnbRates.query(t.text) ?: return null
            val tab = src() ?: return if (!t.airgap) null else Answer(rateUnknown(q.from, true, "napiš ho sám, třeba „${Quick.fmtPublic(q.value)} ${if (q.value == 1.0) q.from.lowercase() else q.word} po 25,2“, a spočítám to přesně."),
                name, Source.KURZ, "převod měn v režimu Bez sítě – lístek ČNB nejde stáhnout")
            val res = cz.axiom.vega.calc.CnbRates.convert(tab, q.value, q.from, q.to) ?: return null
            return Answer("${Quick.fmtPublic(q.value)} ${q.from} = ${Quick.fmtPublic(res)} ${q.to}\n\n_(kurz ČNB k ${tab.date}; je to referenční fixing, v bance bývá o pár procent horší)_",
                name, Source.KURZ, "převod měn podle lístku ČNB k ${tab.date}")
        }
    }

    /** K6 – „kolik je 25 eur plus 10 eur v korunách“: výpočet (součet / rozdíl ve stejné měně) + kurz ČNB. Různé měny se naslepo nesčítají. */
    private val calcInCurrency = object : Skill {
        override val name = "výpočet v měně"
        private val cur = "(eur\\w*|dolar\\w*|usd|libr\\w*|liber|gbp|frank\\w*|chf|zlot\\w*|pln)"
        private val num = "(\\d+(?: \\d{3})*(?:[.,]\\d+)?)"  // mezera jen jako oddělovač tisíců (jinak by spolkla mezeru před měnou)
        private val whole = Regex("^(?:kolik je |kolik dela |spocitej |preved )?$num $cur((?: (?:plus|minus|\\+|-) $num(?: $cur)?)+) (?:v|na|do) (?:korun\\w*|kc|czk)$")
        private val part = Regex("(plus|minus|\\+|-) $num(?: $cur)?")
        override fun answer(t: Turn): Answer? {
            val src = t.rates ?: return null
            val q = cz.axiom.vega.base.Text.query(t.text).replace("€", " eur ").replace(Regex("\\s+"), " ").trim()
            val m = whole.find(q) ?: return null
            val code = cz.axiom.vega.calc.CnbRates.code(m.groupValues[2]) ?: return null
            fun n(s: String) = s.replace(" ", "").replace(',', '.').toDoubleOrNull()
            var sum = n(m.groupValues[1]) ?: return null
            val shown = StringBuilder("${Quick.fmtPublic(sum)} $code")
            for (p in part.findAll(m.groupValues[3])) {
                if (p.groupValues[3].isNotEmpty() && cz.axiom.vega.calc.CnbRates.code(p.groupValues[3]) != code) return null  // jiná měna – nesčítat naslepo
                val v = n(p.groupValues[2]) ?: return null
                val plus = p.groupValues[1] == "plus" || p.groupValues[1] == "+"
                sum += if (plus) v else -v; shown.append(if (plus) " + " else " − ").append("${Quick.fmtPublic(v)} $code")
            }
            val calc = "$shown = ${Quick.fmtPublic(sum)} $code"
            val tab = src() ?: return Answer("$calc\n\n_" + rateUnknown(code, t.airgap, "napiš ho a přepočtu na koruny.") + "_",
                name, Source.VYPOCET, "kombinace dovedností: výpočet v $code, kurz ČNB není k dispozici")
            val czk = cz.axiom.vega.calc.CnbRates.convert(tab, sum, code, "CZK") ?: return null
            return Answer("$calc = ${Quick.fmtPublic(Math.round(czk * 100) / 100.0)} CZK\n\n_(kurz ČNB k ${tab.date}; je to referenční fixing, v bance bývá o pár procent horší)_",
                name, Source.KURZ, "kombinace dovedností: výpočet sečetl částky v $code, kurz ČNB je převedl na koruny")
        }
    }

    /** Pozdravy, poděkování, otázky na VEGA, povely („/new“, „co umíš“) – jen bez modelu; s modelem je to jeho rozhovor. */
    private val smallTalk = object : Skill {
        override val name = "malé řeči"
        override fun answer(t: Turn) = if (!t.noModel) null else SmallTalk.answer(t.text, t.airgap)?.let { Answer(it, name, Source.MALE_RECI, "bez modelu: známá věta nebo otázka na VEGA") }
    }

    /** Router záměrů jako POSLEDNÍ dovednost (K3): co žádná dovednost nevyřídila přesně, dostane záměr – i rozhovor s modelem. */
    private val router = object : Skill {
        override val name = "záměr"
        override fun answer(t: Turn): Decision? {
            val ctx = t.routerCtx ?: return null
            val i = cz.axiom.vega.core.Router.route(t.text, ctx)
            val area = cz.axiom.vega.core.SelfTune.area(i)
            return Act(Action.Route(i), name, Source.ZAMER, if (i is cz.axiom.vega.core.Router.Intent.Talk) "žádná dovednost jádra neměla přesnou odpověď – volná otázka pro rozhovor"
                else "žádná dovednost jádra zprávu nevyřídila, tak ji router podle slov poslal nástroji „$area“")
        }
    }

    /** Pořadí je jediné a popsané: vysvětlení (jen na „proč?“ po odpovědi jádra), výpis v měně (kombinace výpis + kurz, K6), výpis (jen s tabulkou z této konverzace), export výpisu (akce, vykoná aplikace), paměť (vlastní údaj má přednost), navazující otázka a navazující výpočet (jen s předchozí zprávou), důkazy (≥ 2 doklady), samoúprava a rozšíření (akce, jen s GitHubem / v projektu), výtah (jen bez modelu, před výpočty – „shrň: 2 + 2 …“ je výtah), výpočet v měně (K6: součet + kurz), rada k akci telefonu (jinak by „zavolej v 7“ šlo do výpočtu času), kurz ČNB (jen se zdrojem kurzů, před kalkulačkou), součin, bod zvratu, tarif, uložení odpovědi jako dokumentu a export výsledku (před routerem), pak výpočty, pak malé řeči (jen bez modelu), nakonec router záměrů (jen s kontextem routeru) – i rozhovor s modelem je jeho záměr. */
    val skills: List<Skill> = listOf(explain, statementInCurrency, resultInCurrency, statement, export, memory, ageFromMemory, followUp, followUpCalc, evidence, selfUpdate, extension, phone, digest, calcInCurrency, rate, product, breakEven, tariff, document, resultExport, news, quick, smallTalk, router)

    /** [only] = jen vybrané dovednosti (před routerem běží jen „navazující otázka“, ať se nemění směrování ostatních zpráv). */
    /** [onError] = pád dovednosti (K5): obrat pokračuje další dovedností, ale pád se ohlásí (deník), neztratí se. */
    fun decide(t: Turn, only: Set<String>? = null, onError: ((String, Throwable) -> Unit)? = null): Decision {
        for (s in skills) if (only == null || s.name in only)
            runCatching { s.answer(t) }.onFailure { e -> runCatching { onError?.invoke(s.name, e) } }.getOrNull()?.let { return it } // pád dovednosti = další dovednost, ne pád obratu
        return Pass
    }
}
