package de.nativeisland.diag;

import android.app.ActivityManager;
import android.os.Handler;
import android.os.Looper;
import java.lang.reflect.*;

/** The same task dispatcher as the pinned ROM's status bar. Retain only a boolean. */
final class PlayerFocus {
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Object tasks,manager,callback;
    private final Method add,remove,top;
    private final Runnable failed;
    private Runnable changed;
    boolean active;
    private final Runnable refresh=this::sample;
    PlayerFocus(ClassLoader loader,Runnable failed) throws Exception {
        this.failed=failed;
        String ns="com.android.systemui.shared.system.";
        Class<?> stack=loader.loadClass(ns+"TaskStackChangeListeners");
        Class<?> listener=loader.loadClass(ns+"TaskStackChangeListener");
        Class<?> wrapper=loader.loadClass(ns+"ActivityManagerWrapper");
        tasks=stack.cast(stack.getField("INSTANCE").get(null));
        manager=wrapper.cast(wrapper.getField("sInstance").get(null));
        add=stack.getMethod("registerTaskStackListener",listener);
        remove=stack.getMethod("unregisterTaskStackListener",listener);
        top=wrapper.getMethod("getRunningTask");
        if (add.getReturnType()!=void.class || remove.getReturnType()!=void.class ||
                top.getReturnType()!=ActivityManager.RunningTaskInfo.class ||
                listener.getMethod("onTaskStackChanged").getReturnType()!=void.class ||
                listener.getMethod("onTaskMovedToFront",ActivityManager.RunningTaskInfo.class).getReturnType()!=void.class)
            throw new NoSuchMethodException("TaskStack");
        callback=Proxy.newProxyInstance(loader,new Class<?>[]{listener},(self,m,args)->{
            switch(m.getName()) {
                case "hashCode": return System.identityHashCode(self);
                case "equals": return self==args[0];
                case "toString": return "NativeIslandFocus";
                case "onTaskMovedToFront": case "onTaskStackChanged": case "onTaskRemoved":
                    if (!main.hasCallbacks(refresh)) main.post(refresh);
            }
            return null;
        });
    }
    void listen(Runnable onChange) throws Exception {
        changed=onChange;
        add.invoke(tasks,callback);
        active=read();
    }
    private boolean read() throws Exception {
        ActivityManager.RunningTaskInfo info=(ActivityManager.RunningTaskInfo)top.invoke(manager);
        return info!=null && info.topActivity!=null && MediaFeed.PKG.equals(info.topActivity.getPackageName());
    }
    private void sample() {
        if (changed==null) return;
        try {
            boolean next=read();
            if (next!=active) { active=next; changed.run(); }
        } catch(Throwable ex) { failed.run(); }
    }
    void close() throws Exception {
        changed=null;
        main.removeCallbacks(refresh);
        remove.invoke(tasks,callback);
    }
}
