package io.github.lianehpixel.federpad

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import io.github.lianehpixel.federpad.daten.Erinnerungen
import io.github.lianehpixel.federpad.ui.FederPadApp
import io.github.lianehpixel.federpad.ui.FederTheme

class MainActivity : ComponentActivity() {
    /** Text, der aus einer anderen App geteilt wurde (wird eine neue Aufgabe). */
    val geteilt = mutableStateOf<String?>(null)
    /** Wird bei jeder Rückkehr in die App hochgezählt, damit neu geladen wird. */
    val wieder = mutableStateOf(0)

    private val erlaubnis = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Unterer Rand durchsichtig: der App-Hintergrund läuft nahtlos darunter weiter
        enableEdgeToEdge(navigationBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        Erinnerungen.kanal(this)
        Erinnerungen.arbeitPlanen(this)
        if (Build.VERSION.SDK_INT >= 33) erlaubnis.launch(Manifest.permission.POST_NOTIFICATIONS)
        geteiltLesen(intent)
        setContent {
            FederTheme {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                    FederPadApp(this@MainActivity)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        geteiltLesen(intent)
    }

    override fun onResume() {
        super.onResume()
        wieder.value++
    }

    private fun geteiltLesen(i: Intent?) {
        val datei: android.net.Uri? = when (i?.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                else @Suppress("DEPRECATION") i.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        }
        if (datei != null) { listeUebernehmen(datei); return }
        if (i?.action == Intent.ACTION_SEND) {
            val t = listOfNotNull(i.getStringExtra(Intent.EXTRA_SUBJECT), i.getStringExtra(Intent.EXTRA_TEXT))
                .joinToString("\n").trim()
            if (t.isNotEmpty()) geteilt.value = t
        }
    }

    /** Eine .md-Liste (z. B. „Routine.md“) in den Notes-Ordner übernehmen, ohne Vorhandenes zu überschreiben. */
    private fun listeUebernehmen(uri: android.net.Uri) {
        Thread {
            val meldung = runCatching {
                val text = contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
                val pad = io.github.lianehpixel.federpad.daten.Pad(this)
                if (!pad.ablage.bereit) error("Bitte zuerst in Notes den Ordner HiDrive › System › Feder Notes wählen.")
                val neu = io.github.lianehpixel.federpad.daten.Format.lesen("Import.md", text)
                if (neu.aufgaben.isEmpty()) error("In der Datei stehen keine Aufgaben.")
                val listen = pad.listen()
                val da = listen.firstOrNull { it.name.equals(neu.name, ignoreCase = true) }
                if (da == null) {
                    pad.ablage.schreiben(neu.copy(datei = io.github.lianehpixel.federpad.daten.dateiname(neu.name), pos = listen.size))
                    "Liste „${neu.name}“ mit ${neu.aufgaben.size} Aufgaben übernommen"
                } else {
                    val titel = da.aufgaben.map { it.titel.lowercase() }.toSet()
                    val dazu = neu.aufgaben.filter { it.titel.lowercase() !in titel }
                    pad.ablage.schreiben(da.copy(aufgaben = da.aufgaben + dazu))
                    "${dazu.size} Aufgaben zu „${da.name}“ hinzugefügt"
                }
            }.getOrElse { it.message ?: "Übernehmen hat nicht geklappt" }
            runCatching { Erinnerungen.planen(this) }
            runOnUiThread {
                android.widget.Toast.makeText(this, meldung, android.widget.Toast.LENGTH_LONG).show()
                wieder.value++
            }
        }.start()
    }
}
