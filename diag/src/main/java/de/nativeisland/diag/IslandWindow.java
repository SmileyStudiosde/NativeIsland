package de.nativeisland.diag;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.FrameLayout;
import static android.view.WindowManager.LayoutParams.*;

/** A SystemUI sub-panel on the default display. Only the compact bounds accept touches. */
final class IslandWindow {
    static final int SUB_PANEL=2017; // TYPE_STATUS_BAR_SUB_PANEL on the pinned build
    final FrameLayout root;
    private final WindowManager wm;
    private final WindowManager.LayoutParams params;
    private Rect bounds;
    private boolean typing;
    void editing(boolean enabled) {
        if (typing==enabled) return;
        typing=enabled;
        apply();
    }
    private boolean expanded,attached,visible,watch,locked,launching,secure;
    private final Runnable restore;

    IslandWindow(Context context,Display display,Runnable failed) {
        // Hidden in the public SDK. Verified against Android 17 and AxDynamicBarExpandedPanel.
        @android.annotation.SuppressLint("WrongConstant")
        Context wc=context.getApplicationContext().createWindowContext(display,SUB_PANEL,null);
        wm=wc.getSystemService(WindowManager.class);
        root=new FrameLayout(wc);
        params=new WindowManager.LayoutParams(1,1,SUB_PANEL,FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL |
                FLAG_NOT_TOUCHABLE | FLAG_LAYOUT_IN_SCREEN | FLAG_HARDWARE_ACCELERATED,PixelFormat.TRANSLUCENT);
        params.alpha=0f;
        params.setCanPlayMoveAnimation(false);
        params.setTitle("NativeIsland");
        params.setFitInsetsTypes(0);
        params.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;
        params.layoutInDisplayCutoutMode=LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        restore=()->{
            try { if (attached && expanded) { expanded=launching=false; apply(); } }
            catch(Throwable ex) { failed.run(); }
        };
    }
    void attach() { wm.addView(root,params); attached=true; }
    RectF position(float dp,Tune tune) {
        WindowMetrics metrics=wm.getMaximumWindowMetrics();
        return Geometry.displayTarget(metrics.getWindowInsets(),root.getDisplay().getCutout(),
                metrics.getBounds().width(),dp,tune);
    }
    void show(RectF dest) { show(dest,false); }
    private static Rect pixels(RectF dest) {
        int x=Math.round(dest.left),y=Math.round(dest.top);
        return new Rect(x,y,x+Math.round(dest.width()),y+Math.round(dest.height()));
    }
    void park(RectF dest) {
        Rect next=pixels(dest);
        if (!visible && next.equals(bounds)) return;
        root.removeCallbacks(restore);
        bounds=next; expanded=launching=false; visible=false; watch=false;
        apply();
    }
    void showLocked(RectF dest) { display(dest,false,true,false); }
    void show(RectF dest,boolean outside) { display(dest,outside,false,false); }
    void showNotice(RectF dest) { display(dest,true,false,true); }
    private void display(RectF dest,boolean outside,boolean keyguard,boolean privateText) {
        Rect next=pixels(dest);
        if (visible && next.equals(bounds) && watch==outside && secure==privateText && keyguard==locked && (!expanded || launching)) return;
        if (!launching) expanded=false;
        secure=privateText; locked=keyguard; visible=true; watch=outside;
        bounds=next;
        apply();
    }
    void hide() {
        if (!visible && !expanded) return;
        root.removeCallbacks(restore);
        visible=false; watch=false; expanded=launching=false; apply();
    }
    void warmFlight(RectF dest) {
        if (visible || expanded || !attached) return;
        // Pre-layout only during eligible foreground playback. Never accept input.
        bounds=pixels(dest);
        expanded=true; launching=watch=locked=false;
        apply();
    }
    void showFlight(RectF dest) {
        root.removeCallbacks(restore);
        bounds=pixels(dest);
        visible=true; secure=locked=false; watch=launching=false; expanded=true;
        apply();
    }
    void prepareLaunch() {
        if (!attached || bounds==null) throw new IllegalStateException();
        expanded=launching=true;
        apply();
        root.removeCallbacks(restore);
        root.postDelayed(restore,1600);
    }
    private void apply() {
        if (!attached) return;
        int width=wm.getMaximumWindowMetrics().getBounds().width();
        configure(params,bounds,width,expanded);
        if (locked) params.flags|=FLAG_NOT_TOUCHABLE;
        // The IME is allowed only after an explicit reply tap on the bounded, secure card.
        if (typing && secure && watch && visible && !expanded && !locked) {
            params.flags&=~FLAG_NOT_FOCUSABLE;
            params.softInputMode=SOFT_INPUT_ADJUST_NOTHING;
        } else {
            typing=false;
            params.flags|=FLAG_NOT_FOCUSABLE;
        }
        if (secure) params.flags|=FLAG_SECURE;
        else params.flags&=~FLAG_SECURE;
        if (!visible) {
            params.flags|=FLAG_NOT_TOUCHABLE;
            params.alpha=0;
        }
        if (watch && visible && !expanded) params.flags|=FLAG_WATCH_OUTSIDE_TOUCH;
        else params.flags&=~FLAG_WATCH_OUTSIDE_TOUCH;
        View child=root.getChildAt(0);
        if (child!=null) {
            child.setTranslationX(expanded && bounds!=null ? bounds.left-(width-bounds.width())/2 : 0);
            child.setTranslationY(expanded && bounds!=null ? bounds.top : 0);
        }
        wm.updateViewLayout(root,params);
    }
    static void configure(WindowManager.LayoutParams p,Rect b,int width,boolean expanding) {
        p.flags|=FLAG_NOT_TOUCHABLE;
        p.width=p.height=1;
        p.x=p.y=0;
        p.alpha=b==null?0f:1f;
        if (b==null) return;
        if (expanding) {
            // GhostedViewTransitionAnimatorController draws into its own root.
            p.width=p.height=WindowManager.LayoutParams.MATCH_PARENT;
        } else {
            p.width=b.width(); p.height=b.height();
            p.x=b.left-(width-p.width)/2; p.y=b.top;
            p.flags&=~FLAG_NOT_TOUCHABLE;
        }
    }
    void close() {
        root.removeCallbacks(restore);
        if (attached) { attached=false; wm.removeViewImmediate(root); }
    }
}
