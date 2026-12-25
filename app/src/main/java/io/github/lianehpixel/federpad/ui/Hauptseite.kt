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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.key
import io.github.lianehpixel.federpad.daten.Wiederholen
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
    var listenOrdnen by remember { mutableStateOf(false) }
    var schnell by remember { mutableStateOf(false) }

    fun melden(t: String) = Toast.makeText(ctx, t, Toast.LENGTH_SHORT).show()

    fun laden() {
        scope.launch {
            val neu = withContext(Dispatchers.IO) { runCatching { pad.listen() }.getOrElse { emptyList() } }
            listen = neu
            if (neu.none { it.datei == auswahl }) auswahl = neu.firstOrNull()?.datei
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
            if (!bereit) melden("In diesen Ordner kann Notes nicht schreiben.")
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
            if (editor == null && listeDlg == null && !listenOrdnen && !schnell) laden()
            delay(30_000)
        }
    }

    // Geteilter Text aus einer anderen App
    val geteilt = act.geteilt.value
    LaunchedEffect(geteilt, listen) {
        if (geteilt != null && bereit && listen.isNotEmpty() && editor == null) {
            val zeilen = geteilt.lines()
            val ziel = auswahl ?: listen.first().datei
            editor = EditorZustand.neu(ziel).copy(titel = zeilen.first().take(200), details = zeilen.drop(1).joinToString(" ").trim())
            act.geteilt.value = null
        }
    }

    if (!bereit) {
        Willkommen { waehler.launch(startOrdner) }
        return
    }

    val seiten = rememberPagerState { listen.size }
    // Gewählte Liste und Seite im Wischbereich gleich halten.
    LaunchedEffect(seiten.settledPage, listen) {
        listen.getOrNull(seiten.settledPage)?.let { if (it.datei != auswahl) { auswahl = it.datei; erledigtAuf = false } }
    }
    LaunchedEffect(auswahl, listen) {
        val i = listen.indexOfFirst { it.datei == auswahl }
        if (i >= 0 && i != seiten.currentPage && !seiten.isScrollInProgress) seiten.animateScrollToPage(i)
    }

    Box(Modifier.fillMaxSize().background(Grund)) {
        SchimmerFlaeche()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Kopf(onOrdner = { waehler.launch(pad.ablage.ordnerUri ?: startOrdner) }, ordner = pad.ablage.ordnerName())
            ListenChips(listen, auswahl,
                onWahl = { d -> auswahl = d; erledigtAuf = false },
                onNeu = { listeDlg = ListeDlg(null, "", FARB_REIHE[listen.size % FARB_REIHE.size]) })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                HorizontalPager(state = seiten, modifier = Modifier.fillMaxSize(), key = { listen.getOrNull(it)?.datei ?: it },
                    beyondViewportPageCount = 1) { seite ->
                    val liste = listen.getOrNull(seite) ?: return@HorizontalPager
                    val eintraege = liste.aufgaben.map { Eintrag(it, liste) }
                    val offen = eintraege.filter { !it.a.erledigt }.let { o ->
                        if (liste.sort == "datum") o.sortedWith(compareBy(nullsLast<java.time.LocalDateTime>()) { Wiederholen.parse(it.a.erinnerung ?: it.a.faellig) }) else o
                    }
                    val fertig = eintraege.filter { it.a.erledigt }
                    LazyColumn(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp),
                        contentPadding = PaddingValues(top = 14.dp, bottom = 96.dp)) {
                        item {
                            Box(
                                Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x10000000), spotColor = Color(0x18000000))
                                    .clip(RoundedCornerShape(22.dp)).kartenSchimmer()
                            ) {
                              // Menü schwebt oben rechts in der Karte, keine eigene Zeile.
                              Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp).heightIn(min = 48.dp)) {
                                if (offen.isEmpty()) AllesErledigt()
                                else ZiehSpalte(offen, schluessel = { it.a.id }, aktiv = liste.sort != "datum",
                                    onFertig = { neu -> tun { pad.ordnen(liste.datei, neu.map { it.a.id } + fertig.map { it.a.id }) } }) { e ->
                                    AufgabeMitUnter(e,
                                        onHaken = { id -> tun { pad.abhaken(e.l.datei, id) } },
                                        onOeffnen = { editor = EditorZustand.aus(e.a, e.l.datei) })
                                }
                              }
                              Box(Modifier.align(Alignment.TopEnd)) {
                                KartenKopf(titel = liste.name, sort = liste.sort,
                                    onBearbeiten = { listeDlg = ListeDlg(liste.datei, liste.name, liste.farbe) },
                                    onSort = { s -> tun { pad.sortieren(liste.datei, s) } },
                                    onListenOrdnen = { listenOrdnen = true })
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
                                        AufgabeMitUnter(e,
                                            onHaken = { id -> tun { pad.abhaken(e.l.datei, id) } },
                                            onOeffnen = { editor = EditorZustand.aus(e.a, e.l.datei) })
                                    }
                                }
                            }
                        }
                    }
                }
                if (listen.isNotEmpty()) {
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 16.dp).size(60.dp)
                            .shadow(5.dp, CircleShape, ambientColor = Color(0x2E17797E), spotColor = Color(0x4017797E)).clip(CircleShape)
                            .background(Color.White.copy(alpha = .35f))
                            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0x3D17797E), Color(0x2E23946F), Color(0x38A8324F))))
                            .clickable { schnell = true },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Add, "Neue Aufgabe", tint = PetrolText, modifier = Modifier.size(28.dp)) }
                }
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
            onErledigt = { z ->
                editor = null
                tun {
                    val a = z.alsAufgabe()
                    if (a.titel.isNotBlank()) pad.aufgabeSpeichern(z.quelle, z.ziel, a)
                    pad.abhaken(z.ziel, a.id)
                }
            },
        )
    }
    if (schnell) SchnellEingabe(onZu = { schnell = false }) { a ->
        schnell = false
        val ziel = auswahl ?: listen.first().datei
        tun { pad.aufgabeSpeichern(null, ziel, a) }
    }
    if (listenOrdnen) ListenOrdnenDialog(listen, onZu = { listenOrdnen = false }) { neu ->
        listenOrdnen = false
        tun { pad.listenOrdnen(neu.map { it.datei }) }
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
            Text("Notes", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Tinte)
            Spacer(Modifier.height(32.dp))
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
        Spacer(Modifier.width(52.dp))
        Text("Notes", Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Tinte)
        Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) {
            IconButton(onClick = { menue = true }) { Icon(Icons.Rounded.MoreVert, "Einstellungen", tint = Tinte) }
            DropdownMenu(expanded = menue, onDismissRequest = { menue = false }) {
                DropdownMenuItem(text = { Text("Anderen Ordner wählen") }, onClick = { menue = false; onOrdner() })
            }
        }
    }
}

@Composable
private fun ListenChips(listen: List<Liste>, auswahl: String?, onWahl: (String) -> Unit, onNeu: () -> Unit) {
    val reihe = rememberLazyListState()
    LaunchedEffect(auswahl) {
        val i = listen.indexOfFirst { it.datei == auswahl }
        if (i >= 0) reihe.animateScrollToItem(i)
    }
    LazyRow(state = reihe, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun KartenKopf(titel: String, sort: String, onBearbeiten: () -> Unit, onSort: (String) -> Unit, onListenOrdnen: () -> Unit) {
    var menue by remember { mutableStateOf(false) }
    // Listenname steht schon im Chip oben, hier nur das Menü.
    Row(Modifier.padding(top = 2.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            IconButton(onClick = { menue = true }) { Icon(Icons.Rounded.MoreVert, "Liste $titel", tint = Gedaempft) }
            DropdownMenu(expanded = menue, onDismissRequest = { menue = false }) {
                DropdownMenuItem(text = { Text("Meine Reihenfolge") }, onClick = { menue = false; onSort("eigene") },
                    trailingIcon = { if (sort != "datum") Icon(Icons.Rounded.Check, null, tint = Haken) })
                DropdownMenuItem(text = { Text("Datum") }, onClick = { menue = false; onSort("datum") },
                    trailingIcon = { if (sort == "datum") Icon(Icons.Rounded.Check, null, tint = Haken) })
                Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(Linie))
                DropdownMenuItem(text = { Text("Liste bearbeiten") }, onClick = { menue = false; onBearbeiten() })
                DropdownMenuItem(text = { Text("Listen ordnen") }, onClick = { menue = false; onListenOrdnen() })
            }
        }
    }
}

/** Spalte, deren Einträge man lange drückt und an eine neue Stelle zieht. */
@Composable
private fun <T> ZiehSpalte(eintraege: List<T>, schluessel: (T) -> String, aktiv: Boolean, onFertig: (List<T>) -> Unit, zeile: @Composable (T) -> Unit) {
    var reihe by remember(eintraege) { mutableStateOf(eintraege) }
    var gezogen by remember { mutableStateOf<String?>(null) }
    var versatz by remember { mutableFloatStateOf(0f) }
    val hoehen = remember { mutableStateMapOf<String, Int>() }
    Column {
        reihe.forEach { e ->
            val k = schluessel(e)
            key(k) {
                val an = gezogen == k
                Box(
                    Modifier.fillMaxWidth().onSizeChanged { hoehen[k] = it.height }
                        .zIndex(if (an) 1f else 0f)
                        .graphicsLayer { if (an) { translationY = versatz; shadowElevation = 12f; shape = RoundedCornerShape(16.dp); clip = true } }
                        .then(if (an) Modifier.background(Color.White) else Modifier)
                        .then(if (!aktiv) Modifier else Modifier.pointerInput(k, eintraege) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { gezogen = k; versatz = 0f },
                                onDragEnd = { gezogen = null; versatz = 0f; if (reihe.map(schluessel) != eintraege.map(schluessel)) onFertig(reihe) },
                                onDragCancel = { gezogen = null; versatz = 0f; reihe = eintraege },
                                onDrag = { c, d ->
                                    c.consume()
                                    versatz += d.y
                                    val i = reihe.indexOfFirst { schluessel(it) == k }
                                    if (versatz > 0 && i < reihe.lastIndex) {
                                        val h = hoehen[schluessel(reihe[i + 1])] ?: 0
                                        if (versatz > h / 2f) { reihe = reihe.toMutableList().also { l -> l.add(i + 1, l.removeAt(i)) }; versatz -= h }
                                    } else if (versatz < 0 && i > 0) {
                                        val h = hoehen[schluessel(reihe[i - 1])] ?: 0
                                        if (-versatz > h / 2f) { reihe = reihe.toMutableList().also { l -> l.add(i - 1, l.removeAt(i)) }; versatz += h }
                                    }
                                },
                            )
                        })
                ) { zeile(e) }
            }
        }
    }
}

@Composable
private fun ListenOrdnenDialog(listen: List<Liste>, onZu: () -> Unit, onFertig: (List<Liste>) -> Unit) {
    var reihe by remember { mutableStateOf(listen) }
    AlertDialog(
        onDismissRequest = onZu, containerColor = Color.White, shape = RoundedCornerShape(24.dp),
        title = { Text("Listen ordnen", fontWeight = FontWeight.Bold, color = Tinte) },
        text = {
            ZiehSpalte(reihe, schluessel = { it.datei }, aktiv = true, onFertig = { reihe = it }) { l ->
                Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(verlauf(farben(l.farbe))))
                    Text(l.name, fontSize = 16.sp, color = Tinte, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.DragHandle, null, tint = Gedaempft)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onFertig(reihe) }) { Text("Fertig", color = PetrolText, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onZu) { Text("Abbrechen", color = Gedaempft) } },
    )
}

@Composable
private fun AufgabeMitUnter(e: Eintrag, onHaken: (String) -> Unit, onOeffnen: () -> Unit) {
    Column {
        AufgabeZeile(e, zeigeListe = false, onHaken = { onHaken(e.a.id) }, onOeffnen = onOeffnen)
        if (!e.a.erledigt) e.a.unter.forEach { u -> UnterZeile(u, onHaken = { onHaken(u.id) }, onOeffnen = onOeffnen) }
    }
}

@Composable
private fun UnterZeile(u: Aufgabe, onHaken: () -> Unit, onOeffnen: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(onClick = onOeffnen).padding(start = 58.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(20.dp).clip(CircleShape)
                .then(if (u.erledigt) Modifier.background(Haken) else Modifier.border(BorderStroke(1.8.dp, Color(0xFF8A9392)), CircleShape))
                .clickable(onClick = onHaken),
            contentAlignment = Alignment.Center,
        ) { if (u.erledigt) Icon(Icons.Rounded.Check, "Erledigt", tint = Color.White, modifier = Modifier.size(13.dp)) }
        Text(u.titel, fontSize = 15.sp, lineHeight = 20.sp, color = if (u.erledigt) Gedaempft else Tinte,
            textDecoration = if (u.erledigt) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AufgabeZeile(e: Eintrag, zeigeListe: Boolean, onHaken: () -> Unit, onOeffnen: () -> Unit) {
    val a = e.a
    val wt = wdhText(a.wdh)
    val er = zeitText(a.erinnerung)
    val fa = if (er.isEmpty() && a.faellig != null) zeitText(a.faellig, false) else ""
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = onOeffnen).padding(start = 20.dp, end = 48.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .then(if (a.erledigt) Modifier.background(Haken) else Modifier.border(BorderStroke(2.dp, Color(0xFF6F7978)), CircleShape))
                .clickable(onClick = onHaken),
            contentAlignment = Alignment.Center,
        ) { if (a.erledigt) Icon(Icons.Rounded.Check, "Erledigt", tint = Color.White, modifier = Modifier.size(15.dp)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(a.titel, fontSize = 17.sp, lineHeight = 22.sp,
                color = if (a.erledigt) Gedaempft else Tinte,
                textDecoration = if (a.erledigt) TextDecoration.LineThrough else null)
            // Entwurf A: nächster Termin mit Uhr, bei Wiederholung nur das Zeichen dahinter.
            val naechste = a.erledigt && a.wdh != null
            val termin = er.ifEmpty { fa }.let { if (naechste && it.isNotEmpty()) "Nächste: $it" else it }
            a.details?.let { Text(it, fontSize = 13.sp, lineHeight = 17.sp, color = Gedaempft, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            if (a.erledigt && a.erledigtAm != null)
                Text("Erledigt: " + zeitText(a.erledigtAm, false), fontSize = 13.sp, lineHeight = 17.sp, color = Gedaempft)
            if (termin.isNotEmpty() || wt.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (termin.isNotEmpty()) {
                    Icon(Icons.Rounded.Schedule, null, tint = Himbeertext, modifier = Modifier.size(14.dp))
                    Text(termin, fontSize = 13.sp, lineHeight = 16.sp, color = Himbeertext)
                }
                if (wt.isNotEmpty()) Icon(Icons.Rounded.Repeat, "Wiederkehrend", tint = PetrolText, modifier = Modifier.size(14.dp))
            }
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


/** Bild, wenn in der Liste nichts mehr offen ist: Haken im Feder-Verlauf mit schwebenden Formen. */
@Composable
private fun AllesErledigt() {
    Column(Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Canvas(Modifier.size(width = 220.dp, height = 170.dp)) {
            val w = size.width; val h = size.height
            val petrol = Color(0xFF18797E); val gruen = Color(0xFF23946F)
            val himbeere = Color(0xFFA8324F); val ocker = Color(0xFFC8962A)
            // zarter Schwung im Hintergrund
            val schwung = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * .08f, h * .86f)
                cubicTo(w * .30f, h * .62f, w * .55f, h * 1.02f, w * .92f, h * .70f)
            }
            drawPath(schwung, Color(0x33A8324F), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            // Ocker-Quadrat, leicht gedreht
            rotate(-14f, pivot = Offset(w * .17f, h * .30f)) {
                drawRoundRect(ocker.copy(alpha = .85f), topLeft = Offset(w * .17f - 15.dp.toPx(), h * .30f - 15.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(30.dp.toPx(), 30.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()))
            }
            // Himbeer-Kreise
            drawCircle(himbeere.copy(alpha = .85f), radius = 17.dp.toPx(), center = Offset(w * .82f, h * .24f))
            drawCircle(himbeere.copy(alpha = .45f), radius = 8.dp.toPx(), center = Offset(w * .92f, h * .45f))
            drawCircle(petrol.copy(alpha = .35f), radius = 6.dp.toPx(), center = Offset(w * .24f, h * .70f))
            // großer Kreis mit Verlauf und weißem Haken
            val m = Offset(w * .5f, h * .48f); val r = 54.dp.toPx()
            drawCircle(Color(0x2218797E), radius = r + 10.dp.toPx(), center = m)
            drawCircle(androidx.compose.ui.graphics.Brush.linearGradient(listOf(petrol, gruen, himbeere), start = Offset(m.x - r, m.y - r), end = Offset(m.x + r, m.y + r)), radius = r, center = m)
            val haken = androidx.compose.ui.graphics.Path().apply {
                moveTo(m.x - r * .42f, m.y + r * .02f)
                lineTo(m.x - r * .10f, m.y + r * .32f)
                lineTo(m.x + r * .44f, m.y - r * .28f)
            }
            drawPath(haken, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 9.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        Spacer(Modifier.height(18.dp))
        Text("Alles erledigt", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Tinte)
        Spacer(Modifier.height(4.dp))
        Text("Gut gemacht!", fontSize = 15.sp, color = Gedaempft)
    }
}
