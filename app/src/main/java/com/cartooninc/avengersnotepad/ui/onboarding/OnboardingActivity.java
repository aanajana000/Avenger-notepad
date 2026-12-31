package com.cartooninc.avengersnotepad.ui.onboarding;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.OnboardingAdapter;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.ui.main.MainActivity;
import com.google.android.material.button.MaterialButton;

import java.util.Arrays;
import java.util.List;

public class OnboardingActivity extends AppCompatActivity {
    public static final String EXTRA_REPLAY = "extra_replay";

    private ViewPager2 pager;
    private LinearLayout dotsContainer;
    private MaterialButton btnNext;
    private SettingsManager settings;
    private boolean isReplay;
    private List<OnboardingAdapter.Slide> slides;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        settings = new SettingsManager(this);
        isReplay = getIntent().getBooleanExtra(EXTRA_REPLAY, false);

        pager = findViewById(R.id.view_pager);
        dotsContainer = findViewById(R.id.dots_container);
        btnNext = findViewById(R.id.btn_next);
        MaterialButton btnSkip = findViewById(R.id.btn_skip);

        slides = Arrays.asList(
                new OnboardingAdapter.Slide(R.drawable.ic_note, "Create & Format Effortlessly",
                        "Write anything with rich formatting, headings, colors, highlights, quotes, code blocks, links, undo/redo, and automatic saving so you never lose a word."),
                new OnboardingAdapter.Slide(R.drawable.ic_folder, "Folders, Search & Pinning",
                        "Organize notes into custom nested folders, 8 built-in categories, and tags. Pin priorities, star favorites, and find anything instantly with highlighted local search."),
                new OnboardingAdapter.Slide(R.drawable.ic_checklist, "Checklists, Reminders & Voice",
                        "Track tasks with interactive checklists and progress bars, set real Android alarm reminders, record AAC voice memos with playback speed, and attach images or PDFs."),
                new OnboardingAdapter.Slide(R.drawable.ic_lock, "Private, Encrypted & Offline",
                        "100% offline-first — no account needed. Lock sensitive notes with salted PIN hashing, biometrics, and AES-256-GCM encryption via Android Keystore."),
                new OnboardingAdapter.Slide(R.drawable.ic_backup, "Backup, Export & Settings",
                        "Export to TXT, Markdown, PDF, or validated JSON backups anytime. Customize Light/Dark themes, fonts, and preferences in Settings.\n\nDeveloped by Cartoon.inc 🇮🇳")
        );

        pager.setAdapter(new OnboardingAdapter(slides));
        setupDots(0);

        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                setupDots(position);
                btnNext.setText(position == slides.size() - 1 ? R.string.action_get_started : R.string.action_next);
            }
        });

        btnSkip.setOnClickListener(v -> finishOnboarding());
        btnNext.setOnClickListener(v -> {
            int pos = pager.getCurrentItem();
            if (pos < slides.size() - 1) pager.setCurrentItem(pos + 1, true);
            else finishOnboarding();
        });
    }

    private void setupDots(int active) {
        dotsContainer.removeAllViews();
        for (int i = 0; i < slides.size(); i++) {
            ImageView dot = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == active ? 28 : 14, 14);
            lp.setMargins(6, 0, 6, 0);
            dot.setLayoutParams(lp);
            dot.setBackground(ContextCompat.getDrawable(this,
                    i == active ? R.drawable.bg_pin_dot_filled : R.drawable.bg_pin_dot_empty));
            dotsContainer.addView(dot);
        }
    }

    private void finishOnboarding() {
        settings.setOnboardingDone(true);
        if (!isReplay) {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }
}
