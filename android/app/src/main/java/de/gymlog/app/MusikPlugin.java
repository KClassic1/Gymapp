package de.gymlog.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Base64;
import android.view.KeyEvent;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;
import org.json.JSONObject;

/**
 * Musikleiste: zeigt den laufenden Song aus Spotify, dazu Pause und nächster Song.
 * Spotify schickt Titel und Künstler als Rundruf an andere Apps, sobald in Spotify der „Device Broadcast Status“ an ist.
 * Eine Anmeldung oder ein Zugriff auf Benachrichtigungen ist dafür nicht nötig.
 */
@CapacitorPlugin(name = "GymMusik")
public class MusikPlugin extends Plugin {

    private static final String SPOTIFY = "com.spotify.music";
    private static final String SONG = SPOTIFY + ".metadatachanged";
    private static final String STAND = SPOTIFY + ".playbackstatechanged";

    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable melden = () -> notifyListeners("song", stand());
    private BroadcastReceiver empf;
    private Object ton;

    // Bleiben erhalten, wenn Android nur das Fenster neu aufbaut
    private static String id = "", titel = "", von = "";
    private static long laenge, pos, zeitSong, zeitStand;
    private static Boolean laeuft;

    @PluginMethod
    public void start(PluginCall call) {
        getActivity()
            .runOnUiThread(() -> {
                anmelden();
                // Den letzten Stand liefert Android direkt nach dem Anmelden nach
                h.postDelayed(() -> call.resolve(stand()), 250);
            });
    }

    @PluginMethod
    public void stop(PluginCall call) {
        getActivity()
            .runOnUiThread(() -> {
                abmelden();
                call.resolve();
            });
    }

    @PluginMethod
    public void state(PluginCall call) {
        call.resolve(stand());
    }

    /** Wie die Tasten am Kopfhörer: Android gibt sie an die App weiter, die gerade Musik spielt */
    @PluginMethod
    public void taste(PluginCall call) {
        String w = call.getString("t", "");
        int k = "next".equals(w)
            ? KeyEvent.KEYCODE_MEDIA_NEXT
            : "play".equals(w) ? KeyEvent.KEYCODE_MEDIA_PLAY : "pause".equals(w) ? KeyEvent.KEYCODE_MEDIA_PAUSE : 0;
        AudioManager m = audio();
        if (k == 0 || m == null) {
            call.reject("Unbekannte Taste");
            return;
        }
        long t = SystemClock.uptimeMillis();
        m.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, k, 0));
        m.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, k, 0));
        call.resolve();
    }

    @PluginMethod
    public void oeffnen(PluginCall call) {
        Intent i = getContext().getPackageManager().getLaunchIntentForPackage(SPOTIFY);
        if (i == null) {
            call.reject("Spotify ist nicht installiert");
            return;
        }
        getActivity().startActivity(i);
        call.resolve();
    }

    /** Cover über die offene Vorschau-Adresse von Spotify, als Bilddaten für die Webansicht */
    @PluginMethod
    public void bild(PluginCall call) {
        String s = call.getString("id", "");
        if (s == null || !s.matches("spotify:(track|episode):[A-Za-z0-9]{22}")) {
            call.reject("Kein Cover");
            return;
        }
        String[] t = s.split(":");
        new Thread(() -> {
            try {
                String ziel = "https://open.spotify.com/" + t[1] + "/" + t[2];
                byte[] a = lade("https://open.spotify.com/oembed?url=" + URLEncoder.encode(ziel, "UTF-8"), 200_000, null);
                String u = new JSONObject(new String(a, "UTF-8")).optString("thumbnail_url", "");
                URL b = new URL(u);
                String wo = b.getHost();
                if (!"https".equals(b.getProtocol()) || !(wo.endsWith(".spotifycdn.com") || wo.endsWith(".scdn.co"))) {
                    throw new IOException("Fremde Adresse");
                }
                String[] art = new String[1];
                byte[] d = lade(u, 600_000, art);
                if (art[0] == null || !art[0].matches("image/(jpeg|png|webp)")) throw new IOException("Kein Bild");
                JSObject o = new JSObject();
                o.put("src", "data:" + art[0] + ";base64," + Base64.encodeToString(d, Base64.NO_WRAP));
                call.resolve(o);
            } catch (Exception e) {
                call.reject("Kein Cover");
            }
        })
            .start();
    }

    @Override
    protected void handleOnDestroy() {
        abmelden();
    }

    private AudioManager audio() {
        return (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
    }

    private void anmelden() {
        if (empf != null) return;
        empf = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                try {
                    merke(i);
                } catch (RuntimeException e) {
                    return; // unlesbare Meldung
                }
                bald(0);
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(SONG);
        f.addAction(STAND);
        ContextCompat.registerReceiver(getContext(), empf, f, ContextCompat.RECEIVER_EXPORTED);
        AudioManager m = audio();
        if (Build.VERSION.SDK_INT >= 26 && m != null) {
            // Meldet sich, wenn irgendwo Ton anfängt oder aufhört, zum Beispiel weil Spotify beendet wurde
            AudioManager.AudioPlaybackCallback cb = new AudioManager.AudioPlaybackCallback() {
                @Override
                public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> l) {
                    bald(600);
                }
            };
            m.registerAudioPlaybackCallback(cb, h);
            ton = cb;
        }
    }

    private void abmelden() {
        h.removeCallbacks(melden);
        if (empf != null) {
            try {
                getContext().unregisterReceiver(empf);
            } catch (IllegalArgumentException e) {
                // war schon abgemeldet
            }
            empf = null;
        }
        AudioManager m = audio();
        if (Build.VERSION.SDK_INT >= 26 && m != null && ton != null) {
            m.unregisterAudioPlaybackCallback((AudioManager.AudioPlaybackCallback) ton);
            ton = null;
        }
    }

    private void bald(long ms) {
        h.removeCallbacks(melden);
        h.postDelayed(melden, ms);
    }

    static void merke(Intent i) {
        long t = i.getLongExtra("timeSent", 0);
        if (t <= 0) t = System.currentTimeMillis();
        String s = i.getStringExtra("track");
        if (s != null && !s.trim().isEmpty() && t >= zeitSong) {
            titel = kurz(s);
            von = kurz(i.getStringExtra("artist"));
            id = kurz(i.getStringExtra("id"));
            laenge = i.getIntExtra("length", 0);
            if (laenge > 0 && laenge < 10_000) laenge *= 1000; // laut Anleitung Sekunden, in der Praxis Millisekunden
            zeitSong = t;
        }
        if (i.hasExtra("playing") && t >= zeitStand) {
            laeuft = i.getBooleanExtra("playing", false);
            pos = Math.max(0, i.getIntExtra("playbackPosition", 0));
            zeitStand = t;
        }
    }

    private static String kurz(String s) {
        if (s == null) return "";
        s = s.trim();
        return s.length() > 200 ? s.substring(0, 200) : s;
    }

    private JSObject stand() {
        AudioManager m = audio();
        JSObject o = new JSObject();
        o.put("t", titel);
        o.put("a", von);
        o.put("id", id);
        o.put("len", laenge);
        // Ein neuer Song beginnt von vorn, auch wenn der letzte Stand noch vom vorigen stammt
        o.put("pos", zeitSong > zeitStand ? 0 : pos);
        o.put("ts", Math.max(zeitSong, zeitStand));
        if (laeuft != null) o.put("p", laeuft.booleanValue());
        o.put("ton", m != null && m.isMusicActive());
        o.put("da", getContext().getPackageManager().getLaunchIntentForPackage(SPOTIFY) != null);
        return o;
    }

    private static byte[] lade(String u, int max, String[] art) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        try {
            if (c.getResponseCode() != 200) throw new IOException("Antwort " + c.getResponseCode());
            if (art != null && c.getContentType() != null) art[0] = c.getContentType().split(";")[0].trim();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] p = new byte[8192];
            try (InputStream i = c.getInputStream()) {
                int n;
                while ((n = i.read(p)) > 0) {
                    b.write(p, 0, n);
                    if (b.size() > max) throw new IOException("Zu groß");
                }
            }
            return b.toByteArray();
        } finally {
            c.disconnect();
        }
    }
}
