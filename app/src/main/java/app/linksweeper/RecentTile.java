package app.linksweeper;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.service.quicksettings.TileService;

/** Quick settings tile for the last cleaned links. It does nothing until the user adds and taps it. */
public final class RecentTile extends TileService {
    @Override public void onClick() { if (isLocked()) unlockAndRun(this::open); else open(); }

    @SuppressWarnings("deprecation")
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    private void open() {
        Intent i = new Intent(this, Open.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 2, i, PendingIntent.FLAG_IMMUTABLE)); else startActivityAndCollapse(i);
    }

    /** Has no screen of its own: starting it is what closes the quick settings. */
    public static final class Open extends Activity {
        @Override protected void onCreate(Bundle b) {
            super.onCreate(b);
            if (Settings.canDrawOverlays(this)) App.get.popup.recent(); else startActivity(Ui.launch(this));
            finish();
        }
    }
}
