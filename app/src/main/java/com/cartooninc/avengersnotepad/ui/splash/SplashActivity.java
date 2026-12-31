package com.cartooninc.avengersnotepad.ui.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.view.animation.ScaleAnimation;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.ui.main.MainActivity;
import com.cartooninc.avengersnotepad.ui.onboarding.OnboardingActivity;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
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
        ScaleAnimation scale = new ScaleAnimation(0.85f, 1.0f, 0.85f, 1.0f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(600);
        logo.startAnimation(scale);

        AlphaAnimation fade = new AlphaAnimation(0f, 1f);
        fade.setDuration(700);
        findViewById(R.id.brand_container).startAnimation(fade);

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
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        };
        handler.postDelayed(routeRunnable, 950);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (routeRunnable != null) handler.removeCallbacks(routeRunnable);
    }
}
