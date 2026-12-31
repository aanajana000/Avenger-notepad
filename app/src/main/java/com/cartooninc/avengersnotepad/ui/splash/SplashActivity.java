package com.cartooninc.avengersnotepad.ui.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.ui.main.MainActivity;
import com.cartooninc.avengersnotepad.ui.onboarding.OnboardingActivity;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
import com.cartooninc.avengersnotepad.util.AnimationHelper;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable routeRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView logo = findViewById(R.id.iv_logo);
        AnimationHelper.popIn(logo);
        AnimationHelper.fadeSlideIn(findViewById(R.id.tv_app_title), 120);
        AnimationHelper.fadeSlideIn(findViewById(R.id.tv_tagline), 200);

        SecurityManager security = new SecurityManager(this);
        routeRunnable = () -> {
            Intent next;
            if (!settings.isOnboardingDone()) {
                next = new Intent(this, OnboardingActivity.class);
            } else if (security.isAppLockEnabled() && !SecurityManager.isSessionUnlocked()) {
                next = new Intent(this, LockActivity.class);
                next.putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_UNLOCK_APP);
            } else {
                next = new Intent(this, MainActivity.class);
            }
            startActivity(next);
            if (AnimationHelper.shouldAnimate(this)) {
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
            finish();
        };
        handler.postDelayed(routeRunnable, AnimationHelper.shouldAnimate(this) ? 950 : 350);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (routeRunnable != null) handler.removeCallbacks(routeRunnable);
    }
}
