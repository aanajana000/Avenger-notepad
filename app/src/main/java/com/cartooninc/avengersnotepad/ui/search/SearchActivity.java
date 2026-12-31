package com.cartooninc.avengersnotepad.ui.search;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.NoteAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.SearchFilter;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

public class SearchActivity extends AppCompatActivity implements NoteAdapter.Listener {
    private NoteRepository repo;
    private SettingsManager settings;
    private SecurityManager security;
    private NoteAdapter adapter;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private EditText etSearch;
    private ImageButton btnClear;
    private Chip chipTitle, chipContent, chipFolder, chipCat, chipTag, chipArchived, chipPinnedOnly, chipFavOnly, chipDateRange;
    private int dateRangeMode = 0; // 0=Any, 1=Today, 2=7d, 3=30d
    private View historyContainer;
    private ChipGroup chipGroupHistory;
    private TextView tvResultCount, tvEmpty;
    private RecyclerView rvResults;
    private Note pendingUnlockNote;

    private final ActivityResultLauncher<Intent> unlockLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            res -> {
                if (res.getResultCode() == RESULT_OK && pendingUnlockNote != null) {
                    openNote(pendingUnlockNote.getId());
                }
                pendingUnlockNote = null;
            }
    );

    private final Runnable searchRunnable = this::performSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        ThemeHelper.applyScreenSecurity(this, settings);
        setContentView(R.layout.activity_search);

        repo = new NoteRepository(this);
        security = new SecurityManager(this);

        etSearch = findViewById(R.id.et_search);
        btnClear = findViewById(R.id.btn_clear_search);
        chipTitle = findViewById(R.id.chip_title);
        chipContent = findViewById(R.id.chip_content);
        chipFolder = findViewById(R.id.chip_folder);
        chipCat = findViewById(R.id.chip_cat);
        chipTag = findViewById(R.id.chip_tag);
        chipArchived = findViewById(R.id.chip_archived);
        chipPinnedOnly = findViewById(R.id.chip_pinned_only);
        chipFavOnly = findViewById(R.id.chip_fav_only);
        chipDateRange = findViewById(R.id.chip_date_range);
        historyContainer = findViewById(R.id.history_container);
        chipGroupHistory = findViewById(R.id.chip_group_history);
        tvResultCount = findViewById(R.id.tv_result_count);
        tvEmpty = findViewById(R.id.tv_empty);
        rvResults = findViewById(R.id.rv_results);

        adapter = new NoteAdapter(this);
        adapter.setPreferences(settings.isHideLockedPreview(), settings.isHighContrastCards());
        rvResults.setLayoutManager(new LinearLayoutManager(this));
        rvResults.setAdapter(adapter);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        btnClear.setOnClickListener(v -> {
            etSearch.setText("");
            btnClear.setVisibility(View.GONE);
            renderHistory();
        });
        findViewById(R.id.btn_clear_history).setOnClickListener(v -> {
            settings.clearSearchHistory();
            renderHistory();
        });

        View.OnClickListener filterClick = v -> performSearch();
        chipTitle.setOnClickListener(filterClick);
        chipContent.setOnClickListener(filterClick);
        chipFolder.setOnClickListener(filterClick);
        chipCat.setOnClickListener(filterClick);
        chipTag.setOnClickListener(filterClick);
        chipArchived.setOnClickListener(filterClick);
        chipPinnedOnly.setOnClickListener(filterClick);
        chipFavOnly.setOnClickListener(filterClick);
        chipDateRange.setOnClickListener(v -> {
            dateRangeMode = (dateRangeMode + 1) % 4;
            String[] labels = {"Date: Any", "Date: Today", "Date: Last 7d", "Date: Last 30d"};
            chipDateRange.setText(labels[dateRangeMode]);
            performSearch();
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                btnClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                handler.removeCallbacks(searchRunnable);
                handler.postDelayed(searchRunnable, 150);
            }
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String q = etSearch.getText().toString().trim();
                if (!q.isEmpty()) settings.addSearchHistory(q);
                performSearch();
                return true;
            }
            return false;
        });

        renderHistory();
        performSearch();
    }

    private void renderHistory() {
        List<String> history = settings.getSearchHistory();
        chipGroupHistory.removeAllViews();
        if (history.isEmpty() || !etSearch.getText().toString().trim().isEmpty()) {
            historyContainer.setVisibility(View.GONE);
            return;
        }
        historyContainer.setVisibility(View.VISIBLE);
        for (String term : history) {
            Chip chip = new Chip(this);
            chip.setText(term);
            chip.setOnClickListener(v -> {
                etSearch.setText(term);
                etSearch.setSelection(term.length());
                performSearch();
            });
            chipGroupHistory.addView(chip);
        }
    }

    private void performSearch() {
        String q = etSearch.getText().toString().trim();
        renderHistory();
        SearchFilter f = new SearchFilter();
        f.query = q;
        f.inTitle = chipTitle.isChecked();
        f.inContent = chipContent.isChecked();
        f.inFolder = chipFolder.isChecked();
        f.inCategory = chipCat.isChecked();
        f.inTags = chipTag.isChecked();
        f.pinnedOnly = chipPinnedOnly.isChecked();
        f.favoritesOnly = chipFavOnly.isChecked();
        f.includeArchived = chipArchived.isChecked();
        long now = System.currentTimeMillis();
        if (dateRangeMode == 1) f.dateFromMs = now - 24L * 3600_000L;
        else if (dateRangeMode == 2) f.dateFromMs = now - 7L * 24L * 3600_000L;
        else if (dateRangeMode == 3) f.dateFromMs = now - 30L * 24L * 3600_000L;
        f.sortOption = settings.getSortOption();

        List<Note> results = repo.searchNotes(f);
        adapter.setHighlightQuery(q);
        adapter.setItems(results);

        tvResultCount.setVisibility(View.VISIBLE);
        if (q.isEmpty()) {
            tvResultCount.setText("Showing " + results.size() + " notes");
        } else {
            tvResultCount.setText(results.size() + (results.size() == 1 ? " match" : " matches") + " for \"" + q + "\"");
        }
        tvEmpty.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
        rvResults.setVisibility(results.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openNote(long id) {
        Intent i = new Intent(this, NoteEditorActivity.class);
        i.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, id);
        startActivity(i);
    }

    @Override
    public void onNoteClick(Note note) {
        String q = etSearch.getText().toString().trim();
        if (!q.isEmpty()) settings.addSearchHistory(q);
        if (note.isLocked() && security.hasPin()) {
            pendingUnlockNote = note;
            Intent lockIntent = new Intent(this, LockActivity.class);
            lockIntent.putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_VERIFY_NOTE);
            unlockLauncher.launch(lockIntent);
        } else {
            openNote(note.getId());
        }
    }

    @Override
    public void onNoteLongClick(Note note, View anchor) {
        Toast.makeText(this, note.getDisplayTitle() + " • " + note.getWordCount() + " words", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
