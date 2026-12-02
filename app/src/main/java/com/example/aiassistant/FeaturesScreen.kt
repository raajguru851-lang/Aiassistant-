package com.example.aiassistant

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val features = listOf(
    "UI + Light/Dark theme" to "✅", "6 Modes" to "✅", "Ek command par mode change" to "✅",
    "Memory (chat yaad rakhna)" to "✅", "Smart Mind / Emotion Detection" to "✅",
    "Self Thinking Engine" to "✅", "App kholna (open <app>)" to "✅", "Number par call (dialer)" to "✅",
    "Voice: Leda bolna + mic se sunna" to "✅", "Camera Vision (photo + gallery)" to "✅",
    "Mode ke hisaab se photo/wallpaper" to "🔜 Phase 2", "Web build" to "🔜 Phase 2",
    "Full phone control" to "🔜 Phase 3", "Contact naam se call/message" to "🔜 Phase 3",
    "Music search + play" to "🔜 Phase 3", "Call aane par batana/uthana/speaker" to "🔜 Phase 4",
    "Auto reply" to "🔜 Phase 4", "Notification Intelligence" to "🔜 Phase 4",
    "Daily Planner" to "🔜 Phase 5", "Automation" to "🔜 Phase 5",
    "Security System" to "🔜 Phase 5", "Multi-tasking (foreground service)" to "🔜 Phase 5"
)

@Composable
fun FeaturesScreen() {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Features", style = MaterialTheme.typography.headlineSmall) }
        items(features) { (name, status) ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, Modifier.weight(1f))
                    Text(status)
                }
            }
        }
    }
}
