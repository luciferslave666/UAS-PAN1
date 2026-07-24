package com.catatDuit.app.utils;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.catatDuit.app.MainActivity;
import com.catatDuit.app.R;
import com.catatDuit.app.data.local.session.SessionManager;

import java.util.Calendar;

public class NotificationScheduler extends BroadcastReceiver {

    public static final String CHANNEL_REMINDER_ID = "catatduit_daily_reminder";
    public static final String CHANNEL_BUDGET_ID = "catatduit_budget_alert";
    private static final int ALARM_REQ_CODE = 808;
    private static final int NOTIF_REMINDER_ID = 1001;
    private static final int NOTIF_BUDGET_ID = 1002;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            scheduleDailyReminder(context);
            return;
        }

        SessionManager session = new SessionManager(context);
        if (session.isDailyReminderEnabled()) {
            showNotification(
                    context,
                    CHANNEL_REMINDER_ID,
                    NOTIF_REMINDER_ID,
                    "⏰ Pengingat CatatDuit Harian",
                    "Yuk catat transaksi dan pengeluaran kamu hari ini agar keuangannmu tetap teratur dan terencana!"
            );
            // Reschedule for next day
            scheduleDailyReminder(context);
        }
    }

    private static boolean channelsCreated = false;

    public static void createNotificationChannels(Context context) {
        if (channelsCreated) return;
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                NotificationChannel reminderChannel = new NotificationChannel(
                        CHANNEL_REMINDER_ID,
                        "Pengingat Harian CatatDuit",
                        NotificationManager.IMPORTANCE_HIGH
                );
                reminderChannel.setDescription("Notifikasi pengingat harian untuk mencatat keuangan");
                reminderChannel.enableVibration(true);
                reminderChannel.setVibrationPattern(new long[]{0, 400, 200, 400});

                NotificationChannel budgetChannel = new NotificationChannel(
                        CHANNEL_BUDGET_ID,
                        "Peringatan Budget Exceeded",
                        NotificationManager.IMPORTANCE_HIGH
                );
                budgetChannel.setDescription("Notifikasi saat batas anggaran bulanan hampir atau telah habis");
                budgetChannel.enableVibration(true);

                nm.createNotificationChannel(reminderChannel);
                nm.createNotificationChannel(budgetChannel);
                channelsCreated = true;
            }
        }
    }

    public static void scheduleDailyReminder(Context context) {
        createNotificationChannels(context);
        SessionManager session = new SessionManager(context);

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, NotificationScheduler.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        if (!session.isDailyReminderEnabled()) {
            if (alarmManager != null) {
                alarmManager.cancel(pendingIntent);
            }
            return;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, session.getReminderHour());
        calendar.set(Calendar.MINUTE, session.getReminderMinute());
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        if (alarmManager != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    AlarmManager.AlarmClockInfo clockInfo = new AlarmManager.AlarmClockInfo(
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                    alarmManager.setAlarmClock(clockInfo, pendingIntent);
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                }
            } catch (Exception e) {
                try {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                } catch (Exception ignored) {}
            }
        }
    }

    public static void showNotification(Context context, String channelId, int notifId, String title, String message) {
        createNotificationChannels(context);

        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_app_logo)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(notifId, builder.build());
        }
    }
}
