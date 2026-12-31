package com.cartooninc.avengersnotepad.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.NoteAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Folder;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.model.NoteStats;
import com.cartooninc.avengersnotepad.model.SortOption;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.ui.folders.FoldersActivity;
import com.cartooninc.avengersnotepad.ui.onboarding.OnboardingActivity;
import com.cartooninc.avengersnotepad.ui.reminders.RemindersActivity;
import com.cartooninc.avengersnotepad.ui.search.SearchActivity;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
import com.cartooninc.avengersnotepad.ui.settings.SettingsActivity;
import com.cartooninc.avengersnotepad.ui.todo.TodoActivity;
import com.cartooninc.avengersnotepad.ui.voice.VoiceNotesActivity;
import com.cartooninc.avengersnotepad.util.ExportImportManager;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.navigation.NavigationView;

import java.util.List;

public class MainActivity extends AppCompatActivity implements NoteAdapter.Listener {
    public static final String EXTRA_FILTER_FOLDER_ID = "filter_folder_id";
    public static final String EXTRA_FILTER_FOLDER_NAME = "filter_folder_name";
    public static final String EXTRA_FILTER_CATEGORY_ID = "filter_category_id";
    public static final String EXTRA_FILTER_CATEGORY_NAME = "filter_category_name";

    private DrawerLayout drawerLayout;
    private MaterialToolbar toolbar;
    private RecyclerView rvNotes;
    private SwipeRefreshLayout swipeRefresh;
    private View emptyState, contextBanner, fabMenu;
    private TextView tvEmptyTitle, tvEmptyDesc, tvContextLabel, tvStatsPill;
    private TextView tvStatTotal, tvStatPinned, tvStatFav, tvStatFolders, tvStatWords;
    private ChipGroup chipGroup;
    private ExtendedFloatingActionButton fabCreate;
    private Menu toolbarMenu;

    private NoteRepository repo;
    private SettingsManager settings;
    private SecurityManager security;
    private NoteAdapter adapter;

    private int currentFilter = NoteRepository.FILTER_ALL;
    private Long filterFolderId = null;
    private Long filterCategoryId = null;
    private String contextLabelText = "";
    private boolean speedDialOpen = false;
    private Note pendingUnlockNote = null;

    private final ActivityResultLauncher<Intent> unlockNoteLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && pendingUnlockNote != null) {
                    openEditor(pendingUnlockNote.getId(), false, false);
                }
                pendingUnlockNote = null;
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        ThemeHelper.applyScreenSecurity(this, settings);
        setContentView(R.layout.activity_main);

        repo = new NoteRepository(this);
        security = new SecurityManager(this);

        bindViews();
        handleIncomingFilterIntent(getIntent());
        setupRecycler();
        setupListeners();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncomingFilterIntent(intent);
        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeHelper.applyScreenSecurity(this, settings);
        applyLayoutManager();
        loadData();
    }

    private void bindViews() {
        drawerLayout = findViewById(R.id.drawer_layout);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        rvNotes = findViewById(R.id.rv_notes);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        emptyState = findViewById(R.id.empty_state);
        tvEmptyTitle = findViewById(R.id.tv_empty_title);
        tvEmptyDesc = findViewById(R.id.tv_empty_desc);
        contextBanner = findViewById(R.id.context_banner);
        tvContextLabel = findViewById(R.id.tv_context_label);
        tvStatsPill = findViewById(R.id.tv_stats_pill);
        tvStatTotal = findViewById(R.id.tv_stat_total);
        tvStatPinned = findViewById(R.id.tv_stat_pinned);
        tvStatFav = findViewById(R.id.tv_stat_fav);
        tvStatFolders = findViewById(R.id.tv_stat_folders);
        tvStatWords = findViewById(R.id.tv_stat_words);
        chipGroup = findViewById(R.id.chip_group_filter);
        fabMenu = findViewById(R.id.fab_menu);
        fabCreate = findViewById(R.id.fab_create);
    }

    private void handleIncomingFilterIntent(Intent intent) {
        if (intent == null) return;
        if (intent.hasExtra(EXTRA_FILTER_FOLDER_ID)) {
            filterFolderId = intent.getLongExtra(EXTRA_FILTER_FOLDER_ID, -1);
            filterCategoryId = null;
            currentFilter = NoteRepository.FILTER_ALL;
            contextLabelText = "Folder: " + intent.getStringExtra(EXTRA_FILTER_FOLDER_NAME);
        } else if (intent.hasExtra(EXTRA_FILTER_CATEGORY_ID)) {
            filterCategoryId = intent.getLongExtra(EXTRA_FILTER_CATEGORY_ID, -1);
            filterFolderId = null;
            currentFilter = NoteRepository.FILTER_ALL;
            contextLabelText = "Category: " + intent.getStringExtra(EXTRA_FILTER_CATEGORY_NAME);
        }
    }

    private void setupRecycler() {
        adapter = new NoteAdapter(this);
        rvNotes.setAdapter(adapter);
        applyLayoutManager();
    }

    private void applyLayoutManager() {
        if (SettingsManager.VIEW_GRID.equals(settings.getViewMode())) {
            rvNotes.setLayoutManager(new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));
        } else {
            rvNotes.setLayoutManager(new LinearLayoutManager(this));
        }
        if (toolbarMenu != null) {
            MenuItem toggle = toolbarMenu.findItem(R.id.action_toggle_view);
            if (toggle != null) {
                toggle.setIcon(SettingsManager.VIEW_GRID.equals(settings.getViewMode())
                        ? R.drawable.ic_list : R.drawable.ic_grid);
            }
        }
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        NavigationView navView = findViewById(R.id.nav_view);
        navView.setNavigationItemSelectedListener(item -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            int id = item.getItemId();
            filterFolderId = null;
            filterCategoryId = null;
            contextLabelText = "";

            if (id == R.id.nav_all_notes) { currentFilter = NoteRepository.FILTER_ALL; loadData(); }
            else if (id == R.id.nav_pinned) { currentFilter = NoteRepository.FILTER_PINNED; loadData(); }
            else if (id == R.id.nav_favorites) { currentFilter = NoteRepository.FILTER_FAVORITES; loadData(); }
            else if (id == R.id.nav_archive) { currentFilter = NoteRepository.FILTER_ARCHIVE; loadData(); }
            else if (id == R.id.nav_trash) { currentFilter = NoteRepository.FILTER_TRASH; loadData(); }
            else if (id == R.id.nav_todo) startActivity(new Intent(this, TodoActivity.class));
            else if (id == R.id.nav_reminders) startActivity(new Intent(this, RemindersActivity.class));
            else if (id == R.id.nav_voice) startActivity(new Intent(this, VoiceNotesActivity.class));
            else if (id == R.id.nav_folders) startActivity(new Intent(this, FoldersActivity.class));
            else if (id == R.id.nav_backup) {
                Intent i = new Intent(this, SettingsActivity.class);
                i.putExtra(SettingsActivity.EXTRA_SCROLL_BACKUP, true);
                startActivity(i);
            }
            else if (id == R.id.nav_settings) startActivity(new Intent(this, SettingsActivity.class));
            else if (id == R.id.nav_tutorial) {
                Intent i = new Intent(this, OnboardingActivity.class);
                i.putExtra(OnboardingActivity.EXTRA_REPLAY, true);
                startActivity(i);
            }
            else if (id == R.id.nav_about) showAboutDialog();
            return true;
        });

        findViewById(R.id.search_bar_card).setOnClickListener(v ->
                startActivity(new Intent(this, SearchActivity.class)));

        findViewById(R.id.stat_card_all).setOnClickListener(v -> { currentFilter = NoteRepository.FILTER_ALL; clearSubFilter(); });
        findViewById(R.id.stat_card_pinned).setOnClickListener(v -> { currentFilter = NoteRepository.FILTER_PINNED; clearSubFilter(); });
        findViewById(R.id.stat_card_fav).setOnClickListener(v -> { currentFilter = NoteRepository.FILTER_FAVORITES; clearSubFilter(); });
        findViewById(R.id.stat_card_folders).setOnClickListener(v -> startActivity(new Intent(this, FoldersActivity.class)));

        findViewById(R.id.btn_clear_context).setOnClickListener(v -> {
            currentFilter = NoteRepository.FILTER_ALL;
            clearSubFilter();
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_all) currentFilter = NoteRepository.FILTER_ALL;
            else if (id == R.id.chip_pinned) currentFilter = NoteRepository.FILTER_PINNED;
            else if (id == R.id.chip_favorites) currentFilter = NoteRepository.FILTER_FAVORITES;
            else if (id == R.id.chip_checklists) currentFilter = NoteRepository.FILTER_CHECKLISTS;
            else if (id == R.id.chip_voice) currentFilter = NoteRepository.FILTER_VOICE;
            else if (id == R.id.chip_locked) currentFilter = NoteRepository.FILTER_LOCKED;
            loadData();
        });

        swipeRefresh.setOnRefreshListener(() -> {
            loadData();
            swipeRefresh.setRefreshing(false);
        });

        fabCreate.setOnClickListener(v -> openEditor(-1, false, false));
        fabCreate.setOnLongClickListener(v -> {
            toggleSpeedDial();
            return true;
        });
        findViewById(R.id.fab_checklist_note).setOnClickListener(v -> {
            closeSpeedDial();
            openEditor(-1, true, false);
        });
        findViewById(R.id.fab_voice_note).setOnClickListener(v -> {
            closeSpeedDial();
            openEditor(-1, false, true);
        });
        findViewById(R.id.btn_empty_create).setOnClickListener(v -> openEditor(-1, false, false));
    }

    private void toggleSpeedDial() {
        speedDialOpen = !speedDialOpen;
        fabMenu.setVisibility(speedDialOpen ? View.VISIBLE : View.GONE);
    }

    private void closeSpeedDial() {
        speedDialOpen = false;
        fabMenu.setVisibility(View.GONE);
    }

    private void clearSubFilter() {
        filterFolderId = null;
        filterCategoryId = null;
        contextLabelText = "";
        loadData();
    }

    private void loadData() {
        NoteStats stats = repo.getStats();
        tvStatTotal.setText(String.valueOf(stats.totalActive));
        tvStatPinned.setText(String.valueOf(stats.pinned));
        tvStatFav.setText(String.valueOf(stats.favorites));
        tvStatFolders.setText(String.valueOf(stats.folders));
        tvStatWords.setText(String.valueOf(stats.totalWords));
        tvStatsPill.setText(stats.totalActive + (stats.totalActive == 1 ? " note" : " notes"));

        String title;
        switch (currentFilter) {
            case NoteRepository.FILTER_PINNED: title = getString(R.string.nav_pinned); break;
            case NoteRepository.FILTER_FAVORITES: title = getString(R.string.nav_favorites); break;
            case NoteRepository.FILTER_ARCHIVE: title = getString(R.string.nav_archive); break;
            case NoteRepository.FILTER_TRASH: title = getString(R.string.nav_trash); break;
            case NoteRepository.FILTER_CHECKLISTS: title = "Checklists"; break;
            case NoteRepository.FILTER_LOCKED: title = "Locked Notes"; break;
            case NoteRepository.FILTER_VOICE: title = "Voice Notes"; break;
            default: title = getString(R.string.app_name); break;
        }
        toolbar.setTitle(title);

        if (toolbarMenu != null) {
            MenuItem emptyTrash = toolbarMenu.findItem(R.id.action_empty_trash);
            if (emptyTrash != null) emptyTrash.setVisible(currentFilter == NoteRepository.FILTER_TRASH);
        }

        if (!contextLabelText.isEmpty() || currentFilter == NoteRepository.FILTER_ARCHIVE || currentFilter == NoteRepository.FILTER_TRASH) {
            contextBanner.setVisibility(View.VISIBLE);
            tvContextLabel.setText(!contextLabelText.isEmpty() ? contextLabelText
                    : (currentFilter == NoteRepository.FILTER_ARCHIVE ? "Viewing Archived Notes" : "Viewing Trash (deleted notes)"));
        } else {
            contextBanner.setVisibility(View.GONE);
        }

        adapter.setPreferences(settings.isHideLockedPreview(), settings.isHighContrastCards());
        List<Note> list = repo.getNotes(currentFilter, settings.getSortOption(), filterFolderId, filterCategoryId);
        adapter.setItems(list);

        if (list.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rvNotes.setVisibility(View.GONE);
            switch (currentFilter) {
                case NoteRepository.FILTER_PINNED: tvEmptyTitle.setText(R.string.empty_pinned_title); tvEmptyDesc.setText("Long-press any note or tap Pin in the editor."); break;
                case NoteRepository.FILTER_FAVORITES: tvEmptyTitle.setText(R.string.empty_favorites_title); tvEmptyDesc.setText("Star notes you revisit often."); break;
                case NoteRepository.FILTER_ARCHIVE: tvEmptyTitle.setText(R.string.empty_archive_title); tvEmptyDesc.setText("Archived notes appear safely here."); break;
                case NoteRepository.FILTER_TRASH: tvEmptyTitle.setText(R.string.empty_trash_title); tvEmptyDesc.setText("Deleted notes wait here until you restore or empty Trash."); break;
                default: tvEmptyTitle.setText(R.string.empty_notes_title); tvEmptyDesc.setText(R.string.empty_notes_desc); break;
            }
        } else {
            emptyState.setVisibility(View.GONE);
            rvNotes.setVisibility(View.VISIBLE);
        }
    }

    private void openEditor(long noteId, boolean startChecklist, boolean startVoice) {
        Intent i = new Intent(this, NoteEditorActivity.class);
        if (noteId > 0) i.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, noteId);
        if (filterFolderId != null && filterFolderId > 0) i.putExtra(NoteEditorActivity.EXTRA_FOLDER_ID, filterFolderId);
        if (filterCategoryId != null && filterCategoryId > 0) i.putExtra(NoteEditorActivity.EXTRA_CATEGORY_ID, filterCategoryId);
        i.putExtra(NoteEditorActivity.EXTRA_START_CHECKLIST, startChecklist);
        i.putExtra(NoteEditorActivity.EXTRA_START_VOICE, startVoice);
        startActivity(i);
    }

    @Override
    public void onNoteClick(Note note) {
        closeSpeedDial();
        if (note.isLocked() && security.hasPin()) {
            pendingUnlockNote = note;
            Intent lockIntent = new Intent(this, LockActivity.class);
            lockIntent.putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_VERIFY_NOTE);
            unlockNoteLauncher.launch(lockIntent);
        } else {
            openEditor(note.getId(), false, false);
        }
    }

    @Override
    public void onNoteLongClick(Note note, View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        if (note.isTrashed()) {
            popup.getMenu().add(0, 1, 0, "Restore Note");
            popup.getMenu().add(0, 2, 1, "Delete Permanently");
        } else {
            popup.getMenu().add(0, 3, 0, note.isPinned() ? "Unpin" : "Pin to Top");
            popup.getMenu().add(0, 4, 1, note.isFavorite() ? "Remove Favorite" : "Add to Favorites");
            popup.getMenu().add(0, 5, 2, "Move to Folder");
            popup.getMenu().add(0, 6, 3, "Change Color");
            popup.getMenu().add(0, 7, 4, note.isArchived() ? "Unarchive" : "Archive");
            popup.getMenu().add(0, 8, 5, "Share Text");
            popup.getMenu().add(0, 9, 6, "Move to Trash");
        }
        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: repo.updateNoteFlag(note.getId(), "is_trashed", 0); Toast.makeText(this, "Note restored", Toast.LENGTH_SHORT).show(); loadData(); break;
                case 2: confirmDeleteForever(note); break;
                case 3: repo.updateNoteFlag(note.getId(), "is_pinned", note.isPinned() ? 0 : 1); loadData(); break;
                case 4: repo.updateNoteFlag(note.getId(), "is_favorite", note.isFavorite() ? 0 : 1); loadData(); break;
                case 5: showMoveFolderDialog(note); break;
                case 6: showColorDialog(note); break;
                case 7: repo.updateNoteFlag(note.getId(), "is_archived", note.isArchived() ? 0 : 1); loadData(); break;
                case 8:
                    Note full = repo.getNoteById(note.getId(), false);
                    if (full != null && !full.isLocked()) {
                        ExportImportManager.shareText(this, full.getDisplayTitle(),
                                ExportImportManager.noteToPlainText(full, repo.getChecklistForNote(full.getId())));
                    } else Toast.makeText(this, "Unlock note first to share.", Toast.LENGTH_SHORT).show();
                    break;
                case 9:
                    if (settings.isConfirmDeleteEnabled()) {
                        new AlertDialog.Builder(this)
                                .setTitle("Move to Trash?")
                                .setMessage("\"" + note.getDisplayTitle() + "\" can be restored anytime from Trash.")
                                .setPositiveButton("Move to Trash", (d, w) -> {
                                    repo.updateNoteFlag(note.getId(), "is_trashed", 1);
                                    loadData();
                                })
                                .setNegativeButton("Cancel", null).show();
                    } else {
                        repo.updateNoteFlag(note.getId(), "is_trashed", 1);
                        loadData();
                    }
                    break;
            }
            return true;
        });
        popup.show();
    }

    private void confirmDeleteForever(Note note) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Forever?")
                .setMessage("This will permanently remove \"" + note.getDisplayTitle() + "\". This action cannot be undone.")
                .setPositiveButton("Delete", (d, w) -> {
                    repo.deleteNotePermanently(note.getId());
                    loadData();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void showMoveFolderDialog(Note note) {
        List<Folder> folders = repo.getAllFolders(null, true);
        String[] labels = new String[folders.size() + 1];
        labels[0] = "No Folder";
        for (int i = 0; i < folders.size(); i++) labels[i + 1] = folders.get(i).getName();
        new AlertDialog.Builder(this)
                .setTitle("Move to Folder")
                .setItems(labels, (d, which) -> {
                    repo.moveNoteToFolder(note.getId(), which == 0 ? null : folders.get(which - 1).getId());
                    loadData();
                }).show();
    }

    private void showColorDialog(Note note) {
        String[] labels = new String[NoteColorPalette.ITEMS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = NoteColorPalette.ITEMS[i].label;
        new AlertDialog.Builder(this)
                .setTitle("Choose Note Color")
                .setItems(labels, (d, which) -> {
                    repo.updateNoteColor(note.getId(), NoteColorPalette.ITEMS[which].key);
                    loadData();
                }).show();
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Avengers Notepad v1.0.0")
                .setMessage("Developed by Cartoon.inc 🇮🇳\n\nPackage: com.cartooninc.avengersnotepad\n\n"
                        + getString(R.string.privacy_offline_note) + "\n\n"
                        + getString(R.string.original_artwork_note))
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        toolbarMenu = menu;
        applyLayoutManager();
        MenuItem emptyTrash = menu.findItem(R.id.action_empty_trash);
        if (emptyTrash != null) emptyTrash.setVisible(currentFilter == NoteRepository.FILTER_TRASH);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_search) startActivity(new Intent(this, SearchActivity.class));
        else if (id == R.id.action_toggle_view) {
            String next = SettingsManager.VIEW_GRID.equals(settings.getViewMode())
                    ? SettingsManager.VIEW_LIST : SettingsManager.VIEW_GRID;
            settings.setViewMode(next);
            applyLayoutManager();
        }
        else if (id == R.id.sort_updated) { settings.setSortOption(SortOption.UPDATED_DESC); loadData(); }
        else if (id == R.id.sort_created) { settings.setSortOption(SortOption.CREATED_DESC); loadData(); }
        else if (id == R.id.sort_alpha) { settings.setSortOption(SortOption.ALPHA_ASC); loadData(); }
        else if (id == R.id.sort_favorites) { settings.setSortOption(SortOption.FAVORITES_FIRST); loadData(); }
        else if (id == R.id.sort_pinned) { settings.setSortOption(SortOption.PINNED_FIRST); loadData(); }
        else if (id == R.id.action_empty_trash) {
            new AlertDialog.Builder(this)
                    .setTitle("Empty Trash?")
                    .setMessage("Permanently delete all notes inside Trash? This cannot be undone.")
                    .setPositiveButton("Empty Trash", (d, w) -> {
                        int count = repo.emptyTrash();
                        Toast.makeText(this, "Deleted " + count + " notes", Toast.LENGTH_SHORT).show();
                        loadData();
                    })
                    .setNegativeButton("Cancel", null).show();
        }
        else if (id == R.id.action_settings) startActivity(new Intent(this, SettingsActivity.class));
        else return super.onOptionsItemSelected(item);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else if (speedDialOpen) {
            closeSpeedDial();
        } else {
            super.onBackPressed();
        }
    }
}
