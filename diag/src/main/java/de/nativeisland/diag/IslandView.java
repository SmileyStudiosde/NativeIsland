package de.nativeisland.diag;

import android.graphics.*;
import android.view.*;
import android.os.SystemClock;

/** Shared contour for the launcher fallback, SystemUI flight and small media face. */
final class IslandView extends View {
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box=new RectF(),tile=new RectF();
    private final RectF flightBox=new RectF(),dirty=new RectF();
    private final Path clip=new Path();
    private final ViewGroup host;
    private final int width,height;
    private final float dp;
    private float radius,opacity,details;
    Tune tune=Tune.DEFAULT;
    private Bitmap art;
    int accent;
    Geometry motion;
    private final LiquidShape shape=new LiquidShape();
    boolean painted,removed,resting,inBar,covered,upper;
    RectF origin,destination;
    long bridgeDraws,stageTime;
    private FlightFrames input;
    private int serial;
    private long sampleAt=-1;
    Runnable firstSample;
    private long contactAt=-1;
    void contact() {
        contactAt=SystemClock.uptimeMillis();
        invalidate();
    }
    boolean reversing;
    void live(int flight,android.os.SharedMemory memory) {
        serial=flight;
        if (memory!=null) input=FlightFrames.reader(memory);
    }
    long overlapAt=-1;
    float bridgeOpacity() {
        if (!upper || motion==null || !tune.stream() || motion.progress>=.98f || reversing) return 1f;
        return overlapAt<0?.64f:.64f+.36f*Geometry.ramp(0,48,SystemClock.uptimeMillis()-overlapAt);
    }
    // A single, cancellable VSYNC subscription. A detached flight must never
    // keep the full-size renderer alive while the compact equalizer is running.
    private boolean pendingFrame;
    private final Runnable redraw=()->{
        pendingFrame=false;
        if (!removed && getVisibility()==VISIBLE && (!upper || motion!=null)) invalidate();
    };
    private void nextFrame() {
        if (pendingFrame || removed || getVisibility()!=VISIBLE) return;
        pendingFrame=true;
        postOnAnimation(redraw);
    }
    private void stopFrames() {
        if (pendingFrame) removeCallbacks(redraw);
        pendingFrame=false;
    }
    void stage(RectF from,RectF dest,Tune settings) {
        setLayerType(LAYER_TYPE_HARDWARE,null);
        upper=true; contactAt=-1; sampleAt=-1; reversing=false; painted=false; bridgeDraws=0; overlapAt=-1; stageTime=SystemClock.uptimeMillis();
        origin=from; destination=dest; tune=settings;
        motion=new Geometry(); motion.tune=settings;
        // A transparent first submission primes the same top window at progress 0.
        motion.rect.set(from);
        show(from,0,0,0);
    }
    void unstage() {
        if (input!=null) { input.close(); input=null; }
        reversing=false; firstSample=null;
        stopFrames();
        setVisibility(GONE);
        if (getLayerType()!=LAYER_TYPE_NONE) setLayerType(LAYER_TYPE_NONE,null);
        motion=null; origin=destination=null; art=null;
    }
    final Runnable failed;
    private final Runnable expiry=this::remove;
    IslandView(ViewGroup decor,float d,Runnable error) {
        super(decor.getContext());
        host=decor; dp=d; failed=error; width=host.getWidth(); height=host.getHeight();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);
        layout(0,0,width,height);
    }
    void attach() {
        host.getOverlay().add(this);
        host.postDelayed(expiry,6000);
    }
    void artwork(Bitmap b,int color) { art=b; accent=tune.get(9)<0?color:Color.HSVToColor(new float[]{tune.get(9),.70f,1}); invalidate(); }
    void show(RectF shape,float r,float a,float content) {
        box.set(shape); radius=r; opacity=a; details=content;
        if (!covered) invalidate();
    }
    void landed(RectF target) {
        resting=true; motion=null;
        host.removeCallbacks(expiry);
        show(target,Math.min(target.height()/2,tune.get(8)*dp),1,1);
    }
    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (resting && visibility!=VISIBLE && !removed) host.post(expiry);
    }
    void remove() {
        if (removed) return;
        removed=true;
        stopFrames();
        setVisibility(GONE);
        art=null;
        try { host.removeCallbacks(expiry); host.getOverlay().remove(this); }
        catch(Throwable ignored) {}
    }
    static int accent(Bitmap b) {
        if (b==null) return 0xff86eda4;
        float[] hsv=new float[3];
        float[] weights=new float[24],saturation=new float[24];
        int best=0;
        for(int x=3;x<b.getWidth();x+=6) for(int y=3;y<b.getHeight();y+=6) {
            Color.colorToHSV(b.getPixel(x,y),hsv);
            float score=hsv[1]*hsv[1]*hsv[2];
            int bucket=Math.round(hsv[0]/15)%24;
            weights[bucket]+=score;
            saturation[bucket]+=score*hsv[1];
            if (weights[bucket]>weights[best]) best=bucket;
        }
        if (weights[best]<.01f) return 0xffd6e0e8;
        return Color.HSVToColor(new float[]{best*15,Math.min(.78f,saturation[best]/weights[best]),1});
    }
    @Override protected void onDraw(Canvas c) {
        if (removed || (upper && motion==null)) return;
        if (covered) { painted=true; return; }
        if (upper && !reversing) try {
            long now=SystemClock.uptimeMillis();
            if (input!=null && input.read(serial,motion,dp)) {
                if (sampleAt<0 && firstSample!=null) firstSample.run();
                sampleAt=now;
            }
            if (sampleAt<0 && contactAt>=0 && !tune.stream()) {
                float f=Geometry.ramp(0,115,now-contactAt);
                motion.frame(origin,destination,destination,1,0,dp,true);
                motion.progress=.68f+.32f*f;
                motion.content=f;
            }
            if (sampleAt<0 && motion.entryTime()>=0)
                motion.frame(origin,destination,destination,1,0,dp,true);
            if (now-stageTime<6500) nextFrame();
            // The first TOP_FRAME confirms readiness, not a fully formed pill.
            painted=true;
            if (sampleAt<0 && motion.entryTime()<0 && contactAt<0) return;
            box.set(motion.rect);
            radius=motion.radius; details=motion.content;
            opacity=tune.stream()?Geometry.ramp(.33f,.55f,motion.progress)
                                 :Geometry.ramp(.68f,.95f,motion.progress);
        } catch(Throwable ex) { post(failed); return; }
        flightBox.set(box);
        int saved=c.save();
        try {
            if (!inBar && !upper && (host.getWidth()!=width || host.getHeight()!=height || host.getDisplay()==null ||
                    host.getDisplay().getRotation()!=Surface.ROTATION_0)) {
                host.post(expiry); return;
            }
            if (opacity<=0) return;
            if (!inBar) {
                float pull=motion==null?0:motion.pull;
                float wave=motion==null?0:motion.wave*tune.get(12);
                if (motion!=null) {
                    motion.outline(shape);
                    if (motion.tail>0) box.set(motion.head);
                } else shape.contour(box,radius,pull,wave,0);
                // Bound the lighting and path mask to the actual drop. Both
                // hosts continue to use absolute display coordinates.
                shape.path.computeBounds(dirty,false);
                if (!dirty.isEmpty()) {
                    dirty.inset(-2*dp,-2*dp);
                    c.clipRect(dirty);
                }
                // Let the native surface show through both submitted overlap frames.
                float ink=opacity*bridgeOpacity();
                shape.fill(c,ink);
                c.clipPath(shape.path);
                shape.finish(c,box,tune,dp,accent,ink,0,wave);
            }
            if (opacity>=.99f) {
                painted=true;
                if (upper && motion.entryTime()>=0 && motion.tail>0 && !c.quickReject(motion.head))
                    bridgeDraws++;
            }
            if (details<=0) return;
            float y=box.centerY(),size=Math.min(26*dp,box.height()*.73f);
            float l=box.left+6*dp;
            tile.set(l,y-size/2,l+size,y+size/2);
            pen.setColor(accent); pen.setAlpha(Math.round(details*255));
            if (art!=null && !art.isRecycled()) {
                clip.rewind();
                clip.addRoundRect(tile,7*dp,7*dp,Path.Direction.CW);
                int n=c.save();
                c.clipPath(clip);
                c.drawBitmap(art,null,tile,pen);
                c.restoreToCount(n);
            } else {
                pen.setTextSize(size*.84f);
                c.drawText("♫",l+dp*3,y+size*.28f,pen);
            }
            if (tune.get(10)==0) return;
            float clock=SystemClock.uptimeMillis()*.008f;
            for(int i=0;i<5;i++) {
                float x=box.right-(13+4*i)*dp;
                float h=dp*(2.5f+tune.get(10)*(float)Math.abs(Math.sin(clock*(1+i*.11f)+i))*(i==0||i==4?3:6));
                c.drawRoundRect(x-dp*1.25f,y-h,x+dp*1.25f,y+h,dp*1.25f,dp*1.25f,pen);
            }
            if (!upper && (resting || inBar)) postInvalidateOnAnimation();
        } catch(Throwable ex) {
            try { if (!inBar && !upper) host.post(expiry); host.post(failed); } catch(Throwable ignored) {}
        } finally { box.set(flightBox); c.restoreToCount(saved); }
    }
}
