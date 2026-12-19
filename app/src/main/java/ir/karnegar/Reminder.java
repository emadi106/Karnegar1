package ir.karnegar;

import android.app.*;
import android.content.*;
import android.media.*;
import org.json.*;

public class Reminder extends BroadcastReceiver {

    static void channel(Context c) {
        NotificationChannel n = new NotificationChannel(
            "reminders",
            "یادآوری کارها",
            NotificationManager.IMPORTANCE_HIGH
        );

        n.enableVibration(true);

        n.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()
        );

        c.getSystemService(NotificationManager.class)
            .createNotificationChannel(n);
    }

    public void onReceive(Context c, Intent i) {
        int id = i.getIntExtra("id", 0);
        JSONArray a = Main.load(c);

        for (int j = 0; j < a.length(); j++) {
            JSONObject t = a.optJSONObject(j);

            if (t == null || t.optInt("id") != id
                || t.optBoolean("done")) continue;

            channel(c);

            PendingIntent open = PendingIntent.getActivity(
                c, id, new Intent(c, Main.class),
                PendingIntent.FLAG_IMMUTABLE |
                PendingIntent.FLAG_UPDATE_CURRENT
            );

            Notification n = new Notification.Builder(c, "reminders")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(t.optString("title"))
                .setContentText("زمان پیگیری کار رسیده است")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();

            c.getSystemService(NotificationManager.class)
                .notify(id, n);
        }
    }
}
