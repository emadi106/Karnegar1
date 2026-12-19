package ir.karnegar;

import android.content.*;
import org.json.*;

public class Boot extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent i) {

        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))
            return;

        JSONArray tasks = Main.load(c);

        for (int j = 0; j < tasks.length(); j++) {

            JSONObject t = tasks.optJSONObject(j);

            if (t != null && !t.optBoolean("done")) {
                Main.schedule(c, t);
            }
        }
    }
}
