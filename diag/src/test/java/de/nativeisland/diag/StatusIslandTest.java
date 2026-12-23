package de.nativeisland.diag;

import android.app.*;
import android.graphics.*;
import android.media.session.PlaybackState;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37, qualifiers="w412dp-h892dp-xxhdpi")
public class StatusIslandTest {
    private ActivityController<Activity> activity;
    private static class Host implements StatusHost {
        final FrameLayout root,chip;
        final ArrayList<Integer> pulses=new ArrayList<>();
        boolean unlocked=true,locked,shade,passive;
        public boolean passiveShade() { return shade && !locked; }
        public void lockedBounds(RectF r) { show(r); passive=true; }
        public boolean keyguard() { return locked; }
        Runnable listener;
        boolean foreground;
        RectF last;
        int opened,frontFrames;
        public void showFlight(RectF r) { frontFrames++; last=r; }
        Host(Activity a) {
            root=new FrameLayout(a){
                @Override public WindowInsets getRootWindowInsets() {
                    int cx=getWidth()/2;
                    DisplayCutout camera=new DisplayCutout(Insets.of(0,128,0,0),null,
                        new Rect(cx-22,53,cx+22,97),null,null,Insets.NONE);
                    return new WindowInsets.Builder().setDisplayCutout(camera).build();
                }
                @Override public void getLocationOnScreen(int[] xy) {xy[0]=0;xy[1]=0;}
            };
            chip=new FrameLayout(a) {
                @Override public boolean performHapticFeedback(int effect) {
                    pulses.add(effect);
                    return true;
                }
            };
            a.setContentView(root);
        }
        public FrameLayout root() { return root; }
        public FrameLayout chip() { return chip; }
        public boolean unlocked() { return unlocked; }
        public void listen(Runnable r) { listener=r; }
        public void unlisten() { listener=null; }
        public boolean playerInFront() { return foreground; }
        public int displayWidth() { return root.getWidth(); }
        public void showPlayer(RectF bounds) { show(bounds); }
        public void attach() {}
        public RectF position(float dp,Tune tune) {
            return Geometry.cameraTarget(root.getRootWindowInsets().getDisplayCutout(),root.getWidth(),dp,tune);
        }
        public void show(RectF dest) { passive=false; last=dest; chip.setTranslationY(dest.top); }
        public void park(RectF dest) { last=dest; }
        public void hide() {}
        public void close() {}
        public void prepareLaunch() {}
        public void open() { opened++; }
    }
    private StatusIsland bar;
    private Host host;
    private final ArrayList<Integer> events=new ArrayList<>();
    private boolean failed;
    @Test public void typedReplyStaysBoundToSelectedNotification() throws Exception {
        ArrayList<String> replies=new ArrayList<>();
        bar.commands=(token,index,value,text)->{ if (index==0) replies.add(text); };
        Message msg=Message.obtain(null,Protocol.EVENT);
        Bundle data=msg.getData();
        data.putInt("identity",42); data.putString("type","SMART"); data.putInt("token",18);
        data.putStringArray("buttons",new String[]{"Antworten","Gelesen"});
        data.putInt("reply",0);
        bar.receive(msg); idle(100);
        ViewGroup badge=(ViewGroup)host.chip.getChildAt(1);
        badge.performClick(); idle(600);
        EventCard card=(EventCard)badge.getChildAt(0);
        ViewGroup buttons=(ViewGroup)card.getChildAt(0);
        buttons.getChildAt(0).performClick();
        EditText reply=(EditText)card.getChildAt(3);
        assertTrue(reply.isShown());
        reply.setText("Bis später");
        buttons.getChildAt(1).performClick();
        assertEquals(java.util.List.of("Bis später"),replies);
        assertEquals("",reply.getText().toString());
        buttons.getChildAt(0).performClick();
        reply.setText("Entwurf");
        Message replace=Message.obtain(null,Protocol.EVENT);
        replace.setData(new Bundle(data));
        replace.getData().putInt("token",19);
        bar.receive(replace);
        assertFalse(reply.isShown());
        assertEquals("",reply.getText().toString());
        assertEquals(1,replies.size());
    }
    @Test public void stackSlotHasIndependentClickAndFoldDoesNotRunAction() throws Exception {
        ArrayList<Integer> selected=new ArrayList<>();
        bar.commands=(token,index,value,text)->{ if(index==Protocol.SELECT) selected.add(value); };
        Message msg=Message.obtain(null,Protocol.EVENT);
        Bundle data=msg.getData();
        data.putInt("identity",32); data.putString("type","CALL"); data.putInt("token",31);
        data.putStringArray("stack",new String[]{"TIMER","DOWNLOAD","RECORD"});
        data.putInt("count",4);
        bar.receive(msg); idle(100);
        ViewGroup badge=(ViewGroup)host.chip.getChildAt(1);
        ((ViewGroup)badge.getChildAt(1)).getChildAt(1).performClick();
        assertEquals(java.util.List.of(1),selected);
        assertFalse(badge.getChildAt(0).isShown());
        Message choice=Message.obtain(null,Protocol.EVENT);
        Bundle next=choice.getData();
        next.putInt("identity",33); next.putString("type","DOWNLOAD"); next.putBoolean("open",true);
        bar.receive(choice); idle(550);
        assertTrue(badge.getChildAt(0).isShown());
        touchOutside(); idle(230);
        assertFalse(badge.getChildAt(0).isShown());
        assertEquals(1,selected.size());
    }
    @Test public void allEventTapsExpandTheirOwnCardAndLockClearsControls() throws Exception {
        media(true);
        for (Plugin plugin:Plugin.values()) {
            if (plugin==Plugin.LOCK || plugin==Plugin.STACK) continue;
            plugin(plugin.name(),300);
            ViewGroup badge=(ViewGroup)host.chip.getChildAt(1);
            badge.performClick(); idle(550);
            assertTrue(plugin.name(),badge.getChildAt(0).isShown());
            assertEquals(0,host.opened);
            touchOutside(); idle(240);
            assertFalse(badge.getChildAt(0).isShown());
        }
        host.chip.getChildAt(1).performClick(); idle(200);
        host.unlocked=false; host.locked=true; host.listener.run(); idle(64);
        assertFalse(((ViewGroup)host.chip.getChildAt(1)).getChildAt(0).isShown());
    }
    private void drawCommit(IslandView view) {
        ArrayList<Runnable> commits=org.robolectric.util.ReflectionHelpers.callInstanceMethod(
                host.root.getViewTreeObserver(),"captureFrameCommitCallbacks");
        view.draw(new Canvas(Bitmap.createBitmap(1236,600,Bitmap.Config.ARGB_8888)));
        if (commits!=null) for (Runnable commit:commits) commit.run();
        idle(10);
    }
    private IslandView startTop(int serial,Tune tune) throws Exception {
        Message m=Message.obtain(null,Protocol.COMMIT,0,serial);
        m.getData().putFloatArray("tune",tune.copy());
        m.getData().putParcelable("dest",host.position(3,tune));
        m.getData().putParcelable("origin",new RectF(65,850,1171,2540));
        bar.receive(m);
        idle(25);
        return (IslandView)host.root.getChildAt(1);
    }
    @Test public void allProfilesStageAtCommitIncludingZeroPull() throws Exception {
        media(true);
        for(int i=0;i<6;i++) {
            float[] values=Tune.DEFAULT.profile(Math.min(i,4)).copy();
            if(i==5) values[13]=0;
            IslandView v=startTop(i+1,new Tune(values));
            assertTrue(v.isShown());
            drawCommit(v);
            assertEquals(i+1,java.util.Collections.frequency(events,Protocol.TOP_READY));
            bar.receive(Message.obtain(null,Protocol.CANCEL,0,i+1));
        }
    }
    @Test public void twoSeparateBridgeCommitsGateAlpha() throws Exception {
        media(true);
        IslandView v=startTop(1,Tune.DEFAULT);
        drawCommit(v); drawCommit(v);
        assertFalse(events.contains(Protocol.OVERLAP));
        Message stream=Message.obtain(null,Protocol.STREAM,0,1);
        stream.getData().putLong("entry",SystemClock.uptimeMillis());
        bar.receive(stream);
        drawCommit(v);
        assertFalse(events.contains(Protocol.OVERLAP));
        assertEquals(.4f,Geometry.surfaceAlpha(0,true,-1),0);
        assertEquals(.64f,v.bridgeOpacity(),.001f);
        drawCommit(v);
        assertTrue(events.contains(Protocol.OVERLAP));
        assertEquals(.2f,Geometry.surfaceAlpha(0,true,24),.001f);
        assertEquals(0,Geometry.surfaceAlpha(0,true,48),0);
        idle(50);
        assertEquals(1,v.bridgeOpacity(),0);
        assertEquals(0,Geometry.surfaceAlpha(0,false,-1),0);
    }
    @Test public void spacingSlidesFadesAndRestores() {
        FrameLayout root=new FrameLayout(activity.get());
        host.root.addView(root,new FrameLayout.LayoutParams(1236,150));
        View l=new View(activity.get()),r=new View(activity.get());
        l.setId(0x7f0b08ea); r.setId(0x7f0b08e6);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(500,120); lp.leftMargin=64;
        root.addView(l,lp);
        FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(500,120); rp.leftMargin=672;
        root.addView(r,rp);
        l.setAlpha(.8f); r.setTranslationX(2);
        idle(64);
        StatusSpacing s=new StatusSpacing(root);
        s.show(new RectF(393,12,843,120)); idle(400);
        assertTrue(l.getTranslationX()<0 && r.getTranslationX()>2);
        assertNotNull(l.getClipBounds());
        s.show(new RectF(60,12,1176,540)); idle(400);
        assertEquals(0,l.getAlpha(),.01f);
        s.hide(); idle(400);
        assertEquals(.8f,l.getAlpha(),.01f);
        assertEquals(2,r.getTranslationX(),.01f);
        assertNull(l.getClipBounds());
        s.show(new RectF(393,12,843,120)); idle(40);
        r.setTranslationX(55); s.close();
        assertEquals(55,r.getTranslationX(),0);
        assertNull(r.getClipBounds());
    }
    private void idle(int ms) { shadowOf(Looper.getMainLooper()).idleFor(ms,TimeUnit.MILLISECONDS); }
    @Before public void setup() throws Exception {
        activity=Robolectric.buildActivity(Activity.class).setup();
        host=new Host(activity.get());
        idle(50);
        bar=new StatusIsland(host,(code,arg)->events.add(code),()->failed=true);
        bar.attach();
        idle(50);
    }
    private void media(boolean playing) throws Exception {
        Message m=Message.obtain(null,Protocol.MEDIA);
        m.getData().putInt("generation",1);
        m.getData().putInt("uid",12345);
        m.getData().putLong("actions",PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS);
        m.getData().putInt("state",playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED);
        bar.receive(m); idle(50);
    }
    @After public void close() {
        if (bar!=null) bar.close();
        if (activity!=null) activity.pause().stop().destroy();
    }
    private void plugin(String kind,int lock) throws Exception {
        Message m=Message.obtain(null,Protocol.EVENT);
        Bundle data=m.getData(); data.putInt("lock",lock); data.putInt("token",42);
        if (kind!=null) {
            data.putString("type",kind); data.putString("label","Timer");
            data.putLong("time",System.currentTimeMillis()+120000);
        }
        bar.receive(m); idle(64);
    }
    @Test public void standaloneAndSplitKeepCameraAndLockIsRedacted() throws Exception {
        plugin("TIMER",300);
        assertTrue(host.chip.isShown()); assertEquals(108,host.chip.getHeight());
        media(true);
        assertTrue(host.chip.getHeight()>108);
        assertEquals(12,host.last.top,0);
        assertEquals(host.displayWidth()*.5f,host.last.centerX(),0);
        host.unlocked=false; host.locked=true; host.listener.run(); idle(64);
        assertEquals(108,host.chip.getHeight());
        assertFalse(host.chip.getChildAt(0).isShown());
        assertEquals("Island",host.chip.getChildAt(1).getContentDescription());
        host.locked=false; host.unlocked=true; host.listener.run(); idle(400);
        assertTrue(host.chip.getChildAt(0).isShown());
        plugin(null,300); idle(500);
        assertEquals(108,host.chip.getHeight());
        media(false); assertFalse(host.chip.isShown());
        assertFalse(failed);
    }
    @Test public void smartTapExpandsAndDoesNotLaunchSpotify() throws Exception {
        plugin("SMART",0);
        host.chip.getChildAt(1).performClick(); idle(100);
        assertTrue(host.chip.getHeight()>300);
        assertEquals(0,host.opened);
        touchOutside(); idle(200);
        assertEquals(108,host.chip.getHeight());
        assertFalse(failed);
    }
    @Test public void visibleOnlyForUnlockedPlaybackAndDetaches() throws Exception {
        assertFalse(host.chip.isShown());
        media(true);
        assertTrue(host.chip.isShown());
        assertEquals(450,host.chip.getWidth());
        assertEquals(host.root.getWidth()/2f,host.chip.getX()+225,1f);
        host.unlocked=false; host.listener.run(); idle(50);
        assertFalse(host.chip.isShown());
        host.unlocked=true; host.listener.run(); idle(50);
        assertTrue(host.chip.isShown());
        media(false);
        assertFalse(host.chip.isShown());
        bar.close(); bar=null;
        assertNull(host.chip.getParent());
        assertNull(host.listener);
        assertFalse(failed);
    }
    @Test public void topLayerIsActiveAtCommitWithoutWaitingForLanding() throws Exception {
        media(true);
        host.foreground=true;
        Message start=Message.obtain(null,Protocol.COMMIT,0,33);
        RectF dest=host.position(3,Tune.DEFAULT);
        start.getData().putFloatArray("tune",Tune.DEFAULT.copy());
        start.getData().putParcelable("dest",dest);
        start.getData().putParcelable("origin",new RectF(65,850,1171,2540));
        bar.receive(start);
        IslandView upper=(IslandView)host.root.getChildAt(1);
        assertEquals(1,host.frontFrames);
        assertEquals(View.LAYER_TYPE_HARDWARE,upper.getLayerType());
        assertTrue(upper.isShown());
        assertFalse(host.chip.isShown());
        idle(25);
        ArrayList<Runnable> commits=org.robolectric.util.ReflectionHelpers.callInstanceMethod(
                host.root.getViewTreeObserver(),"captureFrameCommitCallbacks");
        upper.draw(new Canvas(Bitmap.createBitmap(1236,500,Bitmap.Config.ARGB_8888)));
        for (Runnable commit:commits) commit.run();
        idle(20);
        assertTrue(events.contains(Protocol.TOP_READY));
        Message stream=Message.obtain(null,Protocol.STREAM,0,33);
        stream.getData().putLong("entry",SystemClock.uptimeMillis());
        bar.receive(stream);
        idle(100);
        upper.draw(new Canvas(Bitmap.createBitmap(1236,500,Bitmap.Config.ARGB_8888)));
        assertTrue(upper.motion.tail>0);
        assertEquals(dest.centerX(),upper.motion.head.centerX(),.01f);
        bar.receive(Message.obtain(null,Protocol.CANCEL,0,32));
        assertTrue(upper.isShown());
        host.foreground=false;
        bar.receive(Message.obtain(null,Protocol.LANDED,0,33));
        assertFalse(upper.isShown());
        assertEquals(View.GONE,upper.getVisibility());
        assertNull(upper.motion);
        assertEquals(View.LAYER_TYPE_NONE,upper.getLayerType());
        assertTrue(host.chip.isShown());
        assertEquals(View.LAYER_TYPE_HARDWARE,host.chip.getChildAt(0).getLayerType());
        assertEquals(dest,host.last);
        assertFalse(failed);
    }
    @Test public void shadeKeepsStreamAndLandingPassiveWithoutExposingMessages() throws Exception {
        media(true);
        plugin("SMART",0);
        Message start=Message.obtain(null,Protocol.COMMIT,0,9);
        start.getData().putFloatArray("tune",Tune.DEFAULT.copy());
        start.getData().putParcelable("dest",host.position(3,Tune.DEFAULT));
        start.getData().putParcelable("origin",new RectF(65,850,1171,2540));
        bar.receive(start);
        host.unlocked=false; host.shade=true; host.listener.run(); idle(40);
        assertTrue(host.root.getChildAt(1).isShown());
        bar.receive(Message.obtain(null,Protocol.LANDED,0,9));
        idle(40);
        assertTrue(host.passive);
        assertTrue(host.chip.isShown());
        assertFalse(host.chip.getChildAt(1).isShown());
        host.chip.performLongClick(); idle(700);
        assertEquals(0,host.opened);
        host.shade=false; host.unlocked=true; host.listener.run(); idle(40);
        assertFalse(host.passive);
        assertFalse(failed);
    }
    @Test public void lockDuringFlightRemovesUpperSurface() throws Exception {
        media(true);
        Message start=Message.obtain(null,Protocol.COMMIT,0,33);
        start.getData().putFloatArray("tune",Tune.DEFAULT.copy());
        start.getData().putParcelable("dest",host.position(3,Tune.DEFAULT));
        start.getData().putParcelable("origin",new RectF(65,850,1171,2540));
        bar.receive(start);
        host.unlocked=false; host.listener.run(); idle(50);
        assertFalse(host.root.getChildAt(1).isShown());
        assertFalse(host.chip.isShown());
        assertFalse(failed);
    }
    @Test public void onlyMatchingFlightCanEndSuppression() throws Exception {
        media(true);
        Message m=Message.obtain(null,Protocol.COMMIT,0,2);
        m.getData().putFloatArray("tune",Tune.DEFAULT.copy());
        m.getData().putParcelable("dest",Geometry.target(3,host.root.getWidth()/2f,75,host.root.getWidth()));
        bar.receive(m); assertFalse(host.chip.isShown());
        bar.receive(Message.obtain(null,Protocol.LANDED,0,1));
        assertFalse(host.chip.isShown());
        bar.receive(Message.obtain(null,Protocol.CANCEL,0,2));
        assertTrue(host.chip.isShown());
        assertFalse(events.contains(Protocol.RETIRE));
        assertFalse(failed);
    }
    @Test public void tapExpandsInlineAndExternalPauseDismisses() throws Exception {
        media(true);
        host.chip.performClick(); idle(500);
        assertTrue(events.contains(Protocol.PANEL));
        assertEquals(2,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        assertEquals(0,host.opened);
        media(false);
        assertEquals(1,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        assertFalse(host.chip.isShown());
        assertFalse(failed);
    }
    @Test public void ownPauseKeepsInlinePlayButtonUntilTimeout() throws Exception {
        media(true);
        host.chip.performClick(); idle(500); idle(100);
        ArrayList<View> buttons=new ArrayList<>();
        host.chip.findViewsWithText(buttons,"Pause",View.FIND_VIEWS_WITH_TEXT);
        assertEquals(1,buttons.size());
        buttons.get(0).performClick();
        assertTrue(events.contains(Protocol.TOGGLE));
        media(false);
        assertTrue(host.chip.isShown());
        assertEquals(0f,((ViewGroup)host.chip.getChildAt(0)).getChildAt(0).getAlpha(),0);
        assertEquals(2,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        assertEquals("Play",((TextView)buttons.get(0)).getText().toString());
        idle(5600);
        assertFalse(host.chip.isShown());
        assertEquals(1,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        assertFalse(failed);
    }
    @Test public void inlineButtonsActOnCurrentSessionAndResetIdleTimer() throws Exception {
        media(true);
        host.chip.performClick(); idle(5500);
        for(String text:new String[]{"Weiter","Zurück"}) {
            ArrayList<View> buttons=new ArrayList<>();
            host.chip.findViewsWithText(buttons,text,View.FIND_VIEWS_WITH_TEXT);
            assertEquals(1,buttons.size());
            buttons.get(0).performClick();
        }
        idle(1500);
        assertEquals(2,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        assertTrue(events.contains(Protocol.NEXT));
        assertTrue(events.contains(Protocol.PREV));
        assertEquals(0,host.opened);
        assertFalse(failed);
    }
    private void manualFrames() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true);
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(8));
    }
    @Test public void reverseStretchesDownAndRestoresPivot() throws Exception {
        manualFrames(); media(true);
        host.chip.performLongClick(); idle(190);
        assertTrue(host.chip.getScaleY()>1.1f);
        assertEquals(0,host.chip.getPivotY(),0);
        assertEquals(host.chip.getWidth()*.5f,host.chip.getPivotX(),0);
        idle(150);
        assertEquals(1,host.opened);
        idle(900);
        assertEquals(1,host.chip.getScaleY(),0);
        assertEquals(1,host.chip.getScaleX(),0);
        assertTrue(host.chip.isShown());
        assertFalse(failed);
    }
    @Test public void pauseInterruptsReverseBeforeLaunch() throws Exception {
        manualFrames(); media(true);
        host.chip.performLongClick(); idle(90);
        assertEquals("launch must still be in progress",0,host.opened);
        media(false); idle(500);
        assertEquals(0,host.opened);
        assertFalse(host.chip.isShown());
        assertFalse(failed);
    }
    @Test public void holdCanOnlyRequestOneLaunch() throws Exception {
        media(true);
        host.chip.performLongClick(); host.chip.performLongClick(); idle(500);
        assertEquals(1,host.opened);
        assertTrue(events.contains(Protocol.OPEN));
        assertFalse(failed);
    }
    private void touch(int action,float x,float y) {
        long time=SystemClock.uptimeMillis();
        MotionEvent e=MotionEvent.obtain(time,time,action,x,y,0);
        try { host.chip.dispatchTouchEvent(e); } finally { e.recycle(); }
    }
    private void touchOutside() {
        MotionEvent e=MotionEvent.obtain(0,0,MotionEvent.ACTION_OUTSIDE,0,0,0);
        try { host.root.dispatchTouchEvent(e); } finally { e.recycle(); }
    }
    @Test public void expansionStaysAnchoredAndFoldsOutsideOrAfterIdle() throws Exception {
        media(true);
        RectF compact=host.last;
        host.chip.performClick(); idle(600);
        assertEquals(compact.centerX(),host.last.centerX(),0);
        assertEquals(compact.top,host.last.top,0);
        assertTrue(host.last.width()>compact.width());
        assertEquals(2,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        touchOutside(); idle(500);
        assertEquals(compact,host.last);
        assertEquals(1,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        host.chip.performClick(); idle(7200);
        assertEquals(1,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        assertEquals(compact,host.last);
        assertFalse(failed);
    }
    @Test public void playerFocusHidesAndRestoresWithoutChangingPlayback() throws Exception {
        media(true);
        host.foreground=true; host.listener.run(); idle(350);
        assertFalse(host.chip.isShown());
        media(true); assertFalse(host.chip.isShown());
        host.foreground=false; host.listener.run(); idle(260);
        assertTrue(host.chip.isShown());
        assertEquals(1f,host.chip.getAlpha(),0);
        assertFalse(failed);
    }
    @Test public void handoffUsesLauncherRectAcrossSubsequentMediaEvents() throws Exception {
        media(true);
        RectF dest=new RectF(host.last);
        dest.offset(7,0);
        Message start=Message.obtain(null,Protocol.COMMIT,0,1);
        start.getData().putFloatArray("tune",Tune.DEFAULT.copy());
        start.getData().putParcelable("dest",dest);
        bar.receive(start);
        bar.receive(Message.obtain(null,Protocol.LANDED,0,1));
        assertEquals(dest,host.last);
        media(true);
        assertEquals(dest,host.last);
        assertEquals((int)dest.width(),host.chip.getWidth());
        assertFalse(failed);
    }
    @Test public void swipeAfterLeavingSpotifyDoesNotFlashBeforeHandoff() throws Exception {
        host.foreground=true; media(true);
        assertFalse(host.chip.isShown());
        host.foreground=false; host.listener.run(); idle(40);
        assertFalse(host.chip.isShown());
        Message start=Message.obtain(null,Protocol.COMMIT,0,1);
        start.getData().putFloatArray("tune",Tune.DEFAULT.copy());
        start.getData().putParcelable("dest",host.position(3,Tune.DEFAULT));
        bar.receive(start); idle(300);
        assertFalse(host.chip.isShown());
        bar.receive(Message.obtain(null,Protocol.LANDED,0,1));
        assertTrue(host.chip.isShown());
        assertFalse(failed);
    }
    @Test public void launcherAndPanelKeepTheExactCutoutAnchor() throws Exception {
        media(true);
        assertEquals(12,host.last.top,0);
        for (float offset:new float[]{-9,-3,6.25f,40,64}) {
            float[] values=Tune.DEFAULT.copy();
            values[7]=offset;
            Message settings=Message.obtain(null,Protocol.SETTINGS);
            settings.getData().putFloatArray("tune",values);
            bar.receive(settings);
            RectF expected=Geometry.target(3,host.displayWidth()/2f,75,host.displayWidth(),new Tune(values));
            assertEquals(expected,host.last);
            int serial=(int)offset+20;
            Message start=Message.obtain(null,Protocol.COMMIT,0,serial);
            start.getData().putFloatArray("tune",values);
            start.getData().putParcelable("dest",new RectF(expected));
            bar.receive(start);
            assertFalse(host.chip.isShown());
            assertEquals(expected,host.last);
            bar.receive(Message.obtain(null,Protocol.LANDED,0,serial));
            assertTrue(host.chip.isShown());
            assertEquals(expected,host.last);
            // The local software host has no compositor. Explicitly dispatch its queued
            // frame callbacks after drawing, in the same order as the hardware host.
            ArrayList<Runnable> commits=org.robolectric.util.ReflectionHelpers.callInstanceMethod(
                    host.chip.getViewTreeObserver(),"captureFrameCommitCallbacks");
            assertNotNull(commits);
            host.chip.draw(new Canvas(Bitmap.createBitmap(450,108,Bitmap.Config.ARGB_8888)));
            events.clear();
            for (Runnable commit:commits) commit.run();
            idle(32);
            assertTrue(events.contains(Protocol.RETIRE));
            assertEquals(expected,host.last);
        }
        assertFalse(failed);
    }
    @Test public void lastFramesStayOnAxisEvenWithResidualSpringVelocity() {
        RectF dest=Geometry.target(2.625f,538.5f,70,1080);
        Geometry g=new Geometry();
        RectF from=new RectF(30,810,1000,2120);
        for(float fraction:new float[]{.95f,1f,1.1f,1.02f,.99f,1f}) {
            RectF raw=new RectF(from); raw.offset(-60,(dest.top-from.top)*fraction);
            g.frame(from,dest,raw,fraction,20,2.625f,true);
            assertEquals(dest.centerX(),g.rect.centerX(),.0001f);
        }
        assertEquals(dest,g.rect);
    }
    @Test public void cameraAxisAndBoundsSurviveOddPixelsAndWindowGravity() {
        for(int width:new int[]{1080,1235,1440}) for(float density:new float[]{2.625f,3.5f})
            for(int offset=-9;offset<=9;offset++) {
                float cx=width/2f+offset*.5f;
                RectF rect=Geometry.target(density,cx,63,width);
                assertEquals(cx,rect.centerX(),0);
                assertEquals(Math.round(rect.left),rect.left,0);
                assertTrue(Math.abs(150*density-rect.width())<=1);
                Rect b=new Rect(); rect.round(b);
                WindowManager.LayoutParams params=new WindowManager.LayoutParams();
                IslandWindow.configure(params,b,width,false);
                assertEquals(cx,(width-params.width)/2+params.x+params.width/2f,0);
            }
    }
    private void swipe(float dx,float dy) {
        touch(MotionEvent.ACTION_DOWN,225,50);
        touch(MotionEvent.ACTION_MOVE,225+dx,50+dy);
        touch(MotionEvent.ACTION_UP,225+dx,50+dy);
        idle(100);
    }
    @Test public void horizontalSwipesDoNotTapOrOpenPanel() throws Exception {
        media(true);
        swipe(-140,4); swipe(140,-5); swipe(4,120); swipe(50,0);
        touch(MotionEvent.ACTION_DOWN,225,50);
        touch(MotionEvent.ACTION_MOVE,90,50);
        touch(MotionEvent.ACTION_CANCEL,90,50);
        idle(800);
        assertEquals(java.util.List.of(Protocol.NEXT,Protocol.PREV),events.stream()
            .filter(c->c==Protocol.NEXT || c==Protocol.PREV).toList());
        assertFalse(events.contains(Protocol.PANEL));
        assertEquals(0,host.opened);
        assertFalse(failed);
    }
    @Test public void playerFeedbackRespectsSettingsAndSilentTimeout() throws Exception {
        media(true);
        host.chip.performClick(); idle(600); touchOutside(); idle(600);
        assertEquals(java.util.List.of(HapticFeedbackConstants.CONFIRM,HapticFeedbackConstants.CLOCK_TICK),host.pulses);
        host.pulses.clear();
        host.chip.performClick(); idle(7300);
        assertEquals(java.util.List.of(HapticFeedbackConstants.CONFIRM),host.pulses);
        host.pulses.clear();
        Message msg=Message.obtain(null,Protocol.SETTINGS);
        float[] a=Tune.FRESH.copy(); a[21]=0;
        msg.getData().putFloatArray("tune",a);
        bar.receive(msg); idle(100);
        host.chip.performClick(); idle(600); touchOutside(); idle(600);
        assertTrue(host.pulses.isEmpty());
        assertFalse(failed);
    }
    @Test public void eventCardAlsoConfirmsAndTicksOnce() throws Exception {
        plugin("TIMER",0);
        host.chip.getChildAt(1).performClick(); idle(550);
        touchOutside(); idle(300);
        assertEquals(java.util.List.of(HapticFeedbackConstants.CONFIRM,HapticFeedbackConstants.CLOCK_TICK),host.pulses);
    }
    @Test public void tapAndHoldReceiveRealMotionEvents() throws Exception {
        media(true);
        touch(MotionEvent.ACTION_DOWN,180,52);
        touch(MotionEvent.ACTION_UP,180,52);
        idle(600);
        assertEquals(0,host.opened);
        assertEquals(2,((ViewGroup)host.chip.getChildAt(0)).getChildCount());
        touchOutside(); idle(500);
        touch(MotionEvent.ACTION_DOWN,135,52);
        idle(ViewConfiguration.getLongPressTimeout()+200);
        touch(MotionEvent.ACTION_UP,135,52);
        idle(400);
        assertTrue(events.contains(Protocol.PANEL));
        assertEquals(1,host.opened);
    }
    @Test public void panelOnlyReceivesTouchesWithinCompactBounds() {
        WindowManager.LayoutParams p=new WindowManager.LayoutParams();
        Rect b=new Rect(393,12,843,120);
        IslandWindow.configure(p,b,1236,false);
        assertEquals(450,p.width); assertEquals(108,p.height);
        assertEquals(0,p.x); assertEquals(12,p.y);
        assertEquals(1,p.alpha,0);
        assertEquals(0,p.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        IslandWindow.configure(p,b,1236,true);
        assertEquals(-1,p.width);
        assertNotEquals(0,p.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        IslandWindow.configure(p,null,1236,false);
        assertEquals(0,p.alpha,0);
        assertNotEquals(0,p.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
    }
    @Test public void panelSurvivesActivityBackgroundAndReleasesWindow() {
        Activity a=activity.get();
        IslandWindow window=new IslandWindow(a,host.root.getDisplay(),()->failed=true);
        try {
            window.attach(); idle(40);
            window.park(new RectF(393,12,843,120)); idle(40);
            WindowManager.LayoutParams parked=(WindowManager.LayoutParams)window.root.getLayoutParams();
            assertEquals(450,parked.width); assertEquals(0f,parked.alpha,0);
            assertNotEquals(0,parked.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            RectF seat=new RectF(393,12,843,120);
            window.warmFlight(seat); idle(40);
            assertEquals(-1,parked.width);
            assertEquals(0f,parked.alpha,0);
            window.showFlight(seat); idle(40);
            assertEquals(-1,parked.height);
            assertEquals(1f,parked.alpha,0);
            assertNotEquals(0,parked.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            window.show(seat); idle(40);
            assertEquals(450,parked.width);
            assertEquals(0,parked.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            window.showLocked(seat);
            assertNotEquals(0,parked.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            window.showNotice(seat);
            assertNotEquals(0,parked.flags & WindowManager.LayoutParams.FLAG_SECURE);
            window.show(seat);
            assertEquals(0,parked.flags & WindowManager.LayoutParams.FLAG_SECURE);
            activity.pause().stop(); idle(50);
            WindowManager.LayoutParams p=(WindowManager.LayoutParams)window.root.getLayoutParams();
            assertTrue(window.root.isAttachedToWindow());
            assertEquals(2017,p.type); assertEquals(1,p.alpha,0);
            assertFalse(p.canPlayMoveAnimation());
            int oldX=p.x;
            window.hide();
            assertEquals(450,p.width); assertEquals(oldX,p.x);
            assertNotEquals(0,p.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            window.show(new RectF(393,12,843,120),true);
            assertNotEquals(0,p.flags & WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH);
            window.show(new RectF(393,12,843,120));
            window.prepareLaunch(); idle(1700);
            assertEquals(450,p.width);
            window.hide(); assertEquals(0,p.alpha,0);
            assertFalse(failed);
        } finally {
            window.close();
            activity.restart().start().resume();
        }
        assertFalse(window.root.isAttachedToWindow());
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void renderPlayerWithArtwork() throws Exception {
        Bitmap cover=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
        Canvas artCanvas=new Canvas(cover);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,45,95,0xff392460,0xfffa905d,Shader.TileMode.CLAMP));
        artCanvas.drawPaint(p);
        p.setShader(null); p.setColor(0xffffdf93); artCanvas.drawCircle(54,48,21,p);
        p.setColor(0xff40254a); artCanvas.drawCircle(19,116,60,p);
        p.setColor(0xff201a33); artCanvas.drawCircle(99,125,72,p);
        Message m=Message.obtain(null,Protocol.MEDIA);
        Bundle data=m.getData();
        data.putInt("generation",1); data.putInt("uid",12345);
        data.putLong("actions",PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS);
        data.putInt("state",PlaybackState.STATE_PLAYING);
        data.putString("title","Abendlicht"); data.putString("artist","NativeIsland");
        data.putParcelable("art",cover);
        LiquidContainer layer=new LiquidContainer(activity.get(),3,()->fail("player clipping"));
        IslandView face=new IslandView(host.root,3,()->fail("artwork"));
        int accent=IslandView.accent(cover);
        face.inBar=true;
        face.artwork(cover,accent);
        face.show(new RectF(0,0,450,108),54,1,1);
        layer.surface(Tune.DEFAULT,accent);
        layer.addView(face,new FrameLayout.LayoutParams(450,108));
        Bitmap out=Bitmap.createBitmap(1236,1110,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(out); canvas.drawColor(0xff29374b);
        for (int i=0;i<3;i++) {
            int w=450,h=108;
            if (i==1) layer.drag(-.95f);
            if (i==2) {
                layer.reset(); layer.removeView(face);
                PlayerPanel panel=new PlayerPanel(host,new RectF(393,137,843,245),code->{});
                panel.update(data,cover,true,accent);
                w=panel.width; h=panel.height;
                layer.addView(panel.body,new FrameLayout.LayoutParams(w,h));
            }
            layer.bounds(w,h,i==2?90:54,0);
            layer.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
            layer.layout(0,0,w,h);
            int save=canvas.save();
            canvas.translate((out.getWidth()-w)/2f,60+200*i);
            layer.draw(canvas);
            canvas.restoreToCount(save);
            assertEquals(Color.BLACK,out.getPixel(618,74+200*i));
            int left=(1236-w)/2;
            assertEquals(0xff29374b,out.getPixel(left,60+200*i));
            assertNotEquals(Color.BLACK,out.getPixel(left+(i==2?165:55),60+200*i+(i==2?168:54)));
        }
        assertTrue(face.painted);
        java.io.File file=new java.io.File(System.getProperty("nativeisland.previewDir"),"Player.png");
        file.getParentFile().mkdirs();
        try (java.io.FileOutputStream stream=new java.io.FileOutputStream(file)) {
            assertTrue(out.compress(Bitmap.CompressFormat.PNG,100,stream));
        }
        for (int center:new int[]{298,618,938}) {
            int foreground=0;
            for (int x=center-100;x<center+100;x++) for (int y=815;y<885;y++) {
                int pixel=out.getPixel(x,y);
                if (center==618 ? Color.red(pixel)<80 : Color.red(pixel)>210) foreground++;
            }
            assertTrue("button text at "+center,foreground>150);
        }
    }
}
