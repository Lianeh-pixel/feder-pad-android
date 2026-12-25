package io.github.lianehpixel.federpad.daten

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Wiederhol-Regeln, gleiche Rechnung wie auf dem Laptop (store.py). */
object Wiederholen {
    private val ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    fun parse(s: String?): LocalDateTime? = s?.let { runCatching { LocalDateTime.parse(it.take(16), ISO) }.getOrNull() }
    fun text(d: LocalDateTime): String = d.format(ISO)
    fun jetzt(): LocalDateTime = LocalDateTime.now().withSecond(0).withNano(0)

    private fun monatPlus(d: LocalDateTime, n: Int, tag: Int): LocalDateTime {
        val m = d.withDayOfMonth(1).plusMonths(n.toLong())
        return m.withDayOfMonth(minOf(tag, m.toLocalDate().lengthOfMonth()))
    }

    fun naechster(w: Wdh, basis: LocalDateTime, nach: LocalDateTime): LocalDateTime? {
        val n = w.alle.coerceAtLeast(1)
        var d = basis
        repeat(5000) {
            d = when (w.art) {
                "tag" -> d.plusDays(n.toLong())
                "woche" -> {
                    val tage = w.tage.toSortedSet()
                    if (tage.isEmpty()) d.plusWeeks(n.toLong()) else {
                        val startWoche = basis.toLocalDate().with(DayOfWeek.MONDAY)
                        var k = d.plusDays(1)
                        while (true) {
                            val wo = ChronoUnit.WEEKS.between(startWoche, k.toLocalDate().with(DayOfWeek.MONDAY))
                            if (k.dayOfWeek.value in tage && wo % n == 0L) break
                            k = k.plusDays(1)
                        }
                        k
                    }
                }
                "monat" -> if (w.nth != null) {
                    val wt = DayOfWeek.of(w.wt ?: basis.dayOfWeek.value)
                    val m = d.withDayOfMonth(1).plusMonths(n.toLong())
                    val tag: LocalDate = if (w.nth > 0)
                        m.toLocalDate().with(TemporalAdjusters.dayOfWeekInMonth(w.nth, wt))
                    else m.toLocalDate().with(TemporalAdjusters.lastInMonth(wt))
                    // Fünfter Wochentag gibt es nicht immer: dann der letzte.
                    val sicher = if (tag.month != m.month) m.toLocalDate().with(TemporalAdjusters.lastInMonth(wt)) else tag
                    sicher.atTime(d.toLocalTime())
                } else monatPlus(d, n, w.tag ?: basis.dayOfMonth)
                "jahr" -> {
                    val t = w.tag ?: basis.dayOfMonth
                    val x = monatPlus(d, 12 * n, t)
                    if (w.monat == null) x else {
                        val m = java.time.YearMonth.of(x.year, w.monat)
                        x.withDayOfMonth(1).withMonth(w.monat).withDayOfMonth(minOf(t, m.lengthOfMonth()))
                    }
                }
                else -> return null
            }
            if (d.isAfter(nach)) return d
        }
        return null
    }

    /** Erledigte wiederkehrende Aufgabe ab dem Tag ihres nächsten Termins wieder öffnen. */
    fun wiederOeffnen(a: Aufgabe, heute: LocalDate = LocalDate.now()): Aufgabe {
        if (!a.erledigt || a.wdh == null) return a
        val t = parse(a.erinnerung) ?: parse(a.faellig) ?: return a
        if (t.toLocalDate().isAfter(heute)) return a
        return a.copy(erledigt = false, erledigtAm = null, unter = a.unter.map { it.copy(erledigt = false, erledigtAm = null) })
    }

    /** Hakt ab. Wiederkehrende kommen zu „Erledigt“ und springen zum nächsten Termin. */
    fun abhaken(a: Aufgabe, jetzt: LocalDateTime = jetzt()): Pair<Aufgabe, LocalDateTime?> {
        val w = a.wdh
        if (w != null) {
            val erin = parse(a.erinnerung)
            val faellig = parse(a.faellig)
            val basis = erin ?: faellig ?: jetzt.toLocalDate().atStartOfDay()
            val ab = if (basis.isAfter(jetzt)) basis else jetzt
            val neu = naechster(w, basis, ab)
            if (neu != null) {
                // Wiederkehrend: gilt als erledigt, merkt sich aber schon den nächsten Termin.
                // Am Tag des nächsten Termins wird sie von selbst wieder offen (wiederOeffnen).
                return (if (erin != null) a.copy(erinnerung = text(neu), erledigt = true, erledigtAm = text(jetzt))
                else a.copy(faellig = text(neu.toLocalDate().atStartOfDay()), erledigt = true, erledigtAm = text(jetzt))) to neu
            }
        }
        return a.copy(erledigt = true, erledigtAm = text(jetzt)) to null
    }
}
