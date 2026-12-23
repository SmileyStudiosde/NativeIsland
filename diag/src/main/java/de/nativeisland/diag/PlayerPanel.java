package de.nativeisland.diag;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

/** Inline controls in the same LaunchableFrameLayout as the compact artwork. */
final class PlayerPanel {
    final LinearLayout body;
    final RectF window;
    final int width,height;
    private final LinearLayout row;
    private final ImageView image;
    private final TextView title,artist;
    private final Button prev,toggle,next;
    private final float dp;
    private int px(float n) { return Math.round(n*dp); }

    PlayerPanel(StatusHost host,RectF anchor,IntConsumer action) {
        Context c=host.chip().getContext();
        dp=c.getResources().getDisplayMetrics().density;
        int available=(int)(2*Math.min(anchor.centerX(),host.displayWidth()-anchor.centerX()))-px(16);
        int outer=Math.min(available,px(374));
        outer-=((outer-(int)anchor.width())&1);
        width=outer-2*px(14);
        if (width<anchor.width()) throw new IllegalStateException();
        int safeTop=px(19);
        height=safeTop+px(156);
        window=new RectF(anchor.centerX()-outer/2f,anchor.top,anchor.centerX()+outer/2f,anchor.top+height+px(18));
        body=new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(px(18),safeTop,px(18),px(12));
        LinearLayout song=new LinearLayout(c);
        song.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(song,-1,px(76));
        image=new ImageView(c) {
            private final Path mask=new Path();
            @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
                super.onSizeChanged(w,h,oldW,oldH);
                mask.rewind();
                mask.addRoundRect(0,0,w,h,px(14),px(14),Path.Direction.CW);
            }
            @Override protected void onDraw(Canvas canvas) {
                int save=canvas.save();
                try { canvas.clipPath(mask); super.onDraw(canvas); }
                finally { canvas.restoreToCount(save); }
            }
        };
        GradientDrawable tile=new GradientDrawable();
        tile.setColor(0xff242426); tile.setCornerRadius(px(14));
        image.setBackground(tile);
        song.addView(image,px(74),px(74));
        LinearLayout labels=new LinearLayout(c);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(px(14),0,0,0);
        song.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        title=new TextView(c); title.setTextSize(18); title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD); title.setSingleLine(); title.setEllipsize(TextUtils.TruncateAt.END);
        artist=new TextView(c); artist.setTextSize(14); artist.setTextColor(0xffbfc1c6);
        artist.setSingleLine(); artist.setEllipsize(TextUtils.TruncateAt.END);
        artist.setPadding(0,px(3),0,0);
        labels.addView(title); labels.addView(artist);
        row=new LinearLayout(c);
        row.setPadding(0,px(12),0,0);
        body.addView(row,-1,px(60));
        prev=button("Zurück",Protocol.PREV,action);
        toggle=button("Pause",Protocol.TOGGLE,action);
        next=button("Weiter",Protocol.NEXT,action);
    }
    private Button button(String text,int code,IntConsumer click) {
        Button b=new GlassButton(row.getContext(),code);
        b.setAllCaps(false); b.setText(text); b.setTextSize(14); b.setTextColor(Color.WHITE);
        b.setSingleLine(); b.setHorizontallyScrolling(false);
        b.setGravity(Gravity.CENTER); b.setEllipsize(TextUtils.TruncateAt.END);
        b.setPadding(0,0,0,0); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setStateListAnimator(null);
        b.setBackground(pill(0xff242426));
        b.setOnClickListener(v->{
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            v.setScaleX(.85f); v.setScaleY(.85f);
            v.animate().scaleX(1).scaleY(1).setDuration(265)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2.5f)).start();
            click.accept(code);
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
        lp.setMargins(px(3),0,px(3),0);
        row.addView(b,lp);
        return b;
    }
    private GradientDrawable pill(int color) {
        int light=Color.rgb(Math.min(255,Color.red(color)+32),Math.min(255,Color.green(color)+32),Math.min(255,Color.blue(color)+32));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{light,color,color});
        bg.setStroke(Math.max(1,px(.8f)),0x70ffffff); bg.setCornerRadius(px(24));
        return bg;
    }
    static boolean supports(int action,long flags,boolean playing) {
        long required=switch(action) {
            case Protocol.PREV -> PlaybackState.ACTION_SKIP_TO_PREVIOUS;
            case Protocol.NEXT -> PlaybackState.ACTION_SKIP_TO_NEXT;
            case Protocol.TOGGLE -> PlaybackState.ACTION_PLAY_PAUSE |
                    (playing?PlaybackState.ACTION_PAUSE:PlaybackState.ACTION_PLAY);
            default -> 0;
        };
        return (flags & required)!=0;
    }
    void update(Bundle data,Bitmap art,boolean playing,int accent) {
        if (playing) {
            String name=data.getString("title","");
            title.setText(name.isBlank()?"Spotify":name);
            artist.setText(data.getString("artist",""));
            image.setImageBitmap(art);
            image.setVisibility(art==null?View.GONE:View.VISIBLE);
            toggle.setBackground(pill(accent));
            toggle.setTextColor(Color.luminance(accent)>.28?Color.BLACK:Color.WHITE);
        }
        long flags=data.getLong("actions");
        prev.setEnabled(playing && supports(Protocol.PREV,flags,true));
        next.setEnabled(playing && supports(Protocol.NEXT,flags,true));
        toggle.setText(playing?"Pause":"Play");
        toggle.setEnabled(supports(Protocol.TOGGLE,flags,playing));
        for (Button b:new Button[]{prev,toggle,next}) b.setAlpha(b.isEnabled()?1f:.38f);
    }
}
