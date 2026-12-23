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
    private var language by mutableStateOf("")
    private val english get() = language=="en"
    private val uiLocale get() = if(english) Locale.ENGLISH else Locale.GERMAN
    private lateinit var labels:android.content.Context
    private fun labelOf(id:Int):String { check(language.isNotEmpty()); return labels.getString(id) }
    private fun selectLanguage(tag:String) {
        require(tag=="de" || tag=="en")
        labels=createConfigurationContext(android.content.res.Configuration(resources.configuration).apply {
            setLocale(Locale.forLanguageTag(tag))
        })
        getSharedPreferences("interface",0).edit().putString("language",tag).apply()
        language=tag
    }
    @Composable private fun Languages() {
        Text("Deutsch / English",color=MaterialTheme.colorScheme.onSurface,style=MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            for ((code,title) in listOf("de" to "Deutsch","en" to "English")) {
                FilterChip(language==code,{if(language!=code) { selectLanguage(code); recreate() }},label={Text(title)},modifier=Modifier.weight(1f))
            }
        }
    }
    @Composable private fun Welcome() {
        Box(Modifier.fillMaxSize().background(ink).safeDrawingPadding().padding(20.dp),contentAlignment=Alignment.Center) {
            Panel {
                Symbol(0,mint)
                Text("NativeIsland",color=MaterialTheme.colorScheme.onSurface,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
                Text("Sprache wählen · Choose your language",color=mist)
                Languages()
            }
        }
    }
    private val ctl get() = application as Controller
    private val navigation=mutableIntStateOf(0)
    private var revision by mutableIntStateOf(0)
    private var access by mutableStateOf(false)
    private var foreground by mutableStateOf(false)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        getSharedPreferences("interface",0).getString("language",null)?.let {
            if(it=="de" || it=="en") selectLanguage(it)
        }
        enableEdgeToEdge(statusBarStyle=androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            val system=dynamicDarkColorScheme(this)
            MaterialTheme(colorScheme=glassTheme.copy(primary=androidx.compose.ui.graphics.lerp(lilac,system.primary,.22f))) { if(language.isEmpty()) Welcome() else Screen(revision,language) }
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
        var label by remember(enabled,language) { mutableStateOf(labelOf(R.string.ui_inactive)) }
        DisposableEffect(enabled,language) {
            val manager=getSystemService(MediaSessionManager::class.java)
            val accessName=ComponentName(this@Dashboard,PlaybackAccess::class.java)
            var player:MediaController?=null
            val callback=object:MediaController.Callback() {
                override fun onPlaybackStateChanged(state:PlaybackState?) {
                    label=when(state?.state) {
                        PlaybackState.STATE_PLAYING -> labelOf(R.string.ui_playing)
                        PlaybackState.STATE_PAUSED -> labelOf(R.string.ui_paused)
                        else -> labelOf(R.string.ui_inactive)
                    }
                }
                override fun onSessionDestroyed() { label=labelOf(R.string.ui_inactive) }
            }
            val listener=MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
                runCatching {
                    player?.unregisterCallback(callback)
                    player=sessions?.singleOrNull { it.packageName==MediaFeed.PKG }
                    player?.registerCallback(callback)
                    callback.onPlaybackStateChanged(player?.playbackState)
                }.onFailure { label=labelOf(R.string.ui_unknown) }
            }
            if(enabled) runCatching {
                manager.addOnActiveSessionsChangedListener(listener,accessName)
                listener.onActiveSessionsChanged(manager.getActiveSessions(accessName))
            }.onFailure {label=labelOf(R.string.ui_check_access)}
            onDispose {
                if(enabled) {
                    runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
                    runCatching { player?.unregisterCallback(callback) }
                }
            }
        }
        return label
    }

    @Composable private fun Screen(rev:Int,localeTag:String) {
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
            locked -> labelOf(R.string.ui_safety_lock)
            noReply -> labelOf(R.string.ui_no_response)
            unsupported -> labelOf(R.string.ui_unsupported)
            active && c.systemBar() && !c.barConnected() -> labelOf(R.string.ui_connecting_island)
            active -> labelOf(R.string.ui_active)
            probing || live -> labelOf(R.string.ui_connecting)
            linked && safety -> labelOf(R.string.ui_ready)
            linked -> labelOf(R.string.ui_connected)
            else -> labelOf(R.string.ui_setup_required)
        }
        Scaffold(topBar={
            Master(english,live,idle && linked && safety,label) {
                if(it) c.start(media && access,mirror,morph && access,bar) else c.stop()
            }
        },bottomBar={Dock(tab,english){tab=it}}) { inset ->
            key(tab) {
                Column(Modifier.fillMaxSize().padding(inset).verticalScroll(rememberScrollState()).padding(16.dp,6.dp,16.dp,24.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    if(tab in 0..2) Preview(config)
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        Symbol(if(tab==0)7 else tab,lilac)
                        Text(listOf(labelOf(R.string.ui_quick_setup),labelOf(R.string.ui_animations),labelOf(R.string.ui_design_position),labelOf(R.string.ui_about_nativeisland),labelOf(R.string.ui_live_events_modules))[tab],
                            fontSize=22.sp,letterSpacing=(-.5).sp,fontWeight=FontWeight.SemiBold)
                    }
                    when(tab) {
                        0 -> {
                            Panel {
                                Text(when {
                                    unsupported -> labelOf(R.string.ui_unsupported_launcher)
                                    locked -> labelOf(R.string.ui_island_paused)
                                    active -> labelOf(R.string.ui_connection_active)
                                    linked -> labelOf(R.string.ui_launcher_connected)
                                    else -> labelOf(R.string.ui_connect_launcher)
                                },style=MaterialTheme.typography.titleMedium)
                                Text(when {
                                    unsupported -> labelOf(R.string.ui_choose_a_supported_system_launcher_as_yo)
                                    noReply -> labelOf(R.string.ui_check_your_home_app_in_lsposed_restart_y)
                                    locked -> labelOf(R.string.ui_check_the_recovery_steps_and_details_und)
                                    live -> labelOf(R.string.ui_switch_off_the_island_to_change_your_set)
                                    linked -> labelOf(R.string.ui_choose_features_below_and_confirm_your_r)
                                    else -> labelOf(R.string.ui_select_your_launcher_in_lsposed_and_add)
                                },color=mist,style=MaterialTheme.typography.bodyMedium)
                                if (!live && !unsupported) Button(onClick={c.probe()},enabled=(idle || locked) && !probing) {
                                    Text(if(probing) labelOf(R.string.ui_checking) else labelOf(R.string.ui_check_connection))
                                    Spacer(Modifier.width(10.dp));Symbol(6,ink,Modifier.size(18.dp))
                                }
                            }
                            Panel {
                                Text("Spotify  ·  "+when {
                                    !access->labelOf(R.string.ui_access_required)
                                    !checking->labelOf(R.string.ui_off)
                                    else->status
                                },style=MaterialTheme.typography.titleMedium)
                                if (!access) TextButton(onClick={dialog=1}) { Text(labelOf(R.string.ui_set_up_access)) }
                                Toggle(labelOf(R.string.ui_spotify_status),if(live)c.sampling() else media,access && idle) {
                                    media=it
                                    if (!it) morph=false
                                }
                                Toggle(labelOf(R.string.ui_spotify_morph),if(live)c.morphing() else morph,idle && media && access) {morph=it}
                                Toggle(labelOf(R.string.ui_system_ui_island),if(live)c.systemBar() else bar,idle && media && access && morph) {bar=it}
                                if (if(live)c.systemBar() else bar) {
                                    Text(labelOf(R.string.ui_include_system_ui_in_the_scope_it_receiv),style=MaterialTheme.typography.bodySmall)
                                }
                                Text(labelOf(R.string.ui_the_launcher_receives_playback_status_an),style=MaterialTheme.typography.bodySmall)
                            }
                            if (!live && !locked && linked) Row(verticalAlignment=Alignment.CenterVertically) {
                                Checkbox(safety,{safety=it},enabled=idle && c.connected())
                                Text(if (Protocol.reference()) labelOf(R.string.ui_i_checked_adb_recovery_and_the_selected) else labelOf(R.string.ui_experimental_mode_recovery_and_scope_che),style=MaterialTheme.typography.bodyMedium)
                            }
                            if (locked) Button(onClick={details=true;tab=3}) { Text(labelOf(R.string.ui_open_diagnostics)) }
                            Panel {
                                Toggle(labelOf(R.string.ui_haptic_feedback),config.get(21)==1f,true) {on ->
                                    update(Tune(config.copy().also {it[21]=if(on)1f else 0f}))
                                }
                                Text(labelOf(R.string.ui_a_short_pulse_when_you_open_or_close_the),color=mist,style=MaterialTheme.typography.bodySmall)
                            }
                        }
                        1,2 -> {
                            Text(if(active && c.morphing()) labelOf(R.string.ui_live_from_the_next_gesture) else labelOf(R.string.ui_saved_locally_for_the_next_morph),
                                style=MaterialTheme.typography.bodySmall)
                            if(tab==1) {
                                Column {
                                    val profiles=listOf("Smooth","Bouncy","Extra Bouncy","Liquid Jelly",labelOf(R.string.ui_liquid_stream_reference))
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
                                    Text(labelOf(R.string.ui_surface),style=MaterialTheme.typography.titleMedium)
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
                                    val names=listOf(labelOf(R.string.ui_speed),labelOf(R.string.ui_spring_stiffness),labelOf(R.string.ui_damping),labelOf(R.string.ui_overshoot),labelOf(R.string.ui_stretch),labelOf(R.string.ui_width),labelOf(R.string.ui_height),labelOf(R.string.ui_camera_y_offset),labelOf(R.string.ui_corner_radius),labelOf(R.string.ui_cover_accent),labelOf(R.string.ui_music_bars),labelOf(R.string.ui_gesture_velocity_influence),labelOf(R.string.ui_liquid_deformation),labelOf(R.string.ui_stream_length_pull),labelOf(R.string.ui_rim_light),labelOf(R.string.ui_cover_glow),labelOf(R.string.ui_surface),labelOf(R.string.ui_stream),labelOf(R.string.ui_landing_bounce),labelOf(R.string.ui_expansion_bounce),labelOf(R.string.ui_camera_x_offset))
                                    val v=config.get(i)
                                    val display=when(i) {
                                        1 -> v.roundToInt().toString()
                                        7,20 -> String.format(uiLocale,"%.2f dp",v)
                                        in 5..8 -> v.roundToInt().toString()+" dp"
                                        9 -> if(v<0) labelOf(R.string.ui_automatic) else v.roundToInt().toString()+"°"
                                        11,12,13,14,15,18,19 -> (v*100).roundToInt().toString()+" %"
                                        10 -> if(v==0f) labelOf(R.string.ui_off) else (v*100).roundToInt().toString()+" %"
                                        else -> String.format(uiLocale,"%.2f",v)+if(i==0)"×" else ""
                                    }
                                    Row { Text(names[i],Modifier.weight(1f)); Text(display,color=colors.primary,fontWeight=FontWeight.Bold) }
                                    Slider(value=v,onValueChange={ x ->
                                        val factor=if (i==7 || i==20) 4f else if (i==1 || i in 5..9) 1f else 100f
                                        val value=(x*factor).roundToInt()/factor
                                        update(Tune(config.copy().also {it[i]=value.coerceIn(Tune.MIN[i],Tune.MAX[i])}))
                                    },valueRange=Tune.MIN[i]..Tune.MAX[i])
                                    if(i==11) Text(labelOf(R.string.ui_at_0_only_the_spring_starts_the_motion_e),style=MaterialTheme.typography.bodySmall)
                                    if(i==7) TextButton(onClick={update(Tune(config.copy().also {it[6]=36f; it[7]=-3f; it[20]=0f}))}) {
                                        Text(labelOf(R.string.ui_restore_camera_position))
                                    }
                                    if(i==9) TextButton(onClick={update(Tune(config.copy().also {it[9]=-1f}))}) {Text(labelOf(R.string.ui_use_cover_color))}
                                }
                            }
                            if(tab==2) Text(labelOf(R.string.ui_negative_y_moves_up_and_positive_y_moves),style=MaterialTheme.typography.bodySmall)
                        }
                        4 -> Plugins()
                        else -> {
                            Panel {
                                Languages()
                                Text("NativeIsland  ·  0.9.1-beta",fontWeight=FontWeight.Bold)
                                Text(labelOf(R.string.ui_for_pixel_launcher_and_compatible_launch),color=mist)
                                Text(labelOf(R.string.ui_advanced),color=lilac)
                                OutlinedButton(onClick={dialog=3}) { Text(labelOf(R.string.ui_reset_controls)) }
                            }
                            Panel {
                                TextButton(onClick={details=!details},modifier=Modifier.fillMaxWidth()) {
                                    Text("Developer & Diagnostics",Modifier.weight(1f))
                                    Text(if(details)"−" else "+",fontSize=22.sp)
                                }
                                if(details) {
                                    Text(reason)
                                    Text(if (Protocol.reference()) labelOf(R.string.ui_reference_device_pixel_7_pro) else labelOf(R.string.ui_experimental_system_check))
                                    Text(labelOf(R.string.ui_protocol_v15)+android.os.Build.ID)
                                    Toggle(labelOf(R.string.ui_mirror_to_logcat),if(live)c.mirroring() else mirror,idle) {mirror=it}
                                    if (locked) Button(enabled=c.connected(),onClick={dialog=2}) {Text(labelOf(R.string.ui_reset_safety_lock))}

                                    Text(labelOf(R.string.ui_session_log)+c.hits+labelOf(R.string.ui_hits),fontWeight=FontWeight.Bold)
                                    SelectionContainer {
                                        Text(remember(rev,localeTag){c.history().ifEmpty{labelOf(R.string.ui_no_entries)}},fontFamily=FontFamily.Monospace,fontSize=12.sp,lineHeight=18.sp)
                                    }
                                    TextButton(enabled=!live,onClick={c.clearLog()}) {Text(labelOf(R.string.ui_clear_log))}
                                }
                            }
                        }
                    }
                }
            }
        }
        if(dialog!=0) AlertDialog(onDismissRequest={dialog=0},title={Text(listOf("",labelOf(R.string.ui_connect_spotify),labelOf(R.string.ui_issue_resolved),labelOf(R.string.ui_reset_all_controls))[dialog])},
            text={Text(when(dialog){
                1->labelOf(R.string.ui_android_grants_broad_notification_access)
                2->labelOf(R.string.ui_only_proceed_after_resolving_the_issue_t)
                else->labelOf(R.string.ui_restore_bouncy_at_0_60_and_the_original)
            })},confirmButton={TextButton(onClick={
                when(dialog) {
                    1->runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    2->c.reset()
                    3->update(Tune.FRESH)
                }
                dialog=0
            }){Text(if(dialog==1)labelOf(R.string.ui_settings) else labelOf(R.string.ui_reset))}},
            dismissButton={TextButton(onClick={dialog=0}){Text(labelOf(R.string.ui_cancel))}})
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
    private fun pluginLabel(kind:Plugin)=labelOf(when(kind) {
        Plugin.CALL -> R.string.call_label
        Plugin.LOW -> R.string.low_label
        Plugin.CHARGE -> R.string.charge_label
        Plugin.AUDIO -> R.string.audio_label
        Plugin.RINGER -> R.string.ringer_label
        Plugin.SMART -> R.string.smart_label
        Plugin.TORCH -> R.string.torch_label
        Plugin.TIMER -> R.string.timer_label
        Plugin.RECORD -> R.string.record_label
        Plugin.DOWNLOAD -> R.string.download_label
        Plugin.STACK -> R.string.stack_label
        Plugin.ALARM -> R.string.alarm_label
        Plugin.LOCK -> R.string.lock_label
    })
    private fun pluginSetting(kind:Plugin)=labelOf(when(kind) {
        Plugin.CALL -> R.string.call_setting
        Plugin.LOW -> R.string.low_setting
        Plugin.CHARGE -> R.string.charge_setting
        Plugin.AUDIO -> R.string.audio_setting
        Plugin.RINGER -> R.string.ringer_setting
        Plugin.SMART -> R.string.smart_setting
        Plugin.TORCH -> R.string.torch_setting
        Plugin.TIMER -> R.string.timer_setting
        Plugin.RECORD -> R.string.record_setting
        Plugin.DOWNLOAD -> R.string.download_setting
        Plugin.STACK -> R.string.stack_setting
        Plugin.ALARM -> R.string.alarm_setting
        Plugin.LOCK -> R.string.lock_setting
    })
    @Composable private fun Plugins() {
        val prefs=remember { getSharedPreferences("plugins",0) }
        Text(labelOf(R.string.ui_requires_the_master_switch_and_system_ui))
        Plugin.values().forEach { kind ->
            var enabled by remember(kind) { mutableStateOf(kind.enabled(prefs)) }
            var value by remember(kind) { mutableIntStateOf(kind.option(prefs)) }
            fun save(n:Int) {
                value=n
                prefs.edit().putInt(kind.name+".value",n).apply()
            }
            Panel {
                Toggle(pluginLabel(kind),enabled,true) {
                    enabled=it
                    prefs.edit().putBoolean(kind.name,it).apply()
                }
                val hint=when(kind) {
                    Plugin.SMART -> labelOf(R.string.ui_public_messages_with_actions_such_as_rep)
                    Plugin.LOCK -> labelOf(R.string.ui_only_an_anonymous_icon_during_playback_o)
                    Plugin.TORCH -> labelOf(R.string.ui_camera_access_is_required_for_switching)
                    Plugin.STACK -> labelOf(R.string.ui_tap_a_circle_to_open_its_card)
                    Plugin.DOWNLOAD -> labelOf(R.string.ui_uses_progress_notifications_uploads_and)
                    Plugin.AUDIO -> labelOf(R.string.ui_device_battery_appears_if_android_suppli)
                    Plugin.RINGER -> labelOf(R.string.ui_android_may_require_do_not_disturb_acces)
                    Plugin.CALL,Plugin.TIMER,Plugin.RECORD -> labelOf(R.string.ui_detected_from_ongoing_notifications_allo)
                    else -> ""
                }
                if (hint.isNotEmpty()) Text(hint,style=MaterialTheme.typography.bodySmall)
                if (enabled) {
                    if (kind.max==1) Toggle(pluginSetting(kind),value==1,true){ save(if(it) 1 else 0) }
                    else {
                        Text(pluginSetting(kind)+"  ·  "+value)
                        Slider(value=value.toFloat(),onValueChange={value=it.roundToInt()},
                            onValueChangeFinished={save(value)},valueRange=kind.min.toFloat()..kind.max.toFloat())
                    }
                    if(kind==Plugin.AUDIO && checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                        TextButton(onClick={eventPermission.launch(android.Manifest.permission.BLUETOOTH_CONNECT)}) { Text(labelOf(R.string.ui_allow_device_battery_access)) }
                    if(kind==Plugin.RINGER && !getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted)
                        TextButton(onClick={runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }}) { Text(labelOf(R.string.ui_check_silent_mode_access)) }
                    if(kind==Plugin.TORCH && value==1 && checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                        TextButton(onClick={eventPermission.launch(android.Manifest.permission.CAMERA)}) { Text(labelOf(R.string.ui_allow_camera_access)) }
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
        val profile=presets.indices.firstOrNull {t.isProfile(it)}?.let {presets[it]} ?: labelOf(R.string.ui_custom)
        Box(Modifier.fillMaxWidth().clip(glass).border(1.dp,Color.White.copy(.16f),glass)
            .clickable(onClickLabel=labelOf(R.string.ui_play_preview)){play++}) {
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
                Text(labelOf(R.string.ui_live_preview),fontWeight=FontWeight.SemiBold,fontSize=18.sp)
                Text(profile+"  ·  "+if(t.get(16)==1f)"Liquid Glass" else "AMOLED",color=Color(0xffDAD8F4),fontSize=13.sp)
            }
            Box(Modifier.size(42.dp).background(Color.White.copy(.13f),glass).border(1.dp,Color.White.copy(.25f),glass),
                contentAlignment=Alignment.Center){Symbol(5,Color.White)}
        }
        }
    }
}
