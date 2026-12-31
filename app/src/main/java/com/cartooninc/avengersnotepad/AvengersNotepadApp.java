package com.cartooninc.avengersnotepad;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;

public class AvengersNotepadApp extends Application {
    public static final String CHANNEL_REMINDERS = "avengers_notepad_reminders";

    @Override
    public void onCreate() {
        super.onCreate();
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_REMINDERS,
                    getString(R.string.channel_reminders_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(getString(R.string.channel_reminders_desc));
            channel.enableVibration(true);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }
}
