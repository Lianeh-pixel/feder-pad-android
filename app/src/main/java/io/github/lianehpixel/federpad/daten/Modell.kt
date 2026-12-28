package io.github.lianehpixel.federpad.daten

import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom

/**
 * Gleiches Dateiformat wie Feder Note auf dem Laptop:
 *
 *   <!-- feder-note {"farbe": "petrol", "pos": 0} -->
 *   # Haushalt
 *
 *   - [ ] Pflanzen gießen <!-- {"id": "a1", "details": "…", "wdh": {"art": "tag", "alle": 3}} -->
 *
 * Eine Datei pro Liste im HiDrive-Ordner „System/Feder Notes“.
 */
data class Wdh(
    val art: String,
    val alle: Int = 1,
    val tage: List<Int> = emptyList(),
    val tag: Int? = null,
    val nth: Int? = null,
    val wt: Int? = null,
    val monat: Int? = null,
)

data class Aufgabe(
    val id: String,
    val titel: String,
    val erledigt: Boolean = false,
    val details: String? = null,
    val wdh: Wdh? = null,
    val erinnerung: String? = null,
    val faellig: String? = null,
    val stern: Boolean = false,
    val erledigtAm: String? = null,
    val unter: List<Aufgabe> = emptyList(),
)

data class Liste(
    val datei: String,
    val name: String,
    val farbe: String = "petrol",
    val pos: Int = 99,
    val sort: String = "eigene",
    val aufgaben: List<Aufgabe> = emptyList(),
    val extra: List<String> = emptyList(),
    val geaendert: Long = 0,
    val ohneId: Boolean = false,
)

val FARB_REIHE = listOf("petrol", "himbeere", "gruen", "ocker", "navy")

fun neueId(): String = ByteArray(4).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }

fun dateiname(name: String): String = (name.replace(Regex("[\\\\/:*?\"<>|]"), "").trim().ifEmpty { "Liste" }) + ".md"

object Format {
    private val KOPF = Regex("^<!--\\s*feder-(?:note|pad)\\s+(\\{.*\\})\\s*-->\\s*$")
    private val AUFGABE = Regex("^\\s*[-*] \\[( |x|X)\\] (.*?)(?:\\s*<!--\\s*(\\{.*\\})\\s*-->)?\\s*$")
    private val TITEL = Regex("^#\\s+(.+?)\\s*$")

    fun lesen(datei: String, text: String, geaendert: Long = 0): Liste {
        var name = datei.removeSuffix(".md")
        var farbe = "petrol"
        var pos = 99
        var sort = "eigene"
        var ohneId = false
        val aufgaben = mutableListOf<Aufgabe>()
        val extra = mutableListOf<String>()
        for (z in text.lines()) {
            val kopf = KOPF.matchEntire(z)
            if (kopf != null) {
                runCatching {
                    val k = JSONObject(kopf.groupValues[1])
                    farbe = k.optString("farbe", farbe)
                    pos = k.optInt("pos", pos)
                    sort = k.optString("sort", sort)
                }
                continue
            }
            val t = TITEL.matchEntire(z)
            if (t != null && aufgaben.isEmpty()) { name = t.groupValues[1]; continue }
            val a = AUFGABE.matchEntire(z)
            if (a != null) {
                val eingerueckt = z.takeWhile { it == ' ' || it == '\t' }.let { it.length >= 2 || it.contains('\t') }
                val meta = a.groupValues[3].takeIf { it.isNotEmpty() }?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()
                val id = meta.optString("id").ifEmpty { ohneId = true; neueId() }
                val neu = Aufgabe(
                    id = id,
                    titel = a.groupValues[2].trim(),
                    erledigt = a.groupValues[1].lowercase() == "x",
                    details = meta.optString("details").ifEmpty { null },
                    wdh = meta.optJSONObject("wdh")?.let { w ->
                        val art = w.optString("art")
                        if (art.isEmpty()) null else Wdh(
                            art = art,
                            alle = w.optInt("alle", 1).coerceAtLeast(1),
                            tage = w.optJSONArray("tage")?.let { arr -> (0 until arr.length()).map { arr.optInt(it) } } ?: emptyList(),
                            tag = if (w.has("tag") && !w.isNull("tag")) w.optInt("tag") else null,
                            nth = if (w.has("nth") && !w.isNull("nth") && w.optInt("nth") != 0) w.optInt("nth") else null,
                            wt = if (w.has("wt") && !w.isNull("wt") && w.optInt("wt") != 0) w.optInt("wt") else null,
                            monat = if (w.has("monat") && !w.isNull("monat") && w.optInt("monat") in 1..12) w.optInt("monat") else null,
                        )
                    },
                    erinnerung = meta.optString("erinnerung").ifEmpty { null },
                    faellig = meta.optString("faellig").ifEmpty { null },
                    stern = meta.optBoolean("stern", false),
                    erledigtAm = meta.optString("erledigt_am").ifEmpty { null },
                )
                if (eingerueckt && aufgaben.isNotEmpty()) {
                    val letzte = aufgaben.removeAt(aufgaben.size - 1)
                    aufgaben += letzte.copy(unter = letzte.unter + neu)
                } else aufgaben += neu
                continue
            }
            if (z.isNotBlank()) extra += z
        }
        if (farbe !in FARB_REIHE) farbe = "petrol"
        return Liste(datei, name, farbe, pos, if (sort == "datum") "datum" else "eigene", aufgaben, extra, geaendert, ohneId)
    }

    fun schreiben(l: Liste): String {
        val sb = StringBuilder()
        val kopf = mutableListOf<Pair<String, Any>>("farbe" to l.farbe, "pos" to l.pos)
        if (l.sort == "datum") kopf += "sort" to "datum"
        sb.append("<!-- feder-note ").append(obj(kopf)).append(" -->\n")
        sb.append("# ").append(l.name).append("\n\n")
        fun zeile(a: Aufgabe, einzug: String) {
            val meta = mutableListOf<Pair<String, Any>>("id" to a.id)
            a.details?.takeIf { it.isNotBlank() }?.let { meta += "details" to it }
            a.wdh?.let { w ->
                val wl = mutableListOf<Pair<String, Any>>("art" to w.art, "alle" to w.alle)
                if (w.tage.isNotEmpty()) wl += "tage" to w.tage
                w.tag?.let { wl += "tag" to it }
                w.nth?.let { wl += "nth" to it }
                w.wt?.let { wl += "wt" to it }
                w.monat?.let { wl += "monat" to it }
                meta += "wdh" to RohJson(obj(wl))
            }
            a.erinnerung?.takeIf { it.isNotBlank() }?.let { meta += "erinnerung" to it }
            a.faellig?.takeIf { it.isNotBlank() }?.let { meta += "faellig" to it }
            if (a.stern) meta += "stern" to true
            a.erledigtAm?.let { meta += "erledigt_am" to it }
            val titel = a.titel.replace("\n", " ").trim().ifEmpty { "Ohne Titel" }
            sb.append(einzug).append("- [").append(if (a.erledigt) "x" else " ").append("] ").append(titel)
                .append(" <!-- ").append(obj(meta)).append(" -->\n")
        }
        for (a in l.aufgaben) {
            zeile(a, "")
            a.unter.forEach { zeile(it, "  ") }
        }
        if (l.extra.isNotEmpty()) {
            sb.append("\n")
            l.extra.forEach { sb.append(it).append("\n") }
        }
        return sb.toString()
    }

    private class RohJson(val text: String)

    /** JSON im gleichen Stil wie Python (json.dumps): ", " und ": ". */
    private fun obj(felder: List<Pair<String, Any>>): String =
        felder.joinToString(", ", "{", "}") { (k, v) -> JSONObject.quote(k) + ": " + wert(v) }

    private fun wert(v: Any): String = when (v) {
        is RohJson -> v.text
        is String -> JSONObject.quote(v).replace("\\/", "/")
        is Boolean -> if (v) "true" else "false"
        is Int -> v.toString()
        is List<*> -> v.joinToString(", ", "[", "]") { wert(it!!) }
        else -> JSONArray().put(v).toString().removePrefix("[").removeSuffix("]")
    }
}
