package de.nativeisland.diag;

import android.app.BroadcastOptions;
import android.content.Intent;
import android.os.*;

/** Controller process only. Neither player tokens nor arbitrary intents cross this channel. */
final class BarLink {
    private final Controller app;
    private final Messenger home;
    private final int id;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Messenger replies=new Messenger(new Handler(Looper.getMainLooper(),this::receive));
    private final IBinder.DeathRecipient death=()->main.post(()->fail("SystemUI-Verbindung beendet"));
    private Messenger remote;
    private int uid=-1,lastAck;
    private boolean ready,closed;
    private Tune tune;
    private EventHub plugins;

    BarLink(Controller c,Messenger launcher,int session,Tune t) {
        app=c; home=launcher; id=session; tune=t;
    }
    boolean connected() { return ready && !closed; }
    void connect() throws Exception {
        uid=app.getPackageManager().getPackageUid(Protocol.BAR,0);
        Intent i=new Intent(Protocol.CONNECT).setPackage(Protocol.BAR)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND|Intent.FLAG_RECEIVER_REGISTERED_ONLY)
            .putExtra("client",replies).putExtra("session",id)
            .putExtra("since",SystemClock.elapsedRealtime());
        app.sendBroadcast(i,null,BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle());
        main.postDelayed(()->{ if (!ready) fail("System UI antwortet nicht · Scope und Neustart prüfen"); },Protocol.SETUP_MS);
    }
    private boolean receive(Message m) {
        if (closed || !Protocol.matches(uid,m.sendingUid,id,m.arg1)) return true;
        try {
            switch(m.what) {
                case Protocol.HELLO -> {
                    if (remote!=null || m.replyTo==null) return true;
                    remote=m.replyTo;
                    remote.getBinder().linkToDeath(death,0);
                    send(Protocol.ARM,0,null);
                }
                case Protocol.READY -> {
                    if (remote==null || ready) return true;
                    if (m.replyTo==null) throw new IllegalStateException();
                    ready=true;
                    settings(tune);
                    Protocol.send(home,Protocol.ROUTE,id,m.replyTo);
                    app.barEvent(this,"SYSTEMUI_OK · Panel 2017");
                    app.beginFeed();
                    plugins=new EventHub(app,data->{
                        try { if (!closed) send(Protocol.EVENT,0,data); }
                        catch(RemoteException e) { main.post(()->fail("Ereigniskanal getrennt")); }
                    });
                }
                case Protocol.LIVE -> {
                    if (ready && m.arg2>lastAck) app.barEvent(this,"COORDS_OK · Fensterdaten aktiv");
                }
                case Protocol.OVERLAP -> {
                    if (ready && m.arg2>lastAck) {
                        home.send(Message.obtain(null,Protocol.OVERLAP,id,m.arg2));
                        app.barEvent(this,"OVERLAP_OK · Zwei Brückenframes");
                    }
                }
                case Protocol.TOP_READY -> {
                    if (ready && m.arg2>lastAck) {
                        app.barEvent(this,"TOP_FRAME · SystemUI zeichnet");
                    }
                }
                case Protocol.RETIRE -> {
                    if (ready && m.arg2>lastAck) {
                        lastAck=m.arg2;
                        home.send(Message.obtain(null,Protocol.RETIRE,id,lastAck));
                        long ns=m.getData().getLong("elapsed");
                        app.barEvent(this,"BAR_FRAME · Landung bis Frame-Callback "+
                            String.format(java.util.Locale.GERMAN,"%.2f ms",ns/1e6));
                    }
                }
                case Protocol.PREV,Protocol.NEXT,Protocol.TOGGLE -> {
                    if (ready) app.command(this,m.what,m.arg2);
                }
                case Protocol.CARD -> {
                    if (ready && plugins!=null) {
                        Bundle data=m.getData();
                        plugins.card(m.arg2,data.getInt("index",Integer.MIN_VALUE),data.getInt("value"),data.getString("text"));
                    }
                }
                case Protocol.CYCLE -> { if (ready && plugins!=null) plugins.cycle(m.arg2); }
                case Protocol.EXECUTE,Protocol.DISMISS -> {
                    if (ready && plugins!=null) plugins.action(m.arg2,m.what==Protocol.EXECUTE);
                }
                case Protocol.OPEN -> app.barEvent(this,"OPEN · Spotify angefordert");
                case Protocol.PANEL -> app.barEvent(this,"PANEL · Island erweitert");
                case Protocol.DRAWN -> app.barEvent(this,"PANEL_FRAME · Island gezeichnet");
                case Protocol.HIDDEN -> app.barEvent(this,"BAR_HIDDEN · Anzeige unterdrückt");
                case Protocol.FAILED,Protocol.REJECT -> fail("SystemUI-Prüfung oder Darstellung fehlgeschlagen");
            }
        } catch(Throwable ex) { fail("SystemUI-Übertragung fehlgeschlagen"); }
        return true;
    }
    void settings(Tune next) throws RemoteException {
        tune=next;
        if (!ready) return;
        Bundle b=new Bundle();
        b.putFloatArray("tune",tune.copy());
        send(Protocol.SETTINGS,0,b);
    }
    void media(Bundle data) {
        main.post(()->{
            if (closed) return;

            try { if (ready) send(Protocol.MEDIA,0,data); }
            catch(Throwable ex) { fail("SystemUI-Medienfehler"); }
        });
    }
    private void send(int what,int arg,Bundle data) throws RemoteException {
        Message m=Message.obtain(null,what,id,arg);
        if (data!=null) m.setData(data);
        remote.send(m);
    }
    private void fail(String why) { if (!closed) app.barFailed(this,why); }
    void close() {
        closed=true;
        if (plugins!=null) { plugins.close(); plugins=null; }
        if (remote==null) return;
        try { send(Protocol.STOP,0,null); } catch(Throwable ignored) {}
        try { remote.getBinder().unlinkToDeath(death,0); } catch(Throwable ignored) {}
        remote=null;
    }
}
