package io.github.lianehpixel.federpad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.lianehpixel.federpad.daten.Wiederholen
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

private val MONATE = listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
private val MON_K = listOf("Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sep.", "Okt.", "Nov.", "Dez.")

/** Weiße Fensterkarte (Entwurf C): zarter Schimmer oben, kleine Überschrift, großer Wert, unten Abbrechen/Fertig. */
@Composable
fun FensterKarte(
    ueber: String, gross: String, onZu: () -> Unit, onFertig: () -> Unit,
    rechtsOben: (@Composable () -> Unit)? = null, grossZeilen: Int = 1, inhalt: @Composable ColumnScope.() -> Unit,
) {
    // Kein eigenes Dialog-Fenster: ein nicht fokussierbares Popup über der ganzen Seite.
    // So nimmt Android der App nicht den Fokus weg und die Tastatur flackert nicht.
    val sicht = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { sicht.animateTo(1f, androidx.compose.animation.core.tween(180)) }
    androidx.activity.compose.BackHandler { onZu() }
    androidx.compose.ui.window.Popup(
        popupPositionProvider = object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize,
            ) = androidx.compose.ui.unit.IntOffset.Zero
        },
        onDismissRequest = null,
        properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = false),
    ) {
      Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = sicht.value }.background(Color(0x66000000))
            .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onZu() },
        contentAlignment = Alignment.Center,
      ) {
        Column(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { }
                .shadow(20.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Color.White),
        ) {
            Box {
                Box(Modifier.matchParentSize().kartenSchimmer())
                Row(Modifier.padding(start = 22.dp, end = 8.dp, top = 22.dp, bottom = 6.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(ueber, fontSize = 13.sp, color = Gedaempft)
                        Text(gross, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = Tinte, maxLines = grossZeilen,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp).height((30 * grossZeilen).dp))
                    }
                    rechtsOben?.invoke()
                }
            }
            inhalt()
            Box(Modifier.fillMaxWidth().height(1.dp).background(Linie))
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onZu) { Text("Abbrechen", fontSize = 15.sp, color = Gedaempft) }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.height(44.dp).shadow(6.dp, CircleShape, spotColor = Color(0x5517797E)).clip(CircleShape)
                        .background(KnopfVerlauf).clickable(onClick = onFertig).padding(horizontal = 26.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Fertig", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
            }
        }
      }
    }
}

@Composable
fun RundKnopf(t: String, onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clip(CircleShape).border(BorderStroke(1.dp, Rahmen), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { Text(t, fontSize = 19.sp, color = Tinte) }
}

/** Datum und Uhrzeit in einem Fenster (Entwurf C): großes Datum oben, Kalender, Uhrzeit mit − und +. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminDialog(start: String?, hatZeit: Boolean, onZu: () -> Unit, onFertig: (String, Boolean) -> Unit) {
    val anfang = Wiederholen.parse(start)
    val heute = LocalDate.now()
    var tag by remember { mutableStateOf(anfang?.toLocalDate() ?: heute.plusDays(1)) }
    // Keine voreingestellte Uhrzeit: ohne Zeit wird nur der Tag gemerkt (keine Benachrichtigung).
    var uhr by remember { mutableStateOf<LocalTime?>(if (hatZeit) anfang?.toLocalTime() else null) }
    var monat by remember { mutableStateOf(YearMonth.from(tag)) }
    var uhrWahl by remember { mutableStateOf(false) }

    val grossText = "${WOCHENTAGE[tag.dayOfWeek.value - 1]}, ${tag.dayOfMonth}. ${MON_K[tag.monthValue - 1]}" +
        if (tag.year != heute.year) " ${tag.year}" else ""
    FensterKarte("Erinnerung", grossText, onZu, onFertig = { val u = uhr; onFertig(Wiederholen.text(LocalDateTime.of(tag, u ?: LocalTime.MIDNIGHT)), u != null) }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { monat = monat.minusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Voriger Monat", tint = Gedaempft) }
            Text("${MONATE[monat.monthValue - 1]} ${monat.year}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Tinte,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { monat = monat.plusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Nächster Monat", tint = Gedaempft) }
        }
        Column(Modifier.padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth()) {
                listOf("M", "D", "M", "D", "F", "S", "S").forEach {
                    Text(it, fontSize = 12.sp, color = Gedaempft, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            val erster = monat.atDay(1)
            val versatz = erster.dayOfWeek.value - 1
            val zellen = versatz + monat.lengthOfMonth()
            (0 until (zellen + 6) / 7).forEach { w ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    (0 until 7).forEach { d ->
                        val n = w * 7 + d - versatz + 1
                        Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                            if (n in 1..monat.lengthOfMonth()) {
                                val t = monat.atDay(n)
                                val gewaehlt = t == tag
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape)
                                        .then(if (gewaehlt) Modifier.background(Haken) else if (t == heute) Modifier.border(BorderStroke(1.5.dp, Haken), CircleShape) else Modifier)
                                        .clickable { tag = t },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$n", fontSize = 14.sp, fontWeight = if (gewaehlt) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (gewaehlt) Color.White else if (t == heute) PetrolText else Tinte)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Linie))
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { uhrWahl = true }.padding(start = 22.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val u = uhr
            Icon(Icons.Rounded.Schedule, null, tint = if (u != null) Himbeertext else Gedaempft, modifier = Modifier.size(22.dp))
            if (u == null) Text("Zeit festlegen", fontSize = 15.sp, color = Gedaempft, modifier = Modifier.weight(1f))
            else {
                Text("${u.hour}:${"%02d".format(u.minute)}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Tinte, modifier = Modifier.weight(1f))
                IconButton(onClick = { uhr = null }) { Icon(Icons.Rounded.Close, "Zeit entfernen", tint = Gedaempft, modifier = Modifier.size(18.dp)) }
            }
        }
    }

    if (uhrWahl) {
        val zeitState = rememberTimePickerState(initialHour = uhr?.hour ?: 9, initialMinute = uhr?.minute ?: 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { uhrWahl = false },
            containerColor = Color.White, shape = RoundedCornerShape(28.dp),
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    TimePicker(state = zeitState, colors = TimePickerDefaults.colors(
                        clockDialSelectedContentColor = Color.White, selectorColor = Haken,
                        timeSelectorSelectedContainerColor = Color(0xFFD6EBEA), timeSelectorSelectedContentColor = Tinte,
                    ))
                }
            },
            confirmButton = {
                TextButton(onClick = { uhr = LocalTime.of(zeitState.hour, zeitState.minute); uhrWahl = false }) {
                    Text("OK", color = PetrolText, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { uhrWahl = false }) { Text("Abbrechen", color = Gedaempft) } },
        )
    }
}

/** Kleine Marke unter der Schnelleingabe („Morgen 9:00 ×“). */
@Composable
fun Marke(text: String, farbe: Color, onWeg: () -> Unit) {
    Row(
        Modifier.height(32.dp).background(farbe.copy(alpha = .08f), RoundedCornerShape(999.dp)).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = farbe)
        IconButton(onClick = onWeg, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.Close, "Entfernen", tint = farbe, modifier = Modifier.size(14.dp))
        }
    }
}
