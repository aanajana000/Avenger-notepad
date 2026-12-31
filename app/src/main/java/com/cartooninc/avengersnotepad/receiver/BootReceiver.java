package com.cartooninc.avengersnotepad.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.util.ReminderScheduler;

import java.util.List;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            NoteRepository repo = new NoteRepository(context);
            List<Reminder> active = repo.getAllReminders(true);
            long now = System.currentTimeMillis();
            for (Reminder r : active) {
                if (r.getTriggerAt() > now) {
                    ReminderScheduler.schedule(context, r);
                }
            }
        }
    }
}
