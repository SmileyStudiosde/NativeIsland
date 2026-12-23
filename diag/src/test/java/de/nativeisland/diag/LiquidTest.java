package de.nativeisland.diag;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.FrameLayout;
import java.io.*;
import java.util.Arrays;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37, qualifiers="w412dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LiquidTest {
    private static File output(String name) {
        File dir=new File(System.getProperty("nativeisland.previewDir"));
        dir.mkdirs();
        return new File(dir,name);
    }
    private static void image(Bitmap b,String name) throws Exception {
        try(FileOutputStream stream=new FileOutputStream(output(name))) {
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,stream));
        }
    }
    @Test public void freshDefaultsRemainBouncyAndOldStreamIsKept() {
        Context c=RuntimeEnvironment.getApplication();
        var prefs=c.getSharedPreferences("tuning",0);
        var safety=c.getSharedPreferences("safety",0);
        prefs.edit().clear().apply();
        safety.edit().clear().apply();
        Tune t=Tune.load(c);
        assertTrue(t.isProfile(1)); assertFalse(t.stream());
        assertEquals(36,t.get(6),0); assertEquals(-3,t.get(7),0);
        assertEquals(0,t.get(20),0); assertEquals(1,t.get(21),0);
        safety.edit().putBoolean("unfinished",false).apply();
        assertTrue(Tune.load(c).isProfile(1));
        prefs.edit().clear().apply();
        assertTrue(Tune.load(c).stream());
        prefs.edit().putFloat("v0",.84f).remove("v20").remove("v21").apply();
        t=Tune.load(c);
        assertEquals(.84f,t.get(0),0); assertTrue(t.stream());
        float[] values=t.copy();
        values[20]=-13.25f; values[21]=0;
        new Tune(values).save(c);
        assertArrayEquals(values,Tune.load(c).copy(),0);
        values[21]=.5f;
        assertThrows(IllegalArgumentException.class,()->new Tune(values));
    }
    @Test public void insetsShareOneCameraAxisAcrossResolutionsAndHiddenBars() {
        for(int w:new int[]{1080,1236,1344,1440}) {
            DisplayCutout camera=new DisplayCutout(Insets.of(0,128,0,0),null,
                new Rect(w/2+41,49,w/2+84,97),null,null,Insets.NONE);
            WindowInsets in=new WindowInsets.Builder().setDisplayCutout(camera)
                .setInsetsIgnoringVisibility(WindowInsets.Type.statusBars(),Insets.of(0,150,0,0))
                .setVisible(WindowInsets.Type.statusBars(),false).build();
            float[] values=Tune.FRESH.copy(); values[20]=-8.5f;
            Tune t=new Tune(values);
            RectF result=Geometry.displayTarget(in,null,w,3,t);
            assertEquals(w/2f+37,result.centerX(),0);
            assertEquals(64,result.centerY(),0);
            assertEquals(108,result.height(),0);
            assertEquals(Math.round(result.left),result.left,0);
            WindowInsets hidden=new WindowInsets.Builder().setInsetsIgnoringVisibility(
                WindowInsets.Type.statusBars(),Insets.of(0,150,0,0)).build();
            assertEquals(result,Geometry.displayTarget(hidden,camera,w,3,t));
            assertEquals(66,Geometry.displayTarget(hidden,null,w,3,t).centerY(),0);
            assertNull(Geometry.displayTarget(new WindowInsets.Builder().build(),null,w,3,t));
        }
    }
    @Test public void cameraWinsRegardlessOfStatusBar() {
        for(int bars:new int[]{0,99,144,167}) {
            DisplayCutout camera=new DisplayCutout(Insets.of(0,128,0,0),null,
                new Rect(590,60,635,119),null,null,Insets.NONE);
            WindowInsets in=new WindowInsets.Builder().setDisplayCutout(camera)
                .setInsetsIgnoringVisibility(WindowInsets.Type.statusBars(),Insets.of(0,bars,0,0))
                .setVisible(WindowInsets.Type.statusBars(),false).build();
            for(float gap:new float[]{-10,-3,0,1,3,7.25f,64}) {
                float[] a=Tune.DEFAULT.copy(); a[7]=gap;
                RectF r=Geometry.cameraTarget(in.getDisplayCutout(),1236,3,new Tune(a));
                assertEquals(Math.round(Math.max(6,89.5f+gap*3-54)),r.top,0);
                assertEquals(612.5,r.centerX(),0);
            }
        }
    }
    @Test public void upgradeKeepsCustomTempoAndResetsObsoleteGap() {
        Context c=RuntimeEnvironment.getApplication();
        var p=c.getSharedPreferences("tuning",0);
        p.edit().clear().putFloat("v7",-3).putFloat("v0",.72f).apply();
        Tune t=Tune.load(c);
        assertEquals(.72f,t.get(0),0);
        assertEquals(-3,t.get(7),0);
        p.edit().putFloat("v7",52).putFloat("v12",1.3f).apply();
        assertEquals(-3,Tune.load(c).get(7),0);
        assertEquals(1.3f,Tune.load(c).get(12),0);
        assertEquals(.72f,Tune.load(c).get(0),0);
        assertTrue(Tune.DEFAULT.isProfile(4));
        float[] v=t.profile(3).copy();
        v[7]=42.25f; v[14]=.33f; v[15]=0; v[16]=0;
        new Tune(v).save(c);
        assertArrayEquals(v,Tune.load(c).copy(),0);
        for(int i=0;i<5;i++) assertTrue(t.profile(i).isProfile(i));
        p.edit().clear().apply();
    }
    @Test public void pullStaysWithinAvailableSpaceAndSettles() {
        RectF dest=Geometry.target(3,618,144,1236);
        RectF from=new RectF(65,850,1171,2540);
        Geometry g=new Geometry();
        float max=0;
        for(int i=0;i<=1300;i++) {
            float p=i*.001f;
            RectF raw=new RectF(from); raw.offset(0,p*(dest.top-from.top));
            g.frame(from,dest,raw,p,60,3,true);
            assertTrue(g.rect.top-g.pull>=dest.top-.001f);
            max=Math.max(max,g.pull);
        }
        assertTrue(max>90);
        assertEquals(0,g.pull,.001);
        assertTrue(Geometry.oscillation(.05f,Tune.DEFAULT)>.4);
        assertTrue(Geometry.oscillation(.15f,Tune.DEFAULT)<0);
    }
    @Test public void singlePulseEvenIfSpringReboundsWithHorizontalDrift() {
        RectF dest=Geometry.target(3,618.5f,75,1236);
        RectF from=new RectF(65,850,1171,2540);
        Geometry g=new Geometry();
        long now=android.os.SystemClock.uptimeMillis();
        g.frame(from,dest,dest,1,60,3,true);
        assertTrue(g.settle(dest,3,now+55));
        assertTrue(g.rect.width()>dest.width()*1.1f);
        assertTrue(g.rect.height()<dest.height());
        assertEquals(dest.centerX(),g.rect.centerX(),.0001f);
        assertTrue(g.settle(dest,3,now+170));
        assertTrue(g.rect.width()<dest.width()*.96f);
        assertEquals(dest.centerY(),g.rect.centerY(),.0001f);
        assertFalse(g.settle(dest,3,now+500));
        assertEquals(dest,g.rect);
        assertEquals(0,g.wave,0);
    }
    @Test public void entireChildIsClippedByAnimatedPath() {
        Context c=RuntimeEnvironment.getApplication();
        LiquidContainer layer=new LiquidContainer(c,1,()->fail("clip"));
        View child=new View(c); child.setBackgroundColor(Color.MAGENTA);
        layer.addView(child,new FrameLayout.LayoutParams(-1,-1));
        layer.measure(View.MeasureSpec.makeMeasureSpec(400,1073741824),View.MeasureSpec.makeMeasureSpec(200,1073741824));
        layer.layout(0,0,400,200);
        Bitmap b=Bitmap.createBitmap(400,200,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);
        LiquidShape shape=new LiquidShape();
        RectF box=new RectF();
        Region region=new Region(),clip=new Region(0,0,400,200);
        int[] pixels=new int[400*200];
        for(int i=0;i<=80;i++) {
            float t=i/80f,w=150+t*210,h=36+t*140,r=18+t*12;
            float wave=(float)Math.sin(t*7),dx=(float)Math.cos(t*9);
            layer.surface(Tune.DEFAULT,Color.CYAN);
            layer.bounds(w,h,r,wave); layer.drag(dx);
            b.eraseColor(0); layer.draw(canvas);
            box.set(200-w/2,0,200+w/2,h);
            shape.contour(box,r,0,wave+.32f*Math.abs(dx),dx);
            region.setPath(shape.path,clip);
            b.getPixels(pixels,0,400,0,0,400,200);
            assertEquals(Color.MAGENTA,pixels[400*(int)(h*.5f)+200]);
            for(int y=0;y<200;y+=2) for(int x=0;x<400;x+=2) {
                if (pixels[y*400+x]==Color.MAGENTA && !region.contains(x,y))
                    assertTrue("child outside path",region.contains(x+1,y) || region.contains(x-1,y) || region.contains(x,y+1) || region.contains(x,y-1));
            }
        }
    }
    @Test public void downwardPullIsMasked() {
        Bitmap b=Bitmap.createBitmap(426,224,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        LiquidShape shape=new LiquidShape();
        RectF frame=new RectF(13,12,413,212);
        for (int i=0;i<=42;i++) {
            float depth=i*.01f;
            b.eraseColor(0);
            shape.pendant(frame,42,frame.height()*depth,.6f);
            int save=c.save();
            c.clipPath(shape.path); c.drawColor(Color.MAGENTA);
            c.restoreToCount(save);
            assertEquals(0,b.getPixel(213,215));
            assertEquals(0,b.getPixel(13,12));
            assertEquals(Color.MAGENTA,b.getPixel(213,208));
            if (i>=25) assertEquals(0,b.getPixel(80,200));
        }
    }
    @Test public void contactSequence() throws Exception {
        Bitmap sheet=Bitmap.createBitmap(1200,674,Bitmap.Config.ARGB_8888);
        sheet.eraseColor(0xff141922);
        Canvas c=new Canvas(sheet);
        Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTextSize(25); text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setColor(0xfff3f6fb);
        c.drawText("NativeIsland    /    0.9.0",34,47,text);
        text.setTextSize(18); text.setTypeface(Typeface.DEFAULT);
        text.setColor(0xffb7c8dc);
        c.drawText("Liquid Stream   ·   Test",944,45,text);
        Geometry g=new Geometry();
        LiquidShape shape=new LiquidShape();
        RectF to=Geometry.target(1,180,25,360);
        RectF from=new RectF(26,180,334,608);
        int[] times={0,55,170,290,460};
        String[] captions={"Sog","Verbindung","Einschmelzen","Andocken","+55 ms","+170 ms","+290 ms","Ruhe"};
        long start=android.os.SystemClock.uptimeMillis();
        for(int i=0;i<8;i++) {
            float fraction=new float[]{.60f,.71f,.815f,1,1,1,1,1}[i];
            if (i<4) {
                RectF raw=new RectF(from); raw.offset(0,(to.top-from.top)*fraction);
                g.frame(from,to,raw,fraction,21,1,true);
            } else g.settle(to,1,start+times[i-3]);
            int save=c.save();
            int x=28+(i%4)*289,y=i<4?74:473;
            c.translate(x,y);
            text.setColor(0xff344459);
            c.drawRoundRect(0,0,277,i<4?342:132,16,16,text);
            int inner=c.save();
            c.translate(138.5f,18);
            c.scale(.86f,.86f); c.translate(-180,0);
            text.setColor(Color.BLACK);
            c.drawCircle(180,25,6,text);
            g.outline(shape);
            shape.fill(c,1);
            c.clipPath(shape.path);
            shape.finish(c,g.rect,Tune.DEFAULT,1.5f,0xff85c9f8,1,0,g.wave);
            c.restoreToCount(inner);
            text.setColor(0xffc9d7ea);
            c.drawText(captions[i],4,i<4?374:164,text);
            c.restoreToCount(save);
        }
        image(sheet,"Dock.png");
    }
    @Test public void styleAndContactSheet() throws Exception {
        Bitmap sheet=Bitmap.createBitmap(1024,1110,Bitmap.Config.ARGB_8888);
        sheet.eraseColor(0xff303840);
        Canvas c=new Canvas(sheet);
        LiquidShape shape=new LiquidShape();
        RectF box=new RectF();
        int cyan=0xff4bdfd1;
        for(int i=0;i<10;i++) {
            float[] a=Tune.DEFAULT.copy();
            a[16]=i%2; if(i==0)a[15]=0;
            Tune t=new Tune(a);
            float cx=256+i%2*512,y=52+(i/2)*210;
            box.set(cx-195,y+28,cx+195,y+122);
            float pull=i/2==1?65:0;
            float wave=i/2==2?.82f:0;
            float swipe=i/2==3?.94f:0;
            if (i>=8)box.set(cx-225,y-5,cx+225,y+190);
            shape.contour(box,i<8?47:44,pull,wave,swipe);
            shape.fill(c,1); int saved=c.save(); c.clipPath(shape.path);
            shape.finish(c,box,t,2.6f,cyan,1,.04f,wave);
            c.restoreToCount(saved);
            assertEquals(Color.BLACK,sheet.getPixel((int)cx,(int)box.centerY()));
        }
        int rimPixels=0;
        for(int x=110;x<405;x++) {
            assertEquals(Color.BLACK,sheet.getPixel(x,80));
            if (sheet.getPixel(x+512,80)!=Color.BLACK) rimPixels++;
        }
        assertTrue(rimPixels>150);
        image(sheet,"Liquid.png");
    }
    @Test public void benchmarkAnimatedContours() throws Exception {
        try(PrintWriter out=new PrintWriter(output("liquid-times.txt"))) {
            for(int mode=0;mode<3;mode++) {
                int w=mode==0?450:1080,h=mode==0?108:mode==1?530:1500;
                Bitmap frame=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                Canvas c=new Canvas(frame);
                LiquidShape shape=new LiquidShape();
                RectF box=new RectF(); Paint p=new Paint(); p.setColor(Color.CYAN);
                long[] samples=new long[360]; int over=0;
                for(int i=-90;i<samples.length;i++) {
                    long start=System.nanoTime();
                    float j=(float)Math.sin(i*.11);
                    float pull=mode==2?200*(1+j):0;
                    box.set(0,pull,w,h);
                    if (mode==2) {
                        box.set(315,12,765,120);
                        shape.stream(box,400+340*(1+j),124,54);
                    } else shape.contour(box,54,pull,j,mode==0?j:0);
                    shape.fill(c,1);
                    int n=c.save();
                    c.clipPath(shape.path);
                    c.drawRoundRect(18,h-94,94,h-18,12,12,p);
                    shape.finish(c,box,Tune.DEFAULT,3,Color.CYAN,1,j,j);
                    c.restoreToCount(n);
                    if (i>=0) {
                        samples[i]=System.nanoTime()-start;
                        if(samples[i]>8333333L) over++;
                    }
                }
                Arrays.sort(samples);
                out.printf(Locale.ROOT,"%dx%d median %.3f p95 %.3f p99 %.3f max %.3f over %d/360 ms%n",
                    w,h,samples[180]/1e6,samples[341]/1e6,samples[356]/1e6,samples[359]/1e6,over);
            }
        }
    }
}
