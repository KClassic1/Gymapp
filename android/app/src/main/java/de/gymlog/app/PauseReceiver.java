package de.gymlog.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Wecker am Pausenende und die beiden Knöpfe in der Mitteilung. Läuft auch, wenn die App nicht offen ist. */
public class PauseReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String a = intent.getAction();
        if (PauseLive.ALARM.equals(a)) PauseLive.vorbei(context);
        else if (PauseLive.PLUS.equals(a)) PauseLive.plus(context, System.currentTimeMillis());
        else if (PauseLive.STOP.equals(a)) PauseLive.stop(context, "stop");
        PausePlugin.melde(context);
    }
}
