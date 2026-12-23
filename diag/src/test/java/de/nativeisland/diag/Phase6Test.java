package de.nativeisland.diag;

import android.media.session.PlaybackState;
import org.junit.Test;
import static org.junit.Assert.*;

public class Phase6Test {
    private static Tune tune(float speed,float control) {
        float[] v=Tune.DEFAULT.copy();
        v[0]=speed;
        v[11]=control;
        return new Tune(v);
    }

    @Test public void extremeFlickUsesSameSpeedRatioAsSlowSwipe() {
        for(float input:new float[]{.01f,.3f,1,6,40,Float.MAX_VALUE}) {
            float base=Impulse.scaled(-input,1900,3,tune(1,.45f));
            assertTrue(base<0);
            assertEquals(.6f*base,Impulse.scaled(-input,1900,3,Tune.DEFAULT),.00001f);
            assertEquals(-base,Impulse.scaled(input,-1900,3,tune(1,.45f)),.00001f);
        }
    }
    @Test public void travelAndDensityEachLimitVelocity() {
        for(int distance=1;distance<2600;distance+=13) {
            for(float speed:new float[]{.4f,.6f,1.3f}) {
                Tune t=tune(speed,1);
                float v=Impulse.scaled(1000,distance,2.75f,t);
                assertTrue(v<=1.25*2.75*speed+.00001);
                assertTrue(v<=distance*Math.sqrt(t.stiffness())*.24/1000+.00001);
            }
        }
    }
    @Test public void zeroInfluenceAndInvalidInputCannotAccelerate() {
        assertEquals(0,Impulse.scaled(-9,1000,3,tune(.6f,0)),0);
        assertEquals(0,Impulse.scaled(-9,0,3,Tune.DEFAULT),0);
        assertEquals(0,Impulse.scaled(Float.POSITIVE_INFINITY,100,2,Tune.DEFAULT),0);
        assertEquals(0,Impulse.scaled(1,Float.NaN,2,Tune.DEFAULT),0);
        assertThrows(IllegalArgumentException.class,()->tune(1,1.01f));
        assertThrows(IllegalArgumentException.class,()->tune(1,-.01f));
    }
    @Test public void minimumCannotUndoFixAndExistingBrakeSurvives() {
        assertEquals(-260,Impulse.noFloor(-260,-2000),0);
        assertEquals(50,Impulse.noFloor(50,300),0);
        assertEquals(-2100,Impulse.noFloor(-2300,-2100),0);
        assertEquals(0,Impulse.noFloor(0,300),0);
    }
    @Test public void serialIsAcknowledgedOnceAfterLanding() {
        Handoff h=new Handoff();
        h.start(1); assertFalse(h.commit(1));
        h.end(1,true); assertEquals(1,h.waiting());
        h.start(2); assertFalse(h.commit(1));
        h.end(1,true); assertTrue(h.flying());
        h.end(2,true); assertFalse(h.flying());
        assertFalse(h.commit(1)); assertTrue(h.commit(2)); assertFalse(h.commit(2));
    }
    @Test public void cancellationAndDuplicatesCannotRetireAnotherView() {
        Handoff h=new Handoff();
        h.end(0,true); assertFalse(h.commit(0));
        h.start(10); h.end(10,false); h.end(10,true);
        h.start(10); assertFalse(h.flying()); assertFalse(h.commit(10));
    }
    @Test public void transportFollowsAdvertisedActions() {
        assertTrue(PlayerPanel.supports(Protocol.NEXT,PlaybackState.ACTION_SKIP_TO_NEXT,true));
        assertFalse(PlayerPanel.supports(Protocol.PREV,PlaybackState.ACTION_SKIP_TO_NEXT,true));
        assertFalse(PlayerPanel.supports(Protocol.OPEN,-1L,true));
        assertFalse(PlayerPanel.supports(Protocol.TOGGLE,PlaybackState.ACTION_PLAY,true));
        assertTrue(PlayerPanel.supports(Protocol.TOGGLE,PlaybackState.ACTION_PLAY,false));
        assertTrue(PlayerPanel.supports(Protocol.TOGGLE,PlaybackState.ACTION_PLAY_PAUSE,true));
    }
    @Test public void routeOnlyAcceptsFlightEvents() {
        for(int code=0;code<=100;code++) {
            boolean expected=code==Protocol.CONTACT || code==Protocol.STREAM || code==Protocol.COMMIT || code==Protocol.CANCEL || code==Protocol.LANDED;
            assertEquals(expected,Protocol.flightEvent(code));
        }
    }
    @Test public void distinctHostAndArtifactRequiredForBar() {
        assertTrue(Protocol.barHost(Protocol.BAR,Protocol.BAR));
        assertFalse(Protocol.barHost(Protocol.BAR,Protocol.BAR+":screenshot"));
        assertFalse(Protocol.barHost(Protocol.HOME,Protocol.HOME));
        assertTrue(Protocol.barArtifact(37,true,Protocol.UI_APK));
        assertFalse(Protocol.barArtifact(37,false,Protocol.UI_APK));
        assertFalse(Protocol.barArtifact(38,true,Protocol.UI_APK));
        assertFalse(Protocol.barArtifact(37,true,Protocol.APK));
    }
}
