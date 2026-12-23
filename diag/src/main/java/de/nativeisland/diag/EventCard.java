package de.nativeisland.diag;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;


/** SystemUI receives display values and action indices, never PendingIntents. */
final class EventCard extends FrameLayout {
    interface Tap { void run(int index,int value,String text); }
    static final int EDIT=-6, FOLD=-7, DISMISS=-8;
    private final Tap tap;
    private final float dp;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final LinearLayout row;
    private final SeekBar slider;
    private final Button close;
    private final EditText reply;
    private final RectF tile=new RectF();
    private final Path mask=new Path();
    private final Runnable tick=this::refresh;
    private final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    private Bundle item=Bundle.EMPTY;
    private String type="",clock="",sub="",heading="",line="",extra="";
    private Bitmap icon;
    private int accent,token;
    private boolean typing;
    private long start;
    private float fraction;
    private final Runnable fail;
    private int px(float n) { return Math.round(n*dp); }
    static int tint(String type) {
        return switch(type) {
            case "TORCH" -> 0xffffdc82;
            case "TIMER","ALARM" -> 0xffffa04c;
            case "CALL","CHARGE" -> 0xff70ec9c;
            case "LOW","RECORD" -> 0xffff7e79;
            case "AUDIO","DOWNLOAD" -> 0xff78baff;
            case "RINGER" -> 0xffc7a6ff;
            default -> 0xff85e5d7;
        };
    }
    EventCard(Context c,float d,Tap cb,Runnable failed) {
        super(c); dp=d; tap=cb; fail=failed;
        setWillNotDraw(false); setVisibility(GONE); setClickable(true);
        row=new LinearLayout(c);
        LayoutParams r=new LayoutParams(-1,px(46),Gravity.BOTTOM);
        r.setMargins(px(14),0,px(14),px(16));
        addView(row,r);
        close=button("×",false);
        close.setTextSize(23); close.setContentDescription("Einklappen");
        close.setOnClickListener(v->tap.run(FOLD,0,null));
        LayoutParams lp=new LayoutParams(px(37),px(37),Gravity.TOP|Gravity.END);
        lp.setMargins(0,px(19),px(18),0);
        addView(close,lp);
        slider=new SeekBar(c);
        slider.setContentDescription("Helligkeit"); slider.setMin(1);
        slider.setSplitTrack(false);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            private boolean dragging;
            public void onStartTrackingTouch(SeekBar s){ dragging=true; tap.run(Protocol.KEEP,12000,null); }
            public void onStopTrackingTouch(SeekBar s){ dragging=false; tap.run(Protocol.LEVEL,s.getProgress(),null); }
            public void onProgressChanged(SeekBar s,int v,boolean user) {
                if (user && !dragging) tap.run(Protocol.LEVEL,v,null);
            }
        });
        LayoutParams range=new LayoutParams(-1,px(40));
        range.setMargins(px(10),px(89),px(10),0);
        addView(slider,range);
        reply=new EditText(c);
        reply.setSaveEnabled(false); reply.setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);
        reply.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_ACTION_DONE);
        reply.setSingleLine(true); reply.setHint("Antwort schreiben");
        reply.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});
        reply.setTextColor(Color.WHITE); reply.setHintTextColor(0xff9399a1); reply.setTextSize(15);
        reply.setVisibility(GONE);
        LayoutParams edit=new LayoutParams(-1,px(46)); edit.setMargins(px(20),px(84),px(20),0);
        addView(reply,edit);
    }

    void clear() {
        removeCallbacks(tick);
        endEdit(); setVisibility(GONE);
        item=Bundle.EMPTY; token=0; icon=null;
        heading=line=sub=extra=clock=type="";
        row.removeAllViews(); setContentDescription(null);
    }
    private void endEdit() {
        if (!typing) return;
        typing=false;
        reply.setText(""); reply.clearFocus(); reply.setVisibility(GONE);
        try { getContext().getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getWindowToken(),0); }
        catch(RuntimeException ignored) {}
        tap.run(EDIT,0,null);
    }
    private Button button(String text,boolean primary) {
        Button b=new Button(getContext());
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(0,0,0,0); b.setStateListAnimator(null);
        b.setAllCaps(false); b.setSingleLine(); b.setHorizontallyScrolling(false);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setTextSize(14); b.setTextColor(primary?Color.BLACK:Color.WHITE);
        b.setTypeface(medium); b.setGravity(Gravity.CENTER); b.setText(text);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            primary?new int[]{accent|0x00151515,accent}:new int[]{0xff303135,0xff1a1b1e});
        bg.setCornerRadius(px(32)); bg.setStroke(Math.max(1,px(.6f)),primary?0x55ffffff:0x34ffffff);
        b.setBackground(bg);
        return b;
    }
    private void control(String label,boolean primary,Runnable perform) {
        Button b=button(label,primary);
        int expected=token;
        b.setOnClickListener(v->{
            if (token!=expected || !isShown()) return;
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            v.setScaleX(.92f); v.setScaleY(.90f);
            v.animate().scaleX(1).scaleY(1).setDuration(245)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
            perform.run();
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
        lp.setMargins(px(4),0,px(4),0);
        row.addView(b,lp);
    }
    private void compose(int index) {
        typing=true; tap.run(EDIT,1,null);
        reply.setVisibility(VISIBLE); reply.requestFocus();
        reply.post(()->{
            if (typing) try {
                getContext().getSystemService(InputMethodManager.class).showSoftInput(reply,InputMethodManager.SHOW_IMPLICIT);
            } catch(RuntimeException ignored) {}
        });
        row.removeAllViews();
        control("Abbrechen",false,()->{ endEdit(); actions(); invalidate(); });
        control("Senden",true,()->{
            String text=reply.getText().toString().trim();
            if (text.isEmpty()) return;
            endEdit(); tap.run(index,0,text); actions(); invalidate();
        });
        invalidate();
    }
    private void actions() {
        row.removeAllViews();
        String[] names=item.getStringArray("buttons");
        int count=names==null?0:Math.min(3,names.length);
        if ("AUDIO".equals(type)) control("Audioausgabe",true,()->tap.run(Protocol.OUTPUT,0,null));
        for (int i=0;i<count;i++) {
            int index=i;
            boolean highlight=item.getInt("chosen",0)==i;
            control(names[i],highlight,()->{
                if (index==item.getInt("reply",-1)) compose(index);
                else tap.run(index,0,null);
            });
        }
        if (count==0 && (type.equals("TIMER") || type.equals("ALARM")))
            control("Uhr öffnen",true,()->tap.run(Protocol.CLOCK,0,null));
        if (type.equals("ALARM") && item.getBoolean("nextAlarm"))
            control("Wecker aus",false,()->tap.run(Protocol.ALARM_OFF,0,null));
        if (row.getChildCount()==0)
            control("Ausblenden",false,()->tap.run(DISMISS,0,null));
    }
    void bind(Bundle data) {
        if (item==data && getVisibility()==VISIBLE) return;
        boolean first=getVisibility()!=VISIBLE || item.getInt("identity")!=data.getInt("identity");
        if (typing && data.getInt("token")!=token) endEdit();
        item=data; token=data.getInt("token"); type=data.getString("type","");
        accent=tint(type);
        icon=data.getParcelable("icon",Bitmap.class);
        heading=data.getString("name",data.getString("label",""));
        line=data.getString("detail",data.getString("title",""));
        String hint=data.getString("hint","");
        if (!hint.isEmpty()) line=hint;
        int max=data.getInt("max");
        slider.setVisibility(max>1?VISIBLE:GONE);
        if (max>1) {
            slider.setMax(max); slider.setProgress(Math.min(max,Math.max(1,data.getInt("level"))));
            slider.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
            slider.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        }
        if (first) start=SystemClock.uptimeMillis();
        setVisibility(VISIBLE);
        if (!typing) actions();
        refresh();
    }
    private void refresh() {
        removeCallbacks(tick);
        long now=System.currentTimeMillis(),stamp=item.getLong("time");
        clock=stamp==0?"":EventBadge.clock(stamp,now,true);
        int pct=item.getInt("percent",-1);
        fraction=pct*.01f; extra="";
        sub=line;
        if (type.equals("AUDIO")) {
            sub=line+(pct>=0?"  ·  "+pct+" % Akku":"");
            if (pct<0 && "Verbunden".equals(line)) extra="Akkustand nicht verfügbar";
        } else if (type.equals("LOW") || type.equals("CHARGE") || type.equals("DOWNLOAD")) {
            sub=pct>=0?pct+" %":item.getString("label","");
            extra=line;
        } else if (stamp>0) {
            long length=item.getLong("duration",stamp-item.getLong("observed",now));
            fraction=Math.min(1,Math.max(0,(stamp-now)/(float)Math.max(1,length)));
            sub=clock;
        } else if (stamp<0) sub=clock;
        else if (type.equals("RINGER") || type.equals("CALL") || type.equals("RECORD")) sub=item.getString("label","");
        if (item.containsKey("hint")) sub=item.getString("hint");
        setContentDescription(heading+" · "+sub+" "+extra);
        if (stamp<0 || stamp>now) postDelayed(tick,1000);
        invalidate();
    }
    private void text(Canvas c,String s,float x,float y,float max,float size,int color,Typeface font) {
        if (s.isEmpty() || max<=0) return;
        ink.setTextSize(dp*size); ink.setColor(color); ink.setTypeface(font);
        ink.setStyle(Paint.Style.FILL);
        if (ink.measureText(s)>max) s=s.substring(0,ink.breakText(s,true,Math.max(0,max-ink.measureText("…")),null))+"…";
        c.drawText(s,x,y,ink);
    }
    private void glyph(Canvas c) {
        int n=c.save();
        c.translate(px(46),px(59)); c.scale(dp,dp);
        tile.set(-26,-26,26,26);
        if (icon!=null && !icon.isRecycled()) {
            mask.rewind(); mask.addRoundRect(tile,14,14,Path.Direction.CW);
            c.clipPath(mask); ink.setColor(Color.WHITE); c.drawBitmap(icon,null,tile,ink);
        } else {
            ink.setStyle(Paint.Style.FILL); ink.setColor(0x23000000|(accent&0xffffff));
            c.drawCircle(0,0,26,ink);
            ink.setColor(accent); ink.setStrokeCap(Paint.Cap.ROUND); ink.setStrokeJoin(Paint.Join.ROUND);
            ink.setStyle(Paint.Style.STROKE); ink.setStrokeWidth(2.4f);
            mask.rewind();
            switch(type) {
                case "TORCH" -> {
                    mask.moveTo(-10,-9); mask.lineTo(10,-9); mask.lineTo(5,0); mask.lineTo(5,13);
                    mask.lineTo(-5,13); mask.lineTo(-5,0); mask.close(); c.drawPath(mask,ink);
                    c.drawLine(-10,-14,10,-14,ink); c.drawCircle(0,5,1.3f,ink);
                }
                case "CHARGE","LOW" -> {
                    c.drawRoundRect(-14,-8,12,8,3,3,ink); c.drawLine(15,-3,15,3,ink);
                    ink.setStyle(Paint.Style.FILL); c.drawRoundRect(-10,-4,4,4,1,1,ink);
                }
                case "TIMER","ALARM" -> {
                    c.drawCircle(0,2,12,ink); c.drawLine(-3,-14,3,-14,ink);
                    c.drawLine(0,2,0,-5,ink); c.drawLine(0,2,5,4,ink);
                    if (type.equals("ALARM")) { c.drawLine(-13,-8,-9,-12,ink); c.drawLine(13,-8,9,-12,ink); }
                }
                case "AUDIO" -> {
                    c.drawArc(-13,-12,13,14,180,180,false,ink);
                    c.drawRoundRect(-13,0,-7,11,2,2,ink); c.drawRoundRect(7,0,13,11,2,2,ink);
                }
                case "RINGER" -> {
                    mask.moveTo(-13,-5); mask.lineTo(-7,-5); mask.lineTo(1,-12); mask.lineTo(1,12);
                    mask.lineTo(-7,5); mask.lineTo(-13,5); mask.close(); c.drawPath(mask,ink);
                    c.drawArc(-4,-9,13,9,-58,116,false,ink);
                }
                case "DOWNLOAD" -> {
                    c.drawLine(0,-13,0,6,ink); c.drawLine(-7,0,0,7,ink); c.drawLine(7,0,0,7,ink); c.drawLine(-10,12,10,12,ink);
                }
                case "RECORD" -> { c.drawCircle(0,0,14,ink); ink.setStyle(Paint.Style.FILL); c.drawCircle(0,0,8,ink); }
                case "CALL" -> { c.drawArc(-10,-17,24,17,100,100,false,ink); c.drawCircle(-9,-7,3,ink); c.drawCircle(7,15,3,ink); }
                default -> { c.drawRoundRect(-13,-9,13,9,3,3,ink); c.drawLine(-12,-7,0,2,ink); c.drawLine(12,-7,0,2,ink); }
            }
        }
        c.restoreToCount(n);
    }
    @Override protected void onDraw(Canvas c) {
        try {
            glyph(c);
            boolean large=!clock.isEmpty() || type.equals("LOW") || type.equals("CHARGE") || type.equals("DOWNLOAD");
            text(c,heading,86*dp,48*dp,getWidth()-148*dp,16,Color.WHITE,medium);
            text(c,sub,86*dp,78*dp,getWidth()-110*dp,large?24:15,large?accent:0xffe6e7ea,large?medium:Typeface.DEFAULT);
            if (typing || slider.getVisibility()==VISIBLE) return;
            if (fraction>=0) {
                float f=Geometry.ramp(0,420,SystemClock.uptimeMillis()-start);
                if (f<1) postInvalidateOnAnimation();
                ink.setStyle(Paint.Style.FILL); ink.setColor(0xff292a2d);
                float y=extra.isEmpty()?105*dp:119*dp;
                c.drawRoundRect(22*dp,y,getWidth()-22*dp,y+5*dp,3*dp,3*dp,ink);
                ink.setColor(accent);
                c.drawRoundRect(22*dp,y,22*dp+(getWidth()-44*dp)*fraction*f,y+5*dp,3*dp,3*dp,ink);
            }
            text(c,extra,22*dp,108*dp,getWidth()-44*dp,13,0xffc5c6cb,Typeface.DEFAULT);
            if (type.equals("SMART") && !sub.isEmpty()) {
                ink.setTextSize(15*dp);
                int cut=ink.breakText(sub,true,getWidth()-110*dp-ink.measureText("…"),null);
                if (ink.measureText(sub)>getWidth()-110*dp)
                    text(c,sub.substring(cut),86*dp,99*dp,getWidth()-110*dp,15,0xffe6e7ea,Typeface.DEFAULT);
            }
        } catch(RuntimeException e) { post(fail); }
    }
}
