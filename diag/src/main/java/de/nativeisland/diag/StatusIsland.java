package de.nativeisland.diag;

import android.animation.*;
import android.content.*;
import android.database.ContentObserver;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.session.PlaybackState;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import java.util.function.BiConsumer;

/** Session-scoped SystemUI panel, exclusively on the main looper. */
final class StatusIsland {
    private static final String ROM="status_bar_show_dynamic_island";
    private final Handler main=new Handler(Looper.getMainLooper());
    private final StatusHost host;
    private final FrameLayout root,chip;
    private final IslandView face,upper;
    private final LiquidContainer liquid;
    private final EventBadge badge;
    private Bundle notice=Bundle.EMPTY;
    interface Commands { void send(int token,int index,int value,String text); }
    Commands commands=(token,index,value,text)->{};
    private boolean reading,redacted;
    private final Runnable finishNotice=()->safe(()->{ reading=false; render(); });
    private final Runnable foldNotice=()->safe(this::foldCard);
    private final GradientDrawable background=new GradientDrawable();
    private final Handoff flight=new Handoff();
    private final Context app;
    private final float dp;
    private final Runnable failed;
    private final BiConsumer<Integer,Integer> event;
    private Tune tune=Tune.DEFAULT;
    private PlayerPanel panel;
    private Bundle media=Bundle.EMPTY;
    private Bitmap art;
    private int accent,generation,pending,press;
    private long pauseUntil,landedAt;
    long elapsed;
    private Tune arrival;
    private RectF target;
    private float downX,downY;
    private boolean moved,horizontal,held;
    private int downGeneration;
    private boolean firstFrame,leaving,playerHidden,closing,revealPending;
    private float expansion;
    private ValueAnimator animator,launchAnimator;
    private RectF compact;
    private final Runnable fold=()->safe(this::collapse);
    private final Runnable reveal=()->safe(()->{ revealPending=false; render(); });
    private boolean playing,closed,opening,obscured,screenOff;
    private interface Step { void run() throws Exception; }
    private void safe(Step step) {
        if (closed) return;
        try { step.run(); } catch(Throwable ex) { failed.run(); }
    }
    private final Runnable refresh=()->safe(this::render);
    private final Runnable timeout=()->safe(()->{ if (flight.flying()) throw new IllegalStateException(); });
    private final Runnable expirePanel=()->safe(()->{ if (!playing) collapse(); });
    private final View.OnLayoutChangeListener resized=(v,l,t,r,b,ol,ot,or,ob)->main.post(refresh);
    private final View.OnAttachStateChangeListener attachListener=new View.OnAttachStateChangeListener() {
        public void onViewAttachedToWindow(View v) { main.post(refresh); }
        public void onViewDetachedFromWindow(View v) { main.post(()->safe(()->{throw new IllegalStateException();})); }
    };
    private final ContentObserver rom=new ContentObserver(main) {
        @Override public void onChange(boolean self) { refresh.run(); }
    };
    private final ComponentCallbacks config=new ComponentCallbacks() {
        public void onConfigurationChanged(android.content.res.Configuration c) { main.post(refresh); }
        public void onLowMemory() {}
    };
    private final BroadcastReceiver screen=new BroadcastReceiver() {
        @Override public void onReceive(Context c,Intent i) {
            safe(()->{
                if ("android.intent.action.USER_SWITCHED".equals(i.getAction())) throw new IllegalStateException();
                screenOff=Intent.ACTION_SCREEN_OFF.equals(i.getAction());
                if (screenOff) hide();
                else render();
            });
        }
    };
    StatusIsland(StatusHost host,BiConsumer<Integer,Integer> event,Runnable failed) throws Exception {
        this.event=event; this.failed=failed;
        this.host=host;
        root=host.root(); chip=host.chip();
        app=root.getContext().getApplicationContext();
        dp=root.getResources().getDisplayMetrics().density;
        badge=new EventBadge(chip.getContext(),dp,code->safe(()->badgeTap(code)),failed);
        badge.cardTap=(index,value,text)->safe(()->card(index,value,text));
        liquid=new LiquidContainer(chip.getContext(),dp,failed);
        upper=new IslandView(root,dp,failed);
        upper.setVisibility(View.GONE);
        face=new IslandView(root,dp,failed); face.inBar=true;
        face.setLayerType(View.LAYER_TYPE_HARDWARE,null);
    }
    void attach() throws Exception {
        if (romActive()) throw new IllegalStateException();
        chip.setVisibility(View.INVISIBLE);
        background.setColor(Color.TRANSPARENT);
        chip.setBackground(background);
        chip.setContentDescription("Mediensteuerung · Gedrückt halten für Spotify");
        chip.addView(liquid,new FrameLayout.LayoutParams(-1,-1));
        chip.addView(badge,new FrameLayout.LayoutParams(-1,-1));
        liquid.addView(face,new FrameLayout.LayoutParams(1,1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        chip.setOnClickListener(v->safe(()->{ if (panel==null) expand(); else foldByTouch(); }));
        chip.setOnLongClickListener(v->{held=true; safe(this::launchPlayer); return true;});
        root.setOnTouchListener((v,e)->{
            if (e.getActionMasked()==MotionEvent.ACTION_OUTSIDE || e.getActionMasked()==MotionEvent.ACTION_DOWN)
                safe(()->{ if (reading) closeCardByTouch(); else foldByTouch(); });
            return false;
        });
        chip.setOnTouchListener((v,e)->{
            try { return touch(e); }
            catch(Throwable ex) { failed.run(); return true; }
        });
        root.addView(chip,new FrameLayout.LayoutParams(1,1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        root.addView(upper,new FrameLayout.LayoutParams(-1,-1));
        root.addOnLayoutChangeListener(resized);
        root.addOnAttachStateChangeListener(attachListener);
        host.attach();
        host.listen(()->main.post(refresh));
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction("android.intent.action.USER_SWITCHED");
        app.registerComponentCallbacks(config);
        app.registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);
        app.getContentResolver().registerContentObserver(Settings.System.getUriFor(ROM),false,rom);
        render();
    }
    private boolean romActive() {
        return Settings.System.getInt(app.getContentResolver(),ROM,0)!=0;
    }
    void receive(Message m) throws Exception {
        if (closed) return;
        switch(m.what) {
            case Protocol.EVENT -> {
                Bundle next=m.getData();
                if (notice.getInt("identity")!=next.getInt("identity") ||
                        !next.containsKey("type") || !notice.getString("type","").equals(next.getString("type",""))) {
                    reading=false;
                    main.removeCallbacks(finishNotice);
                    main.removeCallbacks(foldNotice);
                }
                boolean merge=hasEvent() && !next.containsKey("type") && playing && !redacted &&
                    !flight.flying() && panel==null && !opening && badge.getVisibility()==View.VISIBLE;
                notice=next;
                if (next.getBoolean("open") && panel==null && !opening && !flight.flying() &&
                    host.unlocked() && hasEvent()) openCard();
                if (merge && badge.merge()) { main.postDelayed(refresh,185); return; }
            }
            case Protocol.SETTINGS -> {
                dismiss();
                if (!flight.flying() && flight.waiting()==0) target=null;
                tune=new Tune(m.getData().getFloatArray("tune"));
            }
            case Protocol.MEDIA -> {
                media=m.getData();
                if (generation!=media.getInt("generation")) dismiss();
                generation=media.getInt("generation");
                playing=media.getInt("state")==PlaybackState.STATE_PLAYING && media.getInt("uid")>0;
                art=playing?media.getParcelable("art",Bitmap.class):null;
                accent=IslandView.accent(art);
                if (playing && pauseUntil>0 && SystemClock.uptimeMillis()>=pauseUntil) pauseUntil=0;
            }
            case Protocol.COMMIT -> {
                if (!flight.start(m.arg2)) return;
                cancelReveal();
                arrival=new Tune(m.getData().getFloatArray("tune"));
                target=m.getData().getParcelable("dest",RectF.class);
                if (target==null || !Float.isFinite(target.centerX()) || !Float.isFinite(target.centerY()) ||
                        !(target.width()>0 && target.width()<=212*dp && target.height()>0 && target.height()<=50*dp) ||
                        target.left<0 || target.top<0 || target.bottom>210*dp || target.right>host.displayWidth())
                    throw new IllegalArgumentException();
                upper.unstage();
                RectF from=m.getData().getParcelable("origin",RectF.class);
                if (from!=null && playing &&
                        from.width()>0 && from.width()<=host.displayWidth()*2 && from.height()>0 &&
                        from.height()<host.displayWidth()*5 && Float.isFinite(from.centerY()) &&
                        position(true)!=null) {
                    hideChip(true); dismiss();
                    int serial=m.arg2;
                    upper.stage(from,target,arrival);
                    upper.firstSample=()->main.post(()->safe(()->{
                        if (flight.matches(serial)) event.accept(Protocol.LIVE,serial);
                    }));
                    upper.live(serial,m.getData().getParcelable("frames",SharedMemory.class));
                    upper.artwork(art,accent);
                    host.showFlight(target);
                    upper.setVisibility(View.VISIBLE);
                    upper.getViewTreeObserver().registerFrameCommitCallback(()->main.post(()->safe(()->{
                        if (flight.matches(serial) && upper.painted && upper.isShown() &&
                            upper.getWidth()==host.displayWidth()) event.accept(Protocol.TOP_READY,serial);
                    })));
                } else host.park(target);
                size(chip,(int)target.width(),(int)target.height());
                size(face,(int)target.width(),(int)target.height());
                main.removeCallbacks(timeout); main.postDelayed(timeout,6500);
            }
            case Protocol.CONTACT -> {
                if (flight.matches(m.arg2) && upper.motion!=null) upper.contact();
                return;
            }
            case Protocol.STREAM -> {
                if (!flight.matches(m.arg2) || upper.motion==null || upper.motion.entryTime()>=0) return;
                long stamp=m.getData().getLong("entry",-1),now=SystemClock.uptimeMillis();
                if (stamp<0 || stamp>now || now-stamp>1500) return;
                upper.motion.startAt(stamp);
                awaitBridge(m.arg2,0);
                return;
            }
            case Protocol.LANDED,Protocol.CANCEL -> {
                if (!flight.end(m.arg2,m.what==Protocol.LANDED)) return;
                upper.unstage();
                if (m.what==Protocol.CANCEL) { target=null; host.hide(); }
                landedAt=m.getData().getLong("at");
                if (!flight.flying()) main.removeCallbacks(timeout);
            }
            default -> { return; }
        }
        render();
    }
    // A portal-only frame cannot qualify. Register the next callback after the
    // preceding commit, so two draws batched into one submission count only once.
    private void awaitBridge(int serial,int count) {
        long before=upper.bridgeDraws;
        upper.getViewTreeObserver().registerFrameCommitCallback(()->main.post(()->safe(()->{
            if (!flight.matches(serial) || upper.motion==null || !playing || !upper.isShown()
                || upper.getWidth()!=host.displayWidth() || position(true)==null) return;
            int done=upper.bridgeDraws>before ? count+1 : 0;
            if (done==2) {
                upper.overlapAt=SystemClock.uptimeMillis();
                upper.invalidate();
                event.accept(Protocol.OVERLAP,serial);
            }
            else if (SystemClock.uptimeMillis()-upper.motion.entryTime()<450)
                awaitBridge(serial,done);
        })));
        upper.invalidate();
    }
    private Tune appearance() { return flight.waiting()>0 ? arrival:tune; }
    private RectF position() throws Exception { return position(false); }
    // A visible shade permits passive stream rendering only, never input or previews.
    private RectF position(boolean passive) throws Exception {
        if (screenOff || romActive() || !root.isAttachedToWindow() ||
                root.getDisplay()==null || root.getDisplay().getRotation()!=Surface.ROTATION_0 ||
                !(passive ? host.unlocked() || host.passiveShade() : host.unlocked())) return null;
        RectF dest=host.position(dp,appearance());
        if (dest==null) return null;
        // Preserve the launcher position across small differences in cutout rounding.
        if (target!=null && Math.abs(dest.centerX()-target.centerX())<=16*dp &&
                Math.abs(dest.centerY()-target.centerY())<=16*dp &&
                Math.abs(dest.width()-target.width())<=1 && Math.abs(dest.height()-target.height())<=1)
            return target;
        return dest;
    }
    private boolean touch(MotionEvent e) throws Exception {
        if (opening) return true;
        if (panel!=null) return false;
        int action=e.getActionMasked();
        if (action==MotionEvent.ACTION_DOWN) {
            downGeneration=generation;
            downX=e.getRawX(); downY=e.getRawY();
            moved=horizontal=held=false;
            return false;
        }
        if (held || action==MotionEvent.ACTION_CANCEL) {
            liquid.drag(0); return false;
        }
        float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
        int slop=ViewConfiguration.get(chip.getContext()).getScaledTouchSlop();
        if (!moved && (e.getPointerCount()>1 || Math.hypot(dx,dy)>slop)) {
            moved=true;
            horizontal=Math.abs(dx)>Math.abs(dy)*1.5f;
            MotionEvent cancel=MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            try { chip.onTouchEvent(cancel); } finally { cancel.recycle(); }
        }
        if (e.getPointerCount()>1) horizontal=false;
        if (moved && horizontal) liquid.drag(dx/(80*dp));
        if (action==MotionEvent.ACTION_UP || !horizontal) liquid.drag(0);
        if (moved && horizontal && action==MotionEvent.ACTION_UP && Math.abs(dx)>=Math.max(28*dp,slop*2f)
                && Math.abs(dx)>1.5f*Math.abs(dy) && downGeneration==generation &&
                !opening && panel==null && interactive()) {
            int code=dx<0?Protocol.NEXT:Protocol.PREV;
            if (PlayerPanel.supports(code,media.getLong("actions"),true)) {
                liquid.recoil(Math.signum(dx));
                event.accept(code,generation);
            }
        }
        return moved;
    }
    private void cancelReveal() {
        main.removeCallbacks(reveal); revealPending=false;
    }
    private void suppressPlayer() {
        cancelReveal();
        playerHidden=true;
        if (opening || leaving || chip.getVisibility()!=View.VISIBLE) return;
        if (panel!=null) { collapse(); return; }
        dismiss();
        leaving=true;
        int token=++press;
        chip.animate().cancel();
        chip.animate().alpha(0).scaleX(.82f).scaleY(.75f).setDuration(210)
            .setInterpolator(new android.view.animation.AnticipateInterpolator(1.1f))
            .withEndAction(()->safe(()->{ if (token==press && leaving) { hideChip(); render(); } })).start();
    }
    private boolean hasEvent() { return notice.containsKey("type"); }
    private void pulse(boolean expanding) {
        if (tune.get(21)==0 || redacted || screenOff) return;
        try {
            chip.performHapticFeedback(expanding ? HapticFeedbackConstants.CONFIRM
                                                : HapticFeedbackConstants.CLOCK_TICK);
        } catch (RuntimeException unavailable) { /* Feedback is optional on custom ROMs. */ }
    }
    private void foldByTouch() {
        if (panel!=null && !closing) pulse(false);
        collapse();
    }
    private void closeCardByTouch() {
        if (reading && !main.hasCallbacks(finishNotice)) pulse(false);
        foldCard();
    }
    private void openCard() {
        if (!reading) pulse(true);
        reading=true;
        main.removeCallbacks(finishNotice);
        extendCard(9000);
    }
    private void extendCard(int ms) {
        main.removeCallbacks(foldNotice);
        main.postDelayed(foldNotice,ms);
        commands.send(notice.getInt("token"),Protocol.KEEP,ms+500,null);
    }
    private void foldCard() {
        if (!reading) return;
        main.removeCallbacks(foldNotice); main.removeCallbacks(finishNotice);
        host.editing(false);
        badge.fold();
        main.postDelayed(finishNotice,170);
    }
    private void badgeTap(int code) throws Exception {
        if (redacted || !hasEvent() || !host.unlocked() || position()==null || opening || flight.flying()) return;
        if (reading) closeCardByTouch();
        else { openCard(); render(); }
    }
    private void card(int index,int value,String text) throws Exception {
        if (index==EventCard.EDIT && value==0) { host.editing(false); return; }
        if (redacted || !hasEvent() || !host.unlocked() || position()==null || opening || flight.flying()
                || panel!=null || badge.getVisibility()!=View.VISIBLE) return;
        int token=notice.getInt("token");
        if (!reading) {
            if (index==Protocol.SELECT) commands.send(token,index,value,null);
            return;
        }
        if (index==EventCard.FOLD) { closeCardByTouch(); return; }
        if (index==EventCard.DISMISS) { event.accept(Protocol.DISMISS,token); return; }
        if (index==EventCard.EDIT) {
            if ("SMART".equals(notice.getString("type")) && notice.getInt("reply",-1)>=0) {
                host.editing(true); extendCard(59000);
            }
            return;
        }
        if (index==Protocol.ALARM_OFF && "ALARM".equals(notice.getString("type"))) {
            if (host.dismissAlarm(notice.getLong("time")) || host.systemControl(Protocol.CLOCK,false)) foldCard();
            return;
        }
        if (index==Protocol.OUTPUT || index==Protocol.CLOCK) {
            if (host.systemControl(index,"TIMER".equals(notice.getString("type")))) foldCard();
            return;
        }
        extendCard(9000);
        if (index>=0 || index==Protocol.LEVEL) commands.send(token,index,value,text);
    }
    private void badgeFrame(RectF dest,boolean split,boolean locked) {
        int base=(int)dest.height(),width=(int)dest.width();
        int header=split?base:0;
        int height=split?base+Math.round(dp*43):base;
        if (!locked && !reading && notice.getInt("count")>1) height+=Math.round(dp*40);
        if (reading && !locked) {
            width=Math.max(width,Math.min(Math.round(370*dp),
                2*(int)Math.min(dest.centerX(),host.displayWidth()-dest.centerX())-Math.round(16*dp)));
            width-=((width-(int)dest.width())&1);
            height=header+Math.round(dp*(split?219:212));
        }
        RectF frame=new RectF(dest.centerX()-width/2f,dest.top,dest.centerX()+width/2f,dest.top+height);
        size(chip,width,height);
        if (!split) {
            liquid.setVisibility(View.INVISIBLE);
            chip.setVisibility(View.VISIBLE);
            chip.setAlpha(1);
        }
        badge.anchor(dest.width(),tune.get(19));
        badge.bind(notice,header,split,reading && !locked,locked,locked?notice.getInt("lock"):365);
        if (locked) host.lockedBounds(frame);
        else if (reading) host.showNotice(frame);
        else host.show(frame);
    }
    private boolean lockFrame() throws Exception {
        if (screenOff || romActive() || notice.getInt("lock")==0 || (!playing && !hasEvent()) ||
            !root.isAttachedToWindow() || root.getDisplay()==null || root.getDisplay().getRotation()!=Surface.ROTATION_0 ||
            !host.keyguard()) return false;
        RectF dest=host.position(dp,tune);
        if (dest==null) return false;
        if (!redacted) { hide(); redacted=true; }
        reading=false; badgeFrame(dest,false,true);
        return true;
    }
    private void render() throws Exception {
        if (!playing && flight.waiting()>0) flight.discard();
        if (flight.flying()) {
            if (upper.motion!=null && playing && position(true)!=null) {
                if (upper.getVisibility()==View.VISIBLE) upper.artwork(art,accent);
                return;
            }
            upper.unstage(); hide(); return;
        }
        if (!playing && panel==null && !hasEvent()) { hide(); return; }
        if (lockFrame()) return;
        boolean unlock=redacted;
        if (redacted) { redacted=false; hide(); }
        boolean passive=playing && host.passiveShade();
        RectF dest=position(passive);
        if (dest==null) {
            hide();
            if (!obscured && playing) event.accept(Protocol.HIDDEN,0);
            obscured=true; return;
        }
        obscured=false;
        boolean foreground=host.playerInFront();
        if (passive) {
            if (foreground && flight.waiting()==0) { hide(); return; }
            if (reading || panel!=null || opening || leaving) { hideChip(true); dismiss(); }
            cancelReveal();
            playerHidden=false;
        }
        if (!passive && hasEvent() && (!playing || foreground) && panel==null && !opening && flight.waiting()==0) {
            if (leaving) { hideChip(); }
            cancelReveal(); playerHidden=foreground;
            badgeFrame(dest,false,false);
            return;
        }
        if (!passive && foreground && flight.waiting()==0) {
            badge.clear(); suppressPlayer();
            if (playing && !opening && !leaving &&
                    chip.getVisibility()!=View.VISIBLE) host.warmFlight(dest);
            return;
        }
        if (leaving) {
            ++press; leaving=false; chip.animate().cancel();
            chip.setScaleX(1); chip.setScaleY(1);
        }
        if (playerHidden && flight.waiting()==0 && chip.getVisibility()!=View.VISIBLE) {
            playerHidden=false;
            revealPending=true;
            main.postDelayed(reveal,100);
        }
        if (flight.waiting()>0) cancelReveal();
        if (revealPending) return;
        playerHidden=false;
        if (!playing && !(panel!=null && media.getInt("state")==PlaybackState.STATE_PAUSED &&
                (closing || SystemClock.uptimeMillis()<pauseUntil))) { hide(); return; }
        int w=Math.round(dest.width()),h=Math.round(dest.height());
        Tune settings=appearance();
        if (panel!=null && !dest.equals(compact)) dismiss();
        compact=dest;
        if (panel!=null) {
            if (playing) {
                face.artwork(art,accent);
                liquid.surface(settings,face.accent);
            }
            panel.update(media,art,playing,accent);
            return;
        }
        liquid.setVisibility(View.VISIBLE);
        size(face,w,h);
        if (!passive && hasEvent() && flight.waiting()==0 && !opening) badgeFrame(dest,true,false);
        else {
            badge.clear();
            size(chip,w,h);
            if (passive) host.lockedBounds(dest); else host.show(dest);
        }
        chip.setAlpha(1f);
        float r=Math.min(h*.5f,settings.get(8)*dp);
        background.setCornerRadius(r);
        face.tune=settings;
        face.artwork(art,accent);
        face.show(new RectF(0,0,w,h),r,1,1);
        liquid.surface(settings,face.accent);
        liquid.bounds(w,h,r,0);
        if (!opening) background.setColor(Color.TRANSPARENT);
        chip.setVisibility(View.VISIBLE);
        if (unlock) {
            chip.setScaleX(.77f); chip.setScaleY(.8f);
            chip.animate().scaleX(1).scaleY(1).setDuration(notice.getInt("lock",300))
                .setInterpolator(new OvershootInterpolator(1.3f)).start();
        }
        int n=flight.waiting();
        if (!firstFrame) {
            firstFrame=true;
            chip.getViewTreeObserver().registerFrameCommitCallback(()->main.post(()->safe(()->{
                if (playing && chip.isShown() && face.painted) event.accept(Protocol.DRAWN,0);
                else firstFrame=false;
            })));
        }
        if (n>0 && pending!=n) {
            pending=n;
            face.painted=false;
            chip.getViewTreeObserver().registerFrameCommitCallback(()->main.post(()->safe(()->{
                if (pending!=n) return;
                pending=0;
                if (playing && chip.isShown() && face.painted && chip.getWidth()==w && chip.getHeight()==h && flight.commit(n)) {
                    elapsed=SystemClock.elapsedRealtimeNanos()-landedAt;
                    event.accept(Protocol.RETIRE,n);
                    if (!java.util.Arrays.equals(settings.copy(),this.tune.copy())) {
                        target=null;
                        main.post(refresh);
                    } else if (hasEvent()) main.post(refresh);
                }
            })));
            chip.invalidate();
        }
    }
    private boolean interactive() throws Exception {
        return playing && !host.playerInFront() && !flight.flying() && chip.isShown() && position()!=null;
    }
    private void launchPlayer() throws Exception {
        if (opening || !interactive()) return;
        if (panel!=null) {
            dismiss(); render();
            chip.postOnAnimation(()->safe(this::launchPlayer));
            return;
        }
        if (badge.getVisibility()==View.VISIBLE) {
            reading=false; badge.clear();
            size(chip,(int)compact.width(),(int)compact.height());
            host.show(compact);
        }
        liquid.reset();
        host.prepareLaunch();
        opening=true;
        float launchY=chip.getTranslationY();
        RectF source=new RectF(compact);
        float span=host.displayWidth();
        source.inset((source.width()-span*.83f)*.5f,0);
        source.top=compact.top+span*.40f;
        source.bottom=source.top+span*1.35f;
        RectF raw=new RectF(source);
        if (appearance().stream()) {
            upper.stage(source,compact,appearance());
            upper.artwork(art,accent);
            upper.reversing=true;
            upper.setVisibility(View.VISIBLE);
        }
        int token=++press,track=generation;
        Tune settings=appearance();
        chip.setPivotX(chip.getWidth()*.5f);
        chip.setPivotY(0);
        ValueAnimator next=ValueAnimator.ofFloat(0,1);
        launchAnimator=next;
        next.setDuration(Math.round(245*.60f/settings.get(0)));
        next.setInterpolator(new android.view.animation.LinearInterpolator());
        next.addUpdateListener(a->safe(()->{
            if (token!=press || !opening) return;
            float u=(float)a.getAnimatedValue();
            if (upper.reversing) {
                float p=.979f-.58f*Geometry.ramp(.045f,1,u);
                raw.offsetTo(source.left,source.top+(compact.top-source.top)*p);
                Geometry g=upper.motion;
                g.frame(source,compact,raw,p,28*dp,dp,true);
                upper.show(g.rect,g.radius,1,g.content);
                liquid.setAlpha(0);
                chip.setTranslationY(launchY+g.rect.top-compact.top);
                chip.setScaleX(g.rect.width()/compact.width());
                chip.setScaleY(g.rect.height()/compact.height());
                return;
            }
            float squash=Geometry.ramp(0,.29f,u)*(1-Geometry.ramp(.29f,.66f,u));
            float release=Geometry.ramp(.25f,1,u);
            float neck=Geometry.ramp(.24f,.68f,u)*(1-Geometry.ramp(.68f,1,u));
            chip.setScaleX(1+(.078f*squash-.12f*neck+.055f*release)*settings.get(12));
            chip.setScaleY(1-.12f*squash*settings.get(12)+.60f*release*settings.get(13));
            liquid.pendant(.33f*neck*settings.get(13));
            face.setAlpha(1-.82f*release);
        }));
        next.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                safe(()->{
                    if (token!=press || launchAnimator!=a) return;
                    launchAnimator=null;
                    if (track!=generation || !interactive()) { hideChip(); render(); return; }
                    // GhostedView reads the actual scaled bounds. Keep them stable until it finishes.
                    if (upper.reversing) {
                        background.setCornerRadius(upper.motion.radius/Math.max(1,chip.getScaleY()));
                        upper.unstage();
                    }
                    background.setColor(Color.BLACK);
                    host.open();
                    event.accept(Protocol.OPEN,0);
                    main.postDelayed(()->safe(()->{
                        if (token!=press) return;
                        if (host.playerInFront()) { playerHidden=true; hideChip(); render(); }
                        else { hideChip(); render(); }
                    }),750);
                });
            }
        });
        next.start();
    }
    private static void size(View v,int w,int h) {
        ViewGroup.LayoutParams lp=v.getLayoutParams();
        if (lp.width!=w || lp.height!=h) {
            lp.width=w; lp.height=h; v.setLayoutParams(lp);
        }
    }
    private void resetIdle() {
        main.removeCallbacks(fold);
        main.postDelayed(fold,6500);
    }
    private void expand() throws Exception {
        if (opening || panel!=null || compact==null || !interactive()) return;
        reading=false;
        badge.clear();
        PlayerPanel next=new PlayerPanel(host,compact,code->safe(()->command(code)));
        panel=next;
        next.update(media,art,true,accent);
        liquid.reset();
        liquid.addView(next.body,new FrameLayout.LayoutParams(next.width,next.height,Gravity.TOP|Gravity.CENTER_HORIZONTAL));

        host.showPlayer(next.window);
        size(chip,(int)next.window.width(),(int)next.window.height());
        drawExpansion(0);
        pulse(true);
        animatePanel(true);
        resetIdle();
        event.accept(Protocol.PANEL,0);
    }
    private void drawExpansion(float progress) {
        expansion=Math.max(-.095f,Math.min(1.088f,progress));
        float strain=4*expansion*(1-expansion);
        // Use the same path in either direction, including a tap during opening.
        float side=(float)Math.sin(expansion*5.2f)*strain;
        float lag=strain*strain*tune.get(12);
        float width=compact.width()+(panel.width-compact.width())*(expansion+.105f*lag);
        float height=compact.height()+(panel.height-compact.height())*(expansion-.105f*lag);
        float rebound=expansion-Math.max(0,Math.min(1,expansion));
        height+=rebound*dp*30;
        liquid.pendant(.17f*lag);
        float r=Math.min(compact.height()/2,tune.get(8)*dp);
        liquid.bounds(Math.min(panel.window.width(),width),Math.min(panel.window.height(),height),
                r+(30*dp-r)*expansion+12*dp*lag,side);
        face.setAlpha(1-Geometry.ramp(.19f,.68f,expansion));
        panel.body.setAlpha(Geometry.ramp(.46f,.95f,expansion));
        panel.body.setTranslationY(-18*dp*(1-expansion));
    }
    static float expansionCurve(float u,float bounce) {
        float base=Geometry.ramp(0,.48f,u);
        float v=Math.max(0,u-.36f);
        return base+bounce*.129f*Geometry.ramp(0,.09f,v)*(float)(Math.sin(17*v)*Math.exp(-5.4f*v))*
            (1-Geometry.ramp(.80f,1,u));
    }
    private void animatePanel(boolean grow) {
        stopAnimator();
        ValueAnimator next=ValueAnimator.ofFloat(expansion,grow?1:0);
        animator=next;
        next.setDuration(Math.round((grow?470:414)*.60f/tune.get(0)));
        next.setInterpolator(u->expansionCurve(u,tune.get(19)));
        next.addUpdateListener(a->safe(()->drawExpansion((float)a.getAnimatedValue())));
        next.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator a) {
                safe(()->{
                    if (animator!=a) return;
                    animator=null;
                    if (!grow) { dismiss(); render(); }
                });
            }
        });
        next.start();
    }
    private void collapse() {
        if (panel==null || closing) return;
        closing=true;
        main.removeCallbacks(fold);
        animatePanel(false);
    }
    private void command(int code) throws Exception {
        if (panel==null || closing || expansion<.8f || flight.flying() || host.playerInFront() || position()==null ||
                !PlayerPanel.supports(code,media.getLong("actions"),playing)) return;
        resetIdle();
        if (code==Protocol.TOGGLE) {
            if (playing) pauseUntil=SystemClock.uptimeMillis()+5000;
            main.removeCallbacks(expirePanel); main.postDelayed(expirePanel,5000);
        }
        event.accept(code,generation);
    }
    private void stopAnimator() {
        ValueAnimator old=animator; animator=null;
        if (old!=null) { old.removeAllUpdateListeners(); old.removeAllListeners(); old.cancel(); }
    }
    private void dismiss() {
        pauseUntil=0;
        main.removeCallbacks(fold);
        main.removeCallbacks(expirePanel);
        stopAnimator();
        closing=false;
        if (panel==null) return;
        liquid.pendant(0);
        liquid.removeView(panel.body); panel=null;
        face.setAlpha(1);
        expansion=0;
    }
    private void hideChip() { hideChip(false); }
    private void hideChip(boolean reuseWindow) {
        reading=false;
        main.removeCallbacks(foldNotice); main.removeCallbacks(finishNotice);
        badge.clear();
        press++; leaving=false; opening=false; pending=0; firstFrame=false;
        if (launchAnimator!=null) {
            launchAnimator.removeAllListeners(); launchAnimator.removeAllUpdateListeners();
            launchAnimator.cancel(); launchAnimator=null;
        }
        if (upper.reversing) upper.unstage();
        liquid.setAlpha(1f);
        chip.resetPivot();
        face.setAlpha(1);
        liquid.reset();
        background.setColor(Color.TRANSPARENT);
        if (!reuseWindow) host.hide();
        chip.animate().cancel();
        chip.setScaleX(1); chip.setScaleY(1);
        chip.setVisibility(View.INVISIBLE);
        face.artwork(null,0);
    }
    private void hide() { upper.unstage(); cancelReveal(); hideChip(); dismiss(); }
    void close() {
        closed=true;
        main.removeCallbacksAndMessages(null);
        try { app.unregisterComponentCallbacks(config); } catch(Throwable ignored) {}
        try { app.unregisterReceiver(screen); } catch(Throwable ignored) {}
        try { app.getContentResolver().unregisterContentObserver(rom); } catch(Throwable ignored) {}
        try { host.unlisten(); } catch(Throwable ignored) {}
        try { root.removeOnLayoutChangeListener(resized); root.removeOnAttachStateChangeListener(attachListener); } catch(Throwable ignored) {}
        try { dismiss(); } catch(Throwable ignored) {}
        try { hideChip(); chip.setOnClickListener(null); chip.setOnLongClickListener(null); } catch(Throwable ignored) {}
        try { root.setOnTouchListener(null); root.removeView(chip); } catch(Throwable ignored) {}
        try { upper.unstage(); root.removeView(upper); } catch(Throwable ignored) {}
        try { host.close(); } catch(Throwable ignored) {}
        art=null; media=notice=Bundle.EMPTY;
    }
}
