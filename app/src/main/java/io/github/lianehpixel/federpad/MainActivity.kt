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
        // Unterer Rand (Navigationsleiste) weiß statt grau
        enableEdgeToEdge(navigationBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE))
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        Erinnerungen.kanal(this)
        Erinnerungen.arbeitPlanen(this)
        if (Build.VERSION.SDK_INT >= 33) erlaubnis.launch(Manifest.permission.POST_NOTIFICATIONS)
        geteiltLesen(intent)
        setContent {
            FederTheme {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                    FederPadApp(this@MainActivity)
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth()
                            .windowInsetsBottomHeight(androidx.compose.foundation.layout.WindowInsets.navigationBars)
                            .background(androidx.compose.ui.graphics.Color.White)
                    )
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
        if (i?.action == Intent.ACTION_SEND) {
            val t = listOfNotNull(i.getStringExtra(Intent.EXTRA_SUBJECT), i.getStringExtra(Intent.EXTRA_TEXT))
                .joinToString("\n").trim()
            if (t.isNotEmpty()) geteilt.value = t
        }
    }
}
