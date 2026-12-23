package de.nativeisland.diag

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.media.session.MediaSessionManager
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.*

class Dashboard : ComponentActivity() {
    private val ctl get() = application as Controller
    private val navigation=mutableIntStateOf(0)
    private var revision by mutableIntStateOf(0)
    private var access by mutableStateOf(false)
    private var foreground by mutableStateOf(false)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle=androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            val system=dynamicDarkColorScheme(this)
            MaterialTheme(colorScheme=glassTheme.copy(primary=androidx.compose.ui.graphics.lerp(lilac,system.primary,.22f))) { Screen(revision) }
        }
    }
    override fun onStart() {
        super.onStart()
        ctl.changed=Runnable { revision++ }
        ctl.open()
        revision++
    }
    override fun onResume() {
        super.onResume()
        foreground=true
        access=runCatching { getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(ComponentName(this,PlaybackAccess::class.java)) }.getOrDefault(false)
        if (!access && ctl.live() && ctl.sampling()) ctl.stop()
    }
    override fun onPause() {
        foreground=false
        super.onPause()
    }
    override fun onStop() { ctl.changed=null; super.onStop() }

    @Composable private fun playback(enabled:Boolean):String {
        var label by remember(enabled) { mutableStateOf("Inaktiv") }
        DisposableEffect(enabled) {
            val manager=getSystemService(MediaSessionManager::class.java)
            val accessName=ComponentName(this@Dashboard,PlaybackAccess::class.java)
            var player:MediaController?=null
            val callback=object:MediaController.Callback() {
                override fun onPlaybackStateChanged(state:PlaybackState?) {
                    label=when(state?.state) {
                        PlaybackState.STATE_PLAYING -> "Spielt"
                        PlaybackState.STATE_PAUSED -> "Pausiert"
                        else -> "Inaktiv"
                    }
                }
                override fun onSessionDestroyed() { label="Inaktiv" }
            }
            val listener=MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
                runCatching {
                    player?.unregisterCallback(callback)
                    player=sessions?.singleOrNull { it.packageName==MediaFeed.PKG }
                    player?.registerCallback(callback)
                    callback.onPlaybackStateChanged(player?.playbackState)
                }.onFailure { label="Unbekannt" }
            }
            if(enabled) runCatching {
                manager.addOnActiveSessionsChangedListener(listener,accessName)
                listener.onActiveSessionsChanged(manager.getActiveSessions(accessName))
            }.onFailure {label="Zugriff prüfen"}
            onDispose {
                if(enabled) {
                    runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
                    runCatching { player?.unregisterCallback(callback) }
                }
            }
        }
        return label
    }

    @Composable private fun Screen(rev:Int) {
        val c=ctl
        val colors=MaterialTheme.colorScheme
        var tab by navigation
        var config by remember { mutableStateOf(c.tuning()) }
        var media by remember(access) { mutableStateOf(false) }
        var morph by remember(c.live(),access) { mutableStateOf(false) }
        var bar by remember(c.live(),access,morph) { mutableStateOf(false) }
        var safety by remember(c.phase,c.connected(),bar,morph) { mutableStateOf(false) }
        var mirror by remember { mutableStateOf(false) }
        var dialog by remember { mutableIntStateOf(0) }
        val update:(Tune)->Unit={ config=it; c.applyTune(it) }
        val idle=c.phase==Controller.Phase.IDLE
        val locked=c.phase==Controller.Phase.LOCKED
        val active=c.phase==Controller.Phase.ACTIVE
        val live=c.live()
        val reason=c.reason
        val linked=c.connected()
        val probing=c.probing()
        val checking=if(live)c.sampling() else media
        val status=playback(foreground && tab==0 && access && checking)
        var details by remember { mutableStateOf(false) }
        val unsupported=c.phase==Controller.Phase.UNSUPPORTED
        val noReply=!linked && !probing && !live && idle && reason.startsWith("Keine Antwort")
        val label=when {
            locked -> "Sicherheitssperre"
            noReply -> "Keine Antwort"
            unsupported -> "Nicht kompatibel"
            active && c.systemBar() && !c.barConnected() -> "Island verbindet …"
            active -> "Aktiv"
            probing || live -> "Verbinde …"
            linked && safety -> "Bereit"
            linked -> "Verbunden"
            else -> "Einrichtung nötig"
        }
        Scaffold(topBar={
            Master(live,idle && linked && safety,label) {
                if(it) c.start(media && access,mirror,morph && access,bar) else c.stop()
            }
        },bottomBar={Dock(tab){tab=it}}) { inset ->
            key(tab) {
                Column(Modifier.fillMaxSize().padding(inset).verticalScroll(rememberScrollState()).padding(16.dp,6.dp,16.dp,24.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    if(tab in 0..2) Preview(config)
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        Symbol(if(tab==0)7 else tab,lilac)
                        Text(listOf("Schnellstart","Animationen","Design & Position","Über NativeIsland","Live-Events & Module")[tab],
                            fontSize=22.sp,letterSpacing=(-.5).sp,fontWeight=FontWeight.SemiBold)
                    }
                    when(tab) {
                        0 -> {
                            Panel {
                                Text(when {
                                    unsupported -> "Launcher nicht unterstützt"
                                    locked -> "Island angehalten"
                                    active -> "Verbindung aktiv"
                                    linked -> "Launcher verbunden"
                                    else -> "Launcher verbinden"
                                },style=MaterialTheme.typography.titleMedium)
                                Text(when {
                                    unsupported -> "Wähle einen unterstützten System-Launcher als Standard. Details findest du unter Info."
                                    noReply -> "Prüfe in LSPosed, ob NativeIsland für deine Start-App aktiv ist. Starte das Gerät nach einem Update neu."
                                    locked -> "Prüfe zuerst den Rückweg und die Details unter Info."
                                    live -> "Zum Ändern der Einrichtung schalte die Island kurz aus."
                                    linked -> "Wähle die Funktionen unten und bestätige den Rückweg. Danach kannst du die Island oben einschalten."
                                    else -> "Wähle in LSPosed deinen Launcher und für die Island auch System UI. Starte das Gerät danach neu."
                                },color=mist,style=MaterialTheme.typography.bodyMedium)
                                if (!live && !unsupported) Button(onClick={c.probe()},enabled=(idle || locked) && !probing) {
                                    Text(if(probing) "Prüfung läuft …" else "Verbindung prüfen")
                                    Spacer(Modifier.width(10.dp));Symbol(6,ink,Modifier.size(18.dp))
                                }
                            }
                            Panel {
                                Text("Spotify  ·  "+when {
                                    !access->"Zugriff fehlt"
                                    !checking->"Aus"
                                    else->status
                                },style=MaterialTheme.typography.titleMedium)
                                if (!access) TextButton(onClick={dialog=1}) { Text("Zugriff einrichten") }
                                Toggle("Spotify-Status",if(live)c.sampling() else media,access && idle) {
                                    media=it
                                    if (!it) morph=false
                                }
                                Toggle("Spotify-Morph",if(live)c.morphing() else morph,idle && media && access) {morph=it}
                                Toggle("SystemUI-Island",if(live)c.systemBar() else bar,idle && media && access && morph) {bar=it}
                                if (if(live)c.systemBar() else bar) {
                                    Text("Benötigt zusätzlich System UI im Scope. Titel, Künstler und Cover werden an das SystemUI-Panel übertragen. Tippen erweitert die Island, langes Drücken öffnet Spotify. Nach links wischen für den nächsten Titel, nach rechts für den vorherigen.",style=MaterialTheme.typography.bodySmall)
                                }
                                Text("Beim Morph erhält der Launcher Status und kleines Cover. Ohne Morph läuft nur die Diagnose.",style=MaterialTheme.typography.bodySmall)
                            }
                            if (!live && !locked && linked) Row(verticalAlignment=Alignment.CenterVertically) {
                                Checkbox(safety,{safety=it},enabled=idle && c.connected())
                                Text(if (Protocol.reference()) "ADB-Rückweg und ausgewählten Scope geprüft" else "Experimenteller Modus · Rückweg und Scope geprüft",style=MaterialTheme.typography.bodyMedium)
                            }
                            if (locked) Button(onClick={details=true;tab=3}) { Text("Zur Fehlerdiagnose") }
                            Panel {
                                Toggle("Haptisches Feedback",config.get(21)==1f,true) {on ->
                                    update(Tune(config.copy().also {it[21]=if(on)1f else 0f}))
                                }
                                Text("Kurzer Impuls beim Öffnen und Schließen der Island.",color=mist,style=MaterialTheme.typography.bodySmall)
                            }
                        }
                        1,2 -> {
                            Text(if(active && c.morphing()) "Live · ab der nächsten Geste" else "Wird lokal für den nächsten Morph gespeichert",
                                style=MaterialTheme.typography.bodySmall)
                            if(tab==1) {
                                Column {
                                    val profiles=listOf("Smooth","Bouncy","Extra Bouncy","Liquid Jelly","Liquid Stream (Referenz)")
                                    for (row in listOf(listOf(4),listOf(3,0),listOf(1,2))) {
                                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                            row.forEach { i ->
                                                FilterChip(config.isProfile(i),{update(config.profile(i))},
                                                    label={Text(profiles[i])},modifier=Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Panel {
                                    Text("Oberfläche",style=MaterialTheme.typography.titleMedium)
                                    listOf("Pure AMOLED Liquid","Liquid Glass").forEachIndexed { index,name ->
                                        Row(Modifier.fillMaxWidth().clickable {
                                            update(Tune(config.copy().also { it[16]=index.toFloat() }))
                                        }.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                                            RadioButton(config.get(16)==index.toFloat(),null)
                                            Spacer(Modifier.width(10.dp))
                                            Text(name)
                                        }
                                    }
                                }
                            }
                            Panel {
                                val appearance=if(config.get(16)==1f) listOf(14,15) else listOf(15)
                                for(i in (if(tab==1) listOf(0,12,13,18,19,11,1,2,3,4) else appearance+listOf(20,7,5,6,8,9,10))) {
                                    val names=listOf("Tempo","Federsteifigkeit","Dämpfung","Überschwingen","Dehnung","Breite","Höhe","Y-Offset zur Kamera","Eckenradius","Cover-Akzent","Musikbalken","Wisch-Schwung-Einfluss","Liquid-Verformung","Strom-Länge / Tropfen-Sog","Glanzrand","Cover-Glow","Oberfläche","Strom","Einfließ-Nachschwingen","Expand-Bounciness","X-Offset zur Kamera")
                                    val v=config.get(i)
                                    val display=when(i) {
                                        1 -> v.roundToInt().toString()
                                        7,20 -> String.format(Locale.GERMAN,"%.2f dp",v)
                                        in 5..8 -> v.roundToInt().toString()+" dp"
                                        9 -> if(v<0) "Automatisch" else v.roundToInt().toString()+"°"
                                        11,12,13,14,15,18,19 -> (v*100).roundToInt().toString()+" %"
                                        10 -> if(v==0f) "Aus" else (v*100).roundToInt().toString()+" %"
                                        else -> String.format(Locale.GERMAN,"%.2f",v)+if(i==0)"×" else ""
                                    }
                                    Row { Text(names[i],Modifier.weight(1f)); Text(display,color=colors.primary,fontWeight=FontWeight.Bold) }
                                    Slider(value=v,onValueChange={ x ->
                                        val factor=if (i==7 || i==20) 4f else if (i==1 || i in 5..9) 1f else 100f
                                        val value=(x*factor).roundToInt()/factor
                                        update(Tune(config.copy().also {it[i]=value.coerceIn(Tune.MIN[i],Tune.MAX[i])}))
                                    },valueRange=Tune.MIN[i]..Tune.MAX[i])
                                    if(i==11) Text("0 % startet nur mit der Feder. Auch bei 100 % bleibt der Schwung ans Tempo gekoppelt.",style=MaterialTheme.typography.bodySmall)
                                    if(i==7) TextButton(onClick={update(Tune(config.copy().also {it[6]=36f; it[7]=-3f; it[20]=0f}))}) {
                                        Text("Kameraposition wiederherstellen")
                                    }
                                    if(i==9) TextButton(onClick={update(Tune(config.copy().also {it[9]=-1f}))}) {Text("Farbe aus Cover")}
                                }
                            }
                            if(tab==2) Text("Negative Werte verschieben die Island nach oben, positive nach unten. Der obere Rand bleibt mindestens 2 dp frei. Cover-Glow bei 0 % schaltet den farbigen Rand aus.",style=MaterialTheme.typography.bodySmall)
                        }
                        4 -> Plugins()
                        else -> {
                            Panel {
                                Text("NativeIsland  ·  0.9.0-beta",fontWeight=FontWeight.Bold)
                                Text("Für Pixel Launcher und kompatible Launcher3-Versionen. Einstellungen bleiben lokal.",color=mist)
                                Text("Erweitert",color=lilac)
                                OutlinedButton(onClick={dialog=3}) { Text("Regler zurücksetzen") }
                            }
                            Panel {
                                TextButton(onClick={details=!details},modifier=Modifier.fillMaxWidth()) {
                                    Text("Developer & Diagnostics",Modifier.weight(1f))
                                    Text(if(details)"−" else "+",fontSize=22.sp)
                                }
                                if(details) {
                                    Text(reason)
                                    Text(if (Protocol.reference()) "Referenzsystem · Pixel 7 Pro" else "Experimentelle Systemprüfung")
                                    Text("Protokoll V15 · "+android.os.Build.ID)
                                    Toggle("Zusätzlich in Logcat",if(live)c.mirroring() else mirror,idle) {mirror=it}
                                    if (locked) Button(enabled=c.connected(),onClick={dialog=2}) {Text("Fehlersperre zurücksetzen")}

                                    Text("Sitzungsprotokoll · "+c.hits+" Treffer",fontWeight=FontWeight.Bold)
                                    SelectionContainer {
                                        Text(remember(rev){c.history().ifEmpty{"Keine Einträge"}},fontFamily=FontFamily.Monospace,fontSize=12.sp,lineHeight=18.sp)
                                    }
                                    TextButton(enabled=!live,onClick={c.clearLog()}) {Text("Protokoll leeren")}
                                }
                            }
                        }
                    }
                }
            }
        }
        if(dialog!=0) AlertDialog(onDismissRequest={dialog=0},title={Text(listOf("","Spotify verbinden","Fehler geklärt?","Alle Regler zurücksetzen?")[dialog])},
            text={Text(when(dialog){
                1->"Android gewährt umfassenden Benachrichtigungszugriff. NativeIsland nutzt Mediensitzungen und optional aktivierte Benachrichtigungsereignisse. Öffentliche Nachrichtenvorschauen werden zeitweise in SystemUI angezeigt. Die Freigabe bleibt bis zum Widerruf bestehen."
                2->"Nur nach Klärung der Ursache. Der Master bleibt aus."
                else->"Bouncy mit 0,60× und die ursprüngliche Island-Form wiederherstellen."
            })},confirmButton={TextButton(onClick={
                when(dialog) {
                    1->runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    2->c.reset()
                    3->update(Tune.FRESH)
                }
                dialog=0
            }){Text(if(dialog==1)"Einstellungen" else "Zurücksetzen")}},
            dismissButton={TextButton(onClick={dialog=0}){Text("Abbrechen")}})
    }
    @Composable private fun Panel(content:@Composable ColumnScope.()->Unit) {
        Box(Modifier.fillMaxWidth().pane()) {
            Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp),content=content)
        }
    }
    @Composable private fun Toggle(title:String,value:Boolean,enabled:Boolean,on:(Boolean)->Unit) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(title,Modifier.weight(1f),fontWeight=FontWeight.Medium)
            Switch(value,onCheckedChange=on,enabled=enabled)
        }
    }
    @Composable private fun Plugins() {
        val prefs=remember { getSharedPreferences("plugins",0) }
        Text("Nur bei aktivem Master und SystemUI-Island. Alle Ereignisse sind einzeln zuschaltbar.")
        Plugin.values().forEach { kind ->
            var enabled by remember(kind) { mutableStateOf(kind.enabled(prefs)) }
            var value by remember(kind) { mutableIntStateOf(kind.option(prefs)) }
            fun save(n:Int) {
                value=n
                prefs.edit().putInt(kind.name+".value",n).apply()
            }
            Panel {
                Toggle(kind.label,enabled,true) {
                    enabled=it
                    prefs.edit().putBoolean(kind.name,it).apply()
                }
                val hint=when(kind) {
                    Plugin.SMART -> "Öffentliche Nachrichten mit verfügbaren Aktionen wie Antworten, Gelesen und Archivieren. Senden nur nach Bestätigung. Private Inhalte bleiben verborgen."
                    Plugin.LOCK -> "Nur anonymes Symbol bei aktiver Musik oder einem Ereignis. Keine Bedienung auf dem Sperrbildschirm."
                    Plugin.TORCH -> "Zum Schalten und Dimmen ist Kamerazugriff erforderlich. Helligkeit nur bei mehreren unterstützten Stufen. Die Kamera bleibt geschlossen."
                    Plugin.STACK -> "Tippe auf einen Kreis, um die zugehörige Karte direkt zu öffnen."
                    Plugin.DOWNLOAD -> "Verwendet Fortschrittsmeldungen. Auch Uploads und Installationen können diese Art von Meldung nutzen."
                    Plugin.AUDIO -> "Die Gerätebatterie ist optional. Sie erscheint bei einer passenden Android-Akkumeldung."
                    Plugin.RINGER -> "Für Wechsel in oder aus Stumm kann Android Zugriff auf „Nicht stören“ verlangen."
                    Plugin.CALL,Plugin.TIMER,Plugin.RECORD -> "Erkennung über laufende Benachrichtigungen. Bitte den Zugriff einschließlich laufender Meldungen erlauben."
                    else -> ""
                }
                if (hint.isNotEmpty()) Text(hint,style=MaterialTheme.typography.bodySmall)
                if (enabled) {
                    if (kind.max==1) Toggle(kind.setting,value==1,true){ save(if(it) 1 else 0) }
                    else {
                        Text(kind.setting+"  ·  "+value)
                        Slider(value=value.toFloat(),onValueChange={value=it.roundToInt()},
                            onValueChangeFinished={save(value)},valueRange=kind.min.toFloat()..kind.max.toFloat())
                    }
                    if(kind==Plugin.AUDIO && checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                        TextButton(onClick={eventPermission.launch(android.Manifest.permission.BLUETOOTH_CONNECT)}) { Text("Geräteakku erlauben") }
                    if(kind==Plugin.RINGER && !getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted)
                        TextButton(onClick={runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }}) { Text("Zugriff für Stumm prüfen") }
                    if(kind==Plugin.TORCH && value==1 && checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                        TextButton(onClick={eventPermission.launch(android.Manifest.permission.CAMERA)}) { Text("Kamerazugriff erlauben") }
                }
            }
        }
    }
    private val eventPermission=registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {
        val prefs=getSharedPreferences("plugins",0)
        prefs.edit().putBoolean("permission",!prefs.getBoolean("permission",false)).apply()
        revision++
    }
    @Composable private fun Preview(t:Tune) {
        val color=if(t.get(9)<0) MaterialTheme.colorScheme.primary else Color.hsv(t.get(9),.7f,1f)
        val shape=remember { LiquidShape() }
        val bounds=remember { android.graphics.RectF() }
        val paint=remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
        val progress=remember { Animatable(1f) }
        var play by remember { mutableIntStateOf(0) }
        var initial by remember { mutableStateOf(true) }
        LaunchedEffect(if(navigation.intValue==1)t else null,play) {
            if(initial) { initial=false; return@LaunchedEffect }
            progress.snapTo(0f)
            progress.animateTo(1f,tween((540/t.get(0)).roundToInt(),easing=androidx.compose.animation.core.LinearEasing))
        }
        val presets=listOf("Smooth","Bouncy","Extra Bouncy","Liquid Jelly","Liquid Stream")
        val profile=presets.indices.firstOrNull {t.isProfile(it)}?.let {presets[it]} ?: "Individuell"
        Box(Modifier.fillMaxWidth().clip(glass).border(1.dp,Color.White.copy(.16f),glass)
            .clickable(onClickLabel="Vorschau abspielen"){play++}) {
        Canvas(Modifier.matchParentSize()){landscape()}
        Canvas(Modifier.fillMaxWidth().height(196.dp).padding(horizontal=10.dp,vertical=18.dp)) {
            val canvas=drawContext.canvas.nativeCanvas
            val d=density
            val u=progress.value
            val wave=if(u<.45f || u>=1) 0f else Geometry.oscillation((u-.45f)*.54f/t.get(0),t)*t.get(3)*t.get(18)
            val top=max(2f,25f+t.get(7)-t.get(6)/2)*d
            val pulse=wave*t.get(12)
            val h=t.get(6)*d*(1-.152f*pulse)
            val half=t.get(5)*d*.5f*(1+.19f*pulse)
            val pull=max(0f,sin(min(1f,u/.45f)*PI.toFloat()))*min(28*d,(size.height-top-h)*.75f)*t.get(13)/1.5f
            val y=top+pull+(t.get(6)*d-h)/2
            val cx=center.x+t.get(20)*d
            bounds.set(cx-half,y,cx+half,y+h)
            if(t.get(17)==1f && pull>0f) {
                bounds.offset(0f,-pull)
                shape.stream(bounds,pull*3f,min(34*d,pull*1.6f),t.get(8)*d)
            } else shape.contour(bounds,t.get(8)*d,pull,wave*t.get(12),0f)
            shape.fill(canvas,1f)
            val save=canvas.save()
            canvas.clipPath(shape.path)
            paint.color=color.toArgb()
            val cy=bounds.centerY()
            canvas.drawCircle(bounds.left+18*d,cy,10*d,paint)
            paint.color=android.graphics.Color.BLACK
            canvas.drawCircle(bounds.left+18*d,cy,5*d,paint)
            paint.color=color.toArgb()
            canvas.drawCircle(bounds.left+18*d,cy,2*d,paint)
            for(i in 0..4) {
                val x=bounds.right-(13+4*i)*d
                val bar=(8-abs(2-i)*2)*d*t.get(10)
                canvas.drawRoundRect(x-d,cy-bar,x+d,cy+bar,d,d,paint)
            }
            shape.finish(canvas,bounds,t,d,color.toArgb(),1f,0f,wave*t.get(12))
            canvas.restoreToCount(save)
            paint.color=android.graphics.Color.BLACK
            canvas.drawCircle(center.x,25*d,6*d,paint)
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent,ink.copy(.88f))))
            .padding(18.dp,14.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Live-Vorschau",fontWeight=FontWeight.SemiBold,fontSize=18.sp)
                Text(profile+"  ·  "+if(t.get(16)==1f)"Liquid Glass" else "AMOLED",color=Color(0xffDAD8F4),fontSize=13.sp)
            }
            Box(Modifier.size(42.dp).background(Color.White.copy(.13f),glass).border(1.dp,Color.White.copy(.25f),glass),
                contentAlignment=Alignment.Center){Symbol(5,Color.White)}
        }
        }
    }
}
