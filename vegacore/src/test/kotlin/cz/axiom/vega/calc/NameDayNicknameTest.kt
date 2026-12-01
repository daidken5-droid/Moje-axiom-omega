package cz.axiom.vega.calc

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Sobota 28. 11. R11 – domácké tvary jmen: „kdy má svátek Jirka / Honza / Míša“. */
class NameDayNicknameTest {
    private fun a(q: String) = Quick.answer(q).also { assertNotNull(it, q) }!!

    @Test fun nicknames() {
        a("kdy má svátek Jirka").let { assertTrue(it.contains("Jiří") && it.contains("24. 4."), it) }
        a("kdy má svátek Honza").let { assertTrue(it.contains("Jan") && it.contains("24. 6."), it) }
        a("kdy má svátek Pepa").let { assertTrue(it.contains("Josef") && it.contains("19. 3."), it) }
        a("kdy slaví svátek Péťa").let { assertTrue(it.contains("22. 2.") && it.contains("17. 8."), it) }   // Petr i Petra
        a("kdy má svátek Míša").let { assertTrue(it.contains("Michal") && it.contains("Michaela"), it) }
    }

    @Test fun fullNamesUnchanged() {
        a("kdy má svátek Jan").let { assertTrue(it.startsWith("Jan má svátek 24. 6."), it) }
        a("kdy má svátek Xyzzy").let { assertTrue(it.contains("nenašel"), it) }
    }
}

class NameDayNicknameTableTest {
    @kotlin.test.Test fun everyTargetIsInCalendar() {
        NameDays.NICK.forEach { (nick, names) ->
            kotlin.test.assertNull(NameDays.spelled(nick), "„$nick“ je samo jméno v kalendáři – do tabulky domáckých tvarů nepatří")
            names.forEach { kotlin.test.assertTrue(NameDays.daysOf(it).isNotEmpty(), "$nick → $it není v kalendáři") }
        }
    }
}
