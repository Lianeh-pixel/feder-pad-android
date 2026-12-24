package io.github.lianehpixel.federpad.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lianehpixel.federpad.daten.Aufgabe
import io.github.lianehpixel.federpad.daten.FARB_REIHE
import io.github.lianehpixel.federpad.daten.Liste
import io.github.lianehpixel.federpad.daten.Wdh
import io.github.lianehpixel.federpad.daten.Wiederholen
import io.github.lianehpixel.federpad.daten.neueId
import java.time.LocalDateTime

/** Was auf der Seite „Aufgabe“ gerade eingestellt ist. */
data class EditorZustand(
    val id: String?,
    val quelle: String?,
    val ziel: String,
    val titel: String = "",
    val details: String = "",
    val wdh: Wdh? = null,
    val erinnerung: String? = null,
    val faellig: String? = null,
    val unter: List<Aufgabe> = emptyList(),
    val alt: Aufgabe? = null,
) {
    val neu get() = id == null

    fun anker(): LocalDateTime = Wiederholen.parse(erinnerung) ?: Wiederholen.parse(faellig) ?: Wiederholen.jetzt()

    fun alsAufgabe(): Aufgabe {
        val basis = alt ?: Aufgabe(id = neueId(), titel = "")
        return basis.copy(
            id = id ?: basis.id,
            titel = titel.trim(),
            details = details.trim().ifEmpty { null },
            wdh = wdh,
            erinnerung = erinnerung,
            faellig = if (wdh != null && erinnerung == null) (faellig ?: Wiederholen.text(Wiederholen.jetzt().toLocalDate().atStartOfDay())) else null,
            unter = unter.filter { it.titel.isNotBlank() }.map { it.copy(titel = it.titel.trim()) },
        )
    }

    companion object {
        fun neu(ziel: String) = EditorZustand(id = null, quelle = null, ziel = ziel)
        fun aus(a: Aufgabe, datei: String) = EditorZustand(
            id = a.id, quelle = datei, ziel = datei, titel = a.titel, details = a.details ?: "",
            wdh = a.wdh, erinnerung = a.erinnerung, faellig = a.faellig, unter = a.unter, alt = a,
        )
    }
}

data class ListeDlg(val datei: String?, val name: String, val farbe: String)

@Composable
private fun Eingabe(
    wert: String, onWert: (String) -> Unit, platzhalter: String, groesse: TextUnit, gewicht: FontWeight = FontWeight.Normal,
    farbe: Color = Tinte, modifier: Modifier = Modifier, einzeilig: Boolean = false, durchgestrichen: Boolean = false,
) {
    Box(modifier) {
        if (wert.isEmpty()) Text(platzhalter, fontSize = groesse, fontWeight = gewicht, color = Color(0xFF7D8786))
        BasicTextField(
            value = wert, onValueChange = onWert, singleLine = einzeilig,
            textStyle = TextStyle(fontSize = groesse, fontWeight = gewicht, color = farbe,
                textDecoration = if (durchgestrichen) TextDecoration.LineThrough else null),
            cursorBrush = SolidColor(Haken), modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GruppenZeile(icon: ImageVector, farbe: Color, trenner: Boolean, onClick: (() -> Unit)?, inhalt: @Composable () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(icon, null, tint = farbe, modifier = Modifier.size(22.dp))
            Box(Modifier.weight(1f)) { inhalt() }
        }
        if (trenner) Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp).background(Linie))
    }
}

/** Die Seite „Aufgabe“ (Entwurf B mit vollem Feder-Schimmer). Zurück speichert automatisch. */
@Composable
fun Bearbeiten(
    zustand: EditorZustand,
    listen: List<Liste>,
    onAendern: (EditorZustand) -> Unit,
    onZu: () -> Unit,
    onSpeichern: (EditorZustand) -> Unit,
    onLoeschen: (EditorZustand) -> Unit,
    onErledigt: (EditorZustand) -> Unit,
) {
    val E = zustand
    val ctx = LocalContext.current
    val fokus = remember { FocusRequester() }
    var listenMenue by remember { mutableStateOf(false) }
    var mehrMenue by remember { mutableStateOf(false) }
    var wdhBlatt by remember { mutableStateOf(false) }
    var loeschenFrage by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (E.neu) runCatching { fokus.requestFocus() } }

    fun zurueck() { if (E.titel.isNotBlank()) onSpeichern(E) else onZu() }
    BackHandler { zurueck() }

    fun zeitWaehlen() {
        val start = Wiederholen.parse(E.erinnerung) ?: Wiederholen.jetzt().plusDays(1).withHour(9).withMinute(0)
        DatePickerDialog(ctx, { _, j, m, t ->
            TimePickerDialog(ctx, { _, h, min ->
                onAendern(E.copy(erinnerung = Wiederholen.text(LocalDateTime.of(j, m + 1, t, h, min))))
            }, start.hour, start.minute, true).show()
        }, start.year, start.monthValue - 1, start.dayOfMonth).show()
    }

    val liste = listen.firstOrNull { it.datei == E.ziel }
    Box(
        Modifier.fillMaxSize().background(Grund)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        SchimmerFlaeche()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { zurueck() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Zurück", tint = Tinte) }
                Spacer(Modifier.weight(1f))
                if (!E.neu) Box {
                    IconButton(onClick = { mehrMenue = true }) { Icon(Icons.Rounded.MoreVert, "Mehr", tint = Tinte) }
                    DropdownMenu(expanded = mehrMenue, onDismissRequest = { mehrMenue = false }) {
                        DropdownMenuItem(text = { Text("Löschen", color = Himbeertext) }, onClick = { mehrMenue = false; loeschenFrage = true })
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(Modifier.padding(start = 28.dp, end = 28.dp, top = 20.dp)) {
                    Box {
                        Row(
                            Modifier.height(32.dp).clip(CircleShape).background(Color.White.copy(alpha = .85f))
                                .clickable { listenMenue = true }.padding(start = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(verlauf(farben(liste?.farbe ?: "petrol"))))
                            Text(liste?.name ?: "", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Tinte)
                            Icon(Icons.Rounded.ArrowDropDown, null, tint = Gedaempft, modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(expanded = listenMenue, onDismissRequest = { listenMenue = false }) {
                            listen.forEach { l ->
                                DropdownMenuItem(
                                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(verlauf(farben(l.farbe)))) },
                                    text = { Text(l.name) }, onClick = { listenMenue = false; onAendern(E.copy(ziel = l.datei)) })
                            }
                        }
                    }
                    Eingabe(E.titel, { onAendern(E.copy(titel = it.replace("\n", " "))) }, "Titel", 30.sp, FontWeight.Bold,
                        modifier = Modifier.padding(top = 18.dp, bottom = 26.dp).focusRequester(fokus))
                }

                Column(
                    Modifier.padding(horizontal = 16.dp).shadow(3.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x10000000), spotColor = Color(0x14000000))
                        .clip(RoundedCornerShape(20.dp)).kartenSchimmer().padding(vertical = 4.dp)
                ) {
                    GruppenZeile(Icons.AutoMirrored.Rounded.Notes, Gedaempft, trenner = true, onClick = null) {
                        Eingabe(E.details, { onAendern(E.copy(details = it)) }, "Details", 16.sp, farbe = Tinte)
                    }
                    GruppenZeile(Icons.Rounded.NotificationsNone, Himbeertext, trenner = true, onClick = { zeitWaehlen() }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val t = Wiederholen.parse(E.erinnerung)
                            if (t == null) Text("Erinnerung", fontSize = 16.sp, color = Gedaempft, modifier = Modifier.weight(1f))
                            else {
                                Text(zeitText(E.erinnerung, mitZeit = false), fontSize = 16.sp, color = Tinte, modifier = Modifier.weight(1f))
                                Text("${t.hour}:${"%02d".format(t.minute)}", fontSize = 16.sp, color = Gedaempft)
                                IconButton(onClick = { onAendern(E.copy(erinnerung = null)) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Close, "Erinnerung entfernen", tint = Gedaempft, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    GruppenZeile(Icons.Rounded.Repeat, PetrolText, trenner = false, onClick = { wdhBlatt = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (E.wdh == null) Text("Wiederholen", fontSize = 16.sp, color = Gedaempft, modifier = Modifier.weight(1f))
                            else {
                                Text(wdhText(E.wdh), fontSize = 16.sp, color = Tinte, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onAendern(E.copy(wdh = null)) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Close, "Wiederholen entfernen", tint = Gedaempft, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Unteraufgaben
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
                        .shadow(3.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x10000000), spotColor = Color(0x14000000))
                        .clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = .94f)).padding(vertical = 4.dp)
                ) {
                    E.unter.forEachIndexed { i, u ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(
                                Modifier.size(22.dp).clip(CircleShape)
                                    .then(if (u.erledigt) Modifier.background(Haken) else Modifier.border(BorderStroke(2.dp, Color(0xFF6F7978)), CircleShape))
                                    .clickable {
                                        val jetzt = Wiederholen.text(Wiederholen.jetzt())
                                        onAendern(E.copy(unter = E.unter.mapIndexed { j, x ->
                                            if (j != i) x else if (x.erledigt) x.copy(erledigt = false, erledigtAm = null) else x.copy(erledigt = true, erledigtAm = jetzt)
                                        }))
                                    },
                                contentAlignment = Alignment.Center,
                            ) { if (u.erledigt) Icon(Icons.Rounded.Check, "Erledigt", tint = Color.White, modifier = Modifier.size(14.dp)) }
                            Eingabe(u.titel, { neu -> onAendern(E.copy(unter = E.unter.mapIndexed { j, x -> if (j == i) x.copy(titel = neu.replace("\n", " ")) else x })) },
                                "Unteraufgabe", 16.sp, farbe = if (u.erledigt) Gedaempft else Tinte, modifier = Modifier.weight(1f),
                                einzeilig = true, durchgestrichen = u.erledigt)
                            IconButton(onClick = { onAendern(E.copy(unter = E.unter.filterIndexed { j, _ -> j != i })) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, "Unteraufgabe entfernen", tint = Gedaempft, modifier = Modifier.size(18.dp))
                            }
                        }
                        Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp).background(Linie))
                    }
                    Row(
                        Modifier.fillMaxWidth().height(52.dp)
                            .clickable { onAendern(E.copy(unter = E.unter + Aufgabe(id = neueId(), titel = ""))) }.padding(start = 18.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Gedaempft, modifier = Modifier.size(22.dp))
                        Text("Unteraufgabe", fontSize = 16.sp, color = Gedaempft)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            if (!E.neu) {
                Row(
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 20.dp).fillMaxWidth().height(54.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = .9f))
                        .border(BorderStroke(1.dp, Color(0xFFC9D0CF)), CircleShape).clickable { onErledigt(E) },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Check, null, tint = Haken, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(if (E.alt?.erledigt == true) "Wieder öffnen" else "Erledigt", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Tinte)
                }
            }
        }
    }

    if (wdhBlatt) WiederholenBlatt(E.wdh, E.anker(), onZu = { wdhBlatt = false }) { w -> wdhBlatt = false; onAendern(E.copy(wdh = w)) }
    if (loeschenFrage) AlertDialog(
        onDismissRequest = { loeschenFrage = false }, containerColor = Color.White, shape = RoundedCornerShape(24.dp),
        title = { Text("Aufgabe löschen?", color = Tinte, fontWeight = FontWeight.Bold) },
        confirmButton = { TextButton(onClick = { loeschenFrage = false; onLoeschen(E) }) { Text("Löschen", color = Himbeertext) } },
        dismissButton = { TextButton(onClick = { loeschenFrage = false }) { Text("Abbrechen", color = Gedaempft) } },
    )
}

@Composable
private fun KleinChip(t: String, an: Boolean, rund: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.height(38.dp).let { if (rund) it.width(38.dp) else it }.clip(CircleShape)
            .then(if (an) Modifier.background(Haken) else Modifier.background(Color.White).border(BorderStroke(1.dp, Color(0xFFC9D0CF)), CircleShape))
            .clickable(onClick = onClick).padding(horizontal = if (rund) 0.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(t, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (an) Color.White else Tinte) }
}

@Composable
private fun Rund(t: String, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).border(BorderStroke(1.dp, Rahmen), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { Text(t, fontSize = 20.sp, color = Tinte) }
}

/** Wiederholen als Blatt von unten (Entwurf B). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WiederholenBlatt(start: Wdh?, anker: LocalDateTime, onZu: () -> Unit, onFertig: (Wdh?) -> Unit) {
    val blatt = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var art by remember { mutableStateOf(start?.art ?: "woche") }
    var alle by remember { mutableStateOf(start?.alle ?: 1) }
    var tage by remember { mutableStateOf(start?.tage?.ifEmpty { null } ?: listOf(anker.dayOfWeek.value)) }
    var nth by remember { mutableStateOf(start?.nth ?: 0) }
    var wt by remember { mutableStateOf(start?.wt ?: anker.dayOfWeek.value) }

    fun ergebnis(): Wdh = when (art) {
        "woche" -> Wdh(art, alle, tage = tage.ifEmpty { listOf(anker.dayOfWeek.value) }.sorted())
        "monat" -> if (nth != 0) Wdh(art, alle, nth = nth, wt = wt) else Wdh(art, alle, tag = anker.dayOfMonth)
        else -> Wdh(art, alle)
    }

    ModalBottomSheet(onDismissRequest = onZu, sheetState = blatt, containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Box {
            Box(Modifier.fillMaxWidth().height(180.dp).kartenSchimmer())
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Wiederholen", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Tinte, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onFertig(null) }) { Text("Nie", fontSize = 15.sp, color = Gedaempft) }
                }
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFFF0F2F1)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf("tag" to "Tag", "woche" to "Woche", "monat" to "Monat", "jahr" to "Jahr").forEach { (k, t) ->
                        val an = k == art
                        Box(
                            Modifier.weight(1f).height(36.dp).then(if (an) Modifier.shadow(2.dp, CircleShape) else Modifier)
                                .clip(CircleShape).background(if (an) Color.White else Color.Transparent).clickable { art = k },
                            contentAlignment = Alignment.Center,
                        ) { Text(t, fontSize = 13.sp, fontWeight = if (an) FontWeight.SemiBold else FontWeight.Medium, color = Tinte) }
                    }
                }
                val einheit = mapOf("tag" to ("Tag" to "Tage"), "woche" to ("Woche" to "Wochen"), "monat" to ("Monat" to "Monate"), "jahr" to ("Jahr" to "Jahre")).getValue(art)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Alle ", fontSize = 17.sp, color = Tinte)
                    Text("$alle", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Tinte)
                    Text(" " + if (alle == 1) einheit.first else einheit.second, fontSize = 17.sp, color = Tinte, modifier = Modifier.weight(1f))
                    Rund("−") { alle = (alle - 1).coerceAtLeast(1) }
                    Spacer(Modifier.width(8.dp))
                    Rund("+") { alle = (alle + 1).coerceAtMost(99) }
                }
                if (art == "woche") Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    WOCHENTAGE.forEachIndexed { i, t ->
                        val n = i + 1
                        KleinChip(t.take(1), n in tage, rund = true) { tage = if (n in tage) tage - n else tage + n }
                    }
                }
                if (art == "monat") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KleinChip("Am ${anker.dayOfMonth}.", nth == 0) { nth = 0 }
                        listOf(1, 2, 3, 4, -1).forEach { n -> KleinChip(if (n == -1) "Letzter" else "$n.", nth == n) { nth = n } }
                    }
                    if (nth != 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WOCHENTAGE.forEachIndexed { i, t -> KleinChip(t.take(1), wt == i + 1, rund = true) { wt = i + 1 } }
                    }
                }
                Text(wdhText(ergebnis()), fontSize = 14.sp, color = PetrolText)
                Button(onClick = { onFertig(ergebnis()) }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Tinte)) {
                    Text("Übernehmen", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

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
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Column {
                    Eingabe(name, { name = it.replace("\n", " ") }, "Name", 18.sp, FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 8.dp).focusRequester(fokus), einzeilig = true)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Linie))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FARB_REIHE.forEach { f ->
                        Box(
                            Modifier.size(38.dp).clip(CircleShape)
                                .border(BorderStroke(if (f == farbe) 2.dp else 1.dp, if (f == farbe) Tinte else Rahmen), CircleShape)
                                .padding(4.dp).clip(CircleShape).background(verlauf(farben(f))).clickable { farbe = f },
                        )
                    }
                }
                if (d.datei != null) TextButton(onClick = { if (sicher) onLoeschen() else sicher = true }) {
                    Text(if (sicher) "Wirklich löschen?" else "Liste löschen", color = Himbeertext)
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
