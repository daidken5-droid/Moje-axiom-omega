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

/* Dovednosti kognitivního jádra – Rozhovor a kontext: vysvětlení „proč?“, paměť, navazující otázka, akce aplikace, telefon, přehled zpráv, malé řeči a router záměrů.
 * Rozděleno z Mind.kt 30. 11. (504 řádků, 25 dovedností); pořadí a rozhodování zůstávají jen v Mind.skills / Mind.decide. */

/** „proč?“, „jak jsi na to přišel?“, „odkud to víš?“ hned po odpovědi jádra – kdo odpověděl, z jakého zdroje a proč (K5). */
internal val explain = object : Skill {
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

/** „kde bydlím?“, „jak se jmenuju?“ – z toho, co si uživatel nechal zapamatovat (bez modelu i bez sítě). */
internal val memory = object : Skill {
    override val name = "paměť"
    override fun answer(t: Turn) = t.recall?.invoke(t.text)?.let { Answer(it, name, Source.PAMET, "otázka na údaj, který sis uložil") }
}

/** K6 – paměť jako vstup pro výpočet: „kolik mi bude v roce 2040 / za 5 let?“ z uloženého věku nebo roku narození. */
internal val ageFromMemory = object : Skill {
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

/** „a zítra?“ / „a v květnu?“ / „a Pavel?“ po otázce na jmeniny či svátky – doplní ji na plný dotaz a spočítá. */
internal val followUp = object : Skill {
    override val name = "navazující otázka"
    override fun answer(t: Turn): Answer? {
        val prev = t.prev ?: return null
        if (t.text.length > 30) return null
        val full = cz.axiom.vega.calc.QuickDays.followUp(prev, t.text) ?: return null
        val a = Quick.answer(full, t.now) ?: return null
        return Answer(Quick.withNote(a), name, Source.KALENDAR, "krátká otázka navazuje na předchozí: „${full}“")
    }
}

/** „vylepši se: …“, „uprav aplikaci, aby …“, „změň sebe – …“ – jen se samoúpravami a jen když jde o VEGU („Uprav aplikaci Word…“ je běžná prosba). */
internal val selfUpdate = object : Skill {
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
internal val extension = object : Skill {
    override val name = "rozšíření"
    private val cmd = Regex("(?iu)(ulož|uložit|publikuj)(?!\\p{L}).{0,30}(jako |z (toho |projektu )?)?rozšířen")
    override fun answer(t: Turn): Decision? = if (t.inProject && cmd.containsMatchIn(t.text)) Act(Action.SaveExtension, name, Source.APLIKACE, "pokyn uložit otevřený projekt jako rozšíření") else null
}

/** Telefonní akce, které VEGA nedělá (volat, budík, hudba…) – poctivá rada, nic se nespustí. */
internal val phone = object : Skill {
    override val name = "telefon"
    override fun answer(t: Turn) = SmallTalk.phoneAction(t.text)?.let { Answer(it, name, Source.RADA, "požadavek na akci telefonu, kterou VEGA neumí") }
}

/** „co je nového“, „ukaž ranní přehled“, „zprávy“ – hlavní cesta „Každý den“ z chatu (dřív rozhovor s modelem bez živých dat). */
internal val news = object : Skill {
    override val name = "přehled zpráv"
    private val ask = Regex("^(co je (dnes )?noveho|co se (dnes|vcera) stalo|(jake|jaky) (jsou |je )?(dnesni |ranni )?(zpravy|prehled( zprav)?)|((ukaz|posli|dej)( mi)? )?(dnesni |ranni )?(prehled zprav|ranni prehled|zpravy|prehled)|dnesni zpravy)$")
    override fun answer(t: Turn): Decision? = if (ask.matches(cz.axiom.vega.base.Text.query(t.text))) Act(Action.ShowNews, name, Source.PREHLED, "žádost o dnešní zprávy – ranní přehled z RSS, bez modelu") else null
}

/** Pozdravy, poděkování, otázky na VEGA, povely („/new“, „co umíš“) – jen bez modelu; s modelem je to jeho rozhovor. */
internal val smallTalk = object : Skill {
    override val name = "malé řeči"
    override fun answer(t: Turn) = if (!t.noModel) null else SmallTalk.answer(t.text, t.airgap)?.let { Answer(it, name, Source.MALE_RECI, "bez modelu: známá věta nebo otázka na VEGA") }
}

/** Router záměrů jako POSLEDNÍ dovednost (K3): co žádná dovednost nevyřídila přesně, dostane záměr – i rozhovor s modelem. */
internal val router = object : Skill {
    override val name = "záměr"
    override fun answer(t: Turn): Decision? {
        val ctx = t.routerCtx ?: return null
        val i = cz.axiom.vega.core.Router.route(t.text, ctx)
        val area = cz.axiom.vega.core.SelfTune.area(i)
        return Act(Action.Route(i), name, Source.ZAMER, if (i is cz.axiom.vega.core.Router.Intent.Talk) "žádná dovednost jádra neměla přesnou odpověď – volná otázka pro rozhovor"
            else "žádná dovednost jádra zprávu nevyřídila, tak ji router podle slov poslal nástroji „$area“")
    }
}
