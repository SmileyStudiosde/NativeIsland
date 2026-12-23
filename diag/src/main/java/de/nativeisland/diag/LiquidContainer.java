package de.nativeisland.diag;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.widget.FrameLayout;

/** Draw and clip the complete child hierarchy in one coordinate system. */
final class LiquidContainer extends FrameLayout {
    private final LiquidShape shape=new LiquidShape();
    private final RectF rect=new RectF();
    private final Runnable failed;
    private final float dp;
    private float stream;
    void stream(float amount) { stream=amount; invalidate(); }
    private float w,h,radius,wave,touch,drag,release,drop;
    private long recoilAt=-1,lightAt=-1;
    private Tune tune=Tune.DEFAULT;
    private int color;
    LiquidContainer(Context c,float d,Runnable failed) {
        super(c);
        dp=d; this.failed=failed;
        setLayerType(LAYER_TYPE_HARDWARE,null);
        setClipToPadding(false);
    }
    void surface(Tune settings,int accent) { tune=settings; color=accent; invalidate(); }
    void bounds(float width,float height,float r,float jiggle) {
        if (w==width && h==height && radius==r && wave==jiggle) return;
        w=width; h=height; radius=r; wave=jiggle; invalidate();
    }
    void pendant(float fraction) {
        float amount=Math.max(0,Math.min(.42f,fraction));
        if (drop==amount) return;
        drop=amount;
        invalidate();
    }
    void drag(float signedFraction) {
        recoilAt=-1;
        drag=LiquidShape.clamp(signedFraction);
        invalidate();
    }
    void recoil(float direction) {
        release=direction; drag=0;
        recoilAt=SystemClock.uptimeMillis(); invalidate();
    }
    void reset() {
        stream=drop=drag=release=touch=wave=0;
        recoilAt=lightAt=-1; invalidate();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        try {
            if (e.getActionMasked()==MotionEvent.ACTION_DOWN || e.getActionMasked()==MotionEvent.ACTION_MOVE) {
                touch=LiquidShape.clamp(e.getX()*2/Math.max(1,getWidth())-1);
                lightAt=SystemClock.uptimeMillis();
                invalidate();
            }
        } catch(Throwable ex) { post(failed); }
        return super.dispatchTouchEvent(e);
    }
    @Override protected void dispatchDraw(Canvas canvas) {
        if (w<=0 || h<=0) return;
        int save=canvas.save();
        try {
            long now=SystemClock.uptimeMillis();
            float pressure=drag;
            if (recoilAt>=0) {
                float age=(now-recoilAt)*.001f*tune.get(0)/.60f;
                if (age<.55f) pressure=release*(float)(Math.cos(age*26)*Math.exp(-age*7));
                else recoilAt=-1;
            }
            float glint=0;
            if (lightAt>=0) {
                float t=(now-lightAt)/520f;
                if (t<1) glint=touch*(1-Geometry.ramp(.08f,1,t));
                else lightAt=-1;
            }
            if (recoilAt>=0 || lightAt>=0) postInvalidateOnAnimation();
            float x=(getWidth()-w)*.5f;
            rect.set(x,0,x+w,h);
            float j=(wave+.32f*Math.abs(pressure))*tune.get(12);
            if (stream>0) {
                rect.bottom=h*(1-stream);
                shape.stream(rect,h*stream,w*.24f*Geometry.ramp(0,.27f,stream),radius);
                rect.bottom=h;
            } else if (drop>0) shape.pendant(rect,radius,h*drop,j);
            else shape.contour(rect,radius,0,j,pressure*tune.get(12));
            shape.fill(canvas,1);
            canvas.clipPath(shape.path);
            int content=canvas.save();
            canvas.translate(pressure*tune.get(12)*dp*4,0);
            super.dispatchDraw(canvas);
            canvas.restoreToCount(content);
            shape.finish(canvas,rect,tune,dp,color,1,glint,j);
        } catch(Throwable ex) { post(failed); }
        finally { canvas.restoreToCount(save); }
    }
}
