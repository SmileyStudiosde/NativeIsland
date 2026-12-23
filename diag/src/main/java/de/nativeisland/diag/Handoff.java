package de.nativeisland.diag;

/** Monotonic flight serials within a single authenticated session. */
final class Handoff {
    private int serial,waiting;
    private boolean flying;
    boolean start(int n) {
        if (n<=serial) return false;
        serial=n;
        flying=true;
        waiting=0;
        return true;
    }
    boolean end(int n,boolean landed) {
        if (!flying || n!=serial) return false;
        flying=false;
        waiting=landed?n:0;
        return true;
    }
    boolean matches(int n) { return flying && n==serial; }
    boolean flying() { return flying; }
    int waiting() { return waiting; }
    void discard() { waiting=0; }
    boolean commit(int n) {
        if (n<=0 || n!=waiting || flying) return false;
        waiting=0;
        return true;
    }
}
