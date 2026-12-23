package de.nativeisland.diag;

import android.graphics.RectF;

/** Reusable in display pixels. The host tracks the top edge of its default spring. */
final class Geometry {
    Tune tune=Tune.DEFAULT;
    final RectF rect=new RectF();
    float radius,backing,content,alpha,pull,wave;
    final RectF head=new RectF();
    float tail,diameter;
    private long impact=-1,entry=-1;
    long entryTime() { return entry; }
    void startAt(long stamp) { paced=true; entry=stamp; }
    boolean paced;
    // Keep fast flicks from skipping the swallow phase. No IPC on this clock.
    float limit(float p,long now) {
        if (!paced || tune.get(17)==0 || tune.get(13)==0) return p;
        if (entry<0 && p>=.55f) entry=now;
        if (entry<0) return p;

        float elapsed=(now-entry)*tune.get(0)/.60f;
        return .55f+.45f*Math.min(1,elapsed/270f);
    }
    boolean finish(RectF from,RectF to,float radius,float dp) {
        if (entry>=0 && impact<0) {
            frame(from,to,to,1,radius,dp,true);
            if (impact<0) return true;
        }
        return settle(to,dp,android.os.SystemClock.uptimeMillis());
    }
    void outline(LiquidShape shape) {
        if (tail>0) {
            float width=diameter*ramp(0,head.height()*.75f,tail);
            float corner=radius+(tune.get(8)*density-radius)*ramp(.44f,.56f,progress);
            shape.stream(head,tail,width,Math.min(corner,head.height()/2));
        } else shape.contour(rect,radius,pull,wave*tune.get(12),0);
    }
    float density,progress;
    static float surfaceAlpha(float requested,boolean needsBridge,long sinceOverlapMs) {
        return needsBridge ? Math.max(.40f*(1-ramp(0,48,sinceOverlapMs)),requested) : requested;
    }
    static float ramp(float lo,float hi,float p) {
        float x=Math.max(0,Math.min(1,(p-lo)/(hi-lo)));
        return x*x*(3-2*x);
    }
    static boolean accepts(boolean playing,int uid,int taskUid,int top,int id,int display,int user,int mode,
                           String base,String visible,String end) {
        return playing && uid>0 && uid==taskUid && id>=0 && id==top && display==0 && user==0 && mode==1
            && MediaFeed.PKG.equals(base) && MediaFeed.PKG.equals(visible) && "HOME".equals(end);
    }
    static RectF displayTarget(android.view.WindowInsets in,android.view.DisplayCutout fallback,
                               int width,float dp,Tune tune) {
        if (in==null || width<128*dp || !Float.isFinite(dp) || dp<=0) return null;
        android.view.DisplayCutout cutout=in.getDisplayCutout();
        if (cutout==null || cutout.getBoundingRectTop().isEmpty()) cutout=fallback;
        if (cutout!=null && !cutout.getBoundingRectTop().isEmpty())
            return cameraTarget(cutout,width,dp,tune);
        int status=in.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.statusBars()).top;
        if (status<=0 || status>width/3) return null;
        return target(dp,width*.5f,status*.5f,width,tune);
    }
    static RectF cameraTarget(android.view.DisplayCutout cam,int width,float dp,Tune tune) {
        if (cam==null || width<=0 || !(dp>0) || !Float.isFinite(dp)) return null;
        android.graphics.Rect cutout=cam.getBoundingRectTop();
        if (cutout.isEmpty() || cutout.width()>width/3 || cutout.left<0 || cutout.right>width ||
                cutout.top<0 || cutout.bottom>width/3) return null;
        return target(dp,cutout.exactCenterX(),cutout.exactCenterY(),width,tune);
    }
    static RectF target(float density,float cx,float cy,int width) {
        return target(density,cx,cy,width,Tune.DEFAULT);
    }
    static RectF target(float density,float cx,float cy,int width,Tune tune) {
        // Reserve 16 dp outer and 28 dp inner clearance for the expanded player.
        float safeHalf=Math.min(width*.5f,Math.max(126f,tune.get(5)*.5f+24f)*density);
        cx=Math.round(2*Math.max(safeHalf,Math.min(width-safeHalf,cx+tune.get(20)*density)))*.5f;
        float half=tune.get(6)*density/2;
        float y=Math.max(half+2*density,cy+tune.get(7)*density);
        float w=Math.min(tune.get(5)*density/2,Math.min(cx,width-cx)-4*density);
        // Preserve the camera's integer or half-pixel axis on both sides of IPC.
        int parity=Math.round(2*cx)&1;
        int pixels=2*Math.round(w-parity*.5f)+parity;
        int top=Math.round(y-half);
        return new RectF(cx-pixels*.5f,top,cx+pixels*.5f,top+Math.round(2*half));
    }
    // One impact clock, independent of how often the host spring crosses its target.
    static float oscillation(float seconds,Tune t) {
        float phase=seconds*t.get(0)/.60f;
        return (float)(Math.sin(phase*25)*Math.exp(-phase*(3.3+6*t.get(2))))*
                (1-ramp(.30f,.46f,phase));
    }
    boolean settle(RectF to,float dp,long now) {
        if (impact<0) return false;
        float elapsed=Math.max(0,now-impact)*.001f;
        wave=oscillation(elapsed,tune)*tune.get(3)*tune.get(18);
        float pulse=wave*tune.get(12);
        rect.set(to);
        rect.inset(-to.width()*.095f*pulse,to.height()*.076f*pulse);
        radius=Math.min(tune.get(8)*dp,rect.height()*.5f);
        tail=pull=0; content=backing=1;
        return elapsed*tune.get(0)/.60f<.46f && tune.get(12)>0 && tune.get(3)>0 && tune.get(18)>0;
    }
    void frame(RectF from,RectF to,RectF raw,float scaleProgress,float initialRadius,float dp,boolean painted) {
        float travel=from.top-to.top;
        float p=travel>40*dp ? (from.top-raw.top)/travel : scaleProgress;
        p=Math.max(0,Math.min(1,p));
        long now=android.os.SystemClock.uptimeMillis();
        density=dp;
        p=limit(p,now);
        progress=p;
        if (impact>=0 || p>=.98f) {
            if (impact<0) impact=entry<0?now:entry+Math.round(258*.60f/tune.get(0));
            settle(to,dp,now);
            alpha=painted?0:1;
            return;
        }
        float t=ramp(0,.98f,p);
        float tension=ramp(.15f,.67f,p)*(1-ramp(.69f,.98f,p));
        float jelly=tension*tune.get(12);
        float stretch=tune.get(4)*t*(1-t)*4;
        // Narrow the shoulders first. The lower mass still follows the gesture.
        float widthT=t+(1-t)*.48f*jelly;
        float w=(from.width()*(1-widthT)+to.width()*widthT)*(1-.075f*stretch-.055f*jelly);
        float h=(from.height()*(1-t)+to.height()*t)*(1+.075f*stretch+.29f*jelly);
        float cx=to.centerX()+(raw.centerX()-to.centerX())*(1-ramp(.19f,.56f,p));
        float top=from.top*(1-t)+to.top*t;
        boolean stream=tune.get(17)==1 && tune.get(13)>0;
        float flow=stream?ramp(.16f,.57f,p):0;
        float strength=Math.min(1,tune.get(13));
        if (stream) {
            float taper=flow*(1-ramp(.89f,.98f,p))*strength;
            // The hand sets the initial side of the arc, which converges before contact.
            cx=to.centerX()+(from.centerX()-to.centerX())*(1-ramp(0,.52f,p))
                +(raw.centerX()-from.centerX())*(1-ramp(.04f,.46f,p))*.38f;
            float body=.67f-.36f*ramp(.54f,.86f,p);
            w+=(to.width()*body-w)*taper;
            top+=(to.top-top)*flow*.35f;
            h+=Math.min(h,100*dp)*taper*.42f*tune.get(13);
        }
        rect.set(cx-w*.5f,top,cx+w*.5f,top+h);
        float clearance=Math.max(0,top-to.top);
        float reach=Math.min(196*dp,.97f*h)*tension*tune.get(13);
        pull=stream?0:Math.min(clearance,reach);
        tail=0;
        diameter=w;
        if (stream && p>.44f) {
            float join=ramp(.56f,.95f,p);
            float blend=ramp(.44f,.55f,p);
            float cap=w+(to.width()*(.35f+.65f*join)-w)*blend;
            float y=top-clearance*blend;
            float startH=Math.min(w,h);
            float headH=startH+(to.height()*(.8f+.2f*join)-startH)*blend;
            head.set(cx-cap/2,y,cx+cap/2,y+headH);
            tail=Math.max(0,rect.bottom-head.bottom);
            pull=top-y;
            // Keep the actual rounded surface inside the neck throughout the overlap.
            // Diameter controls the outer drop independently of the inner surface.
            float inner=Math.min(cap*.82f,w*.72f);
            float fit=ramp(.44f,.49f,p)*(1-ramp(.84f,.98f,p));
            rect.inset((w-inner)*.5f*fit,0);
        }
        float desired=initialRadius*(1-t)+tune.get(8)*dp*t+.13f*jelly*Math.min(w,h);
        if (stream) desired+=Math.min(w,h)*.36f*ramp(0,.36f,p);
        radius=Math.max(0,Math.min(Math.min(rect.width(),rect.height())*.5f,desired));
        backing=ramp(.13f,.54f,t);
        content=ramp(.815f,.995f,t);
        alpha=painted?1-(stream?ramp(.54f,.76f,t):ramp(.54f,.95f,t)):1;
        if (stream) content=ramp(.885f,.98f,p);
    }
}
