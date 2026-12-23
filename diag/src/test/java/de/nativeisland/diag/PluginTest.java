package de.nativeisland.diag;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37, qualifiers="w412dp-h892dp-xxhdpi")
public class PluginTest {
    private final Context app=RuntimeEnvironment.getApplication();
    private final SharedPreferences prefs=app.getSharedPreferences("plugins",0);
    private final ArrayList<Bundle> shown=new ArrayList<>();
    private EventHub hub;
    @Test public void tapEachStackSlotSelectsExactNotification() {
        start(Plugin.DOWNLOAD,Plugin.TIMER,Plugin.STACK);
        for (int i=1;i<=3;i++) {
            var n=notice(Notification.CATEGORY_PROGRESS,0,i);
            n.getNotification().extras.putInt(Notification.EXTRA_PROGRESS_MAX,100);
            n.getNotification().extras.putInt(Notification.EXTRA_PROGRESS,i*12);
            listener().receive(n,false,false);
        }
        var timer=notice(Notification.CATEGORY_ALARM,0,9);
        listener().receive(timer,false,false);
        int token=last().getInt("token");
        assertEquals(3,last().getStringArray("stack").length);
        hub.card(token,Protocol.SELECT,2,null);
        assertTrue(last().getBoolean("open"));
        assertEquals("↓ 12 %",last().getString("label"));
        hub.card(token,Protocol.SELECT,0,null);
        assertEquals("↓ 12 %",last().getString("label"));
    }
    @Test public void ignoresForeignAndAuthenticatedIntents() {
        PendingIntent pi=PendingIntent.getBroadcast(app,1,new Intent("local").setPackage(app.getPackageName()),PendingIntent.FLAG_IMMUTABLE);
        shadowOf(pi).setCreatorUid(android.os.Process.myUid());
        Notification.Action mark=new Notification.Action.Builder(null,"Gelesen",pi)
                .setSemanticAction(Notification.Action.SEMANTIC_ACTION_MARK_AS_READ).build();
        Notification.Action gated=new Notification.Action.Builder(null,"Antworten",pi)
                .setSemanticAction(Notification.Action.SEMANTIC_ACTION_ARCHIVE).setAuthenticationRequired(true).build();
        Notification n=notice(Notification.CATEGORY_MESSAGE,1,1).getNotification();
        n.actions=new Notification.Action[]{mark,gated};
        CardData d=new CardData("","");
        d.actions(app,Plugin.SMART,"other",n);
        Bundle data=new Bundle(); d.write(data);
        assertEquals(0,data.getStringArray("buttons").length);
        d.actions(app,Plugin.SMART,app.getPackageName(),n);
        d.write(data);
        assertArrayEquals(new String[]{"Gelesen"},data.getStringArray("buttons"));
    }
    private void start(Plugin... plugins) {
        SharedPreferences.Editor e=prefs.edit().clear();
        for (Plugin plugin:plugins) e.putBoolean(plugin.name(),true);
        e.apply();
        hub=new EventHub(app,shown::add);
    }
    private void idle(int ms) { shadowOf(Looper.getMainLooper()).idleFor(ms,TimeUnit.MILLISECONDS); }
    private Bundle last() { return shown.get(shown.size()-1); }
    private StatusBarNotification notice(String category,int visibility,int id) {
        Notification n=new Notification.Builder(app,"messages").setCategory(category).setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Abend").setContentText("Kino um acht").setVisibility(visibility).build();
        return new StatusBarNotification("org.test","org.test",id,null,12345,100,0,n,android.os.Process.myUserHandle(),System.currentTimeMillis());
    }
    private PlaybackAccess.Events listener() {
        return org.robolectric.util.ReflectionHelpers.getStaticField(PlaybackAccess.class,"events");
    }
    @After public void close() {
        if (hub!=null) hub.close();
        prefs.edit().clear().apply();
    }
    @Test public void disabledByDefaultAndCleanup() {
        start();
        assertNull(listener()); assertFalse(last().containsKey("type")); assertEquals(0,last().getInt("lock"));
        prefs.edit().putBoolean("SMART",true).apply(); idle(10);
        assertNotNull(listener());
        hub.close(); assertNull(listener());
    }
    @Test public void smartPrivacyStaleCommandsAndTimeout() {
        start(Plugin.SMART);
        var n=notice(Notification.CATEGORY_MESSAGE,Notification.VISIBILITY_SECRET,1);
        listener().receive(n,false,false);
        assertFalse(last().containsKey("type"));
        n=notice(Notification.CATEGORY_MESSAGE,Notification.VISIBILITY_PRIVATE,2);
        listener().receive(n,false,false);
        assertEquals("Neue Nachricht",last().getString("title"));
        int old=last().getInt("token");
        n=notice(Notification.CATEGORY_MESSAGE,Notification.VISIBILITY_PUBLIC,3);
        listener().receive(n,false,false);
        assertTrue(last().getString("title").contains("Kino"));
        hub.action(old,false);
        assertTrue(last().containsKey("type"));
        idle(12500);
        assertFalse(last().containsKey("type"));
    }
    @Test public void prioritiesRemovalAndNoCrossProfileText() {
        start(Plugin.CALL,Plugin.TIMER,Plugin.LOCK);
        assertEquals(300,last().getInt("lock"));
        var timer=notice(Notification.CATEGORY_ALARM,0,1);
        timer.getNotification().when=System.currentTimeMillis()+80000;
        var call=notice(Notification.CATEGORY_CALL,1,2);
        listener().receive(timer,false,true);
        assertEquals("TIMER",last().getString("type"));
        listener().receive(call,false,true);
        assertEquals("CALL",last().getString("type")); assertEquals("",last().getString("title"));
        listener().receive(call,true,false);
        assertEquals("TIMER",last().getString("type"));
        listener().receive(timer,true,false);
        assertFalse(last().containsKey("type"));
    }
    @Test public void twoDownloadsCanCycleAndCompleteIndependently() {
        start(Plugin.DOWNLOAD,Plugin.STACK);
        var first=notice(Notification.CATEGORY_PROGRESS,0,1);
        var second=notice(Notification.CATEGORY_PROGRESS,0,2);
        Bundle f=first.getNotification().extras;
        f.putInt(Notification.EXTRA_PROGRESS_MAX,200);
        f.putInt(Notification.EXTRA_PROGRESS,60);
        listener().receive(first,false,true);
        assertEquals("↓ 30 %",last().getString("label"));
        second.getNotification().extras.putBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE,true);
        listener().receive(second,false,true);
        assertEquals("DOWNLOAD",last().getString("type"));
        assertEquals(2,last().getInt("count"));
        assertEquals(1,last().getStringArray("stack").length);
        int stale=last().getInt("token");
        hub.cycle(stale);
        assertEquals("↓ 30 %",last().getString("label"));
        hub.cycle(stale);
        assertEquals("↓ 30 %",last().getString("label"));
        f.putInt(Notification.EXTRA_PROGRESS,200);
        listener().receive(first,false,false);
        assertEquals("Download …",last().getString("label"));
        assertFalse(last().containsKey("stack"));
        listener().receive(second,true,false);
        assertFalse(last().containsKey("type"));
    }
    @Test public void staleSmartActionCannotFireAfterReplacement() {
        start(Plugin.SMART);
        var first=notice(Notification.CATEGORY_MESSAGE,1,1);
        listener().receive(first,false,false);
        int stale=last().getInt("token");
        var second=notice(Notification.CATEGORY_MESSAGE,1,2);
        listener().receive(second,false,false);
        hub.action(stale,true);
        assertEquals(stale+1,last().getInt("token"));
        assertTrue(last().containsKey("type"));
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void drawStackAndCheckPrivacy() throws Exception {
        android.widget.FrameLayout root=new android.widget.FrameLayout(app);
        EventBadge view=new EventBadge(app,3,ignored->{},()->fail("event renderer"));
        Bitmap b=Bitmap.createBitmap(540,570,Bitmap.Config.ARGB_8888);
        b.eraseColor(0xff263347);
        Canvas canvas=new Canvas(b);
        Bundle data=new Bundle(); data.putInt("token",2); data.putString("type","TIMER");
        data.putString("label","Timer"); data.putLong("time",System.currentTimeMillis()+182000);
        data.putStringArray("stack",new String[]{"DOWNLOAD","RINGER","RECORD"});
        data.putInt("count",4);
        view.bind(data,0,false,false,false,365);
        view.measure(android.view.View.MeasureSpec.makeMeasureSpec(450,1073741824),
            android.view.View.MeasureSpec.makeMeasureSpec(228,1073741824));
        view.layout(0,0,450,228);
        idle(420);
        canvas.translate(45,40); view.draw(canvas);
        assertEquals(Color.BLACK,b.getPixel(270,94));
        view.bind(data,0,false,false,true,250);
        view.measure(android.view.View.MeasureSpec.makeMeasureSpec(450,1073741824),
            android.view.View.MeasureSpec.makeMeasureSpec(108,1073741824));
        view.layout(0,0,450,108);
        idle(270);
        canvas.translate(0,330); view.draw(canvas);
        assertEquals("Island",view.getContentDescription());
        assertFalse(view.isEnabled());
        java.io.File file=new java.io.File(System.getProperty("nativeisland.previewDir"),"Events.png");
        file.getParentFile().mkdirs();
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)) {
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
        }
    }
    @Test public void onlyOngoingSystemRecording() {
        Notification n=new Notification.Builder(app,"screen_record").setOngoing(true).build();
        assertEquals(Plugin.RECORD,EventHub.classify(Protocol.BAR,n));
        assertNull(EventHub.classify("not.systemui",n));
        n.flags=0; assertNull(EventHub.classify(Protocol.BAR,n));
    }
    @Test public void tickingAndControlSanitization() {
        assertEquals("01:05",EventBadge.clock(75000,10000,true));
        assertEquals("01:05",EventBadge.clock(-10000,75000,true));
        assertEquals("00:00",EventBadge.clock(10000,75000,true));
        assertEquals("2 min",EventBadge.clock(75000,10000,false));
        assertEquals("a b",EventHub.clean("a\nb"));
        assertEquals(90,EventHub.clean("A".repeat(200)).length());
    }
    @Test public void bounceHasTwoTurningPointsAndCanBeDisabled() {
        assertTrue(StatusIsland.expansionCurve(.48f,1)>1.05f);
        assertTrue(StatusIsland.expansionCurve(.62f,1)<.99f);
        assertEquals(1,StatusIsland.expansionCurve(.48f,0),0);
        assertEquals(1,StatusIsland.expansionCurve(1,1.5f),0);
    }
    @Test public void fastFlickDoesNotSkipBridgeOrReturnSideways() {
        Geometry g=new Geometry(); g.paced=true;
        assertEquals(.55f,g.limit(1,100),.0001f);
        assertEquals(.775f,g.limit(.3f,235),.0001f);
        assertEquals(1,g.limit(1,370),.0001f);
        Geometry old=new Geometry(); old.tune=Tune.DEFAULT.profile(3); old.paced=true;
        assertEquals(1,old.limit(1,100),0);
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void streamIsContinuousAroundCameraAxis() {
        RectF dest=Geometry.target(3,618,75,1236),from=new RectF(40,720,1196,2450);
        LiquidShape shape=new LiquidShape();
        Geometry g=new Geometry();
        Region area=new Region(),clip=new Region(0,0,1236,3000);
        for (int i=560;i<975;i+=3) {
            float p=i*.001f;
            RectF raw=new RectF(from); raw.offset(-128,(dest.top-from.top)*p);
            g.frame(from,dest,raw,p,52,3,true);
            assertEquals(dest.centerX(),g.head.centerX(),.01f);
            g.outline(shape);
            area.setPath(shape.path,clip);
            for (int y=(int)g.head.top+1;y<(int)g.rect.bottom-1;y++)
                assertTrue("gap at "+i+" / "+y,area.contains(618,y));
        }
    }
}
