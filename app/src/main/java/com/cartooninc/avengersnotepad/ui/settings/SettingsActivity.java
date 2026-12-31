package com.cartooninc.avengersnotepad.ui.settings;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.cartooninc.avengersnotepad.BuildConfig;
import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.data.DatabaseHelper;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.model.NoteStats;
import com.cartooninc.avengersnotepad.model.SortOption;
import com.cartooninc.avengersnotepad.ui.onboarding.OnboardingActivity;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
import com.cartooninc.avengersnotepad.util.DateUtils;
import com.cartooninc.avengersnotepad.util.ExportImportManager;
import com.cartooninc.avengersnotepad.util.FileUtils;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.File;

public class SettingsActivity extends AppCompatActivity {
    public static final String EXTRA_SCROLL_BACKUP = "scroll_backup";

    private SettingsManager settings;
    private SecurityManager security;
    private NoteRepository repo;
    private LinearLayout container;

    private final ActivityResultLauncher<Intent> createBackupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            res -> {
                if (res.getResultCode() == RESULT_OK && res.getData() != null && res.getData().getData() != null) {
                    writeBackupToUri(res.getData().getData());
                }
            }
    );

    private final ActivityResultLauncher<Intent> restoreBackupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            res -> {
                if (res.getResultCode() == RESULT_OK && res.getData() != null && res.getData().getData() != null) {
                    restoreBackupFromUri(res.getData().getData());
                }
            }
    );

    private final ActivityResultLauncher<Intent> importTextLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            res -> {
                if (res.getResultCode() == RESULT_OK && res.getData() != null && res.getData().getData() != null) {
                    importTextFromUri(res.getData().getData());
                }
            }
    );

    private final ActivityResultLauncher<Intent> pinSetupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            res -> buildSettings()
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        security = new SecurityManager(this);
        repo = new NoteRepository(this);
        container = findViewById(R.id.settings_container);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        buildSettings();
    }

    private void buildSettings() {
        container.removeAllViews();

        // 1. Appearance & Theme
        addHeader("APPEARANCE & THEME");
        addRow(R.drawable.ic_palette, "Theme Mode", labelForTheme(settings.getThemeMode()), v -> showThemeDialog());
        addRow(R.drawable.ic_palette, "Default Note Color", NoteColorPalette.find(settings.getDefaultNoteColor()).label, v -> showDefaultColorDialog());
        addRow(R.drawable.ic_format_size, "Editor Font Size", settings.getFontSizeSp() + " sp", v -> showFontSizeDialog());
        addRow(R.drawable.ic_grid, "Default Layout View", SettingsManager.VIEW_GRID.equals(settings.getViewMode()) ? "Grid View" : "List View", v -> {
            settings.setViewMode(SettingsManager.VIEW_GRID.equals(settings.getViewMode()) ? SettingsManager.VIEW_LIST : SettingsManager.VIEW_GRID);
            buildSettings();
        });

        // 2. Editor Preferences & General
        addHeader("GENERAL & EDITOR PREFERENCES");
        addRow(R.drawable.ic_sort, "Default Note Sorting", settings.getSortOption().label, v -> showSortDialog());
        addRow(R.drawable.ic_save, "Autosave Interval", (settings.getAutosaveIntervalMs() / 1000.0) + " seconds", v -> showAutosaveDialog());
        addSwitch(R.drawable.ic_edit, "Spellcheck Suggestions", "Enable keyboard spellcheck in editor", settings.isSpellcheckEnabled(), v -> settings.setSpellcheckEnabled(v));
        addSwitch(R.drawable.ic_delete, "Confirm Before Deleting", "Ask before moving notes to Trash", settings.isConfirmDeleteEnabled(), v -> settings.setConfirmDeleteEnabled(v));

        // 3. Reminders & Notifications
        addHeader("REMINDERS & NOTIFICATIONS");
        addSwitch(R.drawable.ic_alarm, "Enable Reminders", "Allow scheduled note notifications", settings.isRemindersEnabled(), v -> settings.setRemindersEnabled(v));
        addSwitch(R.drawable.ic_alarm, "Reminder Vibration", "Vibrate when a reminder fires", settings.isReminderVibrate(), v -> settings.setReminderVibrate(v));
        addRow(R.drawable.ic_settings, "System Notification Settings", "Manage Android channels & exact alarms", v -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            try { startActivity(i); } catch (Exception ignored) {}
        });

        // 4. Privacy & App Lock
        addHeader("PRIVACY & APP LOCK");
        addSwitch(R.drawable.ic_lock, "Hide Locked Note Previews", "Mask content of private notes in lists", settings.isHideLockedPreview(), v -> settings.setHideLockedPreview(v));
        addSwitch(R.drawable.ic_lock, "Screen Security (FLAG_SECURE)", "Block screenshots and recents thumbnails", settings.isFlagSecureEnabled(), v -> {
            settings.setFlagSecureEnabled(v);
            ThemeHelper.applyScreenSecurity(this, settings);
        });
        addSwitch(R.drawable.ic_lock, "App Lock on Launch", security.hasPin() ? "Require PIN or biometric on open" : "Set a PIN first to enable", security.isAppLockEnabled(), v -> {
            if (v && !security.hasPin()) {
                Intent i = new Intent(this, LockActivity.class);
                i.putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_SETUP_PIN);
                pinSetupLauncher.launch(i);
            } else {
                security.setAppLockEnabled(v);
            }
        });
        addRow(R.drawable.ic_lock_open, security.hasPin() ? "Change PIN" : "Set Security PIN", "Stored as salted PBKDF2-HMAC-SHA256 hash", v -> {
            Intent i = new Intent(this, LockActivity.class);
            i.putExtra(LockActivity.EXTRA_MODE, security.hasPin() ? LockActivity.MODE_CHANGE_PIN : LockActivity.MODE_SETUP_PIN);
            pinSetupLauncher.launch(i);
        });
        addSwitch(R.drawable.ic_fingerprint, "Biometric Unlock", security.canUseBiometric(this) ? "Use fingerprint / face where supported" : "Biometric hardware not enrolled", security.isBiometricEnabled(), v -> security.setBiometricEnabled(v));

        // 5. Backup, Import & Export
        addHeader("BACKUP, IMPORT & EXPORT");
        addRow(R.drawable.ic_backup, "Create Full JSON Backup", "Export all notes, folders, tags & checklists", v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "AvengersNotepad_Backup_" + DateUtils.formatFileStamp() + ".json");
            createBackupLauncher.launch(i);
        });
        addRow(R.drawable.ic_restore, "Restore From JSON Backup", "Validates backup schema before restoring", v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            restoreBackupLauncher.launch(i);
        });
        addRow(R.drawable.ic_import, "Import TXT / Markdown File", "Create a new note from a text file", v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/*");
            importTextLauncher.launch(i);
        });

        // 6. Storage
        addHeader("STORAGE");
        NoteStats stats = repo.getStats();
        File dbFile = getDatabasePath(DatabaseHelper.DB_NAME);
        long voiceSize = FileUtils.folderSize(new File(getFilesDir(), "voice_notes"));
        addRow(R.drawable.ic_info, "Local Storage Usage",
                "DB: " + DateUtils.formatFileSize(dbFile.length())
                        + " • Voice: " + DateUtils.formatFileSize(voiceSize)
                        + " • " + stats.totalActive + " notes, " + stats.attachments + " attachments", null);
        addRow(R.drawable.ic_clear_all, "Clear Search History", "Remove saved recent search terms", v -> {
            settings.clearSearchHistory();
            Toast.makeText(this, "Search history cleared", Toast.LENGTH_SHORT).show();
        });
        addRow(R.drawable.ic_history, "Clear Revision History", "Free space by removing old note snapshots", v -> {
            int n = repo.clearAllHistory();
            Toast.makeText(this, "Cleared " + n + " history entries", Toast.LENGTH_SHORT).show();
        });

        // 7. Accessibility
        addHeader("ACCESSIBILITY");
        addSwitch(R.drawable.ic_edit, "High Contrast Note Cards", "Stronger card borders for readability", settings.isHighContrastCards(), v -> settings.setHighContrastCards(v));
        addSwitch(R.drawable.ic_format_size, "Large Touch Targets", "Prefer roomier controls where supported", settings.isLargeTouchTargets(), v -> settings.setLargeTouchTargets(v));

        // 8. About & Help
        addHeader("ABOUT & SUPPORT");
        addRow(R.drawable.ic_help, "Replay Onboarding Tutorial", "View the Avengers Notepad feature guide again", v -> {
            Intent i = new Intent(this, OnboardingActivity.class);
            i.putExtra(OnboardingActivity.EXTRA_REPLAY, true);
            startActivity(i);
        });
        addRow(R.drawable.ic_help, "Help & FAQ", "How autosave, encryption & backups work", v -> new AlertDialog.Builder(this)
                .setTitle("Help & Support")
                .setMessage("• Autosave: Notes save automatically while you type and whenever you leave the editor.\n\n"
                        + "• Privacy: Locked notes are encrypted with AES-256-GCM via Android Keystore. PINs are PBKDF2 hashed with a random salt.\n\n"
                        + "• Folders: Deleting a folder never deletes your notes.\n\n"
                        + "• Offline: Zero internet permission required. Export JSON backups anytime to keep a copy safe.")
                .setPositiveButton("Got it", null).show());
        addRow(R.drawable.ic_info, "About Avengers Notepad",
                "Version " + BuildConfig.VERSION_NAME + " • " + getString(R.string.developer_name)
                        + "\n" + getPackageName(), v -> new AlertDialog.Builder(this)
                .setTitle("Avengers Notepad v" + BuildConfig.VERSION_NAME)
                .setMessage("Developed by Cartoon.inc 🇮🇳\n\n"
                        + getString(R.string.privacy_offline_note) + "\n\n"
                        + getString(R.string.original_artwork_note))
                .setPositiveButton("Close", null).show());

        // 9. Reset
        addHeader("RESET");
        addRow(R.drawable.ic_restore, "Reset Settings to Defaults", "Resets preferences only (keeps your notes)", v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Reset Preferences?")
                    .setMessage("This restores theme, font, sorting, and editor settings to defaults. Your notes, folders, and attachments will NOT be deleted.")
                    .setPositiveButton("Reset", (d, w) -> {
                        settings.resetToDefaults();
                        ThemeHelper.applyTheme(settings.getThemeMode());
                        buildSettings();
                        Toast.makeText(this, "Settings reset to defaults", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null).show();
        });
    }

    private void addHeader(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(11.5f);
        tv.setLetterSpacing(0.06f);
        tv.setTextColor(ContextCompat.getColor(this, R.color.brand_secondary));
        tv.setPadding(24, 36, 16, 10);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        container.addView(tv);
    }

    private void addRow(int iconRes, String title, String subtitle, View.OnClickListener onClick) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_setting_row, container, false);
        ((ImageView) row.findViewById(R.id.iv_icon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.tv_title)).setText(title);
        ((TextView) row.findViewById(R.id.tv_subtitle)).setText(subtitle);
        if (onClick != null) row.setOnClickListener(onClick);
        container.addView(row);
    }

    private interface BoolCallback { void onChanged(boolean value); }

    private void addSwitch(int iconRes, String title, String subtitle, boolean checked, BoolCallback cb) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_setting_row, container, false);
        ((ImageView) row.findViewById(R.id.iv_icon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.tv_title)).setText(title);
        ((TextView) row.findViewById(R.id.tv_subtitle)).setText(subtitle);
        MaterialSwitch sw = row.findViewById(R.id.sw_toggle);
        sw.setVisibility(View.VISIBLE);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, isChecked) -> cb.onChanged(isChecked));
        row.setOnClickListener(v -> sw.setChecked(!sw.isChecked()));
        container.addView(row);
    }

    private String labelForTheme(String mode) {
        if (ThemeHelper.THEME_LIGHT.equals(mode)) return "Light Theme";
        if (ThemeHelper.THEME_DARK.equals(mode)) return "Dark Theme";
        return "Automatic (System)";
    }

    private void showThemeDialog() {
        String[] labels = {"Automatic (System)", "Light Theme", "Dark Theme"};
        String[] values = {ThemeHelper.THEME_SYSTEM, ThemeHelper.THEME_LIGHT, ThemeHelper.THEME_DARK};
        new AlertDialog.Builder(this).setTitle("Select Theme")
                .setItems(labels, (d, w) -> {
                    settings.setThemeMode(values[w]);
                    ThemeHelper.applyTheme(values[w]);
                    buildSettings();
                }).show();
    }

    private void showDefaultColorDialog() {
        String[] labels = new String[NoteColorPalette.ITEMS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = NoteColorPalette.ITEMS[i].label;
        new AlertDialog.Builder(this).setTitle("Default Note Color")
                .setItems(labels, (d, w) -> {
                    settings.setDefaultNoteColor(NoteColorPalette.ITEMS[w].key);
                    buildSettings();
                }).show();
    }

    private void showFontSizeDialog() {
        Integer[] sizes = {13, 14, 15, 16, 18, 20, 22};
        String[] labels = {"13 sp (Compact)", "14 sp", "15 sp", "16 sp (Default)", "18 sp (Large)", "20 sp", "22 sp (XL)"};
        new AlertDialog.Builder(this).setTitle("Editor Font Size")
                .setItems(labels, (d, w) -> {
                    settings.setFontSizeSp(sizes[w]);
                    buildSettings();
                }).show();
    }

    private void showSortDialog() {
        SortOption[] opts = SortOption.values();
        String[] labels = new String[opts.length];
        for (int i = 0; i < opts.length; i++) labels[i] = opts[i].label;
        new AlertDialog.Builder(this).setTitle("Default Sorting")
                .setItems(labels, (d, w) -> {
                    settings.setSortOption(opts[w]);
                    buildSettings();
                }).show();
    }

    private void showAutosaveDialog() {
        int[] vals = {500, 1000, 1500, 3000, 5000};
        String[] labels = {"0.5 seconds (Instant)", "1 second", "1.5 seconds (Default)", "3 seconds", "5 seconds"};
        new AlertDialog.Builder(this).setTitle("Autosave Interval")
                .setItems(labels, (d, w) -> {
                    settings.setAutosaveIntervalMs(vals[w]);
                    buildSettings();
                }).show();
    }

    private void writeBackupToUri(Uri uri) {
        try {
            String json = ExportImportManager.createFullBackupJson(repo);
            FileUtils.writeTextToUri(this, uri, json);
            Toast.makeText(this, "Full backup saved successfully!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Backup failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void restoreBackupFromUri(Uri uri) {
        try {
            String raw = FileUtils.readTextFromUri(this, uri);
            int count = ExportImportManager.restoreFromBackupJson(repo, raw);
            Toast.makeText(this, "Restored " + count + " notes from backup!", Toast.LENGTH_LONG).show();
            buildSettings();
        } catch (Exception e) {
            Toast.makeText(this, "Restore rejected: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void importTextFromUri(Uri uri) {
        try {
            String name = FileUtils.getDisplayName(this, uri);
            String text = FileUtils.readTextFromUri(this, uri);
            Note n = new Note();
            n.setTitle(name.replaceFirst("\\.[^.]+$", ""));
            n.setContent(text);
            n.setContentHtml(text.replace("\n", "<br>"));
            repo.saveNote(n, false, "manual");
            Toast.makeText(this, "Imported \"" + n.getDisplayTitle() + "\"", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Import failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
