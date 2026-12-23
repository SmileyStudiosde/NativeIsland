package de.nativeisland.diag;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import java.util.ArrayList;
import java.util.Locale;
import static de.nativeisland.diag.Plugin.*;

/** Actions and original notification IDs are confined to the controller process. */
final class CardData {
    interface Command { void run(String text) throws Exception; }
    interface Range { void set(int level) throws Exception; }
    private final ArrayList<Command> commands=new ArrayList<>(3);
    private final ArrayList<String> labels=new ArrayList<>(3);
    final Bundle data=new Bundle();
    Range brightness;
    int reply=-1;
    CardData(String name,String detail) {
        data.putString("name",name);
        data.putString("detail",detail);
    }
    void add(String label,Command action) {
        if (labels.size()==3 || labels.contains(label)) return;
        labels.add(label); commands.add(action);
    }
    void write(Bundle dest) {
        dest.putAll(data);
        dest.putStringArray("buttons",labels.toArray(new String[0]));
        dest.putInt("reply",reply);
    }
    boolean run(int index,int value,String text) throws Exception {
        if (index==Protocol.LEVEL && brightness!=null && value>0 && value<=data.getInt("max")) {
            brightness.set(value); return true;
        }
        if (index<0 || index>=commands.size()) return false;
        if (index==reply && (text==null || text.isBlank() || text.length()>500)) return false;
        if (index!=reply && text!=null) return false;
        commands.get(index).run(text);
        return true;
    }
    static String label(Plugin type,Notification.Action a) {
        String name=EventHub.clean(a.title).trim().toLowerCase(Locale.ROOT);
        if (type==SMART) return switch(a.getSemanticAction()) {
            case Notification.Action.SEMANTIC_ACTION_MARK_AS_READ -> "Gelesen";
            case Notification.Action.SEMANTIC_ACTION_ARCHIVE -> "Archivieren";
            case Notification.Action.SEMANTIC_ACTION_REPLY -> "Antworten";
            default -> switch(name) {
                case "reply","antworten" -> "Antworten";
                case "mark as read","als gelesen markieren" -> "Gelesen";
                default -> "";
            };
        };
        if (type==CALL) return switch(name) {
            case "answer","accept","annehmen","abheben","antworten" -> "Annehmen";
            case "reject","decline","ablehnen" -> "Ablehnen";
            case "hang up","end","end call","beenden","auflegen","anruf beenden" -> "Auflegen";
            default -> "";
        };
        return switch(name) {
            case "resume","continue","fortsetzen","weiter","start","starten" -> "Fortsetzen";
            case "pause","pausieren","anhalten" -> "Pause";
            case "stop","stopp","stoppen","beenden","aufnahme beenden","stop recording" -> "Stopp";
            case "dismiss","ausschalten","verwerfen","deaktivieren" -> "Beenden";
            case "cancel","abbrechen" -> "Abbrechen";
            case "snooze","schlummern" -> "Schlummern";
            case "reset","zurücksetzen" -> "Zurücksetzen";
            default -> "";
        };
    }
    void actions(Context app,Plugin type,String pkg,Notification n) {
        if (n.actions==null) return;
        for (Notification.Action a:n.actions) {
            if (a==null || labels.size()==3) continue;
            PendingIntent pi=a.actionIntent;
            if (pi==null || !pkg.equals(pi.getCreatorPackage()) ||
                !android.os.Process.myUserHandle().equals(UserHandle.getUserHandleForUid(pi.getCreatorUid())) ||
                a.isAuthenticationRequired() || pi.isActivity()) continue;
            String name=label(type,a);
            if (name.isEmpty() || labels.contains(name)) continue;
            if ("Antworten".equals(name)) {
                RemoteInput[] inputs=a.getRemoteInputs();
                if (pi.isImmutable() || inputs==null || inputs.length!=1 || !inputs[0].getAllowFreeFormInput()) continue;
                reply=commands.size();
                add(name,text->{
                    Bundle b=new Bundle(); b.putCharSequence(inputs[0].getResultKey(),text);
                    Intent intent=new Intent();
                    RemoteInput.addResultsToIntent(inputs,intent,b);
                    RemoteInput.setResultsSource(intent,RemoteInput.SOURCE_FREE_FORM_INPUT);
                    pi.send(app,0,intent);
                });
            } else if (a.getRemoteInputs()==null) add(name,ignored->pi.send());
        }
    }
    static Bitmap icon(Context context,String pkg,android.graphics.drawable.Icon small) {
        try {
            Drawable d;
            try { d=context.getPackageManager().getApplicationIcon(pkg); }
            catch(android.content.pm.PackageManager.NameNotFoundException hidden) {
                if (small==null || small.getType()!=android.graphics.drawable.Icon.TYPE_RESOURCE ||
                        !pkg.equals(small.getResPackage())) return null;
                d=small.loadDrawable(context);
                if (d==null) return null;
                d=d.mutate(); d.setTint(Color.WHITE);
            }
            Bitmap image=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
            d.setBounds(0,0,96,96);
            d.draw(new Canvas(image));
            return image;
        } catch(Exception ignored) { return null; }
    }
}
