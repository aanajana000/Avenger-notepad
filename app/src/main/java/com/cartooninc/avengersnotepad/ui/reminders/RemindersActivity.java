package com.cartooninc.avengersnotepad.ui.reminders;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.ReminderAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.util.DateUtils;
import com.cartooninc.avengersnotepad.util.ReminderScheduler;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.Calendar;
import java.util.List;

public class RemindersActivity extends AppCompatActivity {
    private NoteRepository repo;
    private ReminderAdapter adapter;
    private TextView tvEmpty, tvPermBanner;

    private final ActivityResultLauncher<String> notifLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> updatePermissionBanner()
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reminders);

        repo = new NoteRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvEmpty = findViewById(R.id.tv_empty);
        tvPermBanner = findViewById(R.id.tv_permission_banner);
        tvPermBanner.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });

        RecyclerView rv = findViewById(R.id.rv_reminders);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReminderAdapter(new ReminderAdapter.Listener() {
            @Override
            public void onClick(Reminder r) {
                Intent i = new Intent(RemindersActivity.this, NoteEditorActivity.class);
                i.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, r.getNoteId());
                startActivity(i);
            }

            @Override
            public void onDelete(Reminder r) {
                ReminderScheduler.cancel(RemindersActivity.this, r);
                repo.deleteReminder(r.getId());
                loadData();
                Toast.makeText(RemindersActivity.this, "Reminder cancelled", Toast.LENGTH_SHORT).show();
            }
        });
        rv.setAdapter(adapter);

        findViewById(R.id.fab_add_reminder).setOnClickListener(v -> showPickNoteForReminder());
        updatePermissionBanner();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionBanner();
        loadData();
    }

    private void updatePermissionBanner() {
        boolean needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
        tvPermBanner.setVisibility(needsPerm ? View.VISIBLE : View.GONE);
    }

    private void loadData() {
        List<Reminder> list = repo.getAllReminders(false);
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showPickNoteForReminder() {
        List<Note> notes = repo.getNotes(NoteRepository.FILTER_ALL, null, null, null);
        if (notes.isEmpty()) {
            Toast.makeText(this, "Create a note first to attach a reminder.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] titles = new String[notes.size()];
        for (int i = 0; i < notes.size(); i++) titles[i] = notes.get(i).getDisplayTitle();
        new AlertDialog.Builder(this)
                .setTitle("Select Note")
                .setItems(titles, (d, which) -> pickDateTime(notes.get(which)))
                .show();
    }

    private void pickDateTime(Note note) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR_OF_DAY, 1);
        new DatePickerDialog(this, (v, y, m, day) -> {
            cal.set(Calendar.YEAR, y);
            cal.set(Calendar.MONTH, m);
            cal.set(Calendar.DAY_OF_MONTH, day);
            new TimePickerDialog(this, (tp, h, min) -> {
                cal.set(Calendar.HOUR_OF_DAY, h);
                cal.set(Calendar.MINUTE, min);
                cal.set(Calendar.SECOND, 0);
                if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
                    Toast.makeText(this, "Select a future date/time.", Toast.LENGTH_SHORT).show();
                    return;
                }
                Reminder r = new Reminder();
                r.setNoteId(note.getId());
                r.setTitle(note.getDisplayTitle());
                r.setMessage(note.getPlainPreview());
                r.setTriggerAt(cal.getTimeInMillis());
                r.setRepeatRule(Reminder.REPEAT_NONE);
                r.setActive(true);
                repo.saveReminder(r);
                boolean ok = ReminderScheduler.schedule(this, r);
                Toast.makeText(this, ok
                        ? "Reminder scheduled for " + DateUtils.formatFull(r.getTriggerAt())
                        : "Saved, but system alarm scheduling failed.", Toast.LENGTH_LONG).show();
                loadData();
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
