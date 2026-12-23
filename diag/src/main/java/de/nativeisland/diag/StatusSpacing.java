package de.nativeisland.diag;

import android.animation.ValueAnimator;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Only the two side groups and optional centered clock in the pinned status bar. */
final class StatusSpacing {
    private final View root;
    private final float dp;
    private final int[] xy=new int[2];
    private final RectF target=new RectF();
    private Part left,right,center;
    private boolean closed;
    private final View.OnLayoutChangeListener layout=(v,l,t,r,b,ol,ot,or,ob)->{
        if (!closed && !target.isEmpty()) update();
    };
    private final int startId,endId,clockId;
    StatusSpacing(View root) { this(root,true); }
    @android.annotation.SuppressLint("DiscouragedApi")
    StatusSpacing(View root,boolean pinned) {
        android.content.res.Resources res=root.getResources();
        startId=pinned ? 0x7f0b08ea : res.getIdentifier("status_bar_start_side_container","id",Protocol.BAR);
        endId=pinned ? 0x7f0b08e6 : res.getIdentifier("status_bar_end_side_container","id",Protocol.BAR);
        clockId=pinned ? 0x7f0b023e : res.getIdentifier("clock_center","id",Protocol.BAR);
        this.root=root;
        dp=root.getResources().getDisplayMetrics().density;
        root.addOnLayoutChangeListener(layout);
    }
    void show(RectF box) {
        if (closed || (target.equals(box) && left!=null && left.view.isAttachedToWindow()
                && right!=null && right.view.isAttachedToWindow())) return;
        target.set(box);
        update();
    }
    void hide() {
        if (target.isEmpty()) return;
        target.setEmpty();
        if (left!=null) left.move(0,1,null);
        if (right!=null) right.move(0,1,null);
        if (center!=null) center.move(0,1,null);
    }
    void close() {
        closed=true;
        root.removeOnLayoutChangeListener(layout);
        reset();
    }
    private void reset() {
        if (left!=null) left.release();
        if (right!=null) right.release();
        if (center!=null) center.release();
        left=right=center=null;
    }
    // These are host resources, outside the module R table. See ARCHITECTURE.md.
    @android.annotation.SuppressLint("ResourceType")
    private void update() {
        try {
            if (startId==0 || endId==0) return;
            View a=root.findViewById(startId);
            View b=root.findViewById(endId);
            View c=clockId==0?null:root.findViewById(clockId);
            if (a==null || b==null || a.getParent()!=b.getParent() || a.getWidth()==0 || b.getWidth()==0) {
                reset(); return;
            }
            if (a.getLeft()>b.getLeft()) { View swap=a; a=b; b=swap; }
            if (left==null || left.view!=a || right.view!=b || (center==null?null:center.view)!=c) {
                reset();
                left=new Part(a); right=new Part(b);
                if (c!=null) center=new Part(c);
            }
            root.getLocationOnScreen(xy);
            if (target.top>=xy[1]+root.getHeight()) { hide(); return; }
            side(left,-1);
            side(right,1);
            if (center!=null) center.move(0,0,null);
        } catch (RuntimeException e) { reset(); }
    }
    private void side(Part part,int sign) {
        View v=part.view;
        v.getLocationOnScreen(xy);
        float x=xy[0]-part.offset;
        float inset=sign<0?x:root.getWidth()-x-v.getWidth();
        float shift=sign*Math.max(0,Math.min(10*dp,(inset-6*dp)*.78f));
        float gap=Math.max(6*dp,target.width()*.095f);
        int start=sign<0?0:Math.round(target.right+gap-x);
        int end=sign<0?Math.round(target.left-gap-x):v.getWidth();
        if (end-start<64*dp) part.move(shift,0,null);
        else part.move(shift,1,new Rect(Math.max(0,start),0,Math.min(v.getWidth(),end),v.getHeight()));
    }
    static final class Part {
        final View view;
        private final float base,alpha;
        private final Rect original;
        private Rect clip;
        private float lastAlpha,offset;
        private ValueAnimator anim;
        Part(View v) {
            view=v;
            base=v.getTranslationX();
            alpha=lastAlpha=v.getAlpha();
            original=clip=v.getClipBounds();
        }
        private void cancel() {
            if (anim!=null) { anim.cancel(); anim=null; }
        }
        private boolean owned() {
            return view.getTranslationX()==base+offset && view.getAlpha()==lastAlpha;
        }
        void move(float dx,float opacity,Rect mask) {
            cancel();
            if (!owned() || !java.util.Objects.equals(clip,view.getClipBounds())) { release(); return; }
            if (mask!=null && original!=null && !mask.intersect(original)) mask.setEmpty();
            if (mask!=null || opacity>0) {
                clip=mask==null?original:mask;
                view.setClipBounds(clip);
            }
            float from=offset,initial=lastAlpha,end=alpha*opacity;
            if (from==dx && initial==end) return;
            anim=ValueAnimator.ofFloat(0,1);
            anim.setDuration(270);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(a->{
                if (!owned()) { release(); return; }
                float t=a.getAnimatedFraction();
                float back=t-1;
                float k=1+back*back*(2.5f*back+1.5f);
                offset=t==1?dx:from+(dx-from)*k;
                lastAlpha=t==1?end:initial+(end-initial)*Geometry.ramp(0,opacity==0?.34f:1,t);
                view.setTranslationX(base+offset);
                view.setAlpha(lastAlpha);
            });
            anim.start();
        }
        void release() {
            cancel();
            if (view.getTranslationX()==base+offset) view.setTranslationX(base);
            if (view.getAlpha()==lastAlpha) view.setAlpha(alpha);
            if (java.util.Objects.equals(view.getClipBounds(),clip)) view.setClipBounds(original);
            offset=0; lastAlpha=alpha; clip=original;
        }
    }
}
