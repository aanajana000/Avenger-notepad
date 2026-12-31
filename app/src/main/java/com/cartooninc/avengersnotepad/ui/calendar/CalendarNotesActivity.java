package com.cartooninc.avengersnotepad.ui.calendar;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CalendarView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.NoteAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.NoteTemplate;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CalendarNotesActivity extends AppCompatActivity implements NoteAdapter.Listener {
    private NoteRepository repo;
    private SettingsManager settings;
    private NoteAdapter adapter;
    private TextView tvSelectedDate, tvEmpty;
    private int selYear, selMonth, selDay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        ThemeHelper.applyScreenSecurity(this, settings);
        setContentView(R.layout.activity_calendar_notes);

        repo = new NoteRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvSelectedDate = findViewById(R.id.tv_selected_date);
        tvEmpty = findViewById(R.id.tv_empty);

        RecyclerView rv = findViewById(R.id.rv_date_notes);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoteAdapter(this);
        adapter.setPreferences(settings.isHideLockedPreview(), settings.isHighContrastCards());
        rv.setAdapter(adapter);

        Calendar cal = Calendar.getInstance();
        selYear = cal.get(Calendar.YEAR);
        selMonth = cal.get(Calendar.MONTH);
        selDay = cal.get(Calendar.DAY_OF_MONTH);

        CalendarView cv = findViewById(R.id.calendar_view);
        cv.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            selYear = year;
            selMonth = month;
            selDay = dayOfMonth;
            loadForSelectedDate();
        });

        findViewById(R.id.fab_new_for_date).setOnClickListener(v -> {
            Calendar chosen = Calendar.getInstance();
            chosen.set(selYear, selMonth, selDay, 9, 0, 0);
            String label = new SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(chosen.getTime());
            Intent i = new Intent(this, NoteEditorActivity.class);
            i.putExtra(NoteEditorActivity.EXTRA_NOTE_DATE, chosen.getTimeInMillis());
            i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_TITLE, "Journal • " + label);
            i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_TYPE, NoteTemplate.TYPE_JOURNAL);
            i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_COLOR, "sky");
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadForSelectedDate();
    }

    private void loadForSelectedDate() {
        Calendar chosen = Calendar.getInstance();
        chosen.set(selYear, selMonth, selDay);
        String label = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(chosen.getTime());
        List<Note> list = repo.getNotesForDate(selYear, selMonth, selDay);
        tvSelectedDate.setText("NOTES FOR " + label.toUpperCase(Locale.getDefault()) + " (" + list.size() + ")");
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onNoteClick(Note note) {
        Intent i = new Intent(this, NoteEditorActivity.class);
        i.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, note.getId());
        startActivity(i);
    }

    @Override
    public void onNoteLongClick(Note note, View anchor) {
        Toast.makeText(this, note.getDisplayTitle(), Toast.LENGTH_SHORT).show();
    }
}
