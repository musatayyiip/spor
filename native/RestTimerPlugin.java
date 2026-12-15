package app.spor.defter;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.widget.RemoteViews;
import androidx.core.app.NotificationCompat;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Ongoing notification that counts down to the end of the rest period. */
@CapacitorPlugin(name = "RestTimer")
public class RestTimerPlugin extends Plugin {
    private static final String CHANNEL = "sayac";
    private static final int ID = 9002;

    @PluginMethod
    public void start(PluginCall call) {
        // JSON whole numbers this large arrive as Long, which PluginCall.getDouble() does not accept.
        double endAt = call.getData().optDouble("endAt", 0);
        if (endAt <= 0) {
            call.reject("endAt gerekli");
            return;
        }
        long end = (long) endAt;
        long left = end - System.currentTimeMillis();
        Context c = getContext();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (left <= 0) {
            nm.cancel(ID);
            call.resolve();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Dinlenme geri sayımı", NotificationManager.IMPORTANCE_LOW);
            ch.setSound(null, null);
            ch.enableVibration(false);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        String title = call.getString("title", "Dinlenme");
        // The countdown is drawn by the system inside a custom row, so it shows on every skin and needs no updates from the app.
        RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.notif_rest);
        row.setTextViewText(R.id.rest_title, title);
        row.setChronometer(R.id.rest_chrono, SystemClock.elapsedRealtime() + left, null, true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            row.setChronometerCountDown(R.id.rest_chrono, true);
        }
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
            .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(row)
            .setCustomBigContentView(row)
            .setSmallIcon(R.drawable.ic_stat_spor)
            .setContentTitle(title)
            .setContentText(call.getString("text", "Süre bitince telefon titrer"))
            .setWhen(end)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setColor(0xFF6A5AE8)
            .setTimeoutAfter(left);
        Intent launch = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (launch != null) {
            b.setContentIntent(PendingIntent.getActivity(c, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        nm.notify(ID, b.build());
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        NotificationManager nm = (NotificationManager) getContext().getSystemService(Context.NOTIFICATION_SERVICE);
        nm.cancel(ID);
        call.resolve();
    }
}
