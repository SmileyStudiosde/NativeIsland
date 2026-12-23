package de.nativeisland.diag;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.*;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.HexFormat;

/** No resources and no module-app classes are needed in the host process. */
final class Protocol {
    static final String APP = "de.nativeisland.diag";
    static final String HOME = "com.google.android.apps.nexuslauncher";
    static final String AOSP="com.android.launcher3";
    static final String REQUEST = APP + ".REQUEST_V15", PERMISSION = APP + ".CONTROL";
    static final String PROBE=APP+".PROBE_V15";
    static final int ART=35, MUSIC=36, SILENT=37, NO_TARGET=38, NO_DRAW=39;
    static final int ARM_MORPH=30, MEDIA=31, COMMIT=32, LANDED=33, SKIP=34;
    static final int PONG=20, RECEIVED=21;
    static final int HELLO=1, ARM=2, READY=3, STOP=4, CLOSED=5, FAILED=6, REJECT=7, WARNING=8;
    static final int OTHER=10, ICON=11, WIDGET=12, STANDARD=13, HOST_ERROR=14;
    static final String BAR="com.android.systemui", CONNECT=APP+".STATUS_V15";
    static final String UI_APK="264fbf2811d612747f8cbea4fd1907455e0a105b3f90265c1d6f60fbdf0f785e";
    static final String UI_SIGNER="40eb6862249866f458337278c8ec891b34b95692cf17ea9ed4cbba47a34135c1";
    static final int CANCEL=50, RETIRE=51, PREV=52, TOGGLE=53, NEXT=54, OPEN=55, PANEL=56, HIDDEN=57, ROUTE=58, DRAWN=59;
    static final int STREAM=73,TOP_READY=74,CYCLE=75,OVERLAP=76;
    static final int EVENT=70,EXECUTE=71,DISMISS=72;
    static final int LIVE=78,CONTACT=79,ALARM_OFF=-9;
    static final int CARD=77,LEVEL=-1,SELECT=-2,KEEP=-3,OUTPUT=-4,CLOCK=-5;
    static final int SETTINGS=40, APPLIED=41;
    static final long SETUP_MS=10_000L;
    static final String APK="19a140dff8a22fdbeb53126f0824c4dff95975311370888b6352e48fe44d323f";
    static final String SIGNER="a86bdb059f28f265162d64ce6c8d9772901d227e741581d1f04a5ed132a574d0";

    static boolean device(int sdk, String device, String build) {
        return sdk==37 && "cheetah".equals(device) && "CP2A.260605.016".equals(build);
    }
    static boolean reference() {
        return device(Build.VERSION.SDK_INT,Build.DEVICE,Build.ID);
    }
    static boolean device() {
        return Build.VERSION.SDK_INT<=37
            && android.os.Process.myUserHandle().equals(UserHandle.getUserHandleForUid(0));
    }
    static boolean host(String pkg, String process) {
        return (HOME.equals(pkg) || AOSP.equals(pkg)) && pkg.equals(process);
    }
    static boolean flightEvent(int code) {
        return code==CONTACT || code==STREAM || code==COMMIT || code==LANDED || code==CANCEL;
    }
    static boolean barHost(String pkg,String process) {
        return BAR.equals(pkg) && BAR.equals(process);
    }
    static boolean barArtifact(long version,boolean signer,String hash) {
        return version==37 && signer && UI_APK.equals(hash);
    }
    static boolean allowedArtifact(long version, boolean signer, String hash) {
        return version==907L && signer && APK.equals(hash);
    }
    static String selectedHome(Context context) {
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo result=context.getPackageManager().resolveActivity(query,PackageManager.MATCH_DEFAULT_ONLY);
        if (result==null || result.activityInfo==null) return null;
        String pkg=result.activityInfo.packageName;
        return host(pkg,result.activityInfo.processName) ? pkg : null;
    }
    // Portable builds must still be system packages signed by the ROM or
    // (for NexusLauncher only) the known launcher signing certificate.
    static boolean portable(String pkg,boolean system,boolean platform,boolean google) {
        return system && ((HOME.equals(pkg) && google) ||
            (platform && (HOME.equals(pkg) || AOSP.equals(pkg) || BAR.equals(pkg))));
    }
    static int checkLauncher(Context context) throws Exception {
        return checkPackage(context,false);
    }
    static int checkPackage(Context context,boolean bar) throws Exception {
        if (!device()) return -1;
        String pkg=bar?BAR:selectedHome(context);
        if (pkg==null) return -1;
        PackageManager pm=context.getPackageManager();
        PackageInfo info=pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L));
        ApplicationInfo app=info.applicationInfo;
        if (app==null || !pkg.equals(info.packageName) || !pkg.equals(app.processName) ||
                !app.enabled || app.uid<=0 || info.getLongVersionCode()<=0) return -1;
        boolean signer=pm.hasSigningCertificate(pkg,HexFormat.of().parseHex(bar?UI_SIGNER:SIGNER),
                PackageManager.CERT_INPUT_SHA256);
        // Never downgrade the original device to the general compatibility policy.
        if (reference() && !AOSP.equals(pkg)) {
            if (!signer || (info.splitNames!=null && info.splitNames.length>0)) return -1;
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            try (FileInputStream in=new FileInputStream(app.sourceDir)) {
                byte[] buf=new byte[65536];
                int n;
                while ((n=in.read(buf))!=-1) hash.update(buf,0,n);
            }
            String digest=HexFormat.of().formatHex(hash.digest());
            boolean valid=bar ? barArtifact(info.getLongVersionCode(),true,digest)
                              : allowedArtifact(info.getLongVersionCode(),true,digest);
            return valid ? app.uid : -1;
        }
        boolean system=(app.flags & (ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
        boolean platform=pm.checkSignatures(pkg,"android")==PackageManager.SIGNATURE_MATCH;
        return portable(pkg,system,platform,signer) ? app.uid : -1;
    }
    static boolean fresh(long start, long now, long limit) {
        return start>0 && start<=now && now-start<limit;
    }
    static boolean matches(int expectedUid, int actualUid, int session, int id) {
        return session!=0 && session==id && expectedUid>0 && expectedUid==actualUid;
    }
    static void send(Messenger to,int code,int id,Messenger reply) throws RemoteException {
        Message m=Message.obtain(null,code,id,0);
        m.replyTo=reply;
        to.send(m);
    }
    private Protocol() {}
}
