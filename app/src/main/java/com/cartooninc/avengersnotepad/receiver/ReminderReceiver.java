package com.cartooninc.avengersnotepad.receiver;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.cartooninc.avengersnotepad.AvengersNotepadApp;
import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.util.ReminderScheduler;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        SettingsManager settings = new SettingsManager(context);
        if (!settings.isRemindersEnabled()) return;

        long reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1);
        long noteId = intent.getLongExtra(ReminderScheduler.EXTRA_NOTE_ID, -1);
        String title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE);
        String message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE);
        int notifId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIF_ID, (int) System.currentTimeMillis());

        if (title == null || title.isEmpty()) title = context.getString(R.string.app_name);
        if (message == null || message.isEmpty()) message = "You have a scheduled note reminder.";

        // Check Android 13+ notification permission before posting
        boolean canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;

        if (canPost) {
            Intent openIntent = new Intent(context, NoteEditorActivity.class);
            openIntent.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, noteId);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(
                    context,
                    (int) (noteId & 0x7FFFFFFF),
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, AvengersNotepadApp.CHANNEL_REMINDERS)
                    .setSmallIcon(R.drawable.ic_alarm)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            if (!settings.isReminderVibrate()) builder.setVibrate(null);

            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(notifId, builder.build());
        }

        // Handle repeat rule or mark one-shot inactive
        if (reminderId > 0) {
            NoteRepository repo = new NoteRepository(context);
            Reminder r = repo.getReminderById(reminderId);
            if (r != null) {
                long next = ReminderScheduler.computeNextTrigger(r.getTriggerAt(), r.getRepeatRule());
                if (next > System.currentTimeMillis()) {
                    r.setTriggerAt(next);
                    r.setActive(true);
                    repo.saveReminder(r);
                    ReminderScheduler.schedule(context, r);
                } else {
                    r.setActive(false);
                    repo.saveReminder(r);
                }
            }
        }
    }
}
