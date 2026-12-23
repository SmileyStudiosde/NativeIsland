package de.nativeisland.diag;

import android.content.*;
import android.os.*;

/** Only registered in the main SystemUI process. No view until a verified ARM. */
final class BarReceiver extends BroadcastReceiver {
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ClassLoader loader;
    private Session current;
    BarReceiver(ClassLoader l) { loader=l; }

    @Override public void onReceive(Context context,Intent request) {
        try {
            if (current!=null || !Protocol.CONNECT.equals(request.getAction()) ||
                    !Protocol.BAR.equals(request.getPackage()) || !Protocol.APP.equals(getSentFromPackage())) return;
            int uid=getSentFromUid(), id=request.getIntExtra("session",0);
            long start=request.getLongExtra("since",0);
            Messenger client=request.getParcelableExtra("client",Messenger.class);
            if (client==null || uid<=0 || id==0 || !Protocol.fresh(start,SystemClock.elapsedRealtime(),Protocol.SETUP_MS)) return;
            Session s=new Session(client,uid,id,start);
            Context app=context.getApplicationContext();
            current=s;
            main.postDelayed(()->{ if (s.island==null) s.end(Protocol.REJECT); },Protocol.SETUP_MS);
            new Thread(()->{
                try {
                    if (app.getPackageManager().getPackageUid(Protocol.APP,0)!=uid ||
                            Protocol.checkPackage(app,true)!=android.os.Process.myUid()) throw new SecurityException();
                    s.homeUid=Protocol.checkLauncher(app);
                    if (s.homeUid<=0) throw new SecurityException();
                    main.post(s::hello);
                } catch(Throwable ex) { main.post(()->s.end(Protocol.REJECT)); }
            },"IslandStatusCheck").start();
        } catch(Throwable ex) { if (current!=null) current.end(Protocol.REJECT); }
    }

    private final class Session implements IBinder.DeathRecipient {
        final Messenger client;
        final Messenger endpoint=new Messenger(new Handler(Looper.getMainLooper(),this::receive));
        final int uid,id;
        final long start;
        int homeUid;
        StatusIsland island;
        // The launcher receives only this endpoint, never the control channel.
        final Messenger route=new Messenger(new Handler(Looper.getMainLooper(),this::fromHome));
        boolean fromHome(Message msg) {
            if (current!=this || island==null || !Protocol.flightEvent(msg.what) ||
                    !Protocol.matches(homeUid,msg.sendingUid,id,msg.arg1)) return true;
            try { island.receive(msg); } catch(Throwable ex) { end(Protocol.FAILED); }
            return true;
        }
        Session(Messenger client,int uid,int id,long start) {
            this.client=client; this.uid=uid; this.id=id; this.start=start;
        }
        void hello() {
            if (current!=this) return;
            try {
                if (!Protocol.fresh(start,SystemClock.elapsedRealtime(),Protocol.SETUP_MS)) { end(Protocol.REJECT); return; }
                client.getBinder().linkToDeath(this,0);
                Protocol.send(client,Protocol.HELLO,id,endpoint);
            } catch(Throwable ex) { end(0); }
        }
        @Override public void binderDied() { main.post(()->end(0)); }
        void event(int what,int arg) {
            if (current!=this) return;
            try {
                Message m=Message.obtain(null,what,id,arg);
                if (what==Protocol.RETIRE) m.getData().putLong("elapsed",island.elapsed);
                client.send(m);
            }
            catch(Throwable ex) { end(0); }
        }
        boolean receive(Message msg) {
            if (current!=this || !Protocol.matches(uid,msg.sendingUid,id,msg.arg1)) return true;
            try {
                if (msg.what==Protocol.STOP) end(Protocol.CLOSED);
                else if (island!=null && !Protocol.flightEvent(msg.what)) island.receive(msg);
                else if (msg.what==Protocol.ARM && Protocol.fresh(start,SystemClock.elapsedRealtime(),Protocol.SETUP_MS)) {
                    island=new StatusIsland(new BarHost(loader,()->end(Protocol.FAILED)),this::event,()->end(Protocol.FAILED));
                    island.commands=(token,index,value,text)->{
                        if (current!=this) return;
                        Message command=Message.obtain(null,Protocol.CARD,id,token);
                        Bundle data=command.getData();
                        data.putInt("index",index); data.putInt("value",value);
                        if (text!=null) data.putString("text",text);
                        try { client.send(command); } catch(RemoteException lost) { end(0); }
                    };
                    island.attach();
                    Protocol.send(client,Protocol.READY,id,route);
                }
            } catch(Throwable ex) { end(Protocol.FAILED); }
            return true;
        }
        void end(int result) {
            if (current!=this) return;
            current=null;
            try { if (island!=null) island.close(); } catch(Throwable ignored) {}
            island=null;
            try { client.getBinder().unlinkToDeath(this,0); } catch(Throwable ignored) {}
            try { if (result!=0) Protocol.send(client,result,id,null); } catch(Throwable ignored) {}
        }
    }
}
