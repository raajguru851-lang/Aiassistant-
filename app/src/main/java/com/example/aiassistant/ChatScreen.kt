package com.example.aiassistant

import android.Manifest
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
fun ChatScreen(vm: ChatViewModel) {
    val msgs by vm.messages.collectAsState()
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var keyInput by remember { mutableStateOf("") }
    val accent by animateColorAsState(vm.mode.color, tween(600), label = "accent")
    val bg = MaterialTheme.colorScheme.background
    val ctx = LocalContext.current
    val (listening, startMic) = rememberMic { vm.send(it) }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) { vm.send(input, bmp); input = "" }
    }
    LaunchedEffect(vm.voiceMode, vm.loading, vm.speaking, listening) {
        if (vm.voiceMode && !vm.loading && !vm.speaking && !listening &&
            ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) { delay(500); startMic() }
    }
    val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) cam.launch(null)
    }
    val gal = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { u ->
            ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) }
                ?.let { vm.send(input, it); input = "" }
        }
    }

    LaunchedEffect(msgs.size, vm.loading) {
        val count = msgs.size + (if (vm.loading) 1 else 0)
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    if (vm.apiKey.isEmpty()) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Gemini API Key") },
            text = { OutlinedTextField(keyInput, { keyInput = it }, singleLine = true, label = { Text("AIza...") }) },
            confirmButton = { TextButton({ if (keyInput.isNotBlank()) vm.saveKey(keyInput) }) { Text("Save") } }
        )
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f).compositeOver(bg), bg)))
            .imePadding()
    ) {
        Header(vm, accent)
        ModeChips(vm)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (msgs.isEmpty() && !vm.loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Greeting(accent) { vm.send(it) }
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(), state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(msgs, key = { it.id }) { m ->
                    Bubble(m, accent, animate = m.id == msgs.lastOrNull()?.id)
                }
                if (vm.loading) item { TypingDots(accent) }
                vm.error?.let { e ->
                    item { Text(e, color = Color(0xFFE53935), fontSize = 12.sp, modifier = Modifier.padding(8.dp)) }
                }
            }
        }

        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolBtn("🗣️") { vm.startVoiceMode(); startMic() }
            ToolBtn("📷") { camPerm.launch(Manifest.permission.CAMERA) }
            ToolBtn("🖼️") { gal.launch("image/*") }
            ToolBtn(if (listening) "🔴" else "🎤") { startMic() }
            ToolBtn(if (vm.speak) "🔊" else "🔇") { vm.toggleSpeak() }
        }
        InputBar(input, { input = it }, accent, enabled = !vm.loading) {
            vm.send(input); input = ""
        }
    }
    if (vm.voiceMode) VoiceOverlay(vm, listening)
    }
}

@Composable
private fun Header(vm: ChatViewModel, accent: Color) {
    val inf = rememberInfiniteTransition(label = "float")
    val breathe by inf.animateFloat(
        1f, 1.12f,
        infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.6f).compositeOver(Color(0xFF7C4DFF)))))
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(54.dp).scale(breathe).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = vm.mode.emoji, label = "emoji",
                    transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }
                ) { e -> Text(e, fontSize = 28.sp) }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("AI Assistant", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                AnimatedContent(targetState = "${vm.mode.label} mode", label = "modeName") { t ->
                    Text(t, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                }
            }
            RoundBtn(if (vm.dark) "☀️" else "🌙") { vm.toggleTheme() }
            RoundBtn("🔑") { vm.resetKey() }
            RoundBtn("🗑️") { vm.clearMemory() }
        }
    }
}

@Composable
private fun VoiceOverlay(vm: ChatViewModel, listening: Boolean) {
    val inf = rememberInfiniteTransition(label = "vo")
    val s by inf.animateFloat(
        1f, if (vm.speaking) 1.25f else 1.12f,
        infiniteRepeatable(tween(if (vm.speaking) 450 else 1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orb"
    )
    val status = when {
        vm.loading -> "Soch rahi hoon…"
        vm.speaking -> "Bol rahi hoon…"
        listening -> "Sun rahi hoon… bolo"
        else -> "Taiyaar…"
    }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0A18), Color(0xFF1C1040))))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Voice • Leda", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(48.dp))
            Box(
                Modifier.size(200.dp).scale(s).background(
                    Brush.radialGradient(listOf(Color(0xFFD1C4E9), Color(0xFF7C4DFF), Color(0xFF304FFE))), CircleShape
                )
            )
            Spacer(Modifier.height(40.dp))
            Text(status, color = Color.White, fontSize = 20.sp)
            Spacer(Modifier.height(56.dp))
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF1E2A5C))
                    .clickable { vm.stopVoiceMode() },
                contentAlignment = Alignment.Center
            ) { Text("⏹", color = Color.White, fontSize = 28.sp) }
        }
    }
}

@Composable
private fun ToolBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(label, fontSize = 18.sp) }
}

@Composable
private fun RoundBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 6.dp).size(34.dp).clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, fontSize = 15.sp) }
}

@Composable
private fun ModeChips(vm: ChatViewModel) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(Mode.values().toList()) { m ->
            val sel = m == vm.mode
            val chipBg by animateColorAsState(if (sel) m.color else MaterialTheme.colorScheme.surface, label = "chip")
            val sc by animateFloatAsState(if (sel) 1.06f else 1f, label = "chipScale")
            Box(
                Modifier.scale(sc)
                    .clip(RoundedCornerShape(20.dp))
                    .background(chipBg)
                    .border(1.dp, m.color.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .clickable { vm.changeMode(m) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    "${m.emoji} ${m.label}", fontSize = 14.sp,
                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun Greeting(accent: Color, onPick: (String) -> Unit) {
    val fg = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("👋", fontSize = 56.sp)
        Text("Namaste! Main tumhara AI dost hoon", color = fg, fontSize = 20.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("Kuch bhi poochho ya neeche se try karo", color = fg.copy(alpha = 0.6f),
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
        listOf("Ek joke sunao 😄", "pro mode", "open whatsapp", "Aaj ka plan banao").forEach { s ->
            Box(
                Modifier.padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.16f)).clickable { onPick(s) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) { Text(s, color = fg) }
        }
    }
}

@Composable
private fun Bubble(m: Msg, accent: Color, animate: Boolean) {
    val mine = m.role == "user"
    var visible by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { visible = true }
    val avatar = Mode.values().firstOrNull { it.name == m.mode }?.emoji ?: "🤖"
    val shape = RoundedCornerShape(18.dp, 18.dp, if (mine) 4.dp else 18.dp, if (mine) 18.dp else 4.dp)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 2 }
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (!mine) {
                Box(
                    Modifier.padding(end = 6.dp).size(30.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) { Text(avatar, fontSize = 15.sp) }
            }
            val fill = if (mine) Modifier.background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.75f))))
            else Modifier.background(MaterialTheme.colorScheme.surface)
            Box(
                Modifier.widthIn(max = 290.dp).shadow(2.dp, shape).clip(shape).then(fill)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(m.text, color = if (mine) Color.White else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun TypingDots(color: Color) {
    val inf = rememberInfiniteTransition(label = "dots")
    val t by inf.animateFloat(0f, 3f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "t")
    Row(Modifier.padding(start = 38.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0..2) {
            val a = 0.3f + 0.7f * (1f - abs(t - i).coerceAtMost(1f))
            Box(Modifier.size(9.dp).alpha(a).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun InputBar(input: String, onChange: (String) -> Unit, accent: Color, enabled: Boolean, onSend: () -> Unit) {
    val canSend = enabled && input.isNotBlank()
    val sc by animateFloatAsState(if (canSend) 1f else 0.85f, label = "send")
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            Modifier.weight(1f), shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp
        ) {
            TextField(
                value = input, onValueChange = onChange, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Kuch bolo…") }, maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(52.dp).scale(sc).clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent, Color(0xFF7C4DFF))))
                .clickable(enabled = canSend, onClick = onSend),
            contentAlignment = Alignment.Center
        ) { Text("➤", color = Color.White, fontSize = 20.sp) }
    }
}
