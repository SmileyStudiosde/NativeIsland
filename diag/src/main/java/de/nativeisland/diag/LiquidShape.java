package de.nativeisland.diag;

import android.graphics.*;

/** One closed contour for ink, clipping and both edge passes. All lengths are in pixels. */
final class LiquidShape {
    final Path path=new Path();
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix light=new Matrix();
    private final LinearGradient rim=new LinearGradient(0,0,1,0,
        new int[]{0x22ffffff,0xe6ffffff,0x3fc8edff,0x08ffffff,0x7087bed7,0xbfffffff,0x15ffffff},
        new float[]{0,.11f,.28f,.47f,.72f,.91f,1}, Shader.TileMode.CLAMP);
    private float oldWidth,oldLeft,oldTop,oldAngle=Float.NaN;
    LiquidShape() {
        ink.setColor(Color.BLACK);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeJoin(Paint.Join.ROUND);
    }
    static float clamp(float x) { return Math.min(1,Math.max(-1,x)); }
    void contour(RectF box,float radius,float pull,float wave,float impulse) {
        float w=box.width(),h=box.height(),cx=box.centerX(),cy=box.centerY();
        float s=Math.min(h,w);
        float j=clamp(wave), flick=clamp(impulse);
        float l=box.left+Math.max(0,flick)*s*.19f;
        float r=box.right+Math.min(0,flick)*s*.19f;
        float t=box.top,b=box.bottom;
        float rad=Math.min(Math.min((r-l)*.46f,h*.5f),Math.max(0,radius));
        rad*=1-.20f*Math.abs(j)-.22f*Math.abs(flick);
        // Flatten the trailing end and round the leading shoulder within the touch window.
        float a=l+rad*(1+.55f*Math.max(0,-flick));
        float z=r-rad*(1+.55f*Math.max(0,flick));
        float dent=Math.min(s*.09f,.18f*rad);
        float crest=dent*Math.max(0,j);
        float trough=dent*Math.max(0,-j);
        float narrow=Math.min(1,pull/(s*.40f+1));
        float bend=Math.min(s*.034f,rad*.105f);
        float leftIn=bend*(Math.max(0,j)+Math.max(0,flick)*.5f);
        float rightIn=bend*(Math.max(0,j)+Math.max(0,-flick)*.5f);
        leftIn*=1-Math.max(0,-flick);
        rightIn*=1-Math.max(0,flick);
        float yL=cy+.045f*h*flick, yR=cy-.045f*h*flick;
        float kL=.5523f-.12f*Math.max(0,-flick)+.14f*j;
        float kR=.5523f-.12f*Math.max(0,flick)+.14f*j;
        float apex=Math.max(a,Math.min(z,cx+flick*w*.08f));
        // Longer pulls need a wider tangent to keep the tip rounded.
        float tension=.45f+.12f*narrow;
        path.rewind();
        // Two shoulders meet with a horizontal tangent at the tip of the pull.
        path.moveTo(a,t+crest);
        float shoulder=.55f+narrow*.30f;
        path.cubicTo(a+(apex-a)*shoulder,t+crest,apex-(apex-a)*tension,t-pull+trough,apex,t-pull+trough);
        path.cubicTo(apex+(z-apex)*tension,t-pull+trough,z-(z-apex)*shoulder,t+crest,z,t+crest);
        path.cubicTo(z+(r-z)*kR,t+crest,r,t+rad*(1-kR),r,t+rad);
        if (h>2*rad+.1f) {
            float mid=Math.max(t+rad,Math.min(b-rad,yR));
            path.cubicTo(r,t+rad+(mid-t-rad)*.5f,r-rightIn,mid-(mid-t-rad)*.55f,r-rightIn,mid);
            path.cubicTo(r-rightIn,mid+(b-rad-mid)*.55f,r,b-rad-(b-rad-mid)*.5f,r,b-rad);
        }
        path.cubicTo(r,b-rad*(1-kR),z+(r-z)*kR,b-trough,z,b-trough);
        path.cubicTo(z-(z-apex)*.5f,b-trough,apex+(z-apex)*.45f,b-crest,apex,b-crest);
        path.cubicTo(apex-(apex-a)*.45f,b-crest,a+(apex-a)*.5f,b-trough,a,b-trough);
        path.cubicTo(a-(a-l)*kL,b-trough,l,b-rad*(1-kL),l,b-rad);
        if (h>2*rad+.1f) {
            float mid=Math.max(t+rad,Math.min(b-rad,yL));
            path.cubicTo(l,b-rad-(b-rad-mid)*.5f,l+leftIn,mid+(b-rad-mid)*.55f,l+leftIn,mid);
            path.cubicTo(l+leftIn,mid-(mid-t-rad)*.55f,l,t+rad+(mid-t-rad)*.5f,l,t+rad);
        }
        path.cubicTo(l,t+rad*(1-kL),a-(a-l)*kL,t+crest,a,t+crest);
        path.close();
    }
    // Evaluate the zero contour of the smooth union of a rounded head and a
    // tapered capsule. Symmetry gives a single positive root on each scanline.
    private final float[] xs=new float[65],ys=new float[65];
    void stream(RectF head,float length,float width,float corner) {
        float x=head.centerX(),y=head.centerY(),h=head.height()*.5f,w=head.width()*.5f;
        float r=Math.min(corner,Math.min(w,h));
        float last=head.bottom+length;
        float tip=Math.min(Math.max(1,width*.50f),Math.min(w+length*.46f,(last-y)*.68f));
        float neck=Math.max(.5f,Math.min(w*.90f,tip*.80f))*Geometry.ramp(0,h*.7f,length);
        float round=Math.min(tip,(h+length)*.40f);
        float mix=Math.min(h*.42f,Math.min(neck*.64f,length*.4f));
        // Sample more densely at the shoulder and lower pole. No Path.op or offscreen layer.
        for(int i=0;i<=64;i++) {
            float dy;
            if (i<=24) {
                float u=i/24f;
                dy=h*(1-(1-u)*(1-u));
            } else if (i<=48) dy=h+Math.max(0,length-round)*(i-24)/24f;
            else {
                float q=(64-i)/16f;
                dy=h+length-Math.min(round,length)*q*q;
            }
            float cap=h+length-round;
            float body=neck+(tip-neck)*Geometry.ramp(0,cap,dy);
            float bulb=Math.max(0,dy-cap);
            float b=body*(float)Math.sqrt(Math.max(0,1-bulb*bulb/(round*round)));
            float aCorner=Math.max(0,dy-h+r);
            float a=dy<=h?w-r+(float)Math.sqrt(Math.max(0,r*r-aCorner*aCorner)):0;
            float lo=Math.max(a,b),hi=lo+mix;
            // Smooth minimum of signed distances, in pixel units.
            if (i!=0 && mix>.02f && dy<h+mix && dy>h-r-mix) {
                for (int j=0;j<9;j++) {
                    float mid=.5f*(lo+hi),dx=Math.max(0,mid-w+r);
                    float d1=(float)Math.sqrt(dx*dx+aCorner*aCorner)-r;
                    float d2=mid-b,k=Math.max(0,mix-Math.abs(d1-d2));
                    if (Math.min(d1,d2)-k*k/(4*mix)<0) lo=mid; else hi=mid;
                }
            }
            xs[i]=i==64?0:lo; ys[i]=y+dy;
        }
        float k=.552285f;
        path.rewind(); path.moveTo(x,head.top);
        path.lineTo(x+w-r,head.top);
        path.cubicTo(x+w-r+k*r,head.top,x+w,head.top+r-k*r,x+w,head.top+r);
        path.lineTo(x+w,y);
        for (int i=1;i<=64;i++) path.lineTo(x+xs[i],ys[i]);
        for (int i=63;i>=0;i--) path.lineTo(x-xs[i],ys[i]);
        path.lineTo(x-w,head.top+r);
        path.cubicTo(x-w,head.top+r-k*r,x-w+r-k*r,head.top,x-w+r,head.top);
        path.close();
    }
    private final Matrix flip=new Matrix();
    private final RectF shoulders=new RectF();
    // Mirror only the path, leaving artwork and text upright.
    void pendant(RectF box,float radius,float drop,float wave) {
        shoulders.set(box);
        shoulders.top+=drop;
        contour(shoulders,radius,drop,wave,0);
        flip.setScale(1,-1,box.centerX(),box.centerY());
        path.transform(flip);
    }
    void fill(Canvas c,float opacity) {
        ink.setAlpha(Math.round(255*opacity));
        c.drawPath(path,ink);
    }
    // Called inside clipPath. All glow stays inside the silhouette.
    void finish(Canvas c,RectF box,Tune tune,float dp,int color,float opacity,float touch,float wave) {
        float glow=tune.get(15)*opacity;
        if (glow>0) {
            edge.setShader(null); edge.setColor(color);
            stroke(c,dp*6,24*glow);
            stroke(c,dp*2,106*glow);
        }
        float gloss=tune.get(14)*opacity;
        if (tune.get(16)==1 && gloss>0) {
            float angle=17+touch*16+clamp(wave)*13;
            float w=box.width()+box.height()*.28f;
            float x=box.left+w*(touch*.16f-.06f);
            if (oldWidth!=w || oldLeft!=x || oldTop!=box.top || oldAngle!=angle) {
                oldWidth=w; oldLeft=x; oldTop=box.top; oldAngle=angle;
                light.setScale(w,w);
                light.postRotate(angle);
                light.postTranslate(x,box.top);
                rim.setLocalMatrix(light);
            }
            edge.setShader(rim);
            stroke(c,dp*3,45*gloss);
            stroke(c,dp*1.35f,255*gloss);
        }
    }
    private void stroke(Canvas c,float width,float alpha) {
        edge.setStrokeWidth(width); edge.setAlpha(Math.round(alpha)); c.drawPath(path,edge);
    }
}
