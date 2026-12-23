package de.nativeisland.diag;

import android.content.Context;
import android.content.SharedPreferences;

final class Tune {
    // tempo, stiffness, damping, overshoot, stretch, width, height, Y, radius, hue (-1 automatic), bars, swipe influence, deformation, pull, rim, glow, glass, stream, arrival, expand, X, haptics
    static final float[] MIN={.4f,200,.38f,0,0,120,30,-10,6,-1,0,0,0,0,0,0,0,0,0,0,-48,0};
    static final float[] MAX={1.3f,700,.95f,1.4f,1.2f,210,48,64,24,359,1.6f,1f,1.5f,1.5f,1,1,1,1,1.5f,1.5f,48,1};
    static final float[][] PRESETS={{.75f,360,.78f,.65f,.25f},{.60f,390,.51f,1,.65f},{.60f,365,.38f,1.18f,.88f},{.60f,390,.47f,1.08f,.75f},{.60f,390,.47f,1.08f,.75f}};
    // Transport baseline for pre-V15 sessions and reference motion tests.
    static final Tune DEFAULT=new Tune(new float[]{.60f,390,.47f,1.08f,.75f,150,36,-3,18,-1,1,.45f,1,1,.65f,.4f,1,1,1,1,0,1});
    static final Tune FRESH=DEFAULT.profile(1);
    private final float[] v;
    Tune(float[] values) {
        if (values==null || values.length!=MIN.length) throw new IllegalArgumentException();
        v=values.clone();
        if ((v[21]!=0 && v[21]!=1) || (v[16]!=0 && v[16]!=1) || (v[17]!=0 && v[17]!=1)) throw new IllegalArgumentException();
        for(int i=0;i<v.length;i++) if (!Float.isFinite(v[i]) || v[i]<MIN[i] || v[i]>MAX[i])
            throw new IllegalArgumentException();
    }
    Tune profile(int index) {
        float[] a=copy();
        System.arraycopy(PRESETS[index],0,a,0,5);
        a[12]=switch(index) {case 0 -> .22f; case 1 -> .5f; case 2 -> .78f; default -> 1f;};
        a[13]=switch(index) {case 0 -> .15f; case 1 -> .35f; case 2 -> .55f; default -> 1f;};
        a[17]=index==4?1:0;
        a[18]=a[19]=index==4?1:index==0?.25f:.64f;
        return new Tune(a);
    }
    boolean isProfile(int index) {
        Tune p=profile(index);
        for(int i=0;i<5;i++) if (Math.abs(get(i)-p.get(i))>.001f) return false;
        return p.get(12)==get(12) && p.get(13)==get(13) && p.get(17)==get(17);
    }
    float get(int i) { return v[i]; }
    float[] copy() { return v.clone(); }
    boolean stream() { return get(17)==1 && get(13)>0; }
    float stiffness() { return v[1]*v[0]*v[0]; }
    static Tune load(Context c) {
        try {
            SharedPreferences p=c.getSharedPreferences("tuning",0);
            if (!p.contains("v0") && !p.contains("v12")) {
                // Earlier versions stored no tune until the first adjustment.
                Tune initial=c.getSharedPreferences("safety",0).contains("unfinished") ? DEFAULT : FRESH;
                initial.save(c);
                return initial;
            }
            float[] a=DEFAULT.copy();
            for(int i=0;i<a.length;i++) a[i]=p.getFloat("v"+i,a[i]);
            // v10 used a distance from the status bar. It has no cutout-relative equivalent.
            if (p.contains("v12") && !p.getBoolean("cameraOffset",false)) a[7]=DEFAULT.get(7);
            if (!p.contains("v12")) {
                if (a[0]==.60f && a[1]==390 && a[2]==.51f && a[3]==1 && a[4]==.65f)
                    System.arraycopy(PRESETS[3],0,a,0,5);
            }
            return new Tune(a);
        } catch(RuntimeException ignored) {return FRESH;}
    }
    void save(Context c) {
        SharedPreferences.Editor e=c.getSharedPreferences("tuning",0).edit();
        for(int i=0;i<v.length;i++) e.putFloat("v"+i,v[i]);
        e.putBoolean("cameraOffset",true).apply();
    }
}
