package io.github.lianehpixel.federpad.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.lianehpixel.federpad.daten.Wdh
import io.github.lianehpixel.federpad.daten.Wiederholen
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

val Tinte = Color(0xFF1F2B2D)
val Gedaempft = Color(0xFF66706F)
val Linie = Color(0xFFE4E8E7)
val Rahmen = Color(0xFFD5DBDA)
val Grund = Color(0xFFEFF1F0)
val PetrolText = Color(0xFF146F74)
val Himbeertext = Color(0xFF9C2F4A)
val Ocker = Color(0xFFC9962C)
val Haken = Color(0xFF17797E)

val FARBEN: Map<String, Pair<Color, Color>> = mapOf(
    "petrol" to (Color(0xFF17797E) to Color(0xFF23946F)),
    "himbeere" to (Color(0xFFA8324F) to Color(0xFFC2425F)),
    "gruen" to (Color(0xFF18765A) to Color(0xFF2FA37A)),
    "ocker" to (Color(0xFFB58118) to Color(0xFFC9962C)),
    "navy" to (Color(0xFF1E2D4A) to Color(0xFF3A5590)),
)
val STERN_FARBEN = Color(0xFF17797E) to Color(0xFFA8324F)
val FARB_NAMEN = mapOf("petrol" to "Petrol", "himbeere" to "Himbeere", "gruen" to "Grün", "ocker" to "Ocker", "navy" to "Navy")

fun farben(f: String) = FARBEN[f] ?: FARBEN.getValue("petrol")
fun verlauf(f: Pair<Color, Color>) = Brush.linearGradient(listOf(f.first, f.second))

@Composable
fun FederTheme(inhalt: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Tinte, onPrimary = Color.White, secondary = Haken,
            background = Color.White, surface = Color.White, onSurface = Tinte, onBackground = Tinte,
            surfaceVariant = Color(0xFFF0F2F1), outline = Rahmen,
        ),
        content = inhalt,
    )
}

/** Eine elliptische radiale Fläche wie CSS radial-gradient(W% H% at X% Y%, farbe, transparent stop%). */
private fun DrawScope.ellipse(wPct: Float, hPct: Float, xPct: Float, yPct: Float, farbe: Color, stop: Float) {
    val mitte = Offset(size.width * xPct, size.height * yPct)
    val rx = size.width * wPct
    val ry = size.height * hPct
    scale(1f, ry / rx, pivot = mitte) {
        drawCircle(
            Brush.radialGradient(0f to farbe, stop to Color.Transparent, center = mitte, radius = rx),
            radius = rx * 1.5f, center = mitte,
        )
    }
}

/** Der Feder-Schimmer oben (Werte von Lia, Handy: 640 px hoch). */
fun Modifier.federSchimmer(): Modifier = drawBehind {
    ellipse(1.10f, 0.90f, 0f, 0f, Color(27, 140, 145).copy(alpha = .72f), .64f)
    ellipse(0.70f, 0.80f, 0.45f, 0f, Color(35, 145, 106).copy(alpha = .44f), .62f)
    ellipse(0.90f, 0.90f, 1f, 0f, Color(190, 66, 95).copy(alpha = .60f), .62f)
    ellipse(0.60f, 0.60f, 0.75f, 0f, Color(181, 129, 24).copy(alpha = .40f), .62f)
}

/** Zarter Schimmer der Aufgabenkarte. */
fun Modifier.kartenSchimmer(): Modifier = drawBehind {
    drawRect(Color.White.copy(alpha = .94f))
    ellipse(0.90f, 0.60f, 1f, 0f, Color(190, 66, 95).copy(alpha = .14f), .60f)
    ellipse(0.70f, 0.50f, 0f, 0f, Color(27, 140, 145).copy(alpha = .18f), .60f)
}

@Composable
fun SchimmerFlaeche(hoehe: Dp = 640.dp) {
    Box(Modifier.fillMaxWidth().height(hoehe).federSchimmer())
}

/* ------------------------------------------------------------ Texte */

private val WT = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
private val WT_LANG = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
private val MON_LANG = listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
private val MON = listOf("Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sep.", "Okt.", "Nov.", "Dez.")
val WOCHENTAGE = WT
val WOCHENTAGE_LANG = WT_LANG

fun zeitText(s: String?, mitZeit: Boolean = true): String {
    val d = Wiederholen.parse(s) ?: return ""
    val heute = LocalDateTime.now().toLocalDate()
    val t = ChronoUnit.DAYS.between(heute, d.toLocalDate())
    val tag = when {
        t == 0L -> "Heute"
        t == 1L -> "Morgen"
        t == -1L -> "Gestern"
        t in 2..6 -> WT[d.dayOfWeek.value - 1]
        else -> "${d.dayOfMonth}. ${MON[d.monthValue - 1]}" + if (d.year != heute.year) " ${d.year}" else ""
    }
    return if (mitZeit && !(d.hour == 0 && d.minute == 0)) "$tag ${d.hour}:${"%02d".format(d.minute)}" else tag
}

fun wdhText(w: Wdh?): String {
    if (w == null) return ""
    val n = w.alle
    return when (w.art) {
        "tag" -> if (n == 1) "Täglich" else "Alle $n Tage"
        "woche" -> {
            val tage = w.tage.sorted()
            when {
                tage.size == 1 -> if (n == 1) "Jeden ${WT_LANG[tage[0] - 1]}" else "Alle $n Wochen am ${WT[tage[0] - 1]}"
                tage.size > 1 -> (if (n == 1) "Wöchentlich " else "Alle $n Wochen ") + tage.joinToString(", ") { WT[it - 1] }
                else -> if (n == 1) "Wöchentlich" else "Alle $n Wochen"
            }
        }
        "monat" -> if (w.nth != null) {
            val o = if (w.nth == -1) "letzten" else "${w.nth}."
            (if (n == 1) "Jeden $o " else "Alle $n Monate am $o ") + WT_LANG[(w.wt ?: 1) - 1]
        } else (if (n == 1) "Monatlich" else "Alle $n Monate") + (w.tag?.let { " am $it." } ?: "")
        "jahr" -> (if (n == 1) "Jährlich" else "Alle $n Jahre") + if (w.tag != null && w.monat != null) " am ${w.tag}. ${MON_LANG[w.monat - 1]}" else ""
        else -> ""
    }
}
