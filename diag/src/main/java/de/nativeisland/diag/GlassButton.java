package de.nativeisland.diag;

import android.content.Context;
import android.graphics.*;
import android.widget.Button;

/** Retain Button semantics and the accessible text while drawing transport glyphs. */
final class GlassButton extends Button {
    private final int code;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path triangle=new Path();
    GlassButton(Context c,int action) {
        super(c); code=action;
        triangle.moveTo(-7,-10); triangle.lineTo(8,0); triangle.lineTo(-7,10); triangle.close();
        ink.setStrokeJoin(Paint.Join.ROUND);
        ink.setStyle(Paint.Style.FILL_AND_STROKE);
        ink.setStrokeWidth(1.4f);
    }
    @Override protected void onDraw(Canvas c) {
        int n=c.save();
        float s=Math.min(getWidth(),getHeight())/48f;
        c.translate(getWidth()*.5f,getHeight()*.5f);
        c.scale(code==Protocol.PREV?-s:s,s);
        ink.setColor(getCurrentTextColor());
        if (code==Protocol.TOGGLE && "Pause".contentEquals(getText())) {
            c.drawRoundRect(-8,-10,-3,10,1,1,ink);
            c.drawRoundRect(3,-10,8,10,1,1,ink);
        } else {
            if (code!=Protocol.TOGGLE) {
                c.drawRoundRect(7,-10,9,10,1,1,ink);
                c.translate(-3,0);
            }
            c.drawPath(triangle,ink);
        }
        c.restoreToCount(n);
    }
}
