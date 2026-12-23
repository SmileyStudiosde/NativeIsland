package de.nativeisland.diag;

import android.animation.*;
import android.app.*;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.lang.reflect.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** Installed only after explicit morph consent and verified host and signature checks. */
final class HomeMorph {
    private final Signatures paths;
    private final BooleanSupplier allowed;
    private final Runnable fail;
    private final IntConsumer log;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ArrayList<XC_MethodHook.Unhook> hooks=new ArrayList<>();
    private final Method create,workspace,target,alpha,widget,radius,update,cancel,add,end,top,mode;
    private final Field gesture,container,split,handoff,handles,targets,apps,task,taskId,leash,
        user,display,info,springStart,springTarget,track,stiffX,stiffY,dampX,dampY,stiffSize,
        runnerFactory,startRadius,crop;
    private volatile boolean closed;
    volatile Tune tune=Tune.DEFAULT;
    private volatile int playingUid;
    private Bitmap art;
    private int color;
    private Flight flight;
    private final Method startSpring,adjustVelocity;
    private int generation;
    private volatile Messenger status;
    private int session;
    private volatile FlightFrames frames;
    private void publish(Geometry g) {
        if (frames!=null) frames.publish(generation,g);
    }
    void route(int id,Messenger endpoint) {
        if (frames==null) try { frames=FlightFrames.writer(); } catch(LinkageError unsupported) { frames=null; }
        session=id;
        status=endpoint;
    }
    private void signal(int code) {
        Messenger to=status;
        if (to!=null) {
            Message m=Message.obtain(null,code,session,generation);
            if (code==Protocol.LANDED) m.getData().putLong("at",SystemClock.elapsedRealtimeNanos());
            if (code==Protocol.STREAM) m.getData().putLong("entry",flight.geometry.entryTime());
            if (code==Protocol.COMMIT) {
                if (frames!=null) m.getData().putParcelable("frames",frames.handle());
                m.getData().putParcelable("origin",new RectF(flight.start));
                m.getData().putFloatArray("tune",flight.geometry.tune.copy());
                m.getData().putParcelable("dest",new RectF(flight.dest));
            }
            try { to.send(m); }
            catch(RemoteException | RuntimeException ex) {
                if (code!=Protocol.COMMIT || frames==null) throw new IllegalStateException(ex);
                // Some ROMs reject descriptor transport. Retain the synchronized clock path.
                m.getData().remove("frames");
                try { to.send(m); } catch(RemoteException lost) { throw new IllegalStateException(lost); }
            }
        }
        log.accept(code);
    }
    void overlap(int serial) {
        ui.post(()->{
            if (!closed && flight!=null && !flight.landed && flight.streamSent && generation==serial) {
                flight.overlapAt=SystemClock.uptimeMillis();
                flight.view.covered=true;
                flight.view.invalidate();
            }
        });
    }
    void retire(int serial) {
        ui.post(()->{
            try {
                if (!closed && flight!=null && flight.landed && generation==serial) drop();
            } catch(Throwable ex) { fault(); }
        });
    }
    private static final class Flight {
        Object handler,factory,runner,spring;
        boolean starting,streamSent,contact;
        long overlapAt=-1;
        boolean selecting=true,redirected,inside,finished,landed;
        final IslandView view;
        final float dp;
        final RectF dest;
        RectF start;
        final Geometry geometry=new Geometry();
        float initialRadius;
        Flight(Object h,IslandView v,float d,RectF target) {
            handler=h; view=v; dp=d; dest=target;
        }
    }
    private static Field field(Class<?> owner,String name,Class<?> type) throws Exception {
        Field f=owner.getDeclaredField(name);
        if (f.getType()!=type || Modifier.isStatic(f.getModifiers())) throw new NoSuchFieldException(name);
        f.setAccessible(true);
        return f;
    }
    private static Class<?> type(ClassLoader loader,String suffix) throws Exception {
        return Class.forName(Signatures.ROOT+suffix,false,loader);
    }
    HomeMorph(Signatures s,ClassLoader loader,BooleanSupplier live,Runnable error,IntConsumer sink) throws Exception {
        paths=s; allowed=live; fail=error; log=sink;
        Class<?> base=s.target.getDeclaringClass(), abs=type(loader,"AbsSwipeUpHandler");
        Class<?> factory=type(loader,"SwipeUpAnimationLogic$HomeAnimationFactory");
        Class<?> runner=type(loader,"SwipeUpAnimationLogic$SpringAnimationRunner");
        Class<?> anim=type(loader,"util.RectFSpringAnim");
        Class<?> gs=type(loader,"GestureState"),tv=type(loader,"views.TaskView");
        Class<?> remote=Class.forName("android.view.RemoteAnimationTarget",false,loader);
        create=Signatures.require(s.launcher,"createHomeAnimationFactory",factory,
            List.class,long.class,boolean.class,boolean.class,remote,tv);
        workspace=s.launcher.getDeclaredMethod("findWorkspaceView",List.class,tv);
        if (workspace.getReturnType()!=View.class || !Modifier.isPrivate(workspace.getModifiers()))
            throw new NoSuchMethodException("workspace");
        target=Signatures.require(factory,"getWindowTargetRect",RectF.class);
        alpha=Signatures.require(factory,"getWindowAlpha",float.class,float.class);
        widget=Signatures.require(factory,"isWidget",boolean.class);
        radius=Signatures.require(factory,"getWindowCornerRadius",float.class,float.class);
        update=Signatures.require(runner,"onUpdate",void.class,RectF.class,float.class);
        cancel=Signatures.require(runner,"onCancel",void.class);
        add=Signatures.require(anim,"addAnimatorListener",void.class,Animator.AnimatorListener.class);
        end=Signatures.require(gs,"getEndTarget",type(loader,"GestureState$GestureEndTarget"));
        top=Signatures.require(gs,"getTopRunningTaskId",int.class);
        gesture=field(base,"mGestureState",gs);
        container=field(abs,"mContainer",Context.class);
        split=field(base,"mIsSwipeForSplit",boolean.class);
        handoff=field(abs,"mHandOffAnimationToHome",boolean.class);
        handles=field(base,"mRemoteTargetHandles",Array.newInstance(type(loader,"RemoteTargetGluer$RemoteTargetHandle"),0).getClass());
        targets=field(abs,"mRecentsAnimationTargets",type(loader,"RecentsAnimationTargets"));
        apps=field(type(loader,"RemoteAnimationTargets"),"apps",Array.newInstance(remote,0).getClass());
        task=field(remote,"taskInfo",ActivityManager.RunningTaskInfo.class);
        taskId=field(remote,"taskId",int.class);
        leash=field(remote,"leash",SurfaceControl.class);
        Class<?> ti=TaskInfo.class;
        mode=ti.getMethod("getWindowingMode");
        user=field(ti,"userId",int.class);
        display=field(ti,"displayId",int.class);
        info=field(ti,"topActivityInfo",ActivityInfo.class);
        startSpring=Signatures.require(anim,"start",void.class,Context.class,
            Class.forName("com.android.launcher3.DeviceProfile",false,loader),PointF.class);
        adjustVelocity=anim.getDeclaredMethod("adjustVelocity",float.class,long.class,long.class,float.class);
        if (adjustVelocity.getReturnType()!=float.class || !Modifier.isStatic(adjustVelocity.getModifiers())
                || !Modifier.isPrivate(adjustVelocity.getModifiers())) throw new NoSuchMethodException("velocity");
        springStart=field(anim,"mStartRect",RectF.class);
        springTarget=field(anim,"mTargetRect",RectF.class);
        track=field(anim,"mTracking",int.class);
        stiffX=field(anim,"mStiffnessX",float.class);
        stiffY=field(anim,"mStiffnessY",float.class);
        dampX=field(anim,"mDampingX",float.class);
        dampY=field(anim,"mDampingY",float.class);
        stiffSize=field(anim,"mRectStiffness",float.class);
        runnerFactory=field(runner,"mAnimationFactory",factory);
        startRadius=field(runner,"mStartRadius",float.class);
        crop=field(runner,"mCropRectF",RectF.class);
    }
    private interface Step { void run(XC_MethodHook.MethodHookParam p) throws Throwable; }
    private void hook(Method method,Step before,Step after) {
        XC_MethodHook.Unhook handle=XposedBridge.hookMethod(method,new XC_MethodHook() {
            private void safe(Step action,MethodHookParam p) {
                try {
                    if (action==null || closed || Looper.myLooper()!=Looper.getMainLooper() || !allowed.getAsBoolean()) return;
                    if (p.hasThrowable()) { if (flight!=null) fault(); return; }
                    action.run(p);
                } catch(Throwable ex) { fault(); }
            }
            @Override protected void beforeHookedMethod(MethodHookParam p) { safe(before,p); }
            @Override protected void afterHookedMethod(MethodHookParam p) { safe(after,p); }
        });
        if (handle==null) throw new IllegalStateException();
        hooks.add(handle);
    }
    void install() {
        // Only between entry and return of the exact selected spring on the UI thread.
        hook(adjustVelocity,null,p->{
            Flight f=flight;
            if (f!=null && f.starting) p.setResult(Impulse.noFloor((float)p.args[0],(float)p.getResult()));
        });
        hook(startSpring,p->{
            Flight f=flight;
            if (f==null || f.spring!=p.thisObject || f.finished || f.starting) return;
            PointF raw=(PointF)p.args[2];
            Tune t=f.geometry.tune;
            p.args[2]=new PointF(
                Impulse.scaled(raw.x,f.start.centerX()-f.dest.centerX(),f.dp,t),
                Impulse.scaled(raw.y,f.start.top-f.dest.top,f.dp,t));
            f.starting=true;
        },p->{ if (flight!=null && flight.spring==p.thisObject) flight.starting=false; });
        hook(workspace,null,p->{
            Flight f=flight;
            if (f!=null && f.selecting && p.thisObject==f.handler && playingUid>0)
                p.setResult(null); // select the launcher's ordinary no-workspace factory
        });
        hook(target,null,p->{
            Flight f=flight;
            if (f!=null && !f.finished && f.factory==p.thisObject && playingUid>0 && !f.view.removed) {
                p.setResult(new RectF(f.dest));
                f.redirected=true;
            }
        });
        hook(update,p->{
            Flight f=flight;
            if (f==null || f.finished || f.start==null || f.view.removed) return;
            if (f.runner==null) {
                if (runnerFactory.get(p.thisObject)!=f.factory) return;
                f.runner=p.thisObject;
                RectF source=(RectF)crop.get(f.runner);
                if (source.width()<=0 || source.height()<source.width()) { drop(); return; }
                f.initialRadius=startRadius.getFloat(f.runner)*f.start.width()/source.width();
            }
            if (f.runner!=p.thisObject) return;
            Geometry g=f.geometry;
            g.frame(f.start,f.dest,(RectF)p.args[0],(float)p.args[1],f.initialRadius,f.dp,f.view.painted);
            if (!f.streamSent && g.entryTime()>=0 && status!=null) {
                f.streamSent=true;
                signal(Protocol.STREAM);
            }
            if (!(g.rect.width()>0 && g.rect.height()>0 && Float.isFinite(g.radius)
                 && Float.isFinite(g.rect.centerX()) && Float.isFinite(g.rect.centerY()))) throw new IllegalStateException();
            publish(g);
            if (!f.contact && !g.tune.stream() && g.progress>=.83f && status!=null) {
                f.contact=true;
                signal(Protocol.CONTACT);
            }
            f.view.show(g.rect,g.radius,g.backing,g.content);
            p.args[0]=g.rect;
            f.inside=true;
        },p->{ if (flight!=null && flight.runner==p.thisObject) flight.inside=false; });
        // Use the host's aspect-preserving, center-cropped transform only inside our runner.
        hook(widget,null,p->{ if (inside(p.thisObject)) p.setResult(true); });
        hook(radius,null,p->{ if (inside(p.thisObject)) p.setResult(flight.geometry.radius); });
        hook(alpha,null,p->{
            if (!inside(p.thisObject)) return;
            Flight f=flight;
            long elapsed=f.overlapAt<0 ? -1 : SystemClock.uptimeMillis()-f.overlapAt;
            p.setResult(Geometry.surfaceAlpha(f.geometry.alpha,status!=null && f.geometry.tune.stream(),elapsed));
        });
        hook(cancel,p->{ if (flight!=null && runnerFactory.get(p.thisObject)==flight.factory) drop(); },null);
        hook(create,p->{
            if (flight!=null) drop();
            if (playingUid<=0 || !paths.launcher.isInstance(p.thisObject)) return;
            flight=select(p.thisObject,p.args);
            if (flight==null) log.accept(Protocol.SKIP);
        },p->{
            Flight f=flight;
            if (f==null || f.handler!=p.thisObject || !f.selecting) return;
            f.selecting=false;
            if (playingUid<=0 || !paths.fallback.isInstance(p.getResult())) { log.accept(Protocol.NO_TARGET); drop(); return; }
            f.factory=p.getResult();
        });
    }
    private boolean inside(Object factory) {
        return flight!=null && flight.inside && flight.factory==factory;
    }
    private Flight select(Object handler,Object[] args) throws Exception {
        Object t=args[4], state=gesture.get(handler), group=targets.get(handler);
        if (t==null || group==null || state==null || args[5]!=null || (boolean)args[2] || (boolean)args[3] ||
            split.getBoolean(handler) || handoff.getBoolean(handler) || Array.getLength(handles.get(handler))!=1) return null;
        Object[] list=(Object[])apps.get(group);
        if (list.length!=1 || list[0]!=t) return null;
        TaskInfo data=(TaskInfo)task.get(t);
        if (data==null || data.topActivity==null || data.baseActivity==null || data.taskId!=taskId.getInt(t)) return null;
        ActivityInfo a=(ActivityInfo)info.get(data);
        Object e=end.invoke(state);
        if (a==null || a.applicationInfo==null || !(e instanceof Enum<?> goal) ||
            !Geometry.accepts(true,playingUid,a.applicationInfo.uid,(int)top.invoke(state),data.taskId,
            display.getInt(data),user.getInt(data),(int)mode.invoke(data),data.baseActivity.getPackageName(),
            data.topActivity.getPackageName(),goal.name())) return null;
        SurfaceControl surface=(SurfaceControl)leash.get(t);
        if (surface==null || !surface.isValid() || !(container.get(handler) instanceof Activity activity) ||
            activity.isFinishing() || activity.isDestroyed() || activity.isInMultiWindowMode() ||
            !ValueAnimator.areAnimatorsEnabled()) return null;
        if (!(activity.getWindow().getDecorView() instanceof ViewGroup root) || !root.isAttachedToWindow() ||
            !root.isLaidOut() || root.getDisplay()==null || root.getDisplay().getDisplayId()!=0 ||
            root.getDisplay().getRotation()!=Surface.ROTATION_0 || root.getHeight()<=root.getWidth()) return null;
        float dp=root.getResources().getDisplayMetrics().density;
        int[] origin=new int[2]; root.getLocationOnScreen(origin);
        if (origin[0]!=0 || origin[1]!=0) return null;
        Tune settings=tune;
        WindowMetrics metrics=activity.getWindowManager().getMaximumWindowMetrics();
        if (metrics.getBounds().width()!=root.getWidth()) return null;
        RectF dest=Geometry.displayTarget(metrics.getWindowInsets(),root.getDisplay().getCutout(),
                root.getWidth(),dp,settings);
        if (dest==null) return null;
        IslandView view=new IslandView(root,dp,this::fault);
        Flight f=new Flight(handler,view,dp,dest);
        f.geometry.tune=settings;
        f.geometry.paced=true;
        view.motion=f.geometry;
        view.tune=settings;
        view.artwork(art,color);
        try { view.attach(); } catch(RuntimeException ex) { view.remove(); throw ex; }
        return f;
    }
    void created(Object handler,Object factory,Object result) {
        if (closed || Looper.myLooper()!=Looper.getMainLooper()) return;
        Flight f=flight;
        if (f==null || f.handler!=handler || f.factory!=factory || f.start!=null) return;
        try {
            if (!f.redirected || !(result instanceof Object[] items) || items.length!=1 || items[0]==null) {
                log.accept(Protocol.NO_TARGET); drop(); return;
            }
            Object spring=items[0];
            if (track.getInt(spring)!=0 || !f.dest.equals(springTarget.get(spring))) { log.accept(Protocol.NO_TARGET); drop(); return; }
            f.spring=spring;
            f.start=new RectF((RectF)springStart.get(spring));
            add.invoke(spring,new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animator) {
                    try {
                        if (flight!=f || closed) return;
                        if (!allowed.getAsBoolean() || playingUid<=0 || f.view.removed) { drop(); return; }
                        if (!f.view.painted) log.accept(Protocol.NO_DRAW);
                        f.finished=true;
                        f.spring=null; f.runner=null; f.handler=null; f.factory=null;
                        // Release the native spring immediately. Finish only the existing
                        // contour pulse, then transfer the exact stationary rectangle.
                        new Choreographer.FrameCallback() {
                            @Override public void doFrame(long frameTimeNanos) {
                                try {
                                    if (closed || flight!=f || f.landed) return;
                                    if (playingUid<=0 || !allowed.getAsBoolean() || f.view.removed) { drop(); return; }
                                    Geometry g=f.geometry;
                                    if (f.view.isAttachedToWindow() && f.view.getWindowVisibility()==View.VISIBLE &&
                                            g.finish(f.start,f.dest,f.initialRadius,f.dp)) {
                                        publish(g);
                                        if (!f.view.covered) f.view.show(g.rect,g.radius,1,g.content);
                                        Choreographer.getInstance().postFrameCallback(this);
                                        return;
                                    }
                                    f.view.covered=false;
                                    f.view.landed(f.dest);
                                    f.landed=true;
                                    signal(Protocol.LANDED);
                                } catch(Throwable ex) { fault(); }
                            }
                        }.doFrame(0);
                    } catch(Throwable ex) { fault(); }
                }
            });
            stiffX.setFloat(spring,f.geometry.tune.stiffness()); stiffY.setFloat(spring,f.geometry.tune.stiffness());
            stiffSize.setFloat(spring,f.geometry.tune.stiffness());
            dampX.setFloat(spring,f.geometry.tune.get(2)); dampY.setFloat(spring,f.geometry.tune.get(2));
            generation++;
            signal(Protocol.COMMIT);
        } catch(Throwable ex) { fault(); }
    }

    void media(Message m) {
        int uid=m.arg2==1 ? m.getData().getInt("uid",0) : 0;
        Bitmap image=uid>0?m.getData().getParcelable("art",Bitmap.class):null;
        int tint=IslandView.accent(image);
        if (uid<=0) playingUid=0;
        ui.post(()->{
            try {
                if (closed) return;
                art=image; color=tint; playingUid=uid;
                log.accept(uid<=0?Protocol.SILENT:image==null?Protocol.MUSIC:Protocol.ART);
                if (uid<=0) drop();
                else if (flight!=null) flight.view.artwork(art,color);
            } catch(Throwable ex) { fault(); }
        });
    }
    private void drop() {
        Flight f=flight; flight=null;
        if (f!=null) {
            try { if ((f.spring!=null || f.finished) && !f.landed && !closed) signal(Protocol.CANCEL); }
            finally { f.view.remove(); }
        }
    }
    private void fault() {
        if (closed) return;
        closed=true;
        try { drop(); } catch(Throwable ignored) {}
        try { fail.run(); } catch(Throwable ignored) {}
    }
    boolean close() {
        closed=true;
        playingUid=0;
        ui.post(()->{ try { drop(); art=null; if (frames!=null) { frames.close(); frames=null; } } catch(Throwable ignored) {} });
        boolean ok=true;
        for (XC_MethodHook.Unhook h:hooks) try { h.unhook(); } catch(Throwable ex) { ok=false; }
        hooks.clear();
        return ok;
    }
}
