package de.nativeisland.diag;

import android.app.*;
import android.content.*;
import android.hardware.camera2.*;
import android.media.*;
import android.os.*;
import android.service.notification.StatusBarNotification;
import java.util.*;
import java.util.function.Consumer;
import static de.nativeisland.diag.Plugin.*;

/** Session-local sources. Only primitives and bounded strings leave the app. */
final class EventHub {
    interface Source { void start(); void stop(); }
    private final Context app;
    private final SharedPreferences prefs;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Consumer<Bundle> sink;
    private final LinkedHashMap<String,Item> active=new LinkedHashMap<>();
    private String selected;
    private static String id(Item i) { return i.type.name()+"/"+i.key; }
    private final List<Source> sources=new ArrayList<>();
    private boolean closed,connected;
    private int serial;
    private Item shown;
    private record Item(Plugin type,String label,long time,String key,String title,CardData card) {}
    private String[] stackKeys={};
    private int identity;
    private long observed;
    private boolean openSelection;
    private final Runnable expire=this::expire;
    private final Map<String,Long> deadlines=new HashMap<>();
    private final SharedPreferences.OnSharedPreferenceChangeListener changed=(p,k)->restart();
    EventHub(Context c,Consumer<Bundle> output) {
        app=c; sink=output;
        prefs=app.getSharedPreferences("plugins",0);
        prefs.registerOnSharedPreferenceChangeListener(changed);
        restart();
    }
    private void restart() {
        if (closed) return;
        stopSources();
        sources.add(new Device());
        if (AUDIO.enabled(prefs)) sources.add(new Headsets());
        if (TORCH.enabled(prefs)) sources.add(new Light());
        if (TIMER.enabled(prefs)||RECORD.enabled(prefs)||CALL.enabled(prefs)||SMART.enabled(prefs)||DOWNLOAD.enabled(prefs))
            sources.add(new Notices());
        connected=true;
        publish();
        for (Source source:sources) try { source.start(); } catch (Exception ignored) {}
    }
    private void stopSources() {
        connected=false;
        for (Source source:sources) try { source.stop(); } catch(Exception ignored) {}
        sources.clear(); active.clear(); deadlines.clear(); shown=null; selected=null;
        main.removeCallbacksAndMessages(null);
    }
    void close() {
        closed=true; prefs.unregisterOnSharedPreferenceChangeListener(changed); stopSources();
    }
    private void put(Plugin kind,String label,long time,String key,int seconds) {
        put(new Item(kind,label,time,key,"",new CardData(kind.label,"")),seconds);
    }
    private void put(Item item,int seconds) {
        if (!connected || !item.type.enabled(prefs)) return;
        String key=id(item);
        Item previous=active.get(key);
        if (previous!=null && item.equals(previous) && seconds==0) return;
        if (previous==null && item.type==CALL) selected=null;
        if (previous==null && active.size()>=32) {
            Item least=ordered().get(active.size()-1);
            if (least.type.ordinal()<item.type.ordinal()) return;
            deadlines.remove(id(least)); active.remove(id(least));
        }
        active.put(key,item);
        if (seconds>0) deadlines.merge(key,SystemClock.uptimeMillis()+seconds*1000L,Math::max);
        else deadlines.remove(key);
        expire();
    }
    private void clear(Plugin kind) {
        if (active.values().removeIf(i->i.type==kind)) {
            deadlines.keySet().retainAll(active.keySet()); publish();
        }
    }
    private List<Item> ordered() {
        ArrayList<Item> order=new ArrayList<>(active.values());
        Collections.reverse(order);
        order.sort(Comparator.comparingInt(i->i.type.ordinal()));
        return order;
    }
    void cycle(int token) {
        if (closed || token!=serial || shown==null || !STACK.enabled(prefs) ||
                app.getSystemService(KeyguardManager.class).isDeviceLocked()) return;
        List<Item> order=ordered();
        if (order.size()<2) return;
        selected=id(order.get((order.indexOf(shown)+1)%order.size()));
        publish();
    }
    private void expire() {
        main.removeCallbacks(expire);
        long now=SystemClock.uptimeMillis();
        deadlines.entrySet().removeIf(e->{
            if (e.getValue()>now) return false;
            active.remove(e.getKey()); return true;
        });
        if (!deadlines.isEmpty()) main.postAtTime(expire,Collections.min(deadlines.values()));
        publish();
    }
    private void publish() {
        if (!connected) return;
        List<Item> order=ordered();
        if (!active.containsKey(selected)) selected=null;
        Item latest=selected!=null?active.get(selected):order.isEmpty()?null:order.get(0);
        boolean same=latest!=null && latest==shown;
        if (latest==null || shown==null || !id(latest).equals(id(shown))) {
            identity++;
            observed=System.currentTimeMillis();
        }
        shown=latest;
        Bundle b=new Bundle();
        b.putInt("identity",identity);
        b.putLong("observed",observed);
        b.putBoolean("open",openSelection); openSelection=false;
        String[] before=stackKeys;
        stackKeys=new String[0];
        if (shown!=null && STACK.enabled(prefs) && order.size()>1) {
            String[] stack=new String[Math.min(STACK.option(prefs),order.size()-1)];
            int at=order.indexOf(shown);
            stackKeys=new String[stack.length];
            for (int i=0;i<stack.length;i++) {
                Item other=order.get((at+i+1)%order.size());
                stack[i]=other.type.name();
                stackKeys[i]=id(other);
            }
            b.putStringArray("stack",stack);
            b.putInt("count",order.size());
        }
        b.putInt("token",same && Arrays.equals(before,stackKeys)?serial:++serial);
        b.putInt("lock",LOCK.enabled(prefs)?LOCK.option(prefs):0);
        if (shown!=null) {
            b.putString("type",shown.type.name());
            b.putString("label",shown.label); b.putString("title",shown.title);
            shown.card.write(b);
            b.putLong("time",shown.time);
            b.putBoolean("seconds",shown.type!=TIMER || TIMER.option(prefs)==1);
        }
        sink.accept(b);
    }
    private boolean valid(int token) {
        KeyguardManager km=app.getSystemService(KeyguardManager.class);
        return !closed && connected && token==serial && shown!=null && shown.type.enabled(prefs)
                && !km.isDeviceLocked() && !km.isKeyguardLocked();
    }
    void action(int token,boolean execute) {
        if (!valid(token) || execute) return;
        String key=id(shown);
        active.remove(key); deadlines.remove(key); publish();
    }
    void card(int token,int index,int value,String text) {
        if (!valid(token)) return;
        if (index==Protocol.SELECT) {
            if (value<0 || value>=stackKeys.length || !STACK.enabled(prefs)) return;
            selected=stackKeys[value];
            openSelection=true; publish(); return;
        }
        String key=id(shown);
        if (index==Protocol.KEEP) {
            if (deadlines.containsKey(key)) {
                deadlines.put(key,Math.max(deadlines.get(key),SystemClock.uptimeMillis()+Math.min(60000,Math.max(9000,value))));
                main.removeCallbacks(expire);
                main.postAtTime(expire,Collections.min(deadlines.values()));
            }
            return;
        }
        try {
            if (!shown.card.run(index,value,text)) return;
            if (shown!=null && token==serial && shown.type==SMART) action(token,false);
        } catch(Exception denied) {
            if (shown!=null && token==serial) {
                shown.card.data.putString("hint","Aktion nicht verfügbar · Zugriff prüfen");
                publish();
            }
        }
    }
    static CardData batteryCard(Intent i,int percent,int power,long remain) {
        long ua=Math.max(0,i.getIntExtra("max_charging_current",0));
        long uv=Math.max(0,i.getIntExtra("max_charging_voltage",0));
        boolean fast=ua>0 && uv>0 && ua*uv>=15000000000000L;
        int status=i.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
        String mode=power==0?"Akkustand":status==BatteryManager.BATTERY_STATUS_FULL?"Voll geladen":
            status==BatteryManager.BATTERY_STATUS_NOT_CHARGING?"Laden pausiert":
            power==BatteryManager.BATTERY_PLUGGED_WIRELESS?"Kabellos":fast?"Schnellladen":"Laden";
        String eta=power==0?"Niedriger Akkustand":percent>=100?"Vollständig geladen":
            remain>0?"Noch ca. "+((remain+59999)/60000)+" Minuten":"Restzeit nicht verfügbar";
        CardData d=new CardData(mode,eta);
        d.data.putInt("percent",percent);
        return d;
    }
    private void ring(int mode) {
        CardData d=new CardData("Klingelmodus","Ton für eingehende Anrufe");
        d.data.putInt("chosen",2-mode);
        AudioManager audio=app.getSystemService(AudioManager.class);
        for (int i=0;i<3;i++) {
            int target=2-i;
            d.add(new String[]{"Laut","Vibration","Stumm"}[i],ignored->{
                audio.setRingerMode(target);
                if (audio.getRingerMode()!=target) throw new SecurityException();
            });
        }
        put(new Item(RINGER,mode==0?"Stumm":mode==1?"Vibration":"Laut",0,"","",d),RINGER.option(prefs));
    }
    private final class Device extends BroadcastReceiver implements Source {
        private int plugged=-1,mode=-1;
        private boolean warned;
        private final Runnable next=this::alarm;
        public void start() {
            IntentFilter f=new IntentFilter();
            if (CHARGE.enabled(prefs)||LOW.enabled(prefs)) f.addAction(Intent.ACTION_BATTERY_CHANGED);
            if (RINGER.enabled(prefs)) {
                mode=app.getSystemService(AudioManager.class).getRingerMode();
                f.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
            }
            if (SMART.enabled(prefs)) f.addAction(Intent.ACTION_SCREEN_OFF);
            if (ALARM.enabled(prefs)) {
                f.addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED);
                f.addAction(Intent.ACTION_TIME_CHANGED);
            }
            if (f.countActions()>0) app.registerReceiver(this,f,Context.RECEIVER_NOT_EXPORTED);
            alarm();
        }
        public void stop() { app.unregisterReceiver(this); }
        private void alarm() {
            if (!sources.contains(this) || !ALARM.enabled(prefs)) return;
            main.removeCallbacks(next);
            clear(ALARM);
            AlarmManager.AlarmClockInfo clock=app.getSystemService(AlarmManager.class).getNextAlarmClock();
            if (clock==null) return;
            long time=clock.getTriggerTime(),left=time-System.currentTimeMillis();
            if (left<=0) return;
            long early=left-ALARM.option(prefs)*60000L;
            if (early<=0) {
                CardData d=new CardData("Wecker","Nächster Weckruf");
                d.data.putBoolean("nextAlarm",clock.getShowIntent()!=null);
                d.data.putLong("duration",ALARM.option(prefs)*60000L);
                put(new Item(ALARM,"Wecker",time,"","",d),0);
            }
            main.postDelayed(next,early>0?early:left+100);
        }
        public void onReceive(Context c,Intent i) {
            if (!sources.contains(this)) return;
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) { clear(SMART); return; }
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) {
                int power=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0);
                int percent=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)*100/Math.max(1,i.getIntExtra(BatteryManager.EXTRA_SCALE,100));
                if (percent<0 || percent>100) return;
                if (power!=0 && (plugged==0 || active.containsKey("CHARGE/")) && CHARGE.enabled(prefs)) {
                    long remaining=-1;
                    try { remaining=c.getSystemService(BatteryManager.class).computeChargeTimeRemaining(); }
                    catch(RuntimeException ignored) {}
                    Long end=deadlines.get("CHARGE/");
                    put(new Item(CHARGE,"⚡ "+percent+" %",0,"","",batteryCard(i,percent,power,remaining)),
                        end==null?CHARGE.option(prefs):1);
                    if (end!=null) deadlines.put("CHARGE/",end);
                }
                if (power==0) clear(CHARGE);
                boolean low=power==0 && percent<=LOW.option(prefs);
                if (low && !warned) put(new Item(LOW,"Akku "+percent+" %",0,"","",batteryCard(i,percent,0,-1)),8);
                if (!low) clear(LOW);
                warned=low; plugged=power;
            } else if (AudioManager.RINGER_MODE_CHANGED_ACTION.equals(i.getAction())) {
                int current=c.getSystemService(AudioManager.class).getRingerMode();
                if (current!=mode && mode!=-1) ring(current);
                mode=current;
            } else alarm();
        }
    }
    private final class Headsets extends AudioDeviceCallback implements Source {
        private final AudioManager audio=app.getSystemService(AudioManager.class);
        private final Map<Integer,AudioDeviceInfo> devices=new LinkedHashMap<>();
        private final Map<String,Integer> levels=new HashMap<>();
        private static final String BATTERY="android.bluetooth.device.action.BATTERY_LEVEL_CHANGED";
        private boolean registered;
        private final BroadcastReceiver receiver=new BroadcastReceiver() {
            @Override public void onReceive(Context c,Intent intent) {
                if (!sources.contains(Headsets.this) || !BATTERY.equals(intent.getAction())) return;
                android.bluetooth.BluetoothDevice device=intent.getParcelableExtra(
                    android.bluetooth.BluetoothDevice.EXTRA_DEVICE,android.bluetooth.BluetoothDevice.class);
                int percent=intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL",-1);
                if (device==null || percent<0 || percent>100) return;
                for (AudioDeviceInfo d:devices.values()) if (device.getAddress().equalsIgnoreCase(d.getAddress())) {
                    levels.put(d.getAddress(),percent);
                    if (active.containsKey("AUDIO/")) show(d);
                    return;
                }
            }
        };
        public void start() {
            for (AudioDeviceInfo d:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) if (bt(d)) devices.put(d.getId(),d);
            audio.registerAudioDeviceCallback(this,main);
            if (app.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)==android.content.pm.PackageManager.PERMISSION_GRANTED) {
                app.registerReceiver(receiver,new IntentFilter(BATTERY),"android.permission.BLUETOOTH_PRIVILEGED",
                        main,Context.RECEIVER_EXPORTED);
                registered=true;
            }
        }
        public void stop() {
            audio.unregisterAudioDeviceCallback(this);
            if (registered) app.unregisterReceiver(receiver);
        }
        private boolean bt(AudioDeviceInfo d) {
            return d.isSink() && switch(d.getType()) {
                case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                     AudioDeviceInfo.TYPE_BLE_HEADSET,AudioDeviceInfo.TYPE_BLE_SPEAKER -> true;
                default -> false;
            };
        }
        private void show(AudioDeviceInfo d) {
            String name=clean(d.getProductName());
            CardData data=new CardData(name.isBlank()?"Bluetooth-Audio":name,"Verbunden");
            data.data.putInt("percent",levels.getOrDefault(d.getAddress(),-1));
            put(new Item(AUDIO,"BT verbunden",0,"","",data),AUDIO.option(prefs));
        }
        public void onAudioDevicesAdded(AudioDeviceInfo[] list) {
            if (!sources.contains(this)) return;
            for(AudioDeviceInfo d:list) if (bt(d) && devices.put(d.getId(),d)==null) show(d);
        }
        public void onAudioDevicesRemoved(AudioDeviceInfo[] list) {
            if (!sources.contains(this)) return;
            for(AudioDeviceInfo d:list) if (devices.remove(d.getId())!=null) {
                if (devices.isEmpty()) put(new Item(AUDIO,"BT getrennt",0,"","",
                    new CardData(clean(d.getProductName()),"Getrennt")),AUDIO.option(prefs));
                else show(devices.values().iterator().next());
            }
        }
    }
    private final class Light extends CameraManager.TorchCallback implements Source {
        final CameraManager cameras=app.getSystemService(CameraManager.class);
        String activeId;
        public void start() { cameras.registerTorchCallback(this,main); }
        public void stop() { cameras.unregisterTorchCallback(this); }
        public void onTorchModeUnavailable(String id) {
            if (sources.contains(this) && id.equals(activeId)) { activeId=null; clear(TORCH); }
        }
        public void onTorchStrengthLevelChanged(String id,int level) {
            if (sources.contains(this) && id.equals(activeId)) show(id,true,level);
        }
        public void onTorchModeChanged(String id,boolean on) {
            if (!sources.contains(this)) return;
            if (on) {
                activeId=id;
                int level=1;
                try { level=cameras.getTorchStrengthLevel(id); } catch(Exception ignored) {}
                show(id,true,level);
            } else if (id.equals(activeId)) {
                activeId=null;
                show(id,false,1);
            }
        }
        private void show(String id,boolean on,int level) {
            boolean allowed=TORCH.option(prefs)==1 &&
                app.checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED;
            CardData data=new CardData("Taschenlampe",on?"Eingeschaltet":"Ausgeschaltet");
            data.data.putBoolean("on",on);
            if (allowed) {
                data.add(on?"Ausschalten":"Einschalten",ignored->cameras.setTorchMode(id,!on));
                try {
                    Integer max=cameras.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                    if (max!=null && max>1 && on) {
                        data.data.putInt("max",max); data.data.putInt("level",level);
                        data.brightness=v->cameras.turnOnTorchWithStrengthLevel(id,v);
                    }
                } catch(Exception ignored) {}
            } else data.data.putString("hint","Steuerung unter Events freigeben");
            put(new Item(TORCH,on?"Licht an":"Licht aus",0,"","",data),on?0:6);
        }
    }
    static Plugin classify(String pkg,Notification n) {
        if (Protocol.BAR.equals(pkg) && "screen_record".equals(n.getChannelId()) && (n.flags&Notification.FLAG_ONGOING_EVENT)!=0) return RECORD;
        if (Notification.CATEGORY_CALL.equals(n.category)) return CALL;
        if (Notification.CATEGORY_ALARM.equals(n.category) ||
            n.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)) return TIMER;
        int total=n.extras.getInt(Notification.EXTRA_PROGRESS_MAX);
        boolean indefinite=n.extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE);
        if ((Notification.CATEGORY_PROGRESS.equals(n.category) || (n.flags&Notification.FLAG_ONGOING_EVENT)!=0)
            && (indefinite || (total>0 && n.extras.getInt(Notification.EXTRA_PROGRESS)<total))) return DOWNLOAD;
        if ((n.flags&(Notification.FLAG_ONGOING_EVENT|Notification.FLAG_GROUP_SUMMARY|Notification.FLAG_FOREGROUND_SERVICE))==0 &&
            Notification.CATEGORY_MESSAGE.equals(n.category) && n.visibility!=Notification.VISIBILITY_SECRET) return SMART;
        return null;
    }
    static String clean(CharSequence text) {
        if (text==null) return "";
        return text.subSequence(0,Math.min(text.length(),90)).toString().replaceAll("[\\p{C}\\n\\r]"," ").trim();
    }
    private final class Notices implements Source,PlaybackAccess.Events {
        private final Map<String,android.graphics.Bitmap> icons=new HashMap<>();
        public void start() { PlaybackAccess.observe(this); }
        public void stop() { PlaybackAccess.observe(null); }
        public void receive(StatusBarNotification sbn,boolean removed,boolean initial) {
            if (!sources.contains(this) || sbn==null || !sbn.getUser().equals(android.os.Process.myUserHandle())) return;
            String key=sbn.getKey();
            try {
                Notification n=sbn.getNotification();
                Plugin type=removed?null:classify(sbn.getPackageName(),n);
                if (active.values().removeIf(i->!key.isEmpty() && i.key.equals(key) && i.type!=type)) {
                    deadlines.keySet().retainAll(active.keySet());
                    publish();
                }
                if (type==null || !type.enabled(prefs)) return;
                long now=System.currentTimeMillis();
                if (type==SMART && (initial || app.getSystemService(KeyguardManager.class).isKeyguardLocked())) return;
                boolean pub=n.visibility==Notification.VISIBILITY_PUBLIC;
                String name=pub?clean(n.extras.getCharSequence(Notification.EXTRA_TITLE)):"";
                String line=pub?clean(n.extras.getCharSequence(Notification.EXTRA_TEXT)):"";
                String pkg=sbn.getPackageName();
                if (type==SMART && !pub) line="Inhalt ausgeblendet";
                CardData d=new CardData(name.isEmpty()?type.label:name,line);
                if (type==SMART || type==CALL) {
                    if (!icons.containsKey(pkg)) {
                        if (icons.size()>=12) icons.clear();
                        icons.put(pkg,CardData.icon(app,pkg,n.getSmallIcon()));
                    }
                    d.data.putParcelable("icon",icons.get(pkg));
                }
                if (n.visibility!=Notification.VISIBILITY_SECRET) d.actions(app,type,pkg,n);
                if (type==SMART) {
                    String details=pub?(name+"  "+line).trim():"";
                    put(new Item(SMART,"Nachricht",0,key,details.isEmpty()?"Neue Nachricht":details,d),SMART.option(prefs));
                } else if (type==DOWNLOAD) {
                    int max=n.extras.getInt(Notification.EXTRA_PROGRESS_MAX);
                    int current=n.extras.getInt(Notification.EXTRA_PROGRESS);
                    int pct=max>0 && !n.extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)
                        ?(int)Math.min(100,Math.max(0,100L*current/max)):-1;
                    d.data.putInt("percent",pct);
                    String label=pct>=0 && DOWNLOAD.option(prefs)==1?"↓ "+pct+" %":"Download …";
                    put(new Item(DOWNLOAD,label,0,key,"",d),0);
                } else if (type==TIMER) {
                    long due=n.when>now?n.when:0;
                    boolean timer=n.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN) || due>0;
                    if (name.isEmpty()) d.data.putString("name",timer?"Timer":"Wecker");
                    put(new Item(TIMER,timer?"Timer":"Alarm",due,key,"",d),0);
                } else {
                    long start=n.when>0 && n.when<=now?n.when:now;
                    boolean ringing=type==CALL && (n.extras.getInt("android.callType")==1 ||
                        app.getSystemService(AudioManager.class).getMode()==AudioManager.MODE_RINGTONE);
                    put(new Item(type,ringing?"Klingelt":type==CALL?"Anruf":"REC",
                        !ringing && type.option(prefs)==1?-start:0,key,"",d),0);
                }
            } catch(RuntimeException ignored) {}
        }
    }
}
