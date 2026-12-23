package de.nativeisland.diag;

import android.content.Context;
import android.graphics.*;
import android.os.*;

import android.view.*;
import android.widget.*;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Compact event surface below the camera. The upper touch lane belongs to the player. */
final class EventBadge extends FrameLayout {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path neck=new Path();
    private final RectF body=new RectF();
    private final float dp;
    private final Runnable error;
    private final IntConsumer click;
    private final EventCard details;
    private final LiquidShape glass=new LiquidShape();
    private final Tune surface=Tune.DEFAULT;
    EventCard.Tap cardTap=(index,value,text)->{};
    private float cardStartWidth,bounce=1;
    private boolean folding;
    void anchor(float width,float spring) { cardStartWidth=width; bounce=spring; }

    void fold() {
        folding=true;
        started=SystemClock.uptimeMillis(); duration=170;
        invalidate();
    }
    private Bundle item=Bundle.EMPTY;
    private int top;
    private boolean split,locked;
    private long started;
    private int duration;
    private boolean merging;
    private final LinearLayout cycle;
    private String[] stack;
    boolean merge() {
        if (!split || details.getVisibility()==VISIBLE) return false;
        merging=true;
        started=SystemClock.uptimeMillis(); duration=180; invalidate(); return true;
    }
    private String left="",right="";
    private final Runnable tick=this::updateTime;
    private int px(float n) { return Math.round(n*dp); }
    EventBadge(Context c,float d,IntConsumer action,Runnable fail) {
        super(c); dp=d; click=action; error=fail;
        setWillNotDraw(false); setVisibility(GONE);
        details=new EventCard(c,d,(index,value,text)->cardTap.run(index,value,text),fail);
        addView(details,new LayoutParams(-1,px(194)));
        cycle=new LinearLayout(c);
        cycle.setVisibility(GONE);
        addView(cycle,new LayoutParams(-1,px(40),Gravity.BOTTOM));
        setOnClickListener(v->click.accept(0));
        ink.setTextAlign(Paint.Align.CENTER); ink.setTypeface(Typeface.DEFAULT_BOLD);
    }
    void bind(Bundle data,int header,boolean hasMusic,boolean open,boolean keyguard,int ms) {
        boolean fresh=getVisibility()!=VISIBLE || split!=hasMusic || locked!=keyguard ||
            data.getInt("identity")!=item.getInt("identity") || open!=(details.getVisibility()==VISIBLE);
        locked=keyguard; split=hasMusic; top=header; item=keyguard?Bundle.EMPTY:data;
        setVisibility(VISIBLE);
        setEnabled(!locked);
        String[] list=locked || open?null:item.getStringArray("stack");
        if (!java.util.Arrays.equals(list,stack)) {
            stack=list;
            cycle.removeAllViews();
            if (stack!=null) for (int i=0;i<stack.length;i++) {
                int slot=i;
                View button=new View(getContext());
                button.setContentDescription(Plugin.valueOf(stack[i]).label);
                button.setOnClickListener(v->{
                    cardTap.run(Protocol.SELECT,slot,null);
                });
                cycle.addView(button,new LinearLayout.LayoutParams(0,-1,1));
            }
        }
        cycle.setVisibility(stack==null?GONE:VISIBLE);
        if (fresh || merging) {
            started=SystemClock.uptimeMillis(); duration=open?480:ms;
            folding=false;
        }
        merging=false;
        if (open) {
            LayoutParams params=(LayoutParams)details.getLayoutParams();
            int y=top+(split?px(7):0);
            if (params.topMargin!=y || params.leftMargin!=px(12)) {
                params.topMargin=y; params.leftMargin=params.rightMargin=px(12);
                details.setLayoutParams(params);
            }
            details.bind(item);
        } else if (details.getVisibility()==VISIBLE) details.clear();
        updateTime(); invalidate();
    }
    static String clock(long stamp,long now,boolean seconds) {
        long sec=stamp<0?Math.max(0,now+stamp)/1000:Math.max(0,stamp-now+999)/1000;
        if (!seconds) return ((sec+59)/60)+" min";
        return sec>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",sec/3600,sec/60%60,sec%60):
                String.format(Locale.ROOT,"%02d:%02d",sec/60,sec%60);
    }
    private void updateTime() {
        removeCallbacks(tick);
        long stamp=item.getLong("time"),now=System.currentTimeMillis();
        left=locked?"●":item.getString("label","");
        right=locked?"●":stamp==0?"":clock(stamp,now,item.getBoolean("seconds",true));
        setContentDescription(locked?"Island":left+" "+right);
        if (stamp<0 || stamp>now) postDelayed(tick,1000);
        invalidate();
    }
    void clear() {
        removeCallbacks(tick); setVisibility(GONE); item=Bundle.EMPTY;
        stack=null; cycle.removeAllViews(); cycle.setVisibility(GONE); details.clear(); folding=false;
        setContentDescription(null);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (folding) return true;
        if (locked || (split && e.getActionMasked()==MotionEvent.ACTION_DOWN && e.getY()<top)) return false;
        return super.dispatchTouchEvent(e);
    }
    @Override protected void dispatchDraw(Canvas c) {
        if (details.getVisibility()!=VISIBLE) { super.dispatchDraw(c); return; }
        int save=c.save();
        try {
            c.clipPath(glass.path);
            super.dispatchDraw(c);
            glass.finish(c,body,surface,dp,EventCard.tint(item.getString("type","")),1,0,0);
        } catch(Throwable ex) { post(error); }
        finally { c.restoreToCount(save); }
    }
    private void card(Canvas c,float u,float x,float y) {
        float e=folding?1-Geometry.ramp(0,1,u):StatusIsland.expansionCurve(u,bounce);
        float stretch=4*e*(1-e);
        float half=.5f*(cardStartWidth+(getWidth()-px(24)-cardStartWidth)*(e+.09f*stretch));
        float h=dp*(36+158*(e-.08f*stretch));
        body.set(Math.max(0,x-half),y,Math.min(getWidth(),x+half),y+h);
        glass.contour(body,(18+13*e)*dp,0,stretch*.65f,0);
        glass.fill(c,1);
        details.setAlpha(Geometry.ramp(.32f,.92f,e));
        details.setTranslationY(dp*(e-1)*25);
        details.setScaleX(.93f+.07f*e); details.setScaleY(.93f+.07f*e);
    }
    @Override protected void onDraw(Canvas c) {
        try {
            float u=Math.min(1,(SystemClock.uptimeMillis()-started)/(float)Math.max(1,duration));
            if (u<1) postInvalidateOnAnimation();
            if (merging) u=1-u;
            float k=StatusIsland.expansionCurve(u,1);
            float x=getWidth()*.5f;
            float y=top+(split?dp*7:0);
            if (details.getVisibility()==VISIBLE) { card(c,u,x,y); return; }
            float base=getHeight()-(stack==null?0:px(40));
            float h=base-y;
            float half=x*(.65f+.35f*k);
            body.set(Math.max(0,x-half),y+(1-k)*h*.24f,Math.min(getWidth(),x+half),base);
            if (stack!=null) {
                for (int i=stack.length-1;i>=0;i--) {
                    float cx=(i+.5f)*getWidth()/stack.length,cy=base+dp*19;
                    ink.setColor(EventCard.tint(stack[i])); c.drawCircle(cx,cy,dp*15,ink);
                    ink.setColor(0xff13191f); c.drawCircle(cx,cy,dp*14,ink);
                    ink.setColor(Color.WHITE); ink.setTextSize(13*dp);
                    String symbol=switch(stack[i]) {
                        case "TIMER","ALARM" -> "◷"; case "DOWNLOAD" -> "↓"; case "CALL" -> "☎";
                        case "CHARGE","LOW" -> "ϟ"; case "SMART" -> "✉"; case "RECORD" -> "●";
                        case "AUDIO" -> "BT"; case "TORCH" -> "☀"; default -> "♪";
                    };
                    c.drawText(symbol,cx,cy+4*dp,ink);
                }
            }
            if (merging) {
                c.translate(0,-(1-u)*h*.84f);
                c.scale(.33f+.67f*u,.33f+.67f*u,x,body.centerY());
            }
            ink.setStyle(Paint.Style.FILL); ink.setColor(Color.BLACK);
            float r=Math.min(22*dp,h*.5f);
            if (split && u<.88f) {
                float a=dp*17*(1-Geometry.ramp(.23f,.88f,u));
                float b=body.top+dp*3,t=top-3*dp;
                neck.rewind(); neck.moveTo(x-a*1.7f,t);
                neck.cubicTo(x-a*.28f,t+dp,x-a*.28f,b-dp,x-a*1.7f,b);
                neck.lineTo(x+a*1.7f,b);
                neck.cubicTo(x+a*.28f,b-dp,x+a*.28f,t+dp,x+a*1.7f,t);
                neck.close(); c.drawPath(neck,ink);
            }
            c.drawRoundRect(body,r,r,ink);
            ink.setStyle(Paint.Style.STROKE); ink.setStrokeWidth(dp*1.4f);
            int accent=locked?0xff9af0dc:EventCard.tint(item.getString("type",""));
            ink.setColor(0x55000000|(accent&0xffffff)); c.drawRoundRect(body,r,r,ink);
            ink.setStyle(Paint.Style.FILL); ink.setTextSize(12*dp); ink.setColor(accent);
            float cy=details.getVisibility()==VISIBLE?y+24*dp:body.centerY()+4*dp;
            float lane=split?x*.49f:x*.60f;
            if (right.isEmpty() && split) c.drawText(left,x,cy,ink);
            else if (right.isEmpty()) {
                c.drawText("●",x-lane,cy,ink);
                text(c,left,x+lane*.78f,cy,x*.78f);
            } else {
                text(c,left,x-lane,cy,x*.74f);
                text(c,right,x+lane,cy,x*.75f);
            }
        } catch(Throwable ex) { post(error); }
    }
    private void text(Canvas c,String label,float x,float y,float max) {
        float old=ink.getTextSize();
        ink.setTextSize(old*Math.min(1,max/Math.max(1,ink.measureText(label))));
        c.drawText(label,x,y,ink); ink.setTextSize(old);
    }
}
