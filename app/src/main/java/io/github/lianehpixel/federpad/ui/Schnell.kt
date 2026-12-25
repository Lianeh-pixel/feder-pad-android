package io.github.lianehpixel.federpad.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lianehpixel.federpad.daten.Aufgabe
import io.github.lianehpixel.federpad.daten.Wdh
import io.github.lianehpixel.federpad.daten.Wiederholen
import io.github.lianehpixel.federpad.daten.neueId

@Composable
private fun Feld(wert: String, onWert: (String) -> Unit, platzhalter: String, groesse: TextUnit, farbe: Color,
                 fokus: FocusRequester, onFertig: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        if (wert.isEmpty()) Text(platzhalter, fontSize = groesse, color = Color(0xFF7D8786))
        BasicTextField(
            value = wert, onValueChange = onWert, singleLine = true,
            textStyle = TextStyle(fontSize = groesse, color = farbe),
            cursorBrush = SolidColor(Haken),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onFertig() }),
            modifier = Modifier.fillMaxWidth().focusRequester(fokus),
        )
    }
}

/**
 * Schnelleingabe nach „+“: Blatt direkt über der Tastatur mit Titel und drei Symbolen
 * (Details, Termin, Wiederholen). Termin und Wiederholen öffnen je ein eigenes Fenster;
 * die Tastatur geht dafür sofort weg, das Blatt bleibt ruhig unten stehen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchnellEingabe(onZu: () -> Unit, onSpeichern: (Aufgabe) -> Unit) {
    var titel by remember { mutableStateOf("") }
    var details by remember { mutableStateOf<String?>(null) }
    var erinnerung by remember { mutableStateOf<String?>(null) }
    var nurTag by remember { mutableStateOf<String?>(null) }
    var wdh by remember { mutableStateOf<Wdh?>(null) }
    var termin by remember { mutableStateOf(false) }
    var wdhBlatt by remember { mutableStateOf(false) }
    val titelFokus = remember { FocusRequester() }
    val detailFokus = remember { FocusRequester() }
    val tastatur = LocalSoftwareKeyboardController.current
    val fokus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val ansicht = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(Unit) { runCatching { titelFokus.requestFocus() } }

    // Das Blatt bleibt an seiner Stelle stehen, solange ein Fenster offen ist,
    // auch wenn die Tastatur weggeht. Danach kommt die Tastatur zurück und übernimmt wieder.
    val dichte = LocalDensity.current
    val leisteHoehe = with(dichte) { WindowInsets.navigationBars.getBottom(dichte).toDp() }
    val tastaturHoehe = with(dichte) { WindowInsets.ime.getBottom(dichte).toDp() }
    var fest by remember { mutableStateOf<androidx.compose.ui.unit.Dp?>(null) }
    val fensterOffen = termin || wdhBlatt
    LaunchedEffect(tastaturHoehe, fensterOffen) {
        val f = fest
        if (f != null && !fensterOffen && tastaturHoehe >= f - 4.dp) fest = null
    }
    // Das Blatt hängt Bild für Bild direkt an der Tastatur (keine eigene Nachlauf-Animation,
    // sonst schiebt sich die Tastatur kurz darüber und das Blatt verschwindet und kommt wieder).
    val unten = fest ?: tastaturHoehe
    // Erst zeigen, wenn die Tastatur anfängt hochzukommen (oder spätestens nach 400 ms).
    var bereit by remember { mutableStateOf(false) }
    LaunchedEffect(tastaturHoehe) { if (tastaturHoehe > 0.dp) bereit = true }
    LaunchedEffect(Unit) { delay(400); bereit = true }
    var schliesst by remember { mutableStateOf(false) }
    fun zu(danach: () -> Unit = onZu) {
        if (schliesst) return
        schliesst = true
        // Tastatur gleitet weg, das Blatt fährt mit ihr nach unten, dann ist es zu.
        tastaturSanftWeg(ansicht) { fokus.clearFocus(); danach() }
    }
    BackHandler { zu() }

    fun fensterAuf(was: () -> Unit) {
        if (tastaturHoehe > 0.dp) fest = tastaturHoehe
        // Tastatur und Fokus sofort weg, im selben Moment kommt das Fenster.
        // (Fenster zuerst ließ die Tastatur kurz verschwinden und wieder auftauchen.)
        // Tastatur gleitet langsam weg, das Blatt bleibt stehen; danach kommt das Fenster.
        tastaturSanftWeg(ansicht) { fokus.clearFocus(); was() }
    }
    fun fensterZu() {
        if (fest != null) { runCatching { (if (details != null) detailFokus else titelFokus).requestFocus() }; tastatur?.show() }
    }
    fun speichern() {
        if (titel.isBlank()) return
        val jetzt = Wiederholen.jetzt()
        val a = (Aufgabe(
            id = neueId(), titel = titel.trim(), details = details?.trim()?.ifEmpty { null },
            erinnerung = erinnerung, wdh = wdh,
            faellig = if (erinnerung != null) null else (nurTag ?: if (wdh != null) Wiederholen.text(jetzt.toLocalDate().atStartOfDay()) else null),
        ))
        zu { onSpeichern(a) }
    }

    Box(
        Modifier.fillMaxSize().background(Color(0x47000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { zu() },
    ) {
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .graphicsLayer { alpha = if (bereit) 1f else 0f }
                .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .navigationBarsPadding().padding(bottom = (unten - leisteHoehe).coerceAtLeast(0.dp))
                .padding(start = 24.dp, end = 12.dp, top = 22.dp, bottom = 8.dp),
        ) {
            Box(Modifier.padding(end = 12.dp)) {
                Feld(titel, { titel = it }, "Neue Aufgabe", 18.sp, Tinte, titelFokus) { speichern() }
            }
            details?.let { d ->
                Spacer(Modifier.size(14.dp))
                Box(Modifier.padding(end = 12.dp)) {
                    Feld(d, { details = it }, "Details", 15.sp, Gedaempft, detailFokus) { speichern() }
                }
                LaunchedEffect(Unit) { runCatching { detailFokus.requestFocus() } }
            }
            if (erinnerung != null || nurTag != null || wdh != null) {
                Spacer(Modifier.size(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (erinnerung ?: nurTag)?.let { Marke(zeitText(it), Himbeertext) { erinnerung = null; nurTag = null } }
                    wdh?.let { Marke(wdhText(it), PetrolText) { wdh = null } }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (details == null) details = "" }) {
                    Icon(Icons.AutoMirrored.Rounded.Notes, "Details", tint = if (details != null) PetrolText else Gedaempft)
                }
                IconButton(onClick = { fensterAuf { termin = true } }) {
                    Icon(Icons.Rounded.Schedule, "Datum und Uhrzeit", tint = if (erinnerung != null || nurTag != null) Himbeertext else Gedaempft)
                }
                IconButton(onClick = { fensterAuf { wdhBlatt = true } }) {
                    Icon(Icons.Rounded.Repeat, "Wiederholen", tint = if (wdh != null) PetrolText else Gedaempft)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { speichern() }, enabled = titel.isNotBlank()) {
                    Text("Speichern", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        color = if (titel.isNotBlank()) PetrolText else Color(0xFFA9B1B0))
                }
            }
        }
    }

    if (termin) TerminDialog(erinnerung ?: nurTag, erinnerung != null, onZu = { termin = false; fensterZu() }) { t, mitZeit ->
        if (mitZeit) { erinnerung = t; nurTag = null } else { erinnerung = null; nurTag = t }
        termin = false; fensterZu()
    }
    if (wdhBlatt) WiederholenBlatt(wdh, Wiederholen.parse(erinnerung ?: nurTag) ?: Wiederholen.jetzt(), onZu = { wdhBlatt = false; fensterZu() }) { w ->
        wdh = w; wdhBlatt = false; fensterZu()
    }
}
