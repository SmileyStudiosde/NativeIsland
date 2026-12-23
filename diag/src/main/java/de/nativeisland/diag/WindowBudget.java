package de.nativeisland.diag;

import java.util.concurrent.atomic.AtomicInteger;

/** Only errors and explicit teardown revoke a live session. */
final class WindowBudget {
    private final AtomicInteger errors=new AtomicInteger();
    private volatile boolean closed;
    boolean valid() { return !closed; }
    boolean fault() {
        if (errors.incrementAndGet()<2) return false;
        close();
        return true;
    }
    void close() { closed=true; }
}
