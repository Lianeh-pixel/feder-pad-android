package io.github.lianehpixel.federpad.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lianehpixel.federpad.daten.Aufgabe
import io.github.lianehpixel.federpad.daten.FARB_REIHE
import io.github.lianehpixel.federpad.daten.Liste
import io.github.lianehpixel.federpad.daten.Wdh
import io.github.lianehpixel.federpad.daten.Wiederholen
import io.github.lianehpixel.federpad.daten.neueId
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

/** Was im Blatt „Aufgabe“ gerade eingestellt ist. */
data class EditorZustand(
    val id: String?,
    val quelle: String?,
    val ziel: String,
    val titel: String = "",
    val details: String = "",
    val stern: Boolean = false,
    val modus: String = "nie",          // nie, tag, woche, monat, jahr, eigene
    val einheit: String = "tag",
    val alle: Int = 1,
    val tage: List<Int> = emptyList(),
    val nth: Int = 0,
    val wt: Int = 0,
    val erinnerung: String? = null,
    val faellig: String? = null,
    val alt: Aufgabe? = null,
    val sicher: Boolean = false,
) {
    val neu get() = id == null

    fun anker(): LocalDateTime = Wiederholen.parse(erinnerung) ?: Wiederholen.parse(faellig) ?: Wiederholen.jetzt()

    fun wdh(): Wdh? {
        if (modus == "nie") return null
        val art = if (modus == "eigene") einheit else modus
        val n = if (modus == "eigene") alle else 1
        val a = anker()
        return when (art) {
            "woche" -> Wdh(art, n, tage = tage.ifEmpty { listOf(a.dayOfWeek.value) }.sorted())
            "monat" -> if (modus == "eigene" && nth != 0) Wdh(art, n, nth = nth, wt = if (wt != 0) wt else a.dayOfWeek.value)
                       else Wdh(art, n, tag = a.dayOfMonth)
            else -> Wdh(art, n)
        }
    }

    fun alsAufgabe(): Aufgabe {
        val w = wdh()
        val basis = alt ?: Aufgabe(id = neueId(), titel = "")
        return basis.copy(
            id = id ?: basis.id,
            titel = titel.trim(),
            details = details.trim().ifEmpty { null },
            stern = stern,
            wdh = w,
            erinnerung = erinnerung,
            faellig = if (w != null && erinnerung == null) (faellig ?: Wiederholen.text(Wiederholen.jetzt().toLocalDate().atStartOfDay())) else null,
        )
    }

    companion object {
        fun neu(ziel: String) = EditorZustand(id = null, quelle = null, ziel = ziel)

        fun aus(a: Aufgabe, datei: String): EditorZustand {
            val w = a.wdh
            var modus = w?.art ?: "nie"
            if (w != null && (w.alle > 1 || w.nth != null || (w.art == "woche" && w.tage.size > 1))) modus = "eigene"
            return EditorZustand(
                id = a.id, quelle = datei, ziel = datei, titel = a.titel, details = a.details ?: "", stern = a.stern,
                modus = modus, einheit = w?.art ?: "tag", alle = w?.alle ?: 1, tage = w?.tage ?: emptyList(),
                nth = w?.nth ?: 0, wt = w?.wt ?: 0, erinnerung = a.erinnerung, faellig = a.faellig, alt = a,
            )
        }
    }
}

data class ListeDlg(val datei: String?, val name: String, val farbe: String)

@Composable
private fun Beschriftung(t: String, zusatz: String? = null) {
    Row {
        Text(t, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Gedaempft)
        if (zusatz != null) Text(" · $zusatz", fontSize = 13.sp, color = Gedaempft)
    }
}

@Composable
private fun Feld(wert: String, onWert: (String) -> Unit, gross: Boolean, platzhalter: String, fokus: FocusRequester? = null) {
    Column {
        Box(Modifier.padding(vertical = 8.dp)) {
            if (wert.isEmpty()) Text(platzhalter, fontSize = if (gross) 18.sp else 14.sp, color = Color(0xFF7D8786))
            BasicTextField(
                value = wert, onValueChange = onWert, singleLine = !gross,
                textStyle = TextStyle(fontSize = if (gross) 18.sp else 14.sp, fontWeight = if (gross) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (gross) Tinte else Gedaempft),
                cursorBrush = SolidColor(Haken),
                modifier = Modifier.fillMaxWidth().let { if (fokus != null) it.focusRequester(fokus) else it },
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Linie))
    }
}

@Composable
private fun Segment(optionen: List<Pair<String, String>>, wahl: String, onWahl: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFFF0F2F1)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        optionen.forEach { (k, t) ->
            val an = k == wahl
            Box(
                Modifier.weight(1f).height(36.dp).clip(CircleShape).background(if (an) Tinte else Color.Transparent).clickable { onWahl(k) },
                contentAlignment = Alignment.Center,
            ) { Text(t, fontSize = 13.sp, fontWeight = if (an) FontWeight.SemiBold else FontWeight.Medium, color = if (an) Color.White else Tinte, maxLines = 1) }
        }
    }
}

@Composable
private fun KleinChip(t: String, an: Boolean, breite: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.height(34.dp).let { if (breite) it.width(40.dp) else it }.clip(CircleShape)
            .then(if (an) Modifier.background(Tinte) else Modifier.background(Color.White).border(BorderStroke(1.dp, Rahmen), CircleShape))
            .clickable(onClick = onClick).padding(horizontal = if (breite) 0.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(t, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (an) Color.White else Tinte) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Bearbeiten(
    zustand: EditorZustand,
    listen: List<Liste>,
    onAendern: (EditorZustand) -> Unit,
    onZu: () -> Unit,
    onSpeichern: (EditorZustand) -> Unit,
    onLoeschen: (EditorZustand) -> Unit,
) {
    val E = zustand
    val ctx = LocalContext.current
    val blatt = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fokus = remember { FocusRequester() }
    var listenMenue by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (E.neu) runCatching { fokus.requestFocus() } }

    fun zeitWaehlen() {
        val start = Wiederholen.parse(E.erinnerung) ?: Wiederholen.jetzt().plusDays(1).withHour(9).withMinute(0)
        DatePickerDialog(ctx, { _, j, m, t ->
            TimePickerDialog(ctx, { _, h, min ->
                onAendern(E.copy(erinnerung = Wiederholen.text(LocalDateTime.of(j, m + 1, t, h, min))))
            }, start.hour, start.minute, true).show()
        }, start.year, start.monthValue - 1, start.dayOfMonth).show()
    }

    ModalBottomSheet(onDismissRequest = onZu, sheetState = blatt, containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), dragHandle = null) {
        Box {
            Box(Modifier.fillMaxWidth().height(200.dp).kartenSchimmer())
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()
                    .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(Rahmen))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (E.neu) "Neue Aufgabe" else "Aufgabe", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Tinte, modifier = Modifier.weight(1f))
                    Box {
                        Row(Modifier.clip(CircleShape).clickable { listenMenue = true }.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Liste: " + (listen.firstOrNull { it.datei == E.ziel }?.name ?: ""), fontSize = 14.sp, color = Gedaempft)
                            Icon(Icons.Rounded.ArrowDropDown, null, tint = Gedaempft)
                        }
                        DropdownMenu(expanded = listenMenue, onDismissRequest = { listenMenue = false }) {
                            listen.forEach { l ->
                                DropdownMenuItem(
                                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(verlauf(farben(l.farbe)))) },
                                    text = { Text(l.name) }, onClick = { listenMenue = false; onAendern(E.copy(ziel = l.datei)) })
                            }
                        }
                    }
                    IconButton(onClick = { onAendern(E.copy(stern = !E.stern)) }) {
                        if (E.stern) Icon(Icons.Rounded.Star, "Markierung entfernen", tint = Ocker)
                        else Icon(Icons.Rounded.StarBorder, "Markieren", tint = Color(0xFF7D8786))
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Beschriftung("Titel")
                    Feld(E.titel, { onAendern(E.copy(titel = it)) }, gross = true, platzhalter = "Was ist zu tun?", fokus = fokus)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Beschriftung("Details (klein, wenn nötig)")
                    Feld(E.details, { onAendern(E.copy(details = it)) }, gross = false, platzhalter = "Optional")
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Beschriftung("Wiederholen", "„Eigene“ z. B. für jeden 2. Mittwoch")
                    Segment(listOf("nie" to "Nie", "tag" to "Tag", "woche" to "Woche", "monat" to "Monat", "jahr" to "Jahr", "eigene" to "Eigene"), E.modus) { k ->
                        onAendern(when (k) {
                            "eigene" -> E.copy(modus = k, alle = if (E.alle < 2 && E.nth == 0) 2 else E.alle)
                            "nie" -> E.copy(modus = k)
                            else -> E.copy(modus = k, einheit = k)
                        })
                    }
                    if (E.modus == "eigene") {
                        val namen = mapOf("tag" to ("Tag" to "Tage"), "woche" to ("Woche" to "Wochen"), "monat" to ("Monat" to "Monate"), "jahr" to ("Jahr" to "Jahre"))
                        val nm = namen.getValue(E.einheit)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Alle ", fontSize = 15.sp, color = Tinte)
                            Text("${E.alle}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Tinte)
                            Text(" " + if (E.alle == 1) nm.first else nm.second, fontSize = 15.sp, color = Tinte, modifier = Modifier.weight(1f))
                            Rund("−") { onAendern(E.copy(alle = (E.alle - 1).coerceAtLeast(1))) }
                            Spacer(Modifier.width(8.dp))
                            Rund("+") { onAendern(E.copy(alle = (E.alle + 1).coerceAtMost(99))) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("tag" to "Tage", "woche" to "Wochen", "monat" to "Monate", "jahr" to "Jahre").forEach { (k, t) ->
                                KleinChip(t, E.einheit == k) { onAendern(E.copy(einheit = k)) }
                            }
                        }
                        if (E.einheit == "monat") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                KleinChip("Am gleichen Tag", E.nth == 0) { onAendern(E.copy(nth = 0)) }
                                listOf(1, 2, 3, 4, -1).forEach { n -> KleinChip(if (n == -1) "Letzter" else "$n.", E.nth == n) { onAendern(E.copy(nth = n)) } }
                            }
                            if (E.nth != 0) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                WOCHENTAGE.forEachIndexed { i, t -> KleinChip(t, E.wt == i + 1, breite = true) { onAendern(E.copy(wt = i + 1)) } }
                            }
                        }
                    }
                    if (E.modus == "woche" || (E.modus == "eigene" && E.einheit == "woche")) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WOCHENTAGE.forEachIndexed { i, t ->
                                val n = i + 1
                                KleinChip(t, n in E.tage, breite = true) { onAendern(E.copy(tage = if (n in E.tage) E.tage - n else E.tage + n)) }
                            }
                        }
                    }
                    val w = E.wdh()
                    if (w != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Repeat, null, tint = PetrolText, modifier = Modifier.size(14.dp))
                        Text(wdhText(w), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PetrolText)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Beschriftung("Erinnerung")
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6F7F6)).clickable { zeitWaehlen() }
                        .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsNone, null, tint = Himbeertext, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(if (E.erinnerung != null) zeitText(E.erinnerung) else "Keine", fontSize = 15.sp, color = Tinte, modifier = Modifier.weight(1f))
                        if (E.erinnerung != null) {
                            IconButton(onClick = { onAendern(E.copy(erinnerung = null)) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, "Erinnerung entfernen", tint = Gedaempft, modifier = Modifier.size(18.dp))
                            }
                        } else Text("ändern", fontSize = 13.sp, color = Gedaempft)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val j = Wiederholen.jetzt()
                        KleinChip("Heute 18:00", false) { onAendern(E.copy(erinnerung = Wiederholen.text(j.withHour(18).withMinute(0)))) }
                        KleinChip("Morgen 9:00", false) { onAendern(E.copy(erinnerung = Wiederholen.text(j.plusDays(1).withHour(9).withMinute(0)))) }
                        KleinChip("Nächste Woche", false) {
                            onAendern(E.copy(erinnerung = Wiederholen.text(j.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).withHour(9).withMinute(0))))
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!E.neu) OutlinedButton(onClick = { if (E.sicher) onLoeschen(E) else onAendern(E.copy(sicher = true)) },
                        shape = CircleShape, border = BorderStroke(1.dp, Rahmen), modifier = Modifier.height(52.dp)) {
                        Text(if (E.sicher) "Wirklich löschen?" else "Löschen", color = Himbeertext)
                    }
                    Button(onClick = { if (E.titel.isNotBlank()) onSpeichern(E) else runCatching { fokus.requestFocus() } },
                        modifier = Modifier.weight(1f).height(52.dp), shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Tinte)) {
                        Text("Speichern", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Rund(t: String, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White).border(BorderStroke(1.dp, Rahmen), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { Text(t, fontSize = 18.sp, color = Tinte) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListeDialog(d: ListeDlg, onZu: () -> Unit, onSpeichern: (String, String) -> Unit, onLoeschen: () -> Unit) {
    var name by remember { mutableStateOf(d.name) }
    var farbe by remember { mutableStateOf(d.farbe) }
    var sicher by remember { mutableStateOf(false) }
    val fokus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fokus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onZu,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (d.datei == null) "Neue Liste" else "Liste bearbeiten", fontWeight = FontWeight.Bold, color = Tinte) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Beschriftung("Name")
                    Feld(name, { name = it }, gross = true, platzhalter = "z. B. Einkaufen", fokus = fokus)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Beschriftung("Farbe")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FARB_REIHE.forEach { f ->
                            Box(
                                Modifier.size(38.dp).clip(CircleShape)
                                    .border(BorderStroke(if (f == farbe) 2.dp else 1.dp, if (f == farbe) Tinte else Rahmen), CircleShape)
                                    .padding(4.dp).clip(CircleShape).background(verlauf(farben(f))).clickable { farbe = f },
                            )
                        }
                    }
                }
                if (d.datei != null) TextButton(onClick = { if (sicher) onLoeschen() else sicher = true }) {
                    Text(if (sicher) "Wirklich löschen? Alle Aufgaben darin gehen verloren." else "Liste löschen", color = Himbeertext)
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSpeichern(name.trim(), farbe) }, shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Tinte)) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onZu) { Text("Abbrechen", color = Gedaempft) } },
    )
}
