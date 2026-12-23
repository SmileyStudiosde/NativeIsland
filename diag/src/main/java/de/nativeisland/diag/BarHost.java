package de.nativeisland.diag;

import android.app.*;
import android.content.*;
import android.os.PowerManager;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.FrameLayout;
import java.lang.reflect.*;

/** Narrow adapter for the inspected SystemUIGoogle build. Resolve before attaching. */
final class BarHost implements StatusHost {
    private final FrameLayout root,chip;
    public FrameLayout root() { return root; }
    public FrameLayout chip() { return chip; }
    private Runnable changed;
    private final Object starter,state,users,listener;
    private final Method from,launch,add,remove,mode,dozing,dreaming,expanded,user;
    private final PlayerFocus focus;
    public boolean playerInFront() { return focus.active; }
    public int displayWidth() { return root.getContext().getSystemService(WindowManager.class)
        .getMaximumWindowMetrics().getBounds().width(); }
    public void showNotice(android.graphics.RectF bounds) { spacing.show(bounds); panel.showNotice(bounds); }
    public void showPlayer(android.graphics.RectF bounds) { spacing.show(bounds); panel.show(bounds,true); }
    private static final String NS="com.android.systemui.";
    private static Method method(Class<?> type,String name,Class<?> result,Class<?>... args) throws Exception {
        Method m=type.getMethod(name,args);
        if (!result.isAssignableFrom(m.getReturnType())) throw new NoSuchMethodException(name);
        return m;
    }
    private final IslandWindow panel;
    private final StatusSpacing spacing;
    private final Context themed;
    public void attach() { panel.attach(); }
    public android.graphics.RectF position(float dp,Tune tune) { return panel.position(dp,tune); }
    public void show(android.graphics.RectF dest) { spacing.show(dest); panel.show(dest); }
    public void park(android.graphics.RectF dest) { spacing.hide(); panel.park(dest); }
    public void hide() { spacing.hide(); panel.hide(); }
    public void warmFlight(android.graphics.RectF dest) { panel.warmFlight(dest); }
    public void showFlight(android.graphics.RectF dest) { spacing.show(dest); panel.showFlight(dest); }
    public void prepareLaunch() { panel.prepareLaunch(); }
    public void close() { try { spacing.close(); } finally { panel.close(); } }
    BarHost(ClassLoader loader,Runnable failed) throws Exception {
        Class<?> window=loader.loadClass(NS+"statusbar.window.StatusBarWindowView");
        FrameLayout found=null;
        for (View view:WindowInspector.getGlobalWindowViews()) {
            if (window.isInstance(view) && view.isAttachedToWindow() && view.getDisplay()!=null &&
                    view.getDisplay().getDisplayId()==Display.DEFAULT_DISPLAY) {
                if (found!=null) throw new IllegalStateException();
                found=(FrameLayout)view;
            }
        }
        if (found==null || !found.isHardwareAccelerated()) throw new IllegalStateException();
        themed=found.getContext();
        panel=new IslandWindow(themed,found.getDisplay(),failed);
        root=panel.root;
        chip=(FrameLayout)loader.loadClass(NS+"animation.view.LaunchableFrameLayout")
                .getConstructor(Context.class).newInstance(themed);
        focus=new PlayerFocus(loader,failed);
        Class<?> dep=loader.loadClass(NS+"Dependency");
        Object singleton=dep.getField("sDependency").get(null);
        Method get=method(dep,"getDependencyInner",Object.class,Object.class);
        Class<?> starterType=loader.loadClass(NS+"plugins.ActivityStarter");
        starter=starterType.cast(get.invoke(singleton,starterType));
        Class<?> controller=loader.loadClass(NS+"animation.ActivityTransitionAnimator$Controller");
        from=method(loader.loadClass(NS+"animation.ActivityTransitionAnimator$Companion"),
                "fromView$default",controller,View.class,Integer.class,int.class);
        if (!Modifier.isStatic(from.getModifiers()) || starter==null) throw new IllegalStateException();
        launch=method(starterType,"startActivity",void.class,Intent.class,boolean.class,controller,boolean.class);
        users=get.invoke(singleton,loader.loadClass(NS+"settings.UserTracker"));
        user=method(loader.loadClass(NS+"settings.UserTrackerImpl"),"getUserId",int.class);
        Class<?> status=loader.loadClass(NS+"plugins.statusbar.StatusBarStateController");
        Class<?> callback=loader.loadClass(status.getName()+"$StateListener");
        state=status.cast(get.invoke(singleton,status));
        mode=method(status,"getState",int.class);
        dozing=method(status,"isDozing",boolean.class);
        dreaming=method(status,"isDreaming",boolean.class);
        expanded=method(status,"isExpanded",boolean.class);
        add=method(status,"addCallback",void.class,callback);
        remove=method(status,"removeCallback",void.class,callback);
        listener=Proxy.newProxyInstance(loader,new Class<?>[]{callback},(self,m,args)->{
            switch (m.getName()) {
                case "hashCode": return System.identityHashCode(self);
                case "equals": return self==args[0];
                case "toString": return "NativeIsland";
                case "onStateChanged": case "onDozingChanged": case "onDreamingChanged":
                case "onExpandedChanged": case "onStatePostChange":
                    if (changed!=null) changed.run();
            }
            return null;
        });
        spacing=new StatusSpacing(found,Protocol.reference());
    }
    public void listen(Runnable onChange) throws Exception { changed=onChange; add.invoke(state,listener); focus.listen(onChange); }
    public void unlisten() throws Exception { changed=null; try { focus.close(); } finally { remove.invoke(state,listener); } }
    public void lockedBounds(android.graphics.RectF dest) { spacing.hide(); panel.showLocked(dest); }
    public boolean keyguard() throws Exception {
        Context c=root.getContext();
        return (int)user.invoke(users)==0 && (int)mode.invoke(state)==1 &&
            !(boolean)dozing.invoke(state) && !(boolean)dreaming.invoke(state) &&
            c.getSystemService(PowerManager.class).isInteractive() &&
            c.getSystemService(KeyguardManager.class).isKeyguardLocked();
    }
    public boolean unlocked() throws Exception {
        return activeUser() && !(boolean)expanded.invoke(state);
    }
    public boolean passiveShade() throws Exception {
        return activeUser() && (boolean)expanded.invoke(state);
    }
    private boolean activeUser() throws Exception {
        Context c=root.getContext();
        return (int)user.invoke(users)==0 && (int)mode.invoke(state)==0 &&
            !(boolean)dozing.invoke(state) && !(boolean)dreaming.invoke(state) &&
            c.getSystemService(PowerManager.class).isInteractive() &&
            !c.getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    public boolean dismissAlarm(long due) {
        try {
            if (!unlocked() || due<=System.currentTimeMillis()) return false;
            AlarmManager.AlarmClockInfo clock=themed.getSystemService(AlarmManager.class).getNextAlarmClock();
            if (clock==null || clock.getTriggerTime()!=due || clock.getShowIntent()==null) return false;
            String owner=clock.getShowIntent().getCreatorPackage();
            if (owner==null) return false;
            Intent i=new Intent(android.provider.AlarmClock.ACTION_DISMISS_ALARM)
                .setPackage(owner).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(android.provider.AlarmClock.EXTRA_ALARM_SEARCH_MODE,android.provider.AlarmClock.ALARM_SEARCH_MODE_NEXT);
            if (i.resolveActivity(themed.getPackageManager())==null) return false;
            launch.invoke(starter,i,true,null,false);
            return true;
        } catch(Exception ignored) { return false; }
    }
    public void editing(boolean enabled) { panel.editing(enabled); }
    public boolean systemControl(int command,boolean timer) {
        try {
            if (!unlocked()) return false;
            if (command==Protocol.OUTPUT &&
                android.media.MediaRouter2.getInstance(themed).showSystemOutputSwitcher()) return true;
            String action=command==Protocol.OUTPUT ? android.provider.Settings.Panel.ACTION_VOLUME :
                    timer ? android.provider.AlarmClock.ACTION_SHOW_TIMERS : android.provider.AlarmClock.ACTION_SHOW_ALARMS;
            Intent i=new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (i.resolveActivity(themed.getPackageManager())==null) return false;
            launch.invoke(starter,i,true,null,false);
            return true;
        } catch(Exception ignored) { return false; }
    }
    public void open() throws Exception {
        Intent i=root.getContext().getPackageManager().getLaunchIntentForPackage(MediaFeed.PKG);
        if (i==null || i.getComponent()==null || !MediaFeed.PKG.equals(i.getComponent().getPackageName()))
            throw new IllegalStateException();
        Object animator=from.invoke(null,chip,null,2);
        if (animator==null) throw new IllegalStateException();
        launch.invoke(starter,i.setPackage(MediaFeed.PKG),true,animator,false);
    }
}
