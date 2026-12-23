package de.nativeisland.diag;

import android.content.SharedPreferences;

/** In-process event catalogue. Order defines presentation priority. */
enum Plugin {
    CALL("Anruf","Gesprächsdauer",0,1,1),
    LOW("Akku niedrig","Schwelle in %",5,40,15),
    CHARGE("Laden","Anzeige in Sekunden",2,15,5),
    AUDIO("Bluetooth-Audio","Anzeige in Sekunden",2,15,5),
    RINGER("Klingelmodus","Anzeige in Sekunden",2,15,4),
    SMART("Benachrichtigungen","Vorschau in Sekunden",4,30,12),
    TORCH("Taschenlampe","Lichtsteuerung erlauben",0,1,1),
    TIMER("Timer","Sekunden anzeigen",0,1,1),
    RECORD("Bildschirmaufnahme","Aufnahmedauer",0,1,1),
    DOWNLOAD("Downloads","Prozent anzeigen",0,1,1),
    STACK("Aktivitätsblasen","Sichtbare Blasen",1,4,3),
    ALARM("Wecker","Vorlauf in Minuten",1,60,15),
    LOCK("Sperrbildschirm","Federdauer in ms",150,600,300);
    final String label,setting;
    final int min,max,initial;
    Plugin(String title,String detail,int low,int high,int value) {
        label=title; setting=detail; min=low; max=high; initial=value;
    }
    boolean enabled(SharedPreferences p) { return p.getBoolean(name(),false); }
    int option(SharedPreferences p) { return Math.min(max,Math.max(min,p.getInt(name()+".value",initial))); }
}
