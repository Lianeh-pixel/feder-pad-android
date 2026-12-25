package io.github.lianehpixel.federpad.daten

import android.content.Context
import java.time.LocalDateTime

/** Alle Änderungen an Listen und Aufgaben (von der Oberfläche und aus Benachrichtigungen). */
class Pad(private val ctx: Context) {
    val ablage = Ablage(ctx)

    fun listen(): List<Liste> = ablage.alleListen().map { l ->
        // Wiederkehrende, deren Tag gekommen ist, wieder öffnen und nach oben stellen.
        val auf = l.aufgaben.map { Wiederholen.wiederOeffnen(it) }
        if (auf == l.aufgaben) l else {
            val wieder = auf.filterIndexed { i, a -> a !== l.aufgaben[i] }
            val neu = l.copy(aufgaben = wieder + auf.filterIndexed { i, a -> a === l.aufgaben[i] })
            runCatching { ablage.schreiben(neu) }
            neu
        }
    }

    private fun finde(listen: List<Liste>, datei: String) =
        listen.firstOrNull { it.datei == datei } ?: throw IllegalStateException("Liste nicht gefunden: $datei")

    private fun fertig() { Erinnerungen.planen(ctx) }

    fun listeSpeichern(datei: String?, name: String, farbe: String): String {
        val listen = listen()
        val ergebnis: String
        if (datei != null) {
            val l = finde(listen, datei)
            val neuName = dateiname(name)
            if (neuName != l.datei && listen.any { it.datei == neuName })
                throw IllegalStateException("Eine Liste mit diesem Namen gibt es schon.")
            ergebnis = ablage.schreiben(l.copy(name = name, farbe = farbe))
            if (ergebnis != l.datei) ablage.loeschen(l.datei)
        } else {
            var n = name
            var i = 2
            while (listen.any { it.datei == dateiname(n) }) { n = "$name $i"; i++ }
            val pos = (listen.filter { it.pos < 99 }.maxOfOrNull { it.pos } ?: (listen.size - 1)) + 1
            ergebnis = ablage.schreiben(Liste(dateiname(n), n, farbe, pos))
        }
        fertig()
        return ergebnis
    }

    fun listeLoeschen(datei: String) { ablage.loeschen(datei); fertig() }

    /** Speichert eine neue oder geänderte Aufgabe, auch beim Verschieben in eine andere Liste. */
    fun aufgabeSpeichern(quelle: String?, ziel: String, a: Aufgabe) {
        val listen = listen()
        val zl = finde(listen, ziel)
        val ql = quelle?.let { q -> listen.firstOrNull { it.datei == q } } ?: zl
        val alt = ql.aufgaben.firstOrNull { it.id == a.id }
        if (alt != null && ql.datei != zl.datei) {
            ablage.schreiben(ql.copy(aufgaben = ql.aufgaben.filter { it.id != a.id }))
        }
        val neu = if (alt != null && ql.datei == zl.datei) zl.aufgaben.map { if (it.id == a.id) a else it }
                  else zl.aufgaben + a
        ablage.schreiben(zl.copy(aufgaben = neu))
        fertig()
    }

    fun aufgabeLoeschen(datei: String, id: String) {
        val l = finde(listen(), datei)
        ablage.schreiben(l.copy(aufgaben = l.aufgaben.filter { it.id != id }))
        fertig()
    }

    /** Hakt ab oder öffnet wieder (auch Unteraufgaben). Gibt bei wiederkehrenden Aufgaben den nächsten Termin zurück. */
    fun abhaken(datei: String, id: String): LocalDateTime? {
        val l = finde(listen(), datei)
        var naechster: LocalDateTime? = null
        val jetzt = Wiederholen.text(Wiederholen.jetzt())
        val neu = l.aufgaben.map { a ->
            when {
                a.id == id && a.erledigt -> a.copy(erledigt = false, erledigtAm = null)
                a.id == id -> {
                    val (b, n) = Wiederholen.abhaken(a)
                    naechster = n
                    b
                }
                a.unter.any { it.id == id } -> a.copy(unter = a.unter.map {
                    if (it.id != id) it else if (it.erledigt) it.copy(erledigt = false, erledigtAm = null) else it.copy(erledigt = true, erledigtAm = jetzt)
                })
                else -> a
            }
        }
        ablage.schreiben(l.copy(aufgaben = neu))
        fertig()
        return naechster
    }

    /** Neue Reihenfolge der Aufgaben einer Liste (ids von oben nach unten). */
    fun ordnen(datei: String, ids: List<String>) {
        val l = finde(listen(), datei)
        val rang = ids.withIndex().associate { it.value to it.index }
        val neu = l.aufgaben.withIndex().sortedBy { rang[it.value.id] ?: (10_000 + it.index) }.map { it.value }
        ablage.schreiben(l.copy(aufgaben = neu))
    }

    fun sortieren(datei: String, sort: String) {
        val l = finde(listen(), datei)
        ablage.schreiben(l.copy(sort = sort))
    }

    /** Reihenfolge der Listen (Dateinamen von links nach rechts). */
    fun listenOrdnen(dateien: List<String>) {
        val listen = listen()
        dateien.forEachIndexed { i, d -> listen.firstOrNull { it.datei == d }?.let { if (it.pos != i) ablage.schreiben(it.copy(pos = i)) } }
    }
}
