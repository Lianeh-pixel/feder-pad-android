package io.github.lianehpixel.federpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lianehpixel.federpad.daten.Wiederholen
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
private val TerminFarben @Composable get() = DatePickerDefaults.colors(
    containerColor = Color.White,
    selectedDayContainerColor = Haken,
    todayDateBorderColor = Haken,
    todayContentColor = PetrolText,
)

/**
 * Ein Fenster für Datum und Uhrzeit (wie ein Kalenderblatt): erst Tag wählen,
 * Uhrzeit darunter in einer Zeile, „Fertig“ übernimmt beides auf einmal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminDialog(start: String?, onZu: () -> Unit, onFertig: (String) -> Unit) {
    val anfang = Wiederholen.parse(start)
    val tagState = rememberDatePickerState(
        initialSelectedDateMillis = (anfang?.toLocalDate() ?: LocalDate.now()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
    )
    var uhr by remember { mutableStateOf(anfang?.toLocalTime() ?: LocalTime.of(9, 0)) }
    var uhrWahl by remember { mutableStateOf(false) }

    DatePickerDialog(
        onDismissRequest = onZu,
        shape = RoundedCornerShape(28.dp),
        colors = TerminFarben,
        confirmButton = {
            TextButton(onClick = {
                val ms = tagState.selectedDateMillis ?: return@TextButton
                val tag = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                onFertig(Wiederholen.text(LocalDateTime.of(tag, uhr)))
            }) { Text("Fertig", color = PetrolText, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onZu) { Text("Abbrechen", color = Gedaempft) } },
    ) {
      Column(Modifier.fillMaxWidth()) {
        DatePicker(state = tagState, title = null, headline = null, showModeToggle = false, colors = TerminFarben)
        Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(1.dp).background(Linie))
        Row(
            Modifier.fillMaxWidth().clickable { uhrWahl = true }.padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(Icons.Rounded.Schedule, null, tint = Himbeertext, modifier = Modifier.size(22.dp))
            Text("Uhrzeit", fontSize = 16.sp, color = Tinte, modifier = Modifier.weight(1f))
            Text("${uhr.hour}:${"%02d".format(uhr.minute)}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Tinte)
        }
        Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(1.dp).background(Linie))
      }
    }

    if (uhrWahl) {
        val zeitState = rememberTimePickerState(initialHour = uhr.hour, initialMinute = uhr.minute, is24Hour = true)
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
