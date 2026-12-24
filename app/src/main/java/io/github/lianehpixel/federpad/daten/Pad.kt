package io.github.lianehpixel.federpad.daten

import android.content.Context
import java.time.LocalDateTime

/** Alle Änderungen an Listen und Aufgaben (von der Oberfläche und aus Benachrichtigungen). */
class Pad(private val ctx: Context) {
    val ablage = Ablage(ctx)

    fun listen(): List<Liste> = ablage.alleListen()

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

    /** Hakt ab oder öffnet wieder. Gibt bei wiederkehrenden Aufgaben den nächsten Termin zurück. */
    fun abhaken(datei: String, id: String): LocalDateTime? {
        val l = finde(listen(), datei)
        var naechster: LocalDateTime? = null
        val neu = l.aufgaben.map { a ->
            if (a.id != id) a
            else if (a.erledigt) a.copy(erledigt = false, erledigtAm = null)
            else Wiederholen.abhaken(a).also { naechster = it.second }.first
        }
        ablage.schreiben(l.copy(aufgaben = neu))
        fertig()
        return naechster
    }
}
