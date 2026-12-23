package de.nativeisland.diag;

/** Project the finger velocity (pixels/ms) onto a bounded fraction of the spring's speed. */
final class Impulse {
    static float scaled(float input,float distance,float density,Tune tune) {
        if (!Float.isFinite(input) || !Float.isFinite(distance) || !(density>0)) return 0;
        double influence=tune.get(11);
        double speed=tune.get(0);
        double limit=Math.min(Math.abs(distance)*Math.sqrt(tune.get(1))*.24/1000,1.25*density);
        if (limit<=0 || influence==0) return 0;
        return (float)(speed*influence*limit*Math.tanh(input/limit));
    }
    static float noFloor(float input,float adjusted) {
        if (!Float.isFinite(input) || !Float.isFinite(adjusted)) return 0;
        return Math.copySign(Math.min(Math.abs(input),Math.abs(adjusted)),input);
    }
}
