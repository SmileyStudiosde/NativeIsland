package de.nativeisland.diag;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;

/** Enabled by the user for this separate package. Notification events are opt-in and session-bound. */
public final class PlaybackAccess extends NotificationListenerService {
    interface Events {
        void receive(android.service.notification.StatusBarNotification n,boolean removed,boolean initial);
    }
    private static PlaybackAccess service;
    private static Events events;
    static void observe(Events next) {
        events=next;
        if (service!=null && next!=null) try {
            for (var n:service.getActiveNotifications()) next.receive(n,false,true);
        } catch(RuntimeException ignored) {}
    }
    @Override public void onListenerConnected() {
        super.onListenerConnected(); service=this; observe(events);
    }
    @Override public void onNotificationPosted(android.service.notification.StatusBarNotification n) {
        if (events!=null) events.receive(n,false,false);
    }
    @Override public void onNotificationRemoved(android.service.notification.StatusBarNotification n) {
        if (events!=null) events.receive(n,true,false);
    }
    @Override public void onDestroy() {
        if (service==this) service=null;
        super.onDestroy();
    }
    @Override public void onListenerDisconnected() {
        service=null; super.onListenerDisconnected();
        ((Controller)getApplication()).mediaLost();
    }
    enum State { PLAYING, PAUSED, OTHER, ABSENT, UNKNOWN, DENIED }
    static State combine(State prior, String pkg, Integer status) {
        if (!"com.spotify.music".equals(pkg) || prior==State.PLAYING) return prior;
        if (status==null) return prior==State.ABSENT ? State.UNKNOWN : prior;
        if (status==PlaybackState.STATE_PLAYING) return State.PLAYING;
        if (status==PlaybackState.STATE_PAUSED || prior==State.PAUSED) return State.PAUSED;
        return State.OTHER;
    }
    // One snapshot per event in the module process. No polling, controllers or metadata retained.
    static State snapshot(Context app) {
        try {
            ComponentName name=new ComponentName(app,PlaybackAccess.class);
            if (!app.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(name))
                return State.DENIED;
            State out=State.ABSENT;
            for (MediaController c : app.getSystemService(MediaSessionManager.class).getActiveSessions(name)) {
                if (!"com.spotify.music".equals(c.getPackageName())) continue;
                PlaybackState s=c.getPlaybackState();
                out=combine(out,c.getPackageName(),s==null?null:s.getState());
            }
            return out;
        } catch (SecurityException denied) { return State.DENIED; }
        catch (RuntimeException error) { return State.UNKNOWN; }
    }
}
