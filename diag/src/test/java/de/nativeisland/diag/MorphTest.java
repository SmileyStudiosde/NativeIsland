package de.nativeisland.diag;

import android.graphics.*;
import android.view.ViewGroup;
import android.widget.Switch;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37, qualifiers="w412dp-h892dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MorphTest {
    @Test public void onlySpotifyTaskInOwnerFullscreenOnHome() {
        String s="com.spotify.music";
        assertTrue(Geometry.accepts(true,100,100,12,12,0,0,1,s,s,"HOME"));
        assertFalse(Geometry.accepts(false,100,100,12,12,0,0,1,s,s,"HOME"));
        assertFalse(Geometry.accepts(true,100,101,12,12,0,0,1,s,s,"HOME"));
        assertFalse(Geometry.accepts(true,100,100,12,13,0,0,1,s,s,"HOME"));
        assertFalse(Geometry.accepts(true,100,100,12,12,1,0,1,s,s,"HOME"));
        assertFalse(Geometry.accepts(true,100,100,12,12,0,10,1,s,s,"HOME"));
        assertFalse(Geometry.accepts(true,100,100,12,12,0,0,5,s,s,"HOME"));
        assertFalse(Geometry.accepts(true,100,100,12,12,0,0,1,"other",s,"HOME"));
        assertFalse(Geometry.accepts(true,100,100,12,12,0,0,1,s,"other","HOME"));
        assertFalse(Geometry.accepts(true,100,100,12,12,0,0,1,s,s,"RECENTS"));
    }
    @Test public void cutoutAndSpeed() {
        RectF r=Geometry.target(3,618,78,1236);
        assertEquals(69,r.centerY(),.001);
        assertEquals(108,r.height(),.001);
        assertEquals(450,r.width(),.001);
        assertEquals(6,Geometry.target(3,618,20,1236).top,.001);
        assertEquals(.60,Math.sqrt(Tune.DEFAULT.stiffness()/390),.0001);
    }
    @Test public void frameSweepAndHandoff() {
        RectF from=new RectF(40,240,372,780),to=Geometry.target(1,206,25,412);
        Geometry g=new Geometry();
        for(int i=0;i<=1350;i++) {
            float p=i/1000f;
            RectF raw=new RectF(from); raw.offset(0,(to.top-from.top)*p);
            g.frame(from,to,raw,p,20,1,true);
            assertTrue(g.rect.width()>0 && g.rect.height()>0 && g.rect.top>=.99f);
            assertTrue(g.radius<=Math.min(g.rect.width(),g.rect.height())/2);
            assertTrue(g.alpha==1 || g.backing==1);
            if(i==0) assertEquals(from,g.rect);
            if(i==1000) { assertEquals(to,g.rect); assertEquals(0,g.alpha,0); }
            if(i==1100) assertEquals(to,g.rect);
            g.frame(from,to,raw,p,20,1,false);
            assertEquals(1,g.alpha,0);
        }
    }
    @Test public void disabledByDefaultAndDrawableCanDetach() throws Exception {
        var ctrl=Robolectric.buildActivity(Dashboard.class).setup();
        try {
            Dashboard d=ctrl.get();
            assertFalse(((Controller)d.getApplication()).morphing());
            ViewGroup root=(ViewGroup)d.getWindow().getDecorView();
            IslandView view=new IslandView(root,3,()->fail("render failed"));
            Bitmap art=Bitmap.createBitmap(72,72,Bitmap.Config.ARGB_8888);
            art.eraseColor(Color.CYAN);
            assertTrue(Color.green(IslandView.accent(art))>Color.red(IslandView.accent(art)));
            view.artwork(art,IslandView.accent(art));
            view.attach();
            view.landed(new RectF(393,12,843,120));
            Bitmap image=Bitmap.createBitmap(1236,180,Bitmap.Config.ARGB_8888);
            view.draw(new Canvas(image));
            assertTrue(view.painted);
            assertEquals(Color.BLACK,image.getPixel(618,60));
            assertEquals(Color.CYAN,image.getPixel(450,60));
            view.remove(); view.remove();
            assertTrue(view.removed);
        } finally { ctrl.pause().stop().destroy(); }
    }
}
