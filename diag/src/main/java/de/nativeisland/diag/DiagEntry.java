package de.nativeisland.diag;

import android.app.AndroidAppHelper;
import android.app.Application;
import android.content.*;
import android.os.*;
import java.util.concurrent.atomic.AtomicBoolean;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Legacy Xposed entry. Loading the module does not hook a lifecycle or gesture method. */
public final class DiagEntry implements IXposedHookLoadPackage {
    private static final AtomicBoolean registered=new AtomicBoolean();
    private static final AtomicBoolean busy=new AtomicBoolean();
    private static volatile boolean blocked;

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        try {
            boolean bar=Protocol.barHost(p.packageName,p.processName);
            if ((!bar && !Protocol.host(p.packageName,p.processName)) || !p.isFirstApplication ||
                    p.classLoader==null || !Protocol.device() || !registered.compareAndSet(false,true)) return;
            // Wait until bindApplication has returned. No hook on Application, attach or onCreate.
            ClassLoader loader=p.classLoader;
            new Handler(Looper.getMainLooper()).post(() -> {
                try {
                    Application app=AndroidAppHelper.currentApplication();
                    if (bar) {
                        if (app!=null && Protocol.barHost(app.getPackageName(),Application.getProcessName()))
                            app.registerReceiver(new BarReceiver(loader),new IntentFilter(Protocol.CONNECT),
                                Protocol.PERMISSION,null,Context.RECEIVER_EXPORTED);
                        return;
                    }
                    if (app==null || !Protocol.host(app.getPackageName(),Application.getProcessName())) return;
                    IntentFilter filter=new IntentFilter(Protocol.REQUEST);
                    filter.addAction(Protocol.PROBE);
                    app.registerReceiver(new Request(loader),filter,
                        Protocol.PERMISSION,null,Context.RECEIVER_EXPORTED);
                } catch (Throwable ignored) { blocked=true; }
            });
        } catch (Throwable ignored) { blocked=true; }
    }

    private static final class Request extends BroadcastReceiver {
        private final ClassLoader loader;
        Request(ClassLoader loader) { this.loader=loader; }
        @Override public void onReceive(Context context,Intent intent) {
            boolean acquired=false;
            HandlerThread thread=null;
            try {
                boolean probe=Protocol.PROBE.equals(intent.getAction());
                if (blocked || (!probe && !Protocol.REQUEST.equals(intent.getAction())) ||
                    !context.getPackageName().equals(intent.getPackage()) ||
                    !Protocol.APP.equals(getSentFromPackage())) return;
                int uid=getSentFromUid();
                int id=intent.getIntExtra("session",0);
                long start=intent.getLongExtra("since",0);
                if (uid<=0 || id==0 || !Protocol.fresh(start,SystemClock.elapsedRealtime(),Protocol.SETUP_MS)) return;
                Messenger client=intent.getParcelableExtra("client",Messenger.class);
                if (client==null) return;
                // Connectivity only. No worker, media, reflection, session or hook.
                if (probe) {
                    Protocol.send(client,Protocol.PONG,id,null);
                    return;
                }
                if (!busy.compareAndSet(false,true)) return;
                acquired=true;
                Protocol.send(client,Protocol.RECEIVED,id,null);
                thread=new HandlerThread("NativeIslandCheck",android.os.Process.THREAD_PRIORITY_BACKGROUND);
                thread.start();
                Run run=new Run(context.getApplicationContext(),loader,client,uid,id,start,thread);
                if (!run.worker.post(run::prepare)) throw new IllegalStateException();
            } catch (Throwable ignored) {
                if (acquired) {
                    blocked=true;
                    busy.set(false);
                    try { if (thread!=null) thread.quitSafely(); } catch (Throwable ignoredAgain) {}
                }
            }
        }
    }

    private static final class Run implements IBinder.DeathRecipient {
        final Context app;
        final Messenger client,endpoint;
        final int uid,id;
        final long start;
        final HandlerThread thread;
        final Handler worker;
        final ClassLoader loader;
        final WindowBudget budget;
        private XC_MethodHook.Unhook handle;
        private boolean ended;
        private volatile boolean active;
        private volatile boolean dead;
        private Signatures paths;
        private HomeMorph morph;

        Run(Context app,ClassLoader loader,Messenger client,int uid,int id,long start,HandlerThread thread) {
            this.app=app; this.loader=loader; this.client=client; this.uid=uid;
            this.id=id; this.start=start; this.thread=thread;
            budget=new WindowBudget();
            worker=new Handler(thread.getLooper());
            endpoint=new Messenger(new Handler(thread.getLooper(),this::receive));
        }

        void prepare() {
            try {
                if (app.getPackageManager().getPackageUid(Protocol.APP,0)!=uid ||
                    !app.getPackageName().equals(Protocol.selectedHome(app)) ||
                    Protocol.checkLauncher(app)!=android.os.Process.myUid()) {
                    finish(Protocol.REJECT); return;
                }
                paths=new Signatures(loader, !Protocol.reference() || Protocol.AOSP.equals(app.getPackageName()));
                client.getBinder().linkToDeath(this,0);
                if (!Protocol.fresh(start,SystemClock.elapsedRealtime(),Protocol.SETUP_MS)) {
                    finish(Protocol.REJECT); return;
                }
                worker.postDelayed(() -> { if (!active) finish(Protocol.CLOSED); },Protocol.SETUP_MS);
                Protocol.send(client,Protocol.HELLO,id,endpoint);
            } catch (Throwable ignored) { finish(Protocol.REJECT); }
        }
        private boolean receive(Message msg) {
            try {
                if (ended || !Protocol.matches(uid,msg.sendingUid,id,msg.arg1)) return true;
                if (msg.what==Protocol.STOP) { finish(Protocol.CLOSED); return true; }
                if (active && !dead && msg.what==Protocol.ROUTE && morph!=null && msg.replyTo!=null) {
                    morph.route(id,msg.replyTo);
                    return true;
                }
                if (active && !dead && msg.what==Protocol.OVERLAP && morph!=null) {
                    morph.overlap(msg.arg2); return true;
                }
                if (active && !dead && msg.what==Protocol.RETIRE && morph!=null) {
                    morph.retire(msg.arg2);
                    return true;
                }
                if (active && !dead && msg.what==Protocol.SETTINGS && morph!=null) {
                    morph.tune=new Tune(msg.getData().getFloatArray("tune"));
                    report(Protocol.APPLIED);
                    return true;
                }
                if (active && !dead && msg.what==Protocol.MEDIA && morph!=null) {
                    morph.media(msg);
                    return true;
                }
                if (dead || active || (msg.what!=Protocol.ARM && msg.what!=Protocol.ARM_MORPH) ||
                    !Protocol.fresh(start,SystemClock.elapsedRealtime(),Protocol.SETUP_MS)) return true;

                if (msg.what==Protocol.ARM_MORPH) {
                    morph=new HomeMorph(paths,loader,
                        ()->active && !dead && budget.valid(),
                        ()->worker.post(()->finish(Protocol.FAILED)),
                        code->worker.post(()->report(code)));
                    morph.tune=new Tune(msg.getData().getFloatArray("tune"));
                    morph.install();
                }
                // Shared baseline observer.
                handle=XposedBridge.hookMethod(paths.target,new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            if (!active || dead || !paths.launcher.isInstance(param.thisObject)) return;
                            if (morph!=null && !param.hasThrowable())
                                morph.created(param.thisObject,param.args[1],param.getResult());
                            if (!budget.valid()) return;
                            int kind=param.hasThrowable() ? Protocol.HOST_ERROR : paths.classify(param.args[1]);
                            // Do not retain a parameter, target object or return value on the queue.
                            worker.post(() -> report(kind));
                        } catch (Throwable ignored) {
                            try {
                                if (budget.fault()) {
                                    active=false;
                                    worker.post(() -> finish(Protocol.FAILED));
                                } else worker.post(() -> report(Protocol.WARNING));
                            } catch (Throwable fatal) { active=false; }
                        }
                    }
                });
                if (handle==null || dead) { finish(Protocol.FAILED); return true; }
                active=true;
                Protocol.send(client,Protocol.READY,id,null);
            } catch (Throwable ignored) { finish(Protocol.FAILED); }
            return true;
        }
        private void report(int kind) {
            try {
                if (!active || ended || dead) return;
                Protocol.send(client,kind,id,null);
                if (kind==Protocol.HOST_ERROR) finish(Protocol.FAILED);

            } catch (Throwable ignored) { finish(Protocol.FAILED); }
        }
        @Override public void binderDied() {
            dead=true;
            active=false;
            try { worker.post(() -> finish(Protocol.CLOSED)); } catch (Throwable ignored) {}
        }
        private void finish(int code) {
            if (ended) return;
            ended=true;
            active=false;
            budget.close();
            try { if (morph!=null && !morph.close()) { blocked=true; code=Protocol.FAILED; } }
            catch (Throwable ignored) { blocked=true; code=Protocol.FAILED; }
            try { if (handle!=null) handle.unhook(); }
            catch (Throwable ignored) { blocked=true; code=Protocol.FAILED; }
            try { client.getBinder().unlinkToDeath(this,0); } catch (Throwable ignored) {}
            busy.set(false);
            try { if (!dead) Protocol.send(client,code,id,null); } catch (Throwable ignored) {}
            try { thread.quitSafely(); } catch (Throwable ignored) {}
        }
    }
}
