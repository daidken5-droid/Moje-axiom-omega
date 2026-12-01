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

/* Dovednosti kognitivního jádra – Moje dokumenty: výpis z banky a export, výtah, uložení odpovědi jako dokumentu, export tabulky, hodnocení důkazů.
 * Rozděleno z Mind.kt 30. 11. (504 řádků, 25 dovedností); pořadí a rozhodování zůstávají jen v Mind.skills / Mind.decide. */

/** „kolik jsem utratil za jídlo?“, „a v říjnu?“ nad výpisem zpracovaným v této konverzaci – z tabulky pohybů, bez modelu. */
/** K5: jak dovednosti nad výpisem pochopily otázku (filtry slovy uživatele) – JEDNO místo pro výpis, výpis s výpočtem i výpis v měně. */
internal fun understoodNote(text: String, prev: String?): String = cz.axiom.vega.core.Statement.understood(text, prev)?.let { "; z otázky jsem vzala $it" } ?: ""

internal val statement = object : Skill {
    override val name = "výpis"
    override fun answer(t: Turn) = t.table?.let { cz.axiom.vega.core.Statement.spendQuery(it, t.text, t.prev, t.now.toLocalDate()) }
        ?.let { Answer(it, name, Source.VYPIS, "dotaz na útraty nad výpisem zpracovaným v této konverzaci" +
            understoodNote(t.text, t.prev)) }
}

/** „ulož pohyby / kategorie / pravidelné platby do Excelu“ nad výpisem z této konverzace (dřív Ops.exportFollowUp). Obecné „ulož to“ sem nepatří. */
internal val export = object : Skill {
    override val name = "export"
    private val target = Regex("\\b(do|v|na|pro|jako)\\s+(excel\\w*|xlsx|csv|tabulk\\w*)|\\b(excel\\w*|csv)\\b")
    private val verb = Regex("\\b(uloz|ulozit|exportuj|export|stahni|posli|poslat|dej|preved|prevest|chci|udelej|vytvor|potrebuju|muzes|hod)")
    override fun answer(t: Turn): Decision? {
        val tb = t.table ?: return null
        if (cz.axiom.vega.core.Statement.amountCol(tb) < 0) return null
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

/** Výtah bez modelu (TextDigest): příloha + „shrň“, „Shrň mi tohle: …“, „shrň to“ po vloženém textu, samotný vložený článek. */
internal val digest = object : Skill {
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

/** „ulož to do Wordu“, „převeď to jako PDF“ po textové odpovědi (dopis, e-mail, plán); tabulka a výpis jdou exportem tabulky. */
internal val document = object : Skill {
    override val name = "dokument"
    private val cmd = Regex("(?iu)(?<!\\p{L})(ulož|uložit|exportuj|převeď|dej|udělej|vytvoř|stáhni|chci)(?!\\p{L}).{0,30}(?<!\\p{L})(word\\p{L}*|docx|pdf\\p{L}*|dokument\\p{L}*)(?!\\p{L})")
    override fun answer(t: Turn): Decision? = if (!cmd.containsMatchIn(t.text) || Regex("(?iu)tabulk|csv|excel|výpis").containsMatchIn(t.text)) null
        else Act(Action.SaveDocument(Regex("(?i)pdf").containsMatchIn(t.text)), name, Source.EXPORT, "pokyn uložit poslední odpověď jako dokument")
}

/** „ulož to jako csv“, „exportuj výsledek do excelu“ – zobrazená tabulka této konverzace; „vytvoř mi tabulku na svatbu“ je nová tabulka. */
internal val resultExport = object : Skill {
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

/** „Je to pravdivé?“ s ≥ 2 texty (přílohy nebo bloky oddělené „---“), nebo další doklad k rozpracovanému hodnocení. */
internal val evidence = object : Skill {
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
