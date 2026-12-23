package de.nativeisland.diag;

import android.app.Application;
import android.app.BroadcastOptions;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.*;
import android.util.Log;
import java.util.ArrayDeque;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Own process only. No preferences, Binder calls or Spotify code in the animation callback. */
public final class Controller extends Application {
    enum Phase { CHECK, UNSUPPORTED, IDLE, WAIT, ACTIVE, STOPPING, LOCKED }
    Phase phase=Phase.CHECK;
    private static final String MARK="unfinished";
    private final ArrayDeque<String> lines=new ArrayDeque<>();
    private final AtomicInteger sequence=new AtomicInteger(1);
    private final ThreadPoolExecutor io=new ThreadPoolExecutor(0,1,6,TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(),r -> new Thread(r,"DiagCheck"));
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Messenger client=new Messenger(new Handler(Looper.getMainLooper(),this::receive));
    private SharedPreferences prefs;
    private Messenger remote;
    private IBinder.DeathRecipient hostDeath;
    private volatile int samplingSession;
    private boolean bootstrapped, sample, mirror;
    private String homePackage=Protocol.HOME;
    private int hostUid=-1, id, errors;
    private int probeId;
    private long probeStart;
    private boolean connected, received;
    private MediaFeed feed;
    private boolean morph,withBar;
    private BarLink bar;
    boolean barConnected() { return bar!=null && bar.connected(); }
    boolean systemBar() { return withBar; }
    void barFailed(BarLink source,String reason) {
        if (bar==source && live()) fail(reason);
    }
    void barEvent(BarLink source,String event) {
        if (bar==source && live()) record(event);
    }
    void command(BarLink source,int action,int generation) {
        if (bar==source && phase==Phase.ACTIVE && feed!=null) feed.control(action,generation);
    }
    boolean morphing() { return morph; }
    void mediaLost() { main.post(()->{ if (feed!=null) fail("Medienzugriff verloren"); }); }
    void beginFeed() {
        if (phase!=Phase.ACTIVE || !morph || feed!=null) return;
        int session=id;
        feed=new MediaFeed(this,remote,id,bar,()->main.post(()->{
            if (session==id && live()) fail("Medienverbindung verloren");
        }));
    }
    private void stopFeed() {
        if (bar!=null) { bar.close(); bar=null; }
        main.removeCallbacks(pushTuning);
        if (feed!=null) { feed.close(); feed=null; }
    }
    Tune tuning;
    String music="Aus";
    Tune tuning() {
        if (tuning==null) tuning=Tune.load(this);
        return tuning;
    }
    private void sendTuning(int code) throws RemoteException {
        Message m=Message.obtain(null,code,id,0);
        m.getData().putFloatArray("tune",tuning().copy());
        remote.send(m);
        if (bar!=null) bar.settings(tuning());
    }
    private final Runnable pushTuning=()->{
        if (phase==Phase.ACTIVE && morph) {
            try { sendTuning(Protocol.SETTINGS); }
            catch (Exception ex) { fail("Reglerübertragung fehlgeschlagen"); }
        }
    };
    void applyTune(Tune next) {
        tuning=next;
        next.save(this);
        if (phase==Phase.ACTIVE && morph && !main.hasCallbacks(pushTuning)) main.postDelayed(pushTuning,50);
    }
    int hits;
    private long started;
    Runnable changed;
    String reason="Prüfe Gerät und Launcher …";

    void open() {
        if (bootstrapped) return;
        bootstrapped=true;
        io.execute(() -> {
            int uid=-1;
            boolean pending=true;
            try {
                prefs=getSharedPreferences("safety",MODE_PRIVATE);
                pending=prefs.getBoolean(MARK,false);
                String selected=Protocol.selectedHome(this);
                if (selected!=null) {
                    uid=Protocol.checkLauncher(this);
                    if (uid<=0 || getPackageManager().getPackageUid(selected,0)!=uid) uid=-1;
                    else homePackage=selected;
                }
            } catch (Throwable ignored) { uid=-1; }
            int verifiedUid=uid;
            boolean previous=pending;
            main.post(() -> checked(verifiedUid,previous));
        });
    }
    private void checked(int uid,boolean previous) {
        hostUid=uid;
        if (hostUid<=0) state(Phase.UNSUPPORTED,"Falscher Build oder Launcher nicht verifizierbar.");
        else if (previous) state(Phase.LOCKED,"Letzter Lauf unbestätigt. Rückweg prüfen.");
        else state(Phase.IDLE,"System-Launcher geprüft. Diagnose aus.");
    }
    boolean sampling() { return sample; }
    boolean mirroring() { return mirror; }
    boolean live() { return phase==Phase.WAIT || phase==Phase.ACTIVE; }
    private void state(Phase next,String text) {
        phase=next;
        reason=text;
        if (changed!=null) changed.run();
    }
    String history() { return String.join("\n",lines); }
    private void record(String text) {
        if (lines.size()>=24) lines.removeFirst();
        lines.addLast(text);
        if (mirror) {
            try { Log.i("NativeIslandDiag",text); } catch (RuntimeException ignored) {}
        }
        if (changed!=null) changed.run();
    }
    void clearLog() {
        lines.clear();
        if (changed!=null) changed.run();
    }
    private boolean mark(boolean pending) {
        try { return prefs!=null && prefs.edit().putBoolean(MARK,pending).commit(); }
        catch (Throwable ignored) { return false; }
    }
    void reset() {
        if (phase!=Phase.LOCKED || hostUid<=0 || !connected) return;
        state(Phase.CHECK,"Prüfe Sperre …");
        io.execute(() -> {
            boolean ok=mark(false);
            main.post(() -> {
                if (ok) { errors=0; state(Phase.IDLE,"Zurückgesetzt. Diagnose aus."); }
                else state(Phase.LOCKED,"Sperre nicht lesbar.");
            });
        });
    }
    boolean connected() { return connected; }
    boolean probing() { return probeId!=0; }
    void probe() {
        if (hostUid<=0 || probing() || (phase!=Phase.IDLE && phase!=Phase.LOCKED)) return;
        connected=false;
        final int request=sequence.incrementAndGet();
        probeId=request;
        probeStart=SystemClock.elapsedRealtime();
        state(phase,"Prüfe Launcher-Verbindung …");
        main.postDelayed(() -> {
            if (request!=probeId) return;
            probeId=0;
            record("NO_REPLY · Launcher-Verbindung fehlt");
            state(phase,"Keine Antwort. Scope prüfen und Pixel nach dem Update neu starten.");
        },5000);
        try {
            sendBroadcast(new Intent(Protocol.PROBE).setPackage(homePackage)
                .addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY | Intent.FLAG_RECEIVER_FOREGROUND)
                .putExtra("client",client).putExtra("session",request).putExtra("since",probeStart),
                null,BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle());
        } catch (RuntimeException error) {
            probeId=0;
            state(phase,"Verbindungsprüfung konnte nicht gesendet werden.");
        }
    }
    void start(boolean media,boolean adb) { start(media,adb,false); }
    void start(boolean media,boolean adb,boolean enable) { start(media,adb,enable,false); }
    void start(boolean media,boolean adb,boolean enable,boolean system) {
        if (phase!=Phase.IDLE || hostUid<=0 || !connected) return;
        connected=false;
        received=false;
        hits=0;
        errors=0;
        music=media?"Prüfung …":"Aus";
        sample=media;
        morph=media && enable;
        withBar=morph && system;
        mirror=adb;
        lines.clear();
        started=SystemClock.elapsedRealtime();
        final int request=sequence.incrementAndGet();
        id=request;
        samplingSession=media?request:0;
        state(Phase.WAIT,"Warte auf den Launcher …");
        record("START · "+homePackage+" · Dauerbetrieb · LINK_OK");
        main.postDelayed(() -> {
            if (request==id && phase==Phase.WAIT) fail(remote!=null ?
                    "TIMEOUT · Hook-Bestätigung fehlt" : received ?
                    "TIMEOUT · Launcher-Prüfung ohne Abschluss" : "TIMEOUT · Startanfrage ohne Empfangsbestätigung");
        },Protocol.SETUP_MS);
        io.execute(() -> {
            boolean saved=mark(true);
            main.post(() -> {
                if (id!=request || phase!=Phase.WAIT) return;
                if (!saved) { fail("Speicherfehler"); return; }
                try {
                    Intent requestIntent=new Intent(Protocol.REQUEST).setPackage(homePackage)
                            .addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY | Intent.FLAG_RECEIVER_FOREGROUND)
                            .putExtra("client",client).putExtra("session",id).putExtra("since",started);
                    sendBroadcast(requestIntent,null,
                        BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle());
                } catch (Throwable ignored) { fail("Anfrage fehlgeschlagen"); }
            });
        });
    }
    private boolean receive(Message msg) {
        try {
            if (msg.what==Protocol.PONG) {
                if (Protocol.matches(hostUid,msg.sendingUid,probeId,msg.arg1)
                        && Protocol.fresh(probeStart,SystemClock.elapsedRealtime(),5000)
                        && (phase==Phase.IDLE || phase==Phase.LOCKED)) {
                    probeId=0;
                    connected=true;
                    record("LINK_OK · "+homePackage+" · Modul 0.9.1");
                    state(phase,phase==Phase.LOCKED ? "Verbunden. Vorherige Sperre noch aktiv." :
                        "Launcher verbunden. Diagnose aus.");
                }
                return true;
            }
            if (!Protocol.matches(hostUid,msg.sendingUid,id,msg.arg1)) return true;
            if (msg.what==Protocol.RECEIVED && phase==Phase.WAIT && !received) {
                received=true;
                record("REQUEST_OK · Launcher prüft Signaturen");
                return true;
            }
            if (msg.what==Protocol.CLOSED) {
                if (phase==Phase.STOPPING || phase==Phase.ACTIVE) complete();
                else fail("Vor Freigabe beendet");
                return true;
            }
            if (msg.what==Protocol.REJECT || msg.what==Protocol.FAILED || msg.what==Protocol.HOST_ERROR) {
                fail(msg.what==Protocol.REJECT ? "Abgleich abgelehnt" :
                    msg.what==Protocol.HOST_ERROR ? "Host meldet Ausnahme" : "Diagnosefehler");
                return true;
            }
            if (phase==Phase.STOPPING) return true;
            if (msg.what==Protocol.WARNING && phase==Phase.ACTIVE) {
                record("WARN · Diagnose-Callback fehlgeschlagen");
                return true;
            }
            if (msg.what==Protocol.HELLO && phase==Phase.WAIT && remote==null && msg.replyTo!=null) {
                if (!Protocol.fresh(started,SystemClock.elapsedRealtime(),Protocol.SETUP_MS)) {
                    fail("Verspätete Antwort"); return true;
                }
                remote=msg.replyTo;
                int session=id;
                hostDeath=() -> main.post(() -> {
                    if (session==id) fail("Launcher-Verbindung beendet");
                });
                remote.getBinder().linkToDeath(hostDeath,0);
                record("SIGNATURES_OK · 8 Methoden · 5 Gruppen");
                if (morph) sendTuning(Protocol.ARM_MORPH); else Protocol.send(remote,Protocol.ARM,id,null);
            } else if (msg.what==Protocol.READY && phase==Phase.WAIT && remote!=null) {
                int session=id;
                state(Phase.ACTIVE,morph?"Spotify-Morph aktiv":"Beobachtung aktiv");
                if (withBar) {
                    bar=new BarLink(this,remote,id,tuning());
                    bar.connect();
                }
                else if (morph) beginFeed();
                record("HOOK_READY · SwipeUpAnimationLogic");
                snapshot("Start");
                if (morph) sendTuning(Protocol.SETTINGS);
            } else if (phase==Phase.ACTIVE && msg.what==Protocol.APPLIED) {
                record("SETTINGS_OK · Launcher");
            } else if (phase==Phase.ACTIVE && morph && msg.what>=Protocol.ART && msg.what<=Protocol.NO_DRAW) {
                if (msg.what==Protocol.ART || msg.what==Protocol.MUSIC) music="PLAYING";
                if (msg.what==Protocol.SILENT) music="Inaktiv";
                record(switch(msg.what) {
                    case Protocol.ART -> "MEDIA · PLAYING · Cover";
                    case Protocol.MUSIC -> "MEDIA · PLAYING · ohne Cover";
                    case Protocol.SILENT -> "MEDIA · kein aktives Spotify";
                    case Protocol.NO_TARGET -> "STANDARD · Ziel nicht übernommen";
                    default -> "WARN · keine gezeichnete Übergabe bestätigt";
                });
            } else if (phase==Phase.ACTIVE && morph && msg.what==Protocol.COMMIT) {
                record("MORPH · Spotify · HOME");
            } else if (phase==Phase.ACTIVE && morph && msg.what==Protocol.CANCEL) {
                record("CANCEL · Morph abgebrochen");
            } else if (phase==Phase.ACTIVE && morph && msg.what==Protocol.LANDED) {
                record("ISLAND · Feder beendet");
            } else if (phase==Phase.ACTIVE && morph && msg.what==Protocol.SKIP) {
                record("STANDARD · Voraussetzungen fehlen");
            } else if (phase==Phase.ACTIVE && msg.what>=Protocol.OTHER && msg.what<=Protocol.STANDARD) {
                String kind=switch (msg.what) {
                    case Protocol.ICON -> "Icon";
                    case Protocol.WIDGET -> "Widget";
                    case Protocol.STANDARD -> "Standard";
                    default -> "Andere Factory";
                };
                snapshot("HOME_FACTORY #"+(++hits)+" · "+kind);
            }
        } catch (Throwable ignored) { fail("Verbindungsfehler"); }
        return true;
    }
    private void snapshot(String event) {
        if (!sample) { record(event+" · Spotify OFF"); return; }
        final int request=id;
        long queued=SystemClock.elapsedRealtime();
        io.execute(() -> {
            if (samplingSession!=request) return;
            PlaybackAccess.State value=PlaybackAccess.snapshot(this);
            long ms=SystemClock.elapsedRealtime()-queued;
            main.post(() -> {
                if (samplingSession!=request) return;
                if (!morph) music=value.name();
                record(event+" · Spotify "+value+" (+"+ms+" ms)");
                if (value==PlaybackAccess.State.UNKNOWN && ++errors>=2 && phase==Phase.ACTIVE)
                    fail("Medienstatus wiederholt unklar");
            });
        });
    }
    void stop() {
        if (!live()) return;
        samplingSession=0;
        stopFeed();
        state(Phase.STOPPING,"Beende Sitzung …");
        if (remote==null) { complete(); return; }
        int session=id;
        try { Protocol.send(remote,Protocol.STOP,id,null); }
        catch (Throwable ignored) { fail("Stoppsignal fehlgeschlagen"); return; }
        main.postDelayed(() -> {
            if (session==id && phase==Phase.STOPPING) fail("Stopp nicht bestätigt");
        },3500);
    }
    private void forgetRemote() {
        stopFeed();
        try {
            if (remote!=null && hostDeath!=null) remote.getBinder().unlinkToDeath(hostDeath,0);
        } catch (Throwable ignored) {}
        hostDeath=null;
        remote=null;
    }
    private void complete() {
        forgetRemote();
        id=0;
        state(Phase.STOPPING,"Abschluss wird gespeichert …");
        // The last hit can be immediately followed by CLOSED. Drain queued reads in order.
        io.execute(() -> main.post(() -> {
            samplingSession=0;
            if (errors>=2) { fail("Medienstatus wiederholt unklar"); return; }
            storeEnd();
        }));
    }
    private void storeEnd() {
        io.execute(() -> {
            boolean ok=mark(false);
            main.post(() -> {
                record(ok?"STOP · Sitzung beendet":"LOCK · Speicherfehler");
                mirror=false;
                state(ok?Phase.IDLE:Phase.LOCKED,ok?"Diagnose aus.":"Sperrstatus prüfen.");
            });
        });
    }
    private void fail(String why) {
        try { if (remote!=null) Protocol.send(remote,Protocol.STOP,id,null); }
        catch (Throwable ignored) {}
        forgetRemote();
        id=0;
        samplingSession=0;
        io.execute(() -> mark(true));
        connected=false;
        record("LOCK · "+why);
        mirror=false;
        state(Phase.LOCKED,why+" · Diagnose aus.");
    }
}
