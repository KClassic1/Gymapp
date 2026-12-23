package de.gymlog.app;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Lädt eine neue Gym-Log-APK von GitHub in den Zwischenspeicher der App und öffnet die Installation von Android.
 * Android installiert sie nur, wenn sie mit demselben Schlüssel signiert ist wie die vorhandene App.
 */
@CapacitorPlugin(name = "AppUpdate")
public class UpdatePlugin extends Plugin {

    private static final String TYPE = "application/vnd.android.package-archive";
    private volatile boolean busy = false;

    private File folder() {
        return new File(getContext().getCacheDir(), "update");
    }

    private File apk() {
        return new File(folder(), "Gym-Log.apk");
    }

    private long code(PackageInfo p) {
        return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
    }

    private long installed() {
        try {
            return code(getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0));
        } catch (Exception e) {
            return 0;
        }
    }

    /** Versionsnummer einer APK von Gym-Log. 0, wenn die Datei fehlt, kaputt ist oder zu einer anderen App gehört. */
    private long version(File f) {
        if (!f.isFile()) return 0;
        PackageInfo p = getContext().getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
        return p != null && getContext().getPackageName().equals(p.packageName) ? code(p) : 0;
    }

    @PluginMethod
    public void info(PluginCall call) {
        long now = installed();
        long ready = 0;
        if (!busy) {
            ready = version(apk());
            if (ready <= now) {
                // schon installiert oder unbrauchbar: Platz wieder freigeben
                ready = 0;
                apk().delete();
            }
        }
        JSObject r = new JSObject();
        r.put("version", now);
        r.put("ready", ready);
        call.resolve(r);
    }

    @PluginMethod
    public void download(PluginCall call) {
        final String url = call.getString("url", "");
        if (url == null || !url.startsWith("https://github.com/")) {
            call.reject("Adresse nicht erlaubt");
            return;
        }
        if (busy) {
            call.reject("Download läuft schon");
            return;
        }
        busy = true;
        new Thread(() -> {
            File part = new File(folder(), "neu.apk");
            try {
                fetch(url, part);
                if (version(part) < installed()) throw new IOException("Datei ist unvollständig oder älter");
                apk().delete();
                if (!part.renameTo(apk())) throw new IOException("Speichern nicht möglich");
                busy = false;
                call.resolve();
            } catch (Exception e) {
                part.delete();
                busy = false;
                call.reject("Download fehlgeschlagen: " + e.getMessage());
            }
        }).start();
    }

    private void fetch(String url, File to) throws IOException {
        if (!folder().isDirectory() && !folder().mkdirs()) throw new IOException("Kein Speicherplatz");
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(30000);
        try {
            int status = c.getResponseCode();
            if (status != 200) throw new IOException("HTTP " + status);
            long total = c.getContentLengthLong();
            long got = 0;
            int last = -1;
            byte[] buf = new byte[65536];
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(to)) {
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    got += n;
                    int p = total > 0 ? (int) ((got * 100) / total) : 0;
                    if (p != last) {
                        last = p;
                        JSObject o = new JSObject();
                        o.put("p", p);
                        notifyListeners("progress", o);
                    }
                }
            }
            if (total > 0 && got != total) throw new IOException("Verbindung abgebrochen");
        } finally {
            c.disconnect();
        }
    }

    @PluginMethod
    public void install(PluginCall call) {
        if (version(apk()) <= 0) {
            call.reject("Keine geladene APK");
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", apk());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, TYPE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Installation nicht möglich: " + e.getMessage());
        }
    }
}
