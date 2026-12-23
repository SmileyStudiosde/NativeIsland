package de.nativeisland.diag;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.TimeUnit;
import java.util.*;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37, qualifiers="w412dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Motion82Test {
    private final Context app=RuntimeEnvironment.getApplication();
    @Test public void actualWindowInsideNeckDuringFade() {
        RectF dest=Geometry.target(3,540,80,1080),from=new RectF(50,550,1030,2290);
        Geometry g=new Geometry();
        Region area=new Region(),clip=new Region(0,0,1080,2400);
        LiquidShape shape=new LiquidShape();
        for(int i=490;i<670;i+=3) {
            float p=i*.001f;
            RectF raw=new RectF(from); raw.offset(0,p*(dest.top-from.top));
            g.frame(from,dest,raw,p,52,3,true); g.outline(shape);
            area.setPath(shape.path,clip);
            for (float y=g.rect.top+2;y<g.rect.bottom-2;y+=3) {
                float dy=Math.max(0,Math.abs(y-g.rect.centerY())-g.rect.height()/2+g.radius);
                float rx=g.rect.width()/2-g.radius+(float)Math.sqrt(Math.max(0,g.radius*g.radius-dy*dy));
                int x=(int)(g.rect.centerX()+rx-2);
                assertTrue(i+" / "+x+" / "+y,area.contains(x,(int)y));
            }
        }
    }
    private void idle(int ms) { shadowOf(Looper.getMainLooper()).idleFor(ms,TimeUnit.MILLISECONDS); }
    private static File out(String file) {
        File dir=new File(System.getProperty("nativeisland.previewDir")); dir.mkdirs();
        return new File(dir,file);
    }
    private void save(Bitmap b,String file) throws Exception {
        try (FileOutputStream stream=new FileOutputStream(out(file))) {
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,stream));
        }
    }
    private static void place(View v,int w,int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w,1073741824),View.MeasureSpec.makeMeasureSpec(h,1073741824));
        v.layout(0,0,w,h);
    }
    @Test public void cardPreviewAndLockPurge() throws Exception {
        String[] types={"TORCH","TIMER","CHARGE","AUDIO","RINGER","SMART","CALL","ALARM","DOWNLOAD","RECORD"};
        String[] names={"Taschenlampe","Timer","Schnellladen","Studio Buds","Klingelmodus","Mara","Leon","Wecker","Download","Bildschirmaufnahme"};
        String[] lines={"Eingeschaltet","","Noch ca. 24 Minuten","Verbunden","","Bin in zehn Minuten da.","Klingelt","","",""};
        String[][] actions={{"Ausschalten"},{"Pause","Stopp"},{},{},{"Laut","Vibration","Stumm"},{"Antworten","Gelesen"},{"Annehmen","Ablehnen"},{},{"Pause","Abbrechen"},{"Stopp"}};
        int w=1110,h=636;
        Bitmap page=Bitmap.createBitmap(2280,3350,Bitmap.Config.ARGB_8888);
        page.eraseColor(0xff202530);
        Canvas c=new Canvas(page);
        for(int i=0;i<types.length;i++) {
            EventBadge badge=new EventBadge(app,3,ignored->{},()->fail("card render"));
            Bundle item=new Bundle();
            item.putString("type",types[i]); item.putString("name",names[i]);
            item.putString("label",i==4?"Vibration":i==6?"Klingelt":names[i]);
            item.putString("detail",lines[i]); item.putInt("identity",i+1); item.putInt("token",1);
            item.putStringArray("buttons",actions[i]); item.putInt("reply",i==5?0:-1);
            if (i==1 || i==7) {
                if (i==7) item.putBoolean("nextAlarm",true);
                item.putLong("time",System.currentTimeMillis()+(i==1?176000:820000));
                item.putLong("duration",i==1?300000:900000);
            }
            if (i==2 || i==3 || i==8) item.putInt("percent",i==2?76:i==3?62:37);
            if (i==4) item.putInt("chosen",1);
            if (i==9) item.putLong("time",-System.currentTimeMillis()+82000);
            if (i==0) { item.putInt("level",4); item.putInt("max",5); }
            badge.anchor(450,1);
            badge.bind(item,0,false,true,false,365);
            place(badge,w,h); idle(520);
            int x=15+(i%2)*1140,y=28+(i/2)*670;
            int n=c.save();
            c.translate(x,y);
            badge.draw(c); c.restoreToCount(n);
            assertEquals(Color.BLACK,page.getPixel(x+555,y+18));
            assertEquals(0xff202530,page.getPixel(x,y));
            badge.bind(item,0,false,false,true,300);
            assertEquals(View.GONE,badge.getChildAt(0).getVisibility());
            assertNull(badge.getChildAt(0).getContentDescription());
            badge.clear();
        }
        save(page,"Karten.png");
    }
    @Test public void noPillBeforeContactAndNoMixedFrames() throws Exception {
        FrameLayout root=new FrameLayout(app);
        IslandView upper=new IslandView(root,3,()->fail("flight"));
        place(upper,1080,2400);
        RectF dest=Geometry.target(3,540,80,1080),from=new RectF(50,550,1030,2290);
        upper.stage(from,dest,Tune.DEFAULT);
        Bitmap b=Bitmap.createBitmap(1080,2400,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b); upper.draw(c);
        assertEquals(0,b.getPixel(540,74)); assertTrue(upper.painted);
        try (FlightFrames source=FlightFrames.writer()) {
            assertNotNull(source);
            Parcel parcel=Parcel.obtain();
            source.handle().writeToParcel(parcel,0); parcel.setDataPosition(0);
            SharedMemory dup=SharedMemory.CREATOR.createFromParcel(parcel);
            upper.live(12,dup); parcel.recycle();
            FlightFrames reader=org.robolectric.util.ReflectionHelpers.getField(upper,"input");
            assertNotNull("reader",reader);
            Geometry g=new Geometry();
            for(int i=0;i<=100;i++) {
                float p=i*.01f;
                RectF raw=new RectF(from); raw.offset(0,p*(dest.top-from.top));
                g.frame(from,dest,raw,p,52,3,true);
                source.publish(11,g);
                RectF before=new RectF(upper.motion.rect);
                upper.draw(c);
                assertEquals(before,upper.motion.rect);
                if (i==55) upper.motion.startAt(SystemClock.uptimeMillis());
                long draws=upper.bridgeDraws;
                source.publish(12,g);
                assertTrue("writer "+i,source.read(12,new Geometry(),3));
                assertTrue("reader "+i,reader.read(12,new Geometry(),3));
                b.eraseColor(Color.TRANSPARENT); upper.draw(c);
                assertEquals(g.rect,upper.motion.rect);
                if (i<44) assertEquals(0,b.getPixel(540,74));
                if (i==56 || i==57) assertEquals(draws+1,upper.bridgeDraws);
                if (i>=56) assertTrue(Color.alpha(b.getPixel(540,74))>0);
            }
            upper.unstage();
            assertEquals(View.GONE,upper.getVisibility());
            assertFalse((Boolean)org.robolectric.util.ReflectionHelpers.getField(upper,"pendingFrame"));
        }
    }
    @Test public void fullDisplaySweep() throws Exception {
        int w=1440,h=3120;
        FrameLayout root=new FrameLayout(app);
        IslandView view=new IslandView(root,3.5f,()->fail("draw"));
        place(view,w,h);
        RectF to=Geometry.target(3.5f,720,105,w),from=new RectF(64,690,1376,3010);
        Bitmap frame=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(frame);
        Bitmap sheet=Bitmap.createBitmap(1440,800,Bitmap.Config.ARGB_8888);
        sheet.eraseColor(0xff505f75);
        Canvas s=new Canvas(sheet);
        long[] times=new long[480]; int over=0;
        RectF raw=new RectF();
        try (FlightFrames source=FlightFrames.writer()) {
            assertNotNull(source);
            Geometry g=null;
            for (int i=-120;i<times.length;i++) {
                int phase=Math.floorMod(i,120);
                if (phase==0) {
                    view.unstage();
                    view.stage(from,to,Tune.DEFAULT);
                    Parcel packet=Parcel.obtain();
                    source.handle().writeToParcel(packet,0); packet.setDataPosition(0);
                    view.live(5,SharedMemory.CREATOR.createFromParcel(packet));
                    packet.recycle();
                    g=new Geometry();
                }
                float p=phase/119f;
                raw.set(from); raw.offset(0,(to.top-from.top)*p);
                frame.eraseColor(0);
                if (phase==66) view.motion.startAt(SystemClock.uptimeMillis());
                if (phase==68) view.overlapAt=SystemClock.uptimeMillis();
                long start=System.nanoTime();
                g.frame(from,to,raw,p,56,3.5f,true);
                source.publish(5,g);
                view.draw(c);
                long cost=System.nanoTime()-start;
                if (i>=0) {
                    times[i]=cost;
                    if (cost>8333333L) over++;
                }
                assertEquals(g.rect,view.motion.rect);
                if (i>=0 && i<120) {
                    int[] keys={0,22,40,52,61,66,73,80,87,94,101,108,112,115,117,119};
                    for(int j=0;j<keys.length;j++) if (phase==keys[j]) {
                        int x=(j%8)*180,y=(j/8)*400;
                        // Synthetic window and launcher backing, no external artwork.
                        int k=s.save();
                        s.clipRect(x+2,y+7,x+178,y+389);
                        s.translate(x+2,y+7); s.scale(176f/w,382f/h);
                        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG); ink.setColor(0xff9fabbc);
                        ink.setAlpha(Math.round(255*g.alpha));
                        s.drawRoundRect(g.rect,g.radius,g.radius,ink);
                        s.drawBitmap(frame,0,0,null);
                        s.restoreToCount(k);
                    }
                }
                idle(8);
            }
            view.unstage();
        }
        save(sheet,"Flug.png");
        Arrays.sort(times);
        try(PrintWriter log=new PrintWriter(out("full-display.txt"))) {
            log.printf(Locale.ROOT,"1440x3120 median %.3f p95 %.3f p99 %.3f max %.3f over %d/480 ms%n",
                 times[240]/1e6,times[455]/1e6,times[475]/1e6,times[479]/1e6,over);
        }
    }
    @Test public void powerAndTorchLimits() throws Exception {
        Intent status=new Intent().putExtra("max_charging_current",3000000).putExtra("max_charging_voltage",9000000);
        CardData d=EventHub.batteryCard(status,74,BatteryManager.BATTERY_PLUGGED_USB,1200001);
        assertEquals("Schnellladen",d.data.getString("name"));
        assertTrue(d.data.getString("detail").contains("21"));
        assertEquals("Kabellos",EventHub.batteryCard(status,74,4,-1).data.getString("name"));
        int[] level={1}; d.data.putInt("max",5); d.brightness=n->level[0]=n;
        assertFalse(d.run(Protocol.LEVEL,7,null)); assertEquals(1,level[0]);
        assertTrue(d.run(Protocol.LEVEL,4,null)); assertEquals(4,level[0]);
    }
    @Test public void notificationActionAllowlistAndReplyGate() throws Exception {
        CardData d=new CardData("",""); String[] sent={null};
        d.reply=0; d.add("Antworten",text->sent[0]=text);
        assertFalse(d.run(0,0,null)); assertFalse(d.run(0,0," "));
        assertFalse(d.run(1,0,"abc")); assertNull(sent[0]);
        assertTrue(d.run(0,0,"Hallo")); assertEquals("Hallo",sent[0]);
        Notification.Action a=new Notification.Action.Builder(null,"Pause",null).build();
        assertEquals("Pause",CardData.label(Plugin.TIMER,a));
        assertEquals("",CardData.label(Plugin.CALL,a));
    }
}
