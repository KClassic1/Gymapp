package de.gymlog.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Liest auf Knopfdruck die Zwischenablage, zum Einfügen geteilter Gruppen. Die Webansicht darf das nicht selbst. */
@CapacitorPlugin(name = "GymExtra")
public class ExtraPlugin extends Plugin {

    @PluginMethod
    public void lies(PluginCall call) {
        getActivity()
            .runOnUiThread(() -> {
                String t = "";
                try {
                    ClipboardManager m = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData d = m == null ? null : m.getPrimaryClip();
                    if (d != null && d.getItemCount() > 0) {
                        CharSequence c = d.getItemAt(0).coerceToText(getContext());
                        if (c != null) t = c.toString();
                    }
                } catch (Exception e) {
                    // Kein Zugriff: Dann fügt man den Text von Hand in das Feld ein
                }
                JSObject o = new JSObject();
                o.put("t", t);
                call.resolve(o);
            });
    }
}
