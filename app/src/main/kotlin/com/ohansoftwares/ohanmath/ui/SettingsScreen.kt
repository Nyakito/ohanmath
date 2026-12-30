package com.ohansoftwares.ohanmath.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohansoftwares.ohanmath.AppName
import com.ohansoftwares.ohanmath.Model
import com.ohansoftwares.ohanmath.core.Angle
import com.ohansoftwares.ohanmath.core.Format

private const val ANGLE = "M4 19h16M4 19 15 5.500M9.500 19a6.500 6.500 0 0 0-1.800-4.600"
private const val MEMORY = "M5 7h14v10H5zM8.500 10.500v3M12 10.500v3M15.500 10.500v3"

@Composable
fun SettingsScreen(model: Model, onNote: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val name = remember { NameState(context) }
    var clearing by remember { mutableStateOf(false) }

    SettingsPage(onBack, panels = {
        Panel(name.open, onClose = { name.open = false }, title = "App name") {
            NamePanel(name.current) { n -> AppName.choose(context, n); name.current = n; name.open = false; onNote("${n.label} when you leave the app") }
        }
        Panel(clearing, onClose = { clearing = false }, title = "Clear history?") {
            Say("Every sum on the tape goes. This can't be undone.", color = Grey)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Keep", Modifier.weight(1f), dark = true) { clearing = false }
                Pill("Clear", Modifier.weight(1f), danger = true) { model.clearHistory(); clearing = false; onNote("History cleared") }
            }
        }
    }) {
        Group("General") {
            NameSetting(name.current) { name.open = true }
            Rule()
            Setting(ANGLE, "Angles", if (model.angle == Angle.DEG) "Degrees · tap for radians" else "Radians · tap for degrees", onClick = {
                model.angle = if (model.angle == Angle.DEG) Angle.RAD else Angle.DEG
            }) { Say(if (model.angle == Angle.DEG) "DEG" else "RAD", size = 14.sp, color = Grey, weight = 500) }
        }
        Group("Kept on this phone") {
            val n = model.history.size
            Setting(Icons.HISTORY, "Clear history", if (n == 0) "Nothing on the tape" else "$n ${if (n == 1) "sum" else "sums"} on the tape",
                enabled = n > 0, onClick = { clearing = true })
            Rule()
            val m = model.memory
            Setting(MEMORY, "Clear memory", if (m == null) "Empty" else "Holds ${Format.result(m, model.marks)}",
                enabled = m != null, onClick = { model.memoryClear(); onNote("Memory cleared") })
        }
        About("OhanMath", "https://github.com/Nyakito/ohanmath", "No internet, no accounts, no ads. Your sums stay here.", onNote)
    }
}
