package ua.clearframe.local;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.net.*;
import java.util.Locale;
import org.json.*;

public final class Updates extends JobService {
  static final String CHANNEL = "clearframe_updates";
  static final int ID = 3901;

  static void schedule(Context c, boolean enable) {
    JobScheduler js = c.getSystemService(JobScheduler.class);
    if (enable) {
      JobInfo job =
          new JobInfo.Builder(ID, new ComponentName(c, Updates.class))
              .setPersisted(true)
              .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
              .setPeriodic(86400000L)
              .build();
      if (js.schedule(job) != JobScheduler.RESULT_SUCCESS) throw new IllegalStateException();
    } else {
      js.cancel(ID);
      c.getSystemService(NotificationManager.class).cancel(ID);
    }
    c.getSharedPreferences("settings", 0).edit().putBoolean("updates", enable).apply();
  }

  static String check() throws Exception {
    HttpURLConnection con =
        (HttpURLConnection)
            new URL("https://api.github.com/repos/famous37/clearframe-android/releases/latest")
                .openConnection();
    con.setConnectTimeout(10000);
    con.setReadTimeout(15000);
    con.setUseCaches(false);
    con.setInstanceFollowRedirects(false);
    con.setRequestProperty("User-Agent", "ClearFrame/" + Version.CURRENT);
    try {
      if (con.getResponseCode() != 200) throw new IOException();
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      try (InputStream in = con.getInputStream()) {
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
          if (bytes.size() + n > 1048576) throw new IOException();
          bytes.write(buf, 0, n);
        }
      }
      JSONObject obj = new JSONObject(bytes.toString("UTF-8"));
      String tag = obj.getString("tag_name");
      if (!tag.startsWith("v") || obj.getBoolean("prerelease") || obj.getBoolean("draft"))
        throw new IOException();
      String v = tag.substring(1);
      JSONArray assets = obj.getJSONArray("assets");
      for (int i = 0; i < assets.length(); i++)
        if (Version.apk(v).equals(assets.getJSONObject(i).getString("browser_download_url")))
          return v;
      throw new IOException();
    } finally {
      con.disconnect();
    }
  }

  volatile boolean stopped;

  @Override
  public boolean onStartJob(JobParameters params) {
    stopped = false;
    new Thread(
            () -> {
              try {
                SharedPreferences prefs = getSharedPreferences("settings", 0);
                String v = check();
                if (stopped
                    || !prefs.getBoolean("updates", false)
                    || !Version.newer(v)
                    || v.equals(prefs.getString("notified", ""))) return;
                NotificationManager nm = getSystemService(NotificationManager.class);
                boolean uk = prefs.getBoolean("uk", Locale.getDefault().getLanguage().equals("uk"));
                nm.createNotificationChannel(
                    new NotificationChannel(
                        CHANNEL,
                        uk ? "Оновлення" : "Updates",
                        NotificationManager.IMPORTANCE_DEFAULT));
                if (!nm.areNotificationsEnabled()
                    || nm.getNotificationChannel(CHANNEL).getImportance() == 0) return;
                PendingIntent dl =
                    PendingIntent.getActivity(
                        this,
                        ID,
                        new Intent(Intent.ACTION_VIEW, Uri.parse(Version.apk(v))),
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                nm.notify(
                    ID,
                    new Notification.Builder(this, CHANNEL)
                        .setSmallIcon(android.R.drawable.stat_sys_download_done)
                        .setContentTitle("ClearFrame " + v)
                        .setContentText(
                            uk
                                ? "Оновлення доступне. Торкніться, щоб завантажити APK."
                                : "Update available. Tap to download the APK.")
                        .setContentIntent(dl)
                        .setAutoCancel(true)
                        .build());
                prefs.edit().putString("notified", v).apply();
              } catch (Exception ignored) {
              } finally {
                if (!stopped) jobFinished(params, false);
              }
            })
        .start();
    return true;
  }

  @Override
  public boolean onStopJob(JobParameters params) {
    stopped = true;
    return false;
  }
}
