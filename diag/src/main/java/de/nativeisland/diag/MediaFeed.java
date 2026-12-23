package de.nativeisland.diag;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.*;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.*;
import java.util.List;

/** Only the controller process owns MediaController references. */
final class MediaFeed {
    static final String PKG="com.spotify.music";
    private final Context app;
    private final HandlerThread thread=new HandlerThread("IslandMedia");
    private final Handler handler;
    private final Messenger to;
    private final int id;
    private final BarLink bar;
    private int generation;
    private final Runnable error;
    private final MediaSessionManager manager;
    private final ComponentName access;
    private final MediaSessionManager.OnActiveSessionsChangedListener changes=this::choose;
    private MediaController current;
    private MediaController.Callback callback;
    private volatile boolean closed;

    MediaFeed(Context c, Messenger endpoint,int session,BarLink link,Runnable failed) {
        bar=link; app=c; to=endpoint; id=session; error=failed;
        manager=c.getSystemService(MediaSessionManager.class);
        access=new ComponentName(c,PlaybackAccess.class);
        thread.start();
        handler=new Handler(thread.getLooper());
        handler.post(()-> {
            try {
                if (closed) return;
                manager.addOnActiveSessionsChangedListener(changes,access,handler);
                choose(manager.getActiveSessions(access));
            } catch (Throwable ex) { abort(); }
        });
    }
    private void detach() {
        if (current!=null) current.unregisterCallback(callback);
        current=null; callback=null; generation++;
    }
    private void choose(List<MediaController> sessions) {
        if (closed) return;
        try {
            MediaController next=null;
            if (sessions!=null) for (MediaController c:sessions) {
                if (!PKG.equals(c.getPackageName())) continue;
                if (next!=null) { detach(); publish(); return; }
                next=c;
            }
            if (current!=null && next!=null && current.getSessionToken().equals(next.getSessionToken())) {
                publish(); return;
            }
            detach();
            if (next!=null) {
                current=next;
                callback=new MediaController.Callback(){
                    @Override public void onPlaybackStateChanged(PlaybackState s) { if (callback==this) publish(); }
                    @Override public void onMetadataChanged(MediaMetadata m) { if (callback==this) publish(); }
                    @Override public void onSessionDestroyed() {
                        if (callback==this) choose(null);
                    }
                };
                current.registerCallback(callback,handler);
            }
            publish();
        } catch (Throwable ex) { abort(); }
    }
    private void publish() {
        if (closed) return;
        try {
            PlaybackState state=current==null?null:current.getPlaybackState();
            boolean playing=state!=null && state.getState()==PlaybackState.STATE_PLAYING
                && app.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(access);
            Message m=Message.obtain(null,Protocol.MEDIA,id,playing?1:0);
            if (playing) {
                MediaMetadata meta=current.getMetadata();
                Bitmap source=meta==null?null:meta.getDescription().getIconBitmap();
                if (source!=null && !source.isRecycled() && source.getConfig()!=Bitmap.Config.HARDWARE) {
                    Bitmap art=Bitmap.createBitmap(72,72,Bitmap.Config.ARGB_8888);
                    int w=source.getWidth(),h=source.getHeight(),r=Math.min(w,h);
                    new Canvas(art).drawBitmap(source,new Rect((w-r)/2,(h-r)/2,(w+r)/2,(h+r)/2),
                            new Rect(0,0,72,72),new Paint(Paint.FILTER_BITMAP_FLAG));
                    m.getData().putParcelable("art",art);
                }
                m.getData().putInt("uid",app.getPackageManager().getPackageUid(PKG,0));
            }
            if (bar!=null && !closed) {
                Bundle data=new Bundle(m.getData());
                data.putInt("generation",generation);
                data.putLong("actions",state==null?0:state.getActions());
                data.putInt("state",state==null?PlaybackState.STATE_NONE:state.getState());
                if (playing) {
                    MediaMetadata meta=current.getMetadata();
                    if (meta!=null) {
                        data.putString("title",shortText(meta.getDescription().getTitle()));
                        data.putString("artist",shortText(meta.getDescription().getSubtitle()));
                    }
                }
                bar.media(data);
            }
            if (!closed) to.send(m);
        } catch (Throwable ex) { abort(); }
    }
    private static String shortText(CharSequence text) {
        return text==null?"":text.subSequence(0,Math.min(text.length(),120)).toString();
    }
    void control(int command,int token) {
        handler.post(()->{
            if (closed || token!=generation || current==null) return;
            try {
                if (!app.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(access)) {
                    abort(); return;
                }
                PlaybackState s=current.getPlaybackState();
                if (s==null || !PKG.equals(current.getPackageName())) return;
                long a=s.getActions();
                var transport=current.getTransportControls();
                if (command==Protocol.TOGGLE) {
                    if (s.getState()==PlaybackState.STATE_PLAYING && (a & (PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE))!=0) transport.pause();
                    else if (s.getState()==PlaybackState.STATE_PAUSED && (a & (PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PLAY_PAUSE))!=0) transport.play();
                } else if (command==Protocol.NEXT && (a & PlaybackState.ACTION_SKIP_TO_NEXT)!=0) transport.skipToNext();
                else if (command==Protocol.PREV && (a & PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0) transport.skipToPrevious();
            } catch (Throwable ex) { abort(); }
        });
    }
    private void abort() { if (!closed) { close(); error.run(); } }
    void close() {
        closed=true;
        handler.post(()->{
            try { detach(); } catch (Throwable ignored) {}
            try { manager.removeOnActiveSessionsChangedListener(changes); } catch (Throwable ignored) {}
            thread.quitSafely();
        });
    }
}
