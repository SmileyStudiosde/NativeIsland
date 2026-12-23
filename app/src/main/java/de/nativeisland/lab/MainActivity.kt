package de.nativeisland.lab

import android.content.Context
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import androidx.compose.foundation.layout.WindowInsets as Insets

private val background = Color(0xff101416)
private val surface = Color(0xff1d2527)
private val accent = Color(0xffb1f3ce)
private val textSoft = Color(0xffb2beba)
private val scheme = darkColorScheme(primary = accent, onPrimary = Color(0xff0a271b),
    surface = surface, background = background, outline = Color(0xff43504d))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // In this activity only. Keep the system's bottom home gesture available.
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.statusBars())
        }
        setContent { MaterialTheme(colorScheme = scheme) { Studio() } }
    }
}

private fun Context.loadTuning(): Tuning {
    val prefs = getSharedPreferences("lab", Context.MODE_PRIVATE)
    val profile = Profile.entries.getOrNull(prefs.getInt("profile", 1)) ?: Profile.BOUNCY
    var value = Tuning(profile)
    for (knob in Knob.entries) value = knob.set(value, prefs.getFloat(knob.name, knob.value(value)))
    if (!prefs.contains("v2")) {
        if (value.height == 42f) value = value.copy(height = 36f)
        if (value.profile == Profile.BOUNCY && value.speed == 1f) value = value.copy(speed = .87f)
        storeTuning(value)
    }
    return value
}

private fun Context.storeTuning(t: Tuning) {
    val edit = getSharedPreferences("lab", Context.MODE_PRIVATE).edit().putInt("profile", t.profile.ordinal)
    for (knob in Knob.entries) edit.putFloat(knob.name, knob.value(t))
    edit.putBoolean("v2", true).apply()
}

@Composable
private fun Studio() {
    val context = LocalContext.current
    var tuning by remember { mutableStateOf(context.loadTuning()) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var closed by rememberSaveable { mutableStateOf(false) }
    val lab = remember(context) {
        LabView(context).also {
            it.onTarget = { value -> closed = value }
            it.motion.aim(closed)
            it.motion.progress.finish()
        }
    }
    var access by remember { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf(false) }
    val sessions = remember(lab) {
        Sessions(context) { granted, song ->
            access = granted
            lab.bind(song)
        }
    }
    if (dialog) AlertDialog(
        onDismissRequest = { dialog = false },
        title = { Text("Medien verbinden") },
        text = { Text("Android gibt einer App mit Benachrichtigungszugriff weitreichenden Einblick in Benachrichtigungen. Lab nutzt den Zugang für aktive Mediensitzungen und Wiedergabesteuerung. Es wertet keine Nachrichtentexte aus und speichert oder versendet keine Musikinfos. Du kannst den Zugriff in den Systemeinstellungen jederzeit entziehen.") },
        confirmButton = { TextButton(onClick = {
            dialog = false
            runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                .onFailure { android.widget.Toast.makeText(context, "Bitte Benachrichtigungszugriff in den Einstellungen öffnen.", android.widget.Toast.LENGTH_LONG).show() }
        }) { Text("Einstellungen öffnen") } },
        dismissButton = { TextButton(onClick = { dialog = false }) { Text("Abbrechen") } }
    )
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, lab) {
        lab.command = sessions::control
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                SessionAccess.changed = { sessions.resume() }
                sessions.resume()
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                SessionAccess.changed = null
                sessions.pause()
                lab.bind(null)
            }
            lab.running = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            SessionAccess.changed = null
            sessions.destroy()
            lab.running = false
        }
    }
    BackHandler(enabled = editing) { editing = false }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val setTuning: (Tuning) -> Unit = {
        tuning = it
        context.storeTuning(it)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(background).windowInsetsPadding(
        Insets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
        val wide = maxWidth > maxHeight && maxWidth >= 560.dp
        val render: @Composable (Modifier) -> Unit = { modifier ->
            AndroidView(factory = { lab }, modifier = modifier, update = { it.tuning = tuning })
        }
        val controls: @Composable () -> Unit = {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                TextButton(onClick = { dialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (access) "Medienzugriff verwalten" else "Spotify & Medien verbinden")
                }
                if (editing) {
                    KnobPanel(tuning, Knob.entries[selected], { selected = it.ordinal },
                        { tuning = it }, { context.storeTuning(tuning) }, { setTuning(Tuning()) })
                } else {
                    Profiles(tuning) { setTuning(tuning.preset(it)) }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { editing = !editing }, modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(if (editing) "Fertig" else "Abstimmen", fontSize = 14.sp)
                    }
                    Button(onClick = { lab.moveTo(!closed) }, modifier = Modifier.weight(1.35f).heightIn(min = 50.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text(if (closed) "Player öffnen  ↓" else "Zur Island  ↑",
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                render(Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.fillMaxWidth(.46f).verticalScroll(rememberScrollState())) { controls() }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                render(Modifier.weight(1f).fillMaxWidth())
                controls()
            }
        }
    }
}

@Composable
private fun Profiles(tuning: Tuning, onChoose: (Profile) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(surface).padding(4.dp)) {
        for (profile in Profile.entries) {
            val current = profile == tuning.profile
            Box(Modifier.weight(if (profile == Profile.EXTRA) 1.33f else 1f)
                .clip(RoundedCornerShape(23.dp))
                .background(if (current) Color(0xff345345) else Color.Transparent)
                .semantics { selected = current }
                .clickable(role = Role.RadioButton) { onChoose(profile) }
                .heightIn(min = 42.dp), contentAlignment = Alignment.Center) {
                Text(profile.label, color = if (current) accent else textSoft, fontWeight = FontWeight.Medium,
                    fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun KnobPanel(tuning: Tuning, selected: Knob, choose: (Knob) -> Unit, adjust: (Tuning) -> Unit,
                      persist: () -> Unit, reset: () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Knob.entries.forEach { knob ->
            FilterChip(selected = selected == knob, onClick = { choose(knob) },
                label = { Text(knob.title) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xff345345),
                    selectedLabelColor = accent, labelColor = textSoft))
        }
    }
    val v = selected.value(tuning)
    val value = String.format(Locale.GERMANY, if (selected.high > 5f) "%.0f" else "%.2f", v) + selected.unit
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(selected.title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Text(value, color = accent, fontSize = 14.sp)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = reset, contentPadding = PaddingValues(horizontal = 6.dp)) {
            Text("Standard", fontSize = 13.sp)
        }
    }
    Slider(value = v, onValueChange = { adjust(selected.set(tuning, it)) }, onValueChangeFinished = persist,
        valueRange = selected.low..selected.high, modifier = Modifier.semantics { contentDescription = selected.title })
}
