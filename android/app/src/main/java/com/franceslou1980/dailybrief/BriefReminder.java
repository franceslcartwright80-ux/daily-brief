package com.franceslou1980.dailybrief;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;
import java.util.Locale;

public final class BriefReminder extends BroadcastReceiver {
    static final String OPEN = "daily_brief_open";
    private static final String FIRE = "com.franceslou1980.dailybrief.DAILY_REMINDER";
    private static final String CHANNEL = "daily_brief_reminders";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("daily_brief_reminder", Context.MODE_PRIVATE);
    }
    static boolean enabled(Context c) { return prefs(c).getBoolean("enabled", false); }
    static String time(Context c) {
        return String.format(Locale.US, "%02d:%02d", prefs(c).getInt("hour",8), prefs(c).getInt("minute",0));
    }
    static void configure(Context c, int h, int m) {
        prefs(c).edit().putBoolean("enabled",true).putInt("hour",h).putInt("minute",m).apply();
        schedule(c);
    }
    static void disable(Context c) {
        prefs(c).edit().putBoolean("enabled",false).apply();
        c.getSystemService(AlarmManager.class).cancel(alarm(c));
        c.getSystemService(NotificationManager.class).cancel(7601);
    }
    private static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c,7601,new Intent(c,BriefReminder.class).setAction(FIRE),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    static void schedule(Context c) {
        if (!enabled(c)) return;
        Calendar next=Calendar.getInstance();
        long now=next.getTimeInMillis();
        next.set(Calendar.HOUR_OF_DAY,prefs(c).getInt("hour",8));
        next.set(Calendar.MINUTE,prefs(c).getInt("minute",0));
        next.set(Calendar.SECOND,0);
        next.set(Calendar.MILLISECOND,0);
        if (next.getTimeInMillis() <= now) next.add(Calendar.DAY_OF_YEAR,1);
        c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),alarm(c));
    }
    static boolean canNotify(Context c) {
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if (!nm.areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch=nm.getNotificationChannel(CHANNEL);
            if (ch!=null && ch.getImportance()==NotificationManager.IMPORTANCE_NONE) return false;
        }
        return true;
    }
    @Override public void onReceive(Context c, Intent i) {
        if (!enabled(c)) return;
        schedule(c);
        if (!FIRE.equals(i.getAction()) || !canNotify(c)) return;
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Daily Brief reminders",NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent launch=new Intent(c,MainActivity.class).putExtra(OPEN,true)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent tap=PendingIntent.getActivity(c,7602,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26 ? new Notification.Builder(c,CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_notification).setContentTitle("Your Daily Brief is ready")
            .setContentText("Tap to see today’s six money tips.").setContentIntent(tap)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true);
        try { nm.notify(7601,b.build()); } catch(SecurityException ignored) { }
    }
}
