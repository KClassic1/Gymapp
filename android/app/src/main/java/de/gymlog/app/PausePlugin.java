package de.gymlog.app;

import android.content.Context;
import android.content.SharedPreferences;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Verbindung zwischen dem Pausentimer der App und dem Countdown auf dem Sperrbildschirm. */
@CapacitorPlugin(name = "PauseLive")
public class PausePlugin extends Plugin {

    private static PausePlugin aktiv;

    @Override
    public void load() {
        aktiv = this;
    }

    @Override
    protected void handleOnDestroy() {
        if (aktiv == this) aktiv = null;
    }

    private static JSObject stand(Context c) {
        SharedPreferences d = PauseLive.daten(c);
        JSObject o = new JSObject();
        o.put("end", d.getLong("ende", 0));
        o.put("k", d.getString("k", ""));
        o.put("by", d.getString("grund", ""));
        return o;
    }

    /** Knopf in der Mitteilung gedrückt oder Pause vorbei: der offenen App Bescheid geben */
    static void melde(Context c) {
        PausePlugin p = aktiv;
        if (p != null) p.notifyListeners("change", stand(c));
    }

    @PluginMethod
    public void start(PluginCall call) {
        // Zeitpunkte in Millisekunden sind zu groß für getInt und getDouble, deshalb direkt aus den Daten
        long ende = call.getData().optLong("end", 0);
        if (ende <= System.currentTimeMillis()) {
            call.reject("Ende fehlt oder ist vorbei");
            return;
        }
        PauseLive.start(
            getContext(),
            ende,
            call.getString("text", ""),
            call.getString("then", ""),
            call.getString("k", ""),
            Boolean.TRUE.equals(call.getBoolean("ton", false))
        );
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        PauseLive.stop(getContext(), "app");
        call.resolve();
    }

    @PluginMethod
    public void state(PluginCall call) {
        call.resolve(stand(getContext()));
    }
}
