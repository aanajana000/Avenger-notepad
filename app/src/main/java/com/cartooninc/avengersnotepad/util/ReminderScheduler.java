package com.cartooninc.avengersnotepad.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.receiver.ReminderReceiver;

/**
 * Schedules and cancels real Android alarms via AlarmManager for local note reminders.
 * Returns accurate scheduling status so UI never displays fake confirmations.
 */
public final class ReminderScheduler {
    public static final String EXTRA_REMINDER_ID = "extra_reminder_id";
    public static final String EXTRA_NOTE_ID = "extra_note_id";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_MESSAGE = "extra_message";
    public static final String EXTRA_NOTIF_ID = "extra_notif_id";

    private ReminderScheduler() {}

    public static boolean schedule(Context ctx, Reminder reminder) {
        if (reminder == null || !reminder.isActive() || reminder.getTriggerAt() <= System.currentTimeMillis()) {
            return false;
        }
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;

        PendingIntent pi = buildPendingIntent(ctx, reminder);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.getTriggerAt(), pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.getTriggerAt(), pi);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.getTriggerAt(), pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, reminder.getTriggerAt(), pi);
            }
            return true;
        } catch (SecurityException se) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.getTriggerAt(), pi);
                return true;
            } catch (Exception e) {
                return false;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static void cancel(Context ctx, Reminder reminder) {
        if (reminder == null) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = buildPendingIntent(ctx, reminder);
        am.cancel(pi);
        pi.cancel();
    }

    private static PendingIntent buildPendingIntent(Context ctx, Reminder reminder) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.putExtra(EXTRA_REMINDER_ID, reminder.getId());
        intent.putExtra(EXTRA_NOTE_ID, reminder.getNoteId());
        intent.putExtra(EXTRA_TITLE, reminder.getTitle());
        intent.putExtra(EXTRA_MESSAGE, reminder.getMessage());
        intent.putExtra(EXTRA_NOTIF_ID, reminder.getNotificationId());
        int reqCode = (int) (reminder.getId() & 0x7FFFFFFF);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(ctx, reqCode, intent, flags);
    }

    public static long computeNextTrigger(long currentTriggerAt, String repeatRule) {
        if (Reminder.REPEAT_DAILY.equals(repeatRule)) {
            return currentTriggerAt + 24L * 60L * 60L * 1000L;
        }
        if (Reminder.REPEAT_WEEKLY.equals(repeatRule)) {
            return currentTriggerAt + 7L * 24L * 60L * 60L * 1000L;
        }
        if (Reminder.REPEAT_MONTHLY.equals(repeatRule)) {
            return currentTriggerAt + 30L * 24L * 60L * 60L * 1000L;
        }
        return -1L;
    }
}
