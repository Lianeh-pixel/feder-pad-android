package io.github.lianehpixel.federpad.ui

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
import androidx.compose.material.icons.rounded.Schedule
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
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsBottomHeight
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
            faellig = if (erinnerung != null) null else (faellig ?: if (wdh != null) Wiederholen.text(Wiederholen.jetzt().toLocalDate().atStartOfDay()) else null),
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

/** Feder-Knopf: Verlauf Petrol → Himbeere, weiße Schrift. */
val KnopfVerlauf = Brush.horizontalGradient(listOf(Color(0xFF17797E), Color(0xFF1B8C91), Color(0xFFA8324F)))

@Composable
fun FederKnopf(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier.height(54.dp).shadow(6.dp, CircleShape, spotColor = Color(0x5517797E)).clip(CircleShape).background(KnopfVerlauf).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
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
    val tastatur = LocalSoftwareKeyboardController.current
    val fokusM = LocalFocusManager.current
    val ansicht = androidx.compose.ui.platform.LocalView.current
    var termin by remember { mutableStateOf(false) }
    val fokus = remember { FocusRequester() }
    var listenMenue by remember { mutableStateOf(false) }
    var mehrMenue by remember { mutableStateOf(false) }
    var wdhBlatt by remember { mutableStateOf(false) }
    var loeschenFrage by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (E.neu) runCatching { fokus.requestFocus() } }

    fun zurueck() { if (E.titel.isNotBlank()) onSpeichern(E) else onZu() }
    BackHandler { zurueck() }

    // Tastatur sofort weg, dann das Fenster – die Seite bleibt dabei stehen.
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun fensterAuf(was: () -> Unit) {
        tastaturSanftWeg(ansicht) { fokusM.clearFocus(); was() }
    }
    fun zeitWaehlen() = fensterAuf { termin = true }

    Box(
        Modifier.fillMaxSize().background(Grund)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        SchimmerFlaeche()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { zurueck() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Zurück", tint = Tinte) }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { mehrMenue = true }) { Icon(Icons.Rounded.MoreVert, "Mehr", tint = Tinte) }
                    DropdownMenu(expanded = mehrMenue, onDismissRequest = { mehrMenue = false }) {
                        if (listen.size > 1) DropdownMenuItem(text = { Text("Verschieben") }, onClick = { mehrMenue = false; listenMenue = true })
                        if (!E.neu) DropdownMenuItem(text = { Text("Löschen", color = Himbeertext) }, onClick = { mehrMenue = false; loeschenFrage = true })
                    }
                    DropdownMenu(expanded = listenMenue, onDismissRequest = { listenMenue = false }) {
                        listen.forEach { l ->
                            DropdownMenuItem(
                                leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(verlauf(farben(l.farbe)))) },
                                trailingIcon = { if (l.datei == E.ziel) Icon(Icons.Rounded.Check, null, tint = Haken) },
                                text = { Text(l.name) }, onClick = { listenMenue = false; onAendern(E.copy(ziel = l.datei)) })
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(Modifier.padding(start = 28.dp, end = 28.dp, top = 20.dp)) {
                    Eingabe(E.titel, { onAendern(E.copy(titel = it.replace("\n", " "))) }, "Titel", 30.sp, FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp, bottom = 26.dp).focusRequester(fokus))
                }

                Column(
                    Modifier.padding(horizontal = 16.dp).shadow(3.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x10000000), spotColor = Color(0x14000000))
                        .clip(RoundedCornerShape(20.dp)).kartenSchimmer().padding(vertical = 4.dp)
                ) {
                    GruppenZeile(Icons.AutoMirrored.Rounded.Notes, Gedaempft, trenner = true, onClick = null) {
                        Eingabe(E.details, { onAendern(E.copy(details = it)) }, "Details", 16.sp, farbe = Tinte)
                    }
                    GruppenZeile(Icons.Rounded.Schedule, Himbeertext, trenner = true, onClick = { zeitWaehlen() }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val t = Wiederholen.parse(E.erinnerung)
                            val tagNur = if (t == null) E.faellig else null
                            if (t == null && tagNur == null) Text("Datum", fontSize = 16.sp, color = Gedaempft, modifier = Modifier.weight(1f))
                            else {
                                Text(zeitText(E.erinnerung ?: tagNur, mitZeit = false), fontSize = 16.sp, color = Tinte, modifier = Modifier.weight(1f))
                                if (t != null) Text("${t.hour}:${"%02d".format(t.minute)}", fontSize = 16.sp, color = Gedaempft)
                                IconButton(onClick = { onAendern(E.copy(erinnerung = null, faellig = null)) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Close, "Erinnerung entfernen", tint = Gedaempft, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    GruppenZeile(Icons.Rounded.Repeat, PetrolText, trenner = false, onClick = { fensterAuf { wdhBlatt = true } }) {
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
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime))
            }
            if (!E.neu) FederKnopf(if (E.alt?.erledigt == true) "Wieder öffnen" else "Erledigt",
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 20.dp).fillMaxWidth(), icon = Icons.Rounded.Check) { onErledigt(E) }
        }
    }

    if (termin) TerminDialog(E.erinnerung ?: E.faellig, E.erinnerung != null, onZu = { termin = false }) { t, mitZeit ->
        termin = false
        onAendern(if (mitZeit) E.copy(erinnerung = t, faellig = null) else E.copy(erinnerung = null, faellig = t))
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

/** Wiederholen als Fenster (Entwurf C): Zusammenfassung groß oben, Tag/Woche/Monat/Jahr, Alle N, Wochentage. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WiederholenBlatt(start: Wdh?, anker: LocalDateTime, onZu: () -> Unit, onFertig: (Wdh?) -> Unit) {
    var art by remember { mutableStateOf(start?.art ?: "woche") }
    var alle by remember { mutableStateOf(start?.alle ?: 1) }
    var tage by remember { mutableStateOf(start?.tage?.ifEmpty { null } ?: listOf(anker.dayOfWeek.value)) }
    var nth by remember { mutableStateOf(start?.nth ?: 0) }
    var wt by remember { mutableStateOf(start?.wt ?: anker.dayOfWeek.value) }
    var monatsTag by remember { mutableStateOf(start?.tag ?: anker.dayOfMonth) }
    // Jährlich: Tag und Monat als ein Datum, mit − und + tageweise verschieben (Jahr egal, 2028 = Schaltjahr).
    var jahrTag by remember {
        val m = start?.monat ?: anker.monthValue
        val t = start?.tag ?: anker.dayOfMonth
        mutableStateOf(java.time.LocalDate.of(2028, m, t.coerceIn(1, java.time.YearMonth.of(2028, m).lengthOfMonth())))
    }

    fun ergebnis(): Wdh = when (art) {
        "woche" -> Wdh(art, alle, tage = tage.ifEmpty { listOf(anker.dayOfWeek.value) }.sorted())
        "monat" -> if (nth != 0) Wdh(art, alle, nth = nth, wt = wt) else Wdh(art, alle, tag = monatsTag)
        "jahr" -> Wdh(art, alle, tag = jahrTag.dayOfMonth, monat = jahrTag.monthValue)
        else -> Wdh(art, alle)
    }

    // Feste Größe: Überschrift immer zwei Zeilen hoch, Auswahlbereich immer gleich hoch – nichts springt.
    FensterKarte("Wiederholen", wdhText(ergebnis()), onZu, onFertig = { onFertig(ergebnis()) }, grossZeilen = 2) {
        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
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
                Text("Alle ", fontSize = 16.sp, color = Tinte)
                Text("$alle", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Tinte)
                Text(" " + if (alle == 1) einheit.first else einheit.second, fontSize = 16.sp, color = Tinte, modifier = Modifier.weight(1f))
                RundKnopf("−") { alle = (alle - 1).coerceAtLeast(1) }
                Spacer(Modifier.width(8.dp))
                RundKnopf("+") { alle = (alle + 1).coerceAtMost(99) }
            }
            Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
            if (art == "woche") Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                WOCHENTAGE.forEachIndexed { i, t ->
                    val n = i + 1
                    KleinChip(t.take(1), n in tage, rund = true) { tage = if (n in tage) tage - n else tage + n }
                }
            }
            if (art == "monat") Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Am ", fontSize = 16.sp, color = Tinte)
                Text("$monatsTag.", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Tinte, modifier = Modifier.weight(1f))
                RundKnopf("−") { nth = 0; monatsTag = if (monatsTag <= 1) 31 else monatsTag - 1 }
                Spacer(Modifier.width(8.dp))
                RundKnopf("+") { nth = 0; monatsTag = if (monatsTag >= 31) 1 else monatsTag + 1 }
            }
            if (art == "jahr") Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Am ", fontSize = 16.sp, color = Tinte)
                Text("${jahrTag.dayOfMonth}. ${listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")[jahrTag.monthValue - 1]}",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Tinte, modifier = Modifier.weight(1f))
                RundKnopf("−") { jahrTag = jahrTag.minusDays(1).withYear(2028) }
                Spacer(Modifier.width(8.dp))
                RundKnopf("+") { jahrTag = jahrTag.plusDays(1).withYear(2028) }
            }
            }
            Text("Nie wiederholen", fontSize = 14.sp, color = Gedaempft,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onFertig(null) }.padding(vertical = 4.dp))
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
