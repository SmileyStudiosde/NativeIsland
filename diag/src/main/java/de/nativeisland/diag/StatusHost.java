package de.nativeisland.diag;


import android.widget.FrameLayout;
import android.graphics.RectF;

interface StatusHost {
    FrameLayout root();
    FrameLayout chip();
    void listen(Runnable onChange) throws Exception;
    void unlisten() throws Exception;
    default boolean keyguard() throws Exception { return false; }
    default void lockedBounds(android.graphics.RectF dest) { show(dest); }
    default boolean passiveShade() throws Exception { return false; }
    boolean unlocked() throws Exception;
    boolean playerInFront();
    default void showNotice(RectF dest) { showPlayer(dest); }
    void showPlayer(android.graphics.RectF bounds);
    int displayWidth();
    void attach();
    android.graphics.RectF position(float dp,Tune tune);
    void show(android.graphics.RectF dest);
    void park(android.graphics.RectF dest);
    void hide();
    default void warmFlight(RectF dest) {}
    default void showFlight(RectF dest) { park(dest); }
    void prepareLaunch();
    void close();
    default boolean dismissAlarm(long due) { return false; }
    default void editing(boolean enabled) {}
    default boolean systemControl(int command,boolean timer) { return false; }
    void open() throws Exception;
}
