package de.nativeisland.diag;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import static org.robolectric.Shadows.shadowOf;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37, qualifiers="w412dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DashboardTest {
    private static final int UID=12346;
    @Test public void languageChoicePersistsAcrossRestartAndCanChange() throws Exception {
        Controller c=fixture();
        var prefs=c.getSharedPreferences("interface",0);
        prefs.edit().clear().apply();
        var ctrl=Robolectric.buildActivity(Dashboard.class).setup();
        var choose=Dashboard.class.getDeclaredMethod("selectLanguage",String.class);
        choose.setAccessible(true);
        var label=Dashboard.class.getDeclaredMethod("labelOf",int.class);
        label.setAccessible(true);
        for(String page:new String[]{"Welcome","English","German"}) {
            Dashboard d=ctrl.get();
            if (!page.equals("Welcome")) {
                boolean english=page.equals("English");
                choose.invoke(d,english?"en":"de");
                ctrl.pause().stop().destroy();
                ctrl=Robolectric.buildActivity(Dashboard.class).setup();
                d=ctrl.get();
                assertEquals(english?"Quick setup":"Schnellstart",label.invoke(d,R.string.ui_quick_setup));
            }
            for(int frame=0;frame<16;frame++) {
                shadowOf(Looper.getMainLooper()).idle();
                shadowOf(Looper.getMainLooper()).idleFor(18,TimeUnit.MILLISECONDS);
            }
            View root=d.getWindow().getDecorView();
            Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            File dir=new File(System.getProperty("nativeisland.previewDir"));
            dir.mkdirs();
            try(var stream=new FileOutputStream(new File(dir,page+".png"))) {
                assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,stream));
            }
            assertFalse(c.live());
        }
        assertEquals("de",prefs.getString("language",null));
        ctrl.pause().stop().destroy();
    }
    private static Field field(Object self,String name) throws Exception {
        Field f=self.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
    private static void waitFor(BooleanSupplier done) throws Exception {
        for (int i=0;i<500;i++) {
            shadowOf(Looper.getMainLooper()).idle();
            if (done.getAsBoolean()) return;
            Thread.sleep(6);
        }
        fail("local event did not arrive");
    }
    private static SharedPreferences prefs(Controller c) {
        return c.getSharedPreferences("safety",Context.MODE_PRIVATE);
    }
    // Local control-plane fixture. Never registers an Xposed module or a real launcher.
    private static Controller fixture() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("interface",0).edit().putString("language","de").apply();
        Controller c=(Controller)RuntimeEnvironment.getApplication();
        field(c,"bootstrapped").setBoolean(c,true);
        field(c,"prefs").set(c,prefs(c));
        Method checked=Controller.class.getDeclaredMethod("checked",int.class,boolean.class);
        checked.setAccessible(true);
        checked.invoke(c,UID,prefs(c).getBoolean("unfinished",false));
        shadowOf(Looper.getMainLooper()).idleFor(50,TimeUnit.MILLISECONDS);
        return c;
    }
    private static void deliver(Controller c,int code,int uid,int session,Messenger endpoint) throws Exception {
        Message msg=Message.obtain(null,code,session,0);
        msg.sendingUid=uid;
        msg.replyTo=endpoint;
        Method receive=Controller.class.getDeclaredMethod("receive",Message.class);
        receive.setAccessible(true);
        receive.invoke(c,msg);
    }
    private static void connect(Controller c) throws Exception {
        c.probe();
        int request=field(c,"probeId").getInt(c);
        deliver(c,Protocol.PONG,UID,request,null);
        assertTrue(c.connected());
        assertFalse(c.live());
    }
    @Test public void noReplyNeverArmsOrLocks() throws Exception {
        Controller c=fixture();
        c.probe();
        int request=field(c,"probeId").getInt(c);
        deliver(c,Protocol.PONG,UID+1,request,null);
        deliver(c,Protocol.PONG,UID,request+1,null);
        assertFalse(c.connected());
        shadowOf(Looper.getMainLooper()).idleFor(5100,TimeUnit.MILLISECONDS);
        deliver(c,Protocol.PONG,UID,request,null);
        c.start(true,true);
        assertFalse(c.live());
        assertFalse(c.connected());
        assertEquals(Controller.Phase.IDLE,c.phase);
        assertTrue(c.history().contains("NO_REPLY"));
        assertFalse(prefs(c).getBoolean("unfinished",false));
    }
    @Test public void probeDoesNotUnlockPreviousSession() throws Exception {
        Controller c=fixture();
        c.phase=Controller.Phase.LOCKED;
        c.reset();
        assertEquals(Controller.Phase.LOCKED,c.phase);
        connect(c);
        assertEquals(Controller.Phase.LOCKED,c.phase);
        assertTrue(c.history().contains("LINK_OK"));
    }
    private static int begin(Controller c,boolean media) throws Exception {
        connect(c);
        c.start(media,false);
        waitFor(()->prefs(c).getBoolean("unfinished",false));
        return field(c,"id").getInt(c);
    }
    private static Messenger host(ArrayList<Integer> events) {
        return new Messenger(new Handler(Looper.getMainLooper(),m->{events.add(m.what);return true;}));
    }
    @Test public void noMorphWhenMediaIsOff() throws Exception {
        Controller c=fixture();
        connect(c);
        c.start(false,false,true,true);
        assertFalse(c.systemBar());
        assertFalse(c.morphing());
        c.stop();
        waitFor(()->c.phase==Controller.Phase.IDLE);
    }
    @Test public void separateConsentChoosesAlphaHandshake() throws Exception {
        Controller c=fixture();
        connect(c);
        c.start(true,false,true);
        waitFor(()->prefs(c).getBoolean("unfinished",false));
        int id=field(c,"id").getInt(c);
        ArrayList<Integer> events=new ArrayList<>();
        deliver(c,Protocol.HELLO,UID,id,host(events));
        waitFor(()->!events.isEmpty());
        assertEquals(java.util.List.of(Protocol.ARM_MORPH),events);
        assertFalse(c.systemBar());
        c.stop();
        deliver(c,Protocol.CLOSED,UID,id,null);
        waitFor(()->c.phase==Controller.Phase.IDLE);
        assertFalse(c.connected());
    }
    @Test public void persistAndPushLatestValuesToAuthenticatedEndpoint() throws Exception {
        Controller c=fixture();
        connect(c);
        float[] a=Tune.DEFAULT.copy();
        a[0]=.72f; a[11]=.23f;
        c.applyTune(new Tune(a));
        assertEquals(.72f,Tune.load(c).get(0),0);
        assertEquals(.23f,Tune.load(c).get(11),0);
        ArrayList<float[]> packets=new ArrayList<>();
        Messenger host=new Messenger(new Handler(Looper.getMainLooper(),m->{
            if (m.what==Protocol.SETTINGS || m.what==Protocol.ARM_MORPH)
                packets.add(m.getData().getFloatArray("tune"));
            return true;
        }));
        c.start(true,false,true);
        waitFor(()->prefs(c).getBoolean("unfinished",false));
        int id=field(c,"id").getInt(c);
        deliver(c,Protocol.HELLO,UID,id,host);
        waitFor(()->packets.size()==1);
        assertArrayEquals(a,packets.get(0),0);
        c.phase=Controller.Phase.ACTIVE;
        for(int i=1;i<=5;i++) {a[5]=150+i; c.applyTune(new Tune(a));}
        shadowOf(Looper.getMainLooper()).idleFor(80,TimeUnit.MILLISECONDS);
        assertEquals(2,packets.size());
        assertArrayEquals(a,packets.get(1),0);
        c.stop(); deliver(c,Protocol.CLOSED,UID,id,null);
        waitFor(()->c.phase==Controller.Phase.IDLE);
    }
    @Test public void previousIncompleteRunNeverRearms() throws Exception {
        Controller c=(Controller)RuntimeEnvironment.getApplication();
        assertTrue(prefs(c).edit().putBoolean("unfinished",true).commit());
        assertEquals(Controller.Phase.LOCKED,fixture().phase);
        c.start(true,true);
        assertFalse(c.live());
        assertTrue(c.history().isEmpty());
    }
    @Test public void stopMustBeAcknowledged() throws Exception {
        Controller c=fixture();
        int id=begin(c,false);
        ArrayList<Integer> events=new ArrayList<>();
        deliver(c,Protocol.HELLO,UID,id,host(events));
        deliver(c,Protocol.READY,UID,id,null);
        deliver(c,Protocol.WARNING,UID,id,null);
        assertTrue(c.history().contains("WARN"));
        assertTrue(c.live());
        c.stop();
        assertEquals(Controller.Phase.STOPPING,c.phase);
        shadowOf(Looper.getMainLooper()).idleFor(3600,TimeUnit.MILLISECONDS);
        assertTrue(events.contains(Protocol.STOP));
        assertEquals(Controller.Phase.LOCKED,c.phase);
        assertTrue(prefs(c).getBoolean("unfinished",false));
    }
    @Test public void unrelatedDeviceRefusedBeforeStart() throws Exception {
        Controller c=(Controller)RuntimeEnvironment.getApplication();
        c.open();
        waitFor(()->c.phase!=Controller.Phase.CHECK);
        assertEquals(Controller.Phase.UNSUPPORTED,c.phase);
        c.start(false,false);
        assertFalse(c.live());
        assertTrue(c.history().isEmpty());
    }
    @Test public void materialPagesRenderWithoutArming() throws Exception {
        Controller c=fixture();
        java.util.Set<Integer> checksums=new java.util.HashSet<>();
        for (int i:new int[]{1,2,4,3}) {
            var ctrl=Robolectric.buildActivity(Dashboard.class);
            Dashboard d=ctrl.get();
            androidx.compose.runtime.MutableIntState page=(androidx.compose.runtime.MutableIntState)field(d,"navigation").get(d);
            page.setIntValue(i);
            ctrl.setup();
            try {
                shadowOf(Looper.getMainLooper()).idleFor(165,TimeUnit.MILLISECONDS);
                View root=d.getWindow().getDecorView();
                Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
                root.draw(new Canvas(b));
                File dir=new File(System.getProperty("nativeisland.previewDir"));
                dir.mkdirs();
                File out=new File(dir,"Page"+i+".png");
                try (FileOutputStream stream=new FileOutputStream(out)) {
                    assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,stream));
                }
                int checksum=0;
                for(int y=370;y<1650;y+=6) for(int x=40;x<850;x+=2) checksum=31*checksum+b.getPixel(x,y);
                assertTrue("distinct page title",checksums.add(checksum));
                assertFalse(c.live());
            } finally { ctrl.pause().stop().destroy(); }
        }
    }
    @Test public void checkboxRequiredAndNoAutomaticStart() throws Exception {
        Controller c=fixture();
        var ctrl=Robolectric.buildActivity(Dashboard.class).setup();
        try {
            Dashboard d=ctrl.get();
            assertFalse(c.live()); assertFalse(c.connected());
            shadowOf(Looper.getMainLooper()).idleFor(90,TimeUnit.MILLISECONDS);
            View root=d.getWindow().getDecorView();
            Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            File dir=new File(System.getProperty("nativeisland.previewDir"));
            dir.mkdirs();
            try (FileOutputStream stream=new FileOutputStream(new File(dir,"Diagnose.png"))) {
                assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,stream));
            }
            connect(c); assertTrue(c.connected()); assertFalse(c.live());
        } finally { ctrl.pause().stop().destroy(); }
    }
    @Test public void missingLauncherLocksUntilManualReset() throws Exception {
        Controller c=fixture();
        begin(c,false);
        shadowOf(Looper.getMainLooper()).idleFor(Protocol.SETUP_MS+100,TimeUnit.MILLISECONDS);
        assertEquals(Controller.Phase.LOCKED,c.phase);
        assertTrue(prefs(c).getBoolean("unfinished",false));
        c.start(true,true);
        assertFalse(c.live());
        connect(c);
        c.reset();
        waitFor(()->c.phase==Controller.Phase.IDLE);
        assertFalse(prefs(c).getBoolean("unfinished",true));
        assertFalse(c.live());
    }
    @Test public void cancelBeforeHandshakeDiscardsLateReply() throws Exception {
        Controller c=fixture();
        int id=begin(c,false);
        c.stop();
        ArrayList<Integer> events=new ArrayList<>();
        deliver(c,Protocol.HELLO,UID,id,host(events));
        waitFor(()->c.phase==Controller.Phase.IDLE);
        assertTrue(events.isEmpty());
        assertFalse(prefs(c).getBoolean("unfinished",true));
    }
    @Test public void handshakeIgnoresSpoofAndDrainsLastEvent() throws Exception {
        Controller c=fixture();
        int id=begin(c,true);
        ArrayList<Integer> events=new ArrayList<>();
        Messenger host=host(events);
        deliver(c,Protocol.HELLO,UID+1,id,host);
        deliver(c,Protocol.HELLO,UID,id+1,host);
        deliver(c,Protocol.READY,UID,id,null);
        assertEquals(Controller.Phase.WAIT,c.phase);
        deliver(c,Protocol.HELLO,UID,id,host);
        deliver(c,Protocol.HELLO,UID,id,host);
        waitFor(()->!events.isEmpty());
        assertEquals(java.util.List.of(Protocol.ARM),events);
        deliver(c,Protocol.READY,UID,id,null);
        assertEquals(Controller.Phase.ACTIVE,c.phase);
        shadowOf(Looper.getMainLooper()).idleFor(181,TimeUnit.SECONDS); assertTrue(c.live());
        for (int n=0;n<13;n++) deliver(c,Protocol.ICON,UID,id,null);
        deliver(c,Protocol.CLOSED,UID,id,null);
        waitFor(()->c.phase==Controller.Phase.IDLE);
        assertEquals(13,c.hits);
        assertTrue(c.history(),c.history().contains("HOME_FACTORY #13 · Icon · Spotify DENIED"));
        assertTrue(c.history().endsWith("STOP · Sitzung beendet"));
        assertFalse(prefs(c).getBoolean("unfinished",true));
    }
    @Test public void hostExceptionStopsAndLatches() throws Exception {
        Controller c=fixture();
        int id=begin(c,false);
        ArrayList<Integer> events=new ArrayList<>();
        deliver(c,Protocol.HELLO,UID,id,host(events));
        deliver(c,Protocol.READY,UID,id,null);
        deliver(c,Protocol.HOST_ERROR,UID,id,null);
        deliver(c,Protocol.CLOSED,UID,id,null);
        waitFor(()->events.contains(Protocol.STOP));
        assertEquals(Controller.Phase.LOCKED,c.phase);
        assertTrue(prefs(c).getBoolean("unfinished",false));
        assertTrue(c.history().contains("LOCK"));
    }
}
