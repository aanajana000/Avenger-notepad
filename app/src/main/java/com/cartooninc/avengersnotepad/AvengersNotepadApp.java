package com.cartooninc.avengersnotepad;

import android.app.Activity;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
import com.cartooninc.avengersnotepad.ui.splash.SplashActivity;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;

public class AvengersNotepadApp extends Application {
    public static final String CHANNEL_REMINDERS = "avengers_notepad_reminders";
    private int startedActivities = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        createNotificationChannels();
        registerAutoLockCallbacks();
    }

    private void registerAutoLockCallbacks() {
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                boolean returningFromBackground = startedActivities == 0;
                startedActivities++;
                if (returningFromBackground
                        && !(activity instanceof SplashActivity)
                        && !(activity instanceof LockActivity)) {
                    SecurityManager sec = new SecurityManager(activity);
                    if (sec.shouldRequireRelock()) {
                        SecurityManager.setSessionUnlocked(false);
                        Intent lock = new Intent(activity, LockActivity.class);
                        lock.putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_UNLOCK_RETURN);
                        activity.startActivity(lock);
                    }
                }
                SecurityManager.clearBackgroundTimer();
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                startedActivities = Math.max(0, startedActivities - 1);
                if (startedActivities == 0) {
                    SecurityManager.markAppBackgrounded();
                }
            }

            @Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {}
            @Override public void onActivityResumed(@NonNull Activity a) {}
            @Override public void onActivityPaused(@NonNull Activity a) {}
            @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) {}
            @Override public void onActivityDestroyed(@NonNull Activity a) {}
        });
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
