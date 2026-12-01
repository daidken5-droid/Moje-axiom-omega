package cz.axiom.vega.mind

import cz.axiom.vega.calc.NameDays
import cz.axiom.vega.calc.Quick
import cz.axiom.vega.calc.SmallTalk
import cz.axiom.vega.mind.Mind.Act
import cz.axiom.vega.mind.Mind.Action
import cz.axiom.vega.mind.Mind.Answer
import cz.axiom.vega.mind.Mind.Decision
import cz.axiom.vega.mind.Mind.Save
import cz.axiom.vega.mind.Mind.Skill
import cz.axiom.vega.mind.Mind.Source
import cz.axiom.vega.mind.Mind.Turn

/* Dovednosti kognitivního jádra – Peníze a výpočty: kurz ČNB, kombinace s kurzem, součin, kalkulace (bod zvratu, tarif), kalkulačka a navazující výpočet.
 * Rozděleno z Mind.kt 30. 11. (504 řádků, 25 dovedností); pořadí a rozhodování zůstávají jen v Mind.skills / Mind.decide. */


/* Společné čtení částek pro dovednosti s penězi – jediné místo je CzNum (core), sdílí ho i výpis (západka cohesion.cjs). */
private val BOLD_KC = cz.axiom.vega.core.CzNum.BOLD_KC
private val PLAIN_KC = cz.axiom.vega.core.CzNum.PLAIN_KC
private fun kcValue(s: String): Double? = cz.axiom.vega.core.CzNum.kc(s)
private fun money(v: Double): String = (Math.round(v * 100) / 100.0).let { r -> cz.axiom.vega.core.CzNum.format(r, if (r % 1.0 == 0.0) 0 else 2) + " Kč" }
private fun income(tb: cz.axiom.vega.core.Value.Table, amountCol: Int): Double =
    cz.axiom.vega.core.Statement.moves(tb).filter { it.amount > 0 }.sumOf { it.amount }

/** „100 eur na koruny“, „kurz eura“ podle dnešního lístku ČNB (dřív reflex currencyOnline v Ops). Před výpočty: kalkulačka bez kurzu by řekla „kurz neznám“. */
internal val rate = object : Skill {
    override val name = "kurz"
    override fun answer(t: Turn): Answer? {
        val src = t.rates ?: return null
        val q = cz.axiom.vega.calc.CnbRates.query(t.text) ?: return null
        val tab = src() ?: return if (!t.airgap) null else Answer(Mind.rateUnknown(q.from, true, "napiš ho sám, třeba „${Quick.fmtPublic(q.value)} ${if (q.value == 1.0) q.from.lowercase() else q.word} po 25,2“, a spočítám to přesně."),
            name, Source.KURZ, "převod měn v režimu Bez sítě – lístek ČNB nejde stáhnout")
        val res = cz.axiom.vega.calc.CnbRates.convert(tab, q.value, q.from, q.to) ?: return null
        return Answer("${Quick.fmtPublic(q.value)} ${q.from} = ${Quick.fmtPublic(res)} ${q.to}\n\n_(kurz ČNB k ${tab.date}; je to referenční fixing, v bance bývá o pár procent horší)_",
            name, Source.KURZ, "převod měn podle lístku ČNB k ${tab.date}")
    }
}

/** K6 – „kolik je 25 eur plus 10 eur v korunách“: výpočet (součet / rozdíl ve stejné měně) + kurz ČNB. Různé měny se naslepo nesčítají. */
internal val calcInCurrency = object : Skill {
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
        val tab = src() ?: return Answer("$calc\n\n_" + Mind.rateUnknown(code, t.airgap, "napiš ho a přepočtu na koruny.") + "_",
            name, Source.VYPOCET, "kombinace dovedností: výpočet v $code, kurz ČNB není k dispozici")
        val czk = cz.axiom.vega.calc.CnbRates.convert(tab, sum, code, "CZK") ?: return null
        return Answer("$calc = ${Quick.fmtPublic(Math.round(czk * 100) / 100.0)} CZK\n\n_(kurz ČNB k ${tab.date}; je to referenční fixing, v bance bývá o pár procent horší)_",
            name, Source.KURZ, "kombinace dovedností: výpočet sečetl částky v $code, kurz ČNB je převedl na koruny")
    }
}

/** K6 – „kolik jsem utratil za jídlo v eurech?“: dovednost „výpis“ spočítá útraty v Kč, dovednost „kurz“ je převede podle lístku ČNB. */
internal val statementInCurrency = object : Skill {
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
        val base = statement.answer(t.copy(text = ask, prev = if (head == "a") null else t.prev)) as? Answer ?: return null  // výpis bez měny
        val amounts = BOLD_KC.findAll(base.text).toList()  // tisíce s pevnou / úzkou mezerou
        if (amounts.isEmpty()) return null
        val tab = src()
        val note = if (tab == null) "\n_" + Mind.rateUnknown(to, t.airgap, "částky nechávám v Kč.") + "_" else {
            val conv = amounts.mapNotNull { a -> kcValue(a.groupValues[1])?.let { v ->
                cz.axiom.vega.calc.CnbRates.convert(tab, kotlin.math.abs(v), "CZK", to)?.let { "${a.groupValues[1].trimStart('−', '-')} Kč ≈ **${Quick.fmtPublic(Math.round(it * 100) / 100.0)} $to**" } } }
            if (conv.isEmpty()) return null
            "\n" + conv.joinToString(" · ") + "\n_(kurz ČNB k ${tab.date}; referenční fixing)_" }
        return Answer(base.text + note, name, Source.VYPIS, "kombinace dovedností: výpis spočítal útraty v Kč, kurz ČNB je převedl na $to" + if (head == "a" && t.prev != null) understoodNote(t.prev, null) else understoodNote(t.text, t.prev))
    }
}

/** K6 + K4 – „a v eurech?“ po výpočtu v Kč („kolik je 15 % z 2 400 Kč“): předchozí otázku spočítá kalkulačka, poslední částku v Kč převede kurz ČNB. */
internal val resultInCurrency = object : Skill {
    override val name = "výsledek v měně"
    private val ask = Regex("^a (?:v|ve|na|do) (eur\\w*|dolar\\w*|usd|libr\\w*|gbp|frank\\w*|chf|zlot\\w*|pln)$")
    override fun answer(t: Turn): Answer? {
        val prev = t.prev ?: return null
        val src = t.rates ?: return null
        val m = ask.find(cz.axiom.vega.base.Text.query(t.text)) ?: return null
        val to = cz.axiom.vega.calc.CnbRates.code(m.groupValues[1]) ?: return null
        val base = Quick.answer(prev, t.now) ?: return null
        val kc = PLAIN_KC.findAll(base).lastOrNull() ?: return null  // výsledek = poslední částka v Kč
        val v = kcValue(kc.groupValues[1]) ?: return null
        val tab = src() ?: return Answer("$base\n_" + Mind.rateUnknown(to, t.airgap, "výsledek nechávám v Kč.") + "_", name, Source.VYPOCET, "navazuje na předchozí výpočet, kurz není k dispozici")
        val x = cz.axiom.vega.calc.CnbRates.convert(tab, kotlin.math.abs(v), "CZK", to) ?: return null
        return Answer("$base\n${kc.groupValues[1].trimStart('−', '-')} Kč ≈ **${Quick.fmtPublic(Math.round(x * 100) / 100.0)} $to**\n_(kurz ČNB k ${tab.date}; referenční fixing)_",
            name, Source.KURZ, "kombinace dovedností: „a v …?“ navazuje na předchozí výpočet („${prev.take(40)}“), kurz ČNB převedl výsledek")
    }
}

/** „kolik je 5 × 250 Kč“, „17 * 23“ – součin (i s měnou/kusy) rozhoduje už před routerem (dřív reflex Econ.simpleProduct v Ops.decide, bez poznámky o původu). */
internal val product = object : Skill {
    override val name = "součin"
    override fun answer(t: Turn): Answer? {
        val p = cz.axiom.vega.core.Econ.simpleProduct(t.text) ?: return null
        val text = Quick.answer(t.text, t.now) ?: p  // stejné znění jako kalkulačka v jiných cestách; s jednotkou („1 250 Kč“) jen součin
        return Answer(Quick.withNote(text), name, Source.VYPOCET, "součin dvou čísel, spočítaný přesně vlastním kódem")
    }
}

/** „cena 250, náklad na kus 150, fixní 8000, 60 kusů“, opravy („spletl jsem se, fixní jsou 7 000“), trvání na svém, tabulka pro počty kusů. */
internal val breakEven = object : Skill {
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
internal val tariff = object : Skill {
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

/** Přesné výpočty, data, převody, kalendář a jmeniny, náhoda (Quick, QuickDays, QuickMore). */
internal val quick = object : Skill {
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

/** K4 – „a 20 %?“, „a z 3000?“, „a na 20 let?“, „a při 4 %?“, „a krát 9?“, „a do Silvestra?“, „a 200?“, „a 3 kg?“ po výpočtu:
 *  v předchozí otázce se nahradí změněný údaj a spočítá se znovu stávajícími dovednostmi (kurz, součin, kalkulačka). Nic se nedomýšlí:
 *  když předchozí otázka nebyla výpočet nebo náhrada nesedí, dovednost mlčí. */
internal val followUpCalc = object : Skill {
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

/** K6 – výpis + výpočet: „kolik procent z příjmů jsem utratil za jídlo“, „… za den v průměru“, „… za rok, když to tak půjde dál“.
 *  Dovednost „výpis“ spočítá útraty, tady se dopočítá to, na co se otázka opravdu ptá (dřív procenta vracela PŘÍJMY a průměr / rok jen součet). */
internal val statementCalc = object : Skill {
    override val name = "výpis s výpočtem"
    private val pct = Regex("(kolik )?(procent|%)( z| ze)? (prijm|vyplat|mzd)\\w*")
    private val perDay = Regex("(za den|na den|denne)( v prumeru)?|v prumeru( za den| na den)?|prumerne( za den| denne)?")
    private val perYear = Regex("za rok|rocne|na rok")
    private val after = Regex("^kolik (mi |nam )?(zbylo|zbyde|zustalo|zustane) po (zaplaceni|odecteni|vydajich za|utrate za) (.+)$")
    // „kolik by to bylo za rok?“, „a za den?“ po otázce na útraty – navázat na předchozí otázku (sdílený kontext obratu)
    // „kolik je to procent z příjmů?“ – i procenta (dřív jen rok / den → procento se počítalo z celého výpisu, filtr předchozí otázky se ztratil)
    private val follow = Regex("^(a |a kolik je to |kolik by to bylo |kolik to je |kolik je to |to je kolik )(za rok|rocne|za den|na den|denne|(kolik )?(procent|%)( z| ze)? (prijm|vyplat|mzd)\\w*)$")
    override fun answer(t: Turn): Answer? {
        val tb = t.table ?: return null
        var q = cz.axiom.vega.base.Text.query(t.text)
        var prevCore: String? = null  // navazující otázka: útraty spočítá PŘEDCHOZÍ otázka beze změny (měsíc, víkend, vyloučení…)
        follow.find(q)?.let { m -> val p = t.prev?.let { cz.axiom.vega.base.Text.query(it) }?.takeIf { it.contains("utrat") } ?: return null
            val w = m.groupValues[2]; prevCore = p
            q = "$p ${when { pct.containsMatchIn(w) -> "procent z prijmu"; w.contains("rok") || w == "rocne" -> "za rok stejnym tempem"; else -> "za den v prumeru" }}" }
        after.find(q)?.let { m -> return remainder(t, tb, m.groupValues[4]) }
        val kind = when { pct.containsMatchIn(q) -> "pct"; perDay.containsMatchIn(q) -> "day"; perYear.containsMatchIn(q) && Regex("pujde dal|stejnym tempem|takhle|tak dal|odhad").containsMatchIn(q) -> "year"; else -> return null }
        // dotaz na útratu bez úpravy („kolik jsem utratil za jídlo“) → dovednost „výpis“
        val core = prevCore ?: q.replace(pct, "kolik jsem utratil").replace(perDay, " ").replace(Regex(",? ?kdyz to tak pujde dal|stejnym tempem|za rok|rocne|na rok|takhle"), " ").replace(Regex("\\s+"), " ").trim()
        val base = statement.answer(t.copy(text = if (core.contains("utrat")) core else "kolik jsem utratil $core", prev = null)) as? Answer ?: return null
        // víc měsíců („v říjnu a v listopadu“) = řádky „• …“ – sečíst je (dřív jen první částka); řádek „Rozdíl“ se nepočítá
        val each = base.text.lines().filter { it.startsWith("• ") }.mapNotNull { l -> BOLD_KC.find(l)?.let { kcValue(it.groupValues[1]) } }
        val spent = if (each.size >= 2) each.sumOf { kotlin.math.abs(it) } else kotlin.math.abs(kcValue((BOLD_KC.find(base.text) ?: return null).groupValues[1]) ?: return null)
        val ai = cz.axiom.vega.core.Statement.amountCol(tb).takeIf { it >= 0 } ?: return null
        // dny ze STEJNÉHO období jako otázka (měsíc z otázky), ne z celého výpisu
        val months = cz.axiom.vega.core.Statement.monthsIn(tb, core)
        val dates = tb.rows.filter { r -> months.isEmpty() || months.any { m -> r.getOrNull(0)?.startsWith(m) == true } }.mapNotNull { r -> r.getOrNull(0)?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() } }
        // relativní dny („minulý týden“, „včera“) = celé kalendářní období; jinak rozpětí dat výpisu (měsíc z otázky)
        val range = cz.axiom.vega.core.Statement.dayRangeOf(if (prevCore != null) t.prev!! else t.text, t.now.toLocalDate())
        val days = range?.let { java.time.temporal.ChronoUnit.DAYS.between(it.first, it.second) + 1 } ?: if (dates.size >= 2) java.time.temporal.ChronoUnit.DAYS.between(dates.min(), dates.max()) + 1 else 0L
        // JEDNO období otázky pro všechny výpočty: relativní dny, jinak měsíce z otázky, jinak celý výpis
        val hasPeriod = range != null || months.isNotEmpty()
        fun inPeriod(d: String): Boolean = range?.let { r -> runCatching { java.time.LocalDate.parse(d) }.getOrNull()?.let { !it.isBefore(r.first) && !it.isAfter(r.second) } == true }
            ?: (months.isEmpty() || months.any { d.startsWith(it) })
        val periodName = range?.third?.substringBefore(" (") ?: months.joinToString(" a ") { cz.axiom.vega.core.Statement.monthLabel(it).substringBefore(' ') }
        val span = range?.let { "$days dní: ${it.third}" } ?: if (dates.isNotEmpty()) "$days dní výpisu, ${dates.min()} – ${dates.max()}" else ""
        val extra = when (kind) {
            "pct" -> { val all = income(tb, ai)
                // příjmy TÉHOŽ období jako útraty (měsíc z otázky); bez nich celý výpis – a říct to
                val period = if (!hasPeriod) all else cz.axiom.vega.core.Statement.moves(tb).filter { m -> m.amount > 0 && inPeriod(m.date) }.sumOf { it.amount }
                val inc = if (period > 0) period else all
                if (inc <= 0) return Answer(base.text + "\nVe výpisu nejsou příjmy, procento z příjmů spočítat nejde.", name, Source.VYPIS, "kombinace: výpis bez příjmů")
                "To je **${cz.axiom.vega.core.CzNum.format(spent / inc * 100, 2)} % příjmů** (${money(spent)} z ${money(inc)})." +
                    (if (hasPeriod && period <= 0) " Za $periodName nejsou příjmy – počítám z příjmů celého výpisu." else "") }
            "day" -> { if (days <= 0) return null; "To je v průměru **${money(spent / days)} za den** ($span)." }
            else -> { if (days <= 0) return null; "Při stejném tempu asi **${money(spent / days * 365)} za rok** (odhad z ${span.substringBefore(",")} – jen přepočet, ne předpověď)." } }
        return Answer(base.text + "\n" + extra, name, Source.VYPIS, "kombinace dovedností: výpis spočítal útraty, výpočet z nich ${when (kind) { "pct" -> "procento z příjmů"; "day" -> "průměr na den"; else -> "přepočet na rok" }}" + (if (prevCore != null) understoodNote(t.prev!!, null) else understoodNote(t.text, null)))
    }
    /** „kolik mi zbylo po zaplacení jídla“ = příjmy − útrata za tu kategorii (dřív úspora po VŠECH výdajích). */
    private fun remainder(t: Turn, tb: cz.axiom.vega.core.Value.Table, what: String): Answer? {
        // věc, kterou výpis nepozná („ponožky“) → říct to (dřív null → „výpis“ odpověděl celkovým saldem, jako by to byla odpověď)
        val base = statement.answer(t.copy(text = "kolik jsem utratil za $what", prev = null)) as? Answer
            ?: return Answer("Platbu za „${t.text.substringAfterLast("po ").substringAfter(' ').trim().trimEnd('?', '.', '!')}“ ve výpisu nepoznám – kategorie určuji podle obchodníka v popisu. Zkus název obchodu (např. „po zaplacení Lidlu“).",
                name, Source.VYPIS, "kombinace: útratu za „$what“ výpis nezná, odečíst není co")
        // taková platba ve výpisu není → říct to (dřív null → „výpis“ odpověděl celkovým saldem, jako by to byla odpověď)
        val m = BOLD_KC.find(base.text) ?: return Answer(base.text, name, Source.VYPIS, "kombinace: útrata za „$what“ ve výpisu není, odečíst není co")
        val spent = kotlin.math.abs(kcValue(m.groupValues[1]) ?: return null)
        val ai = cz.axiom.vega.core.Statement.amountCol(tb).takeIf { it >= 0 } ?: return null
        val inc = income(tb, ai)
        if (inc <= 0) return null
        return Answer(base.text + "\nZ příjmů ${money(inc)} po této útratě zbude **${money(inc - spent)}** (ostatní výdaje nezapočteny).",
            name, Source.VYPIS, "kombinace dovedností: výpis spočítal útratu za „$what“, výpočet ji odečetl od příjmů")
    }
}
