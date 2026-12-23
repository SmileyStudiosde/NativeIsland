package de.nativeisland.diag;

import android.media.session.PlaybackState;
import java.util.concurrent.*;
import org.junit.Test;
import static org.junit.Assert.*;
import static de.nativeisland.diag.PlaybackAccess.State.*;

public class GuardTest {
    @Test public void exactReferencePin() {
        assertTrue(Protocol.device(37,"cheetah","CP2A.260605.016"));
        assertFalse(Protocol.device(36,"cheetah","CP2A.260605.016"));
        assertFalse(Protocol.device(37,"panther","CP2A.260605.016"));
        assertFalse(Protocol.device(37,"cheetah","CP2A.260605.017"));
    }
    @Test public void portablePathRequiresSystemTrustAndMainProcess() {
        assertTrue(Protocol.host(Protocol.AOSP,Protocol.AOSP));
        assertFalse(Protocol.host(Protocol.AOSP,Protocol.AOSP+":quickstep"));
        assertFalse(Protocol.host(Protocol.HOME,Protocol.AOSP));
        for (String pkg:new String[]{Protocol.AOSP,Protocol.HOME,Protocol.BAR}) {
            assertFalse(Protocol.portable(pkg,false,true,true));
            assertFalse(Protocol.portable(pkg,true,false,false));
            assertTrue(Protocol.portable(pkg,true,true,false));
        }
        assertFalse(Protocol.portable("com.launcher.fake",true,true,true));
        assertFalse(Protocol.portable(Protocol.AOSP,true,false,true));
        assertFalse(Protocol.portable(Protocol.BAR,true,false,true));
        assertTrue(Protocol.portable(Protocol.HOME,true,false,true));
    }
    @Test public void onlyMainLauncher() {
        assertTrue(Protocol.host(Protocol.HOME,Protocol.HOME));
        assertFalse(Protocol.host(Protocol.HOME,Protocol.HOME+":remote"));
        assertFalse(Protocol.host("com.android.systemui","com.android.systemui"));
        assertFalse(Protocol.host(Protocol.APP,Protocol.HOME));
        assertFalse(Protocol.host(null,null));
    }
    @Test public void versionAloneDoesNotGrantAccess() {
        assertTrue(Protocol.allowedArtifact(907,true,Protocol.APK));
        assertFalse(Protocol.allowedArtifact(908,true,Protocol.APK));
        assertFalse(Protocol.allowedArtifact(907,false,Protocol.APK));
        assertFalse(Protocol.allowedArtifact(907,true,Protocol.SIGNER));
    }
    @Test public void uidAndIdAreBothRequired() {
        assertTrue(Protocol.matches(123,123,456,456));
        assertFalse(Protocol.matches(123,123,456,457));
        assertFalse(Protocol.matches(123,128,456,456));
        assertFalse(Protocol.matches(-1,-1,456,456));
        assertFalse(Protocol.matches(123,123,0,0));
    }
    @Test public void clockBoundsAndRevocation() {
        assertFalse(Protocol.fresh(0,0,10000));
        assertFalse(Protocol.fresh(100,99,10000));
        assertFalse(Protocol.fresh(100,10100,Protocol.SETUP_MS));
        WindowBudget b=new WindowBudget();
        assertTrue(b.valid());
        b.close(); assertFalse(b.valid());
    }
    @Test public void twoFailuresDisable() {
        WindowBudget b=new WindowBudget();
        assertFalse(b.fault()); assertTrue(b.valid());
        assertTrue(b.fault()); assertFalse(b.valid());
    }
    @Test public void validatedTuning() {
        float[] v=Tune.DEFAULT.copy();
        assertEquals(140.4f,Tune.DEFAULT.stiffness(),.001f);
        for(int i=0;i<v.length;i++){ float[] a=v.clone(); a[i]=Float.NaN; assertThrows(IllegalArgumentException.class,()->new Tune(a)); }
    }
    @Test public void spotifyPriorityIgnoresUnrelatedPlayer() {
        String pkg="com.spotify.music";
        assertEquals(ABSENT,PlaybackAccess.combine(ABSENT,"other",PlaybackState.STATE_PLAYING));
        assertEquals(UNKNOWN,PlaybackAccess.combine(ABSENT,pkg,null));
        assertEquals(PAUSED,PlaybackAccess.combine(UNKNOWN,pkg,PlaybackState.STATE_PAUSED));
        assertEquals(OTHER,PlaybackAccess.combine(ABSENT,pkg,PlaybackState.STATE_BUFFERING));
        assertEquals(PLAYING,PlaybackAccess.combine(PAUSED,pkg,PlaybackState.STATE_PLAYING));
        assertEquals(PLAYING,PlaybackAccess.combine(PLAYING,pkg,PlaybackState.STATE_PAUSED));
    }

    public static class Stub {
        public float valid(int arg) { throw new AssertionError("must not invoke"); }
        public static void wrong() {}
        private void hidden() {}
        public native void nativeMethod();
    }
    public static class Child extends Stub {}
    @Test public void strictReflectionWithoutInvocation() throws Exception {
        assertEquals(Stub.class,Signatures.require(Stub.class,"valid",float.class,int.class).getDeclaringClass());
        assertThrows(NoSuchMethodException.class,()->Signatures.require(Child.class,"valid",float.class,int.class));
        assertThrows(NoSuchMethodException.class,()->Signatures.require(Stub.class,"valid",float.class,float.class));
        assertThrows(NoSuchMethodException.class,()->Signatures.require(Stub.class,"valid",int.class,int.class));
        for (String m : new String[]{"wrong","hidden","nativeMethod","missing"})
            assertThrows(NoSuchMethodException.class,()->Signatures.require(Stub.class,m,void.class));
    }
}
