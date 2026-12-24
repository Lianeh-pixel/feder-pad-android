package io.github.lianehpixel.federpad.ui

import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import io.github.lianehpixel.federpad.MainActivity
import io.github.lianehpixel.federpad.R
import io.github.lianehpixel.federpad.daten.Aufgabe
import io.github.lianehpixel.federpad.daten.FARB_REIHE
import io.github.lianehpixel.federpad.daten.Liste
import io.github.lianehpixel.federpad.daten.Pad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val MARKIERT = "*"

/** Eine Aufgabe zusammen mit ihrer Liste (für die Ansicht „Markiert“). */
data class Eintrag(val a: Aufgabe, val l: Liste)

@Composable
fun FederPadApp(act: MainActivity) {
    val ctx = LocalContext.current
    val pad = remember { Pad(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    var bereit by remember { mutableStateOf(pad.ablage.bereit) }
    var listen by remember { mutableStateOf<List<Liste>>(emptyList()) }
    var auswahl by remember { mutableStateOf<String?>(null) }
    var erledigtAuf by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<EditorZustand?>(null) }
    var listeDlg by remember { mutableStateOf<ListeDlg?>(null) }

    fun melden(t: String) = Toast.makeText(ctx, t, Toast.LENGTH_SHORT).show()

    fun laden() {
        scope.launch {
            val neu = withContext(Dispatchers.IO) { runCatching { pad.listen() }.getOrElse { emptyList() } }
            listen = neu
            if (auswahl != MARKIERT && neu.none { it.datei == auswahl }) auswahl = neu.firstOrNull()?.datei ?: MARKIERT
        }
    }

    /** Führt eine Änderung aus und lädt danach neu. */
    fun tun(aktion: () -> Unit) {
        scope.launch {
            val fehler = withContext(Dispatchers.IO) { runCatching(aktion).exceptionOrNull() }
            if (fehler != null) melden(fehler.message ?: "Das hat nicht geklappt.")
            laden()
        }
    }

    val waehler = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            pad.ablage.ordnerMerken(uri)
            bereit = pad.ablage.bereit
            if (!bereit) melden("In diesen Ordner kann Feder Pad nicht schreiben.")
            laden()
            scope.launch(Dispatchers.IO) { runCatching { io.github.lianehpixel.federpad.daten.Erinnerungen.planen(ctx) } }
        }
    }
    val startOrdner = remember {
        DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:HiDrive/Notizen")
    }

    // Bei jeder Rückkehr und alle 30 Sekunden neu laden (Änderungen vom Laptop über Files).
    LaunchedEffect(act.wieder.value, bereit) {
        if (!bereit) return@LaunchedEffect
        while (true) {
            if (editor == null && listeDlg == null) laden()
            delay(30_000)
        }
    }

    // Geteilter Text aus einer anderen App
    val geteilt = act.geteilt.value
    LaunchedEffect(geteilt, listen) {
        if (geteilt != null && bereit && listen.isNotEmpty() && editor == null) {
            val zeilen = geteilt.lines()
            val ziel = auswahl?.takeIf { it != MARKIERT } ?: listen.first().datei
            editor = EditorZustand.neu(ziel).copy(titel = zeilen.first().take(200), details = zeilen.drop(1).joinToString(" ").trim())
            act.geteilt.value = null
        }
    }

    if (!bereit) {
        Willkommen { waehler.launch(startOrdner) }
        return
    }

    val aktuelle = listen.firstOrNull { it.datei == auswahl }
    val istStern = auswahl == MARKIERT
    val eintraege: List<Eintrag> =
        if (istStern) listen.flatMap { l -> l.aufgaben.filter { it.stern }.map { Eintrag(it, l) } }
        else aktuelle?.aufgaben?.map { Eintrag(it, aktuelle) } ?: emptyList()
    val offen = eintraege.filter { !it.a.erledigt }
    val fertig = eintraege.filter { it.a.erledigt }

    Box(Modifier.fillMaxSize().background(Grund)) {
        SchimmerFlaeche()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Kopf(onOrdner = { waehler.launch(pad.ablage.ordnerUri ?: startOrdner) }, ordner = pad.ablage.ordnerName())
            ListenChips(listen, auswahl,
                onWahl = { auswahl = it; erledigtAuf = false },
                onNeu = { listeDlg = ListeDlg(null, "", FARB_REIHE[listen.size % FARB_REIHE.size]) })
            Box(Modifier.weight(1f).fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 14.dp)) {
                val lz = rememberLazyListState()
                LazyColumn(state = lz, contentPadding = PaddingValues(bottom = 96.dp)) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x10000000), spotColor = Color(0x18000000))
                                .clip(RoundedCornerShape(22.dp)).kartenSchimmer().padding(top = 10.dp, bottom = 8.dp)
                        ) {
                            KartenKopf(
                                titel = if (istStern) "Markiert" else aktuelle?.name ?: "Noch keine Liste",
                                zeigMenue = !istStern && aktuelle != null,
                                onBearbeiten = { aktuelle?.let { listeDlg = ListeDlg(it.datei, it.name, it.farbe) } },
                            )
                            if (listen.isEmpty()) {
                                Text("Lege mit dem Plus oben rechts neben den Listen deine erste Liste an.",
                                    color = Gedaempft, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp))
                            } else if (offen.isEmpty()) {
                                Text(if (istStern) "Noch nichts markiert. Tippe bei einer Aufgabe auf den Stern." else "Alles erledigt.",
                                    color = Gedaempft, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp))
                            }
                            offen.forEach { e ->
                                AufgabeZeile(e, zeigeListe = istStern,
                                    onHaken = {
                                        tun {
                                            val neu = pad.abhaken(e.l.datei, e.a.id)
                                            if (neu != null) scope.launch { melden("Erledigt. Nächstes Mal: " + zeitText(io.github.lianehpixel.federpad.daten.Wiederholen.text(neu))) }
                                        }
                                    },
                                    onStern = { tun { pad.aufgabeSpeichern(e.l.datei, e.l.datei, e.a.copy(stern = !e.a.stern)) } },
                                    onOeffnen = { editor = EditorZustand.aus(e.a, e.l.datei) })
                            }
                        }
                    }
                    if (fertig.isNotEmpty()) item {
                        Spacer(Modifier.height(12.dp))
                        Column(
                            Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x10000000), spotColor = Color(0x18000000))
                                .clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = .94f))
                        ) {
                            Row(Modifier.fillMaxWidth().height(64.dp).clickable { erledigtAuf = !erledigtAuf }.padding(horizontal = 22.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("Erledigt (${fertig.size})", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Tinte, modifier = Modifier.weight(1f))
                                Icon(if (erledigtAuf) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Tinte)
                            }
                            if (erledigtAuf) Column(Modifier.padding(bottom = 8.dp)) {
                                fertig.forEach { e ->
                                    AufgabeZeile(e, zeigeListe = istStern,
                                        onHaken = { tun { pad.abhaken(e.l.datei, e.a.id) } },
                                        onStern = { tun { pad.aufgabeSpeichern(e.l.datei, e.l.datei, e.a.copy(stern = !e.a.stern)) } },
                                        onOeffnen = { editor = EditorZustand.aus(e.a, e.l.datei) })
                                }
                            }
                        }
                    }
                }
                if (listen.isNotEmpty()) {
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 16.dp).size(60.dp)
                            .shadow(8.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFFD6EBEA))
                            .clickable { editor = EditorZustand.neu(if (istStern) listen.first().datei else auswahl ?: listen.first().datei).copy(stern = istStern) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Add, "Neue Aufgabe", tint = Tinte, modifier = Modifier.size(26.dp)) }
                }
            }
            Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, null, tint = Color(0xFF1B8C91), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("In HiDrive › Notizen · Files gleicht ab", fontSize = 12.5.sp, color = Gedaempft)
            }
        }
    }

    editor?.let { e ->
        Bearbeiten(
            zustand = e, listen = listen,
            onAendern = { editor = it },
            onZu = { editor = null },
            onSpeichern = { z -> editor = null; tun { pad.aufgabeSpeichern(z.quelle, z.ziel, z.alsAufgabe()) } },
            onLoeschen = { z -> editor = null; tun { pad.aufgabeLoeschen(z.quelle!!, z.id!!) } },
        )
    }
    listeDlg?.let { d ->
        ListeDialog(d,
            onZu = { listeDlg = null },
            onSpeichern = { n, f ->
                listeDlg = null
                scope.launch {
                    val r = withContext(Dispatchers.IO) { runCatching { pad.listeSpeichern(d.datei, n, f) } }
                    r.exceptionOrNull()?.let { melden(it.message ?: "Das hat nicht geklappt.") }
                    r.getOrNull()?.let { auswahl = it }
                    laden()
                }
            },
            onLoeschen = { listeDlg = null; tun { pad.listeLoeschen(d.datei!!) } })
    }
}

@Composable
private fun Willkommen(onWaehlen: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.White)) {
        SchimmerFlaeche()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.logo), null, Modifier.size(96.dp))
            Spacer(Modifier.height(20.dp))
            Text("Feder Pad", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Tinte)
            Spacer(Modifier.height(16.dp))
            Surface(shape = RoundedCornerShape(22.dp), color = Color.White.copy(alpha = .94f), shadowElevation = 2.dp) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Einmal den Ordner wählen", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Tinte)
                    Text("Wähle auf dem Handy den Ordner HiDrive › Notizen. Gibt es ihn noch nicht, lege ihn im Auswahlfenster mit „Neuer Ordner“ an.",
                        fontSize = 15.sp, color = Gedaempft)
                    Text("In der App Files hakst du „Notizen“ zum Abgleich an. Dann siehst du hier dieselben Listen wie auf dem Laptop.",
                        fontSize = 15.sp, color = Gedaempft)
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = onWaehlen, modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Tinte)) {
                Text("Ordner wählen", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Kopf(onOrdner: () -> Unit, ordner: String) {
    var menue by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(64.dp).padding(start = 8.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) { Image(painterResource(R.drawable.logo), null, Modifier.size(30.dp)) }
        Text("Feder Pad", Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Tinte)
        Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) {
            IconButton(onClick = { menue = true }) { Icon(Icons.Rounded.MoreVert, "Einstellungen", tint = Tinte) }
            DropdownMenu(expanded = menue, onDismissRequest = { menue = false }) {
                DropdownMenuItem(text = { Text("Ordner: " + ordner.ifEmpty { "–" }, color = Gedaempft, fontSize = 13.sp) }, onClick = {}, enabled = false)
                DropdownMenuItem(text = { Text("Anderen Ordner wählen") }, onClick = { menue = false; onOrdner() })
            }
        }
    }
}

@Composable
private fun ListenChips(listen: List<Liste>, auswahl: String?, onWahl: (String) -> Unit, onNeu: () -> Unit) {
    val markiert = listen.sumOf { l -> l.aufgaben.count { it.stern && !it.erledigt } }
    LazyRow(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Chip("Markiert", STERN_FARBEN, auswahl == MARKIERT, markiert, stern = true) { onWahl(MARKIERT) } }
        items(listen, key = { it.datei }) { l ->
            val erin = l.aufgaben.count { !it.erledigt && it.erinnerung != null }
            Chip(l.name, farben(l.farbe), auswahl == l.datei, erin) { onWahl(l.datei) }
        }
        item {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = .6f))
                    .drawBehind {
                        drawRoundRect(Color(0xFFC4CCCB), cornerRadius = CornerRadius(size.height / 2),
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
                    }
                    .clickable(onClick = onNeu),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, "Neue Liste", tint = Gedaempft) }
        }
    }
}

@Composable
private fun Chip(name: String, f: Pair<Color, Color>, an: Boolean, zahl: Int, stern: Boolean = false, onClick: () -> Unit) {
    val form = CircleShape
    var m = Modifier.height(44.dp)
    m = if (an) m.shadow(6.dp, form, spotColor = f.first.copy(alpha = .5f)).clip(form).background(verlauf(f))
        else m.clip(form).background(Color.White.copy(alpha = .85f))
    Row(m.clickable(onClick = onClick).padding(start = 12.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (stern) Icon(Icons.Rounded.Star, null, tint = if (an) Color.White else Ocker, modifier = Modifier.size(16.dp))
        else Box(Modifier.size(12.dp).clip(CircleShape).then(if (an) Modifier.background(Color.White.copy(alpha = .85f)) else Modifier.background(verlauf(f))))
        Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (an) Color.White else Tinte, maxLines = 1)
        if (zahl > 0) Box(
            Modifier.heightIn(min = 22.dp).widthIn(min = 22.dp).clip(CircleShape)
                .background(if (an) Color.Black.copy(alpha = .28f) else f.first.copy(alpha = .12f)).padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) { Text("$zahl", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (an) Color.White else f.first) }
    }
}

@Composable
private fun KartenKopf(titel: String, zeigMenue: Boolean, onBearbeiten: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 8.dp, top = 6.dp, bottom = 4.dp).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(titel, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Tinte, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (zeigMenue) IconButton(onClick = onBearbeiten) { Icon(Icons.Rounded.MoreVert, "Liste bearbeiten", tint = Tinte) }
    }
}

@Composable
private fun AufgabeZeile(e: Eintrag, zeigeListe: Boolean, onHaken: () -> Unit, onStern: () -> Unit, onOeffnen: () -> Unit) {
    val a = e.a
    val wt = wdhText(a.wdh)
    val er = zeitText(a.erinnerung)
    val fa = if (er.isEmpty() && a.faellig != null) zeitText(a.faellig, false) else ""
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onOeffnen).padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .then(if (a.erledigt) Modifier.background(Haken) else Modifier.border(BorderStroke(2.dp, Color(0xFF6F7978)), CircleShape))
                .clickable(onClick = onHaken),
            contentAlignment = Alignment.Center,
        ) { if (a.erledigt) Icon(Icons.Rounded.Check, "Erledigt", tint = Color.White, modifier = Modifier.size(15.dp)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(a.titel, fontSize = 17.sp, lineHeight = 22.sp,
                color = if (a.erledigt) Gedaempft else Tinte,
                textDecoration = if (a.erledigt) TextDecoration.LineThrough else null)
            val meta = zeigeListe || a.details != null || wt.isNotEmpty() || er.isNotEmpty() || fa.isNotEmpty()
            if (meta) FlussZeile {
                if (zeigeListe) MetaText(e.l.name, Gedaempft, punkt = farben(e.l.farbe))
                a.details?.let { MetaText(it, Gedaempft) }
                if (wt.isNotEmpty()) MetaText(wt, PetrolText, icon = Icons.Rounded.Repeat)
                if (er.isNotEmpty()) MetaText(er, Himbeertext, icon = Icons.Rounded.NotificationsNone)
                if (fa.isNotEmpty()) MetaText("fällig $fa", PetrolText)
            }
        }
        IconButton(onClick = onStern, modifier = Modifier.size(44.dp)) {
            if (a.stern) Icon(Icons.Rounded.Star, "Markierung entfernen", tint = Ocker, modifier = Modifier.size(22.dp))
            else Icon(Icons.Rounded.StarBorder, "Markieren", tint = Color(0xFF7D8786), modifier = Modifier.size(22.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlussZeile(inhalt: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { inhalt() }
}

@Composable
private fun MetaText(t: String, farbe: Color, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, punkt: Pair<Color, Color>? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icon != null) Icon(icon, null, tint = farbe, modifier = Modifier.size(14.dp))
        if (punkt != null) Box(Modifier.size(8.dp).clip(CircleShape).background(verlauf(punkt)))
        Text(t, fontSize = 12.5.sp, lineHeight = 16.sp, color = farbe, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
