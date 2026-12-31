package com.cartooninc.avengersnotepad.ui.main;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.NoteAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Folder;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.model.SortOption;
import com.cartooninc.avengersnotepad.ui.calendar.CalendarNotesActivity;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.ui.folders.FoldersActivity;
import com.cartooninc.avengersnotepad.ui.onboarding.OnboardingActivity;
import com.cartooninc.avengersnotepad.ui.reminders.RemindersActivity;
import com.cartooninc.avengersnotepad.ui.search.SearchActivity;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
import com.cartooninc.avengersnotepad.ui.settings.SettingsActivity;
import com.cartooninc.avengersnotepad.ui.templates.TemplatesActivity;
import com.cartooninc.avengersnotepad.ui.todo.TodoActivity;
import com.cartooninc.avengersnotepad.ui.voice.VoiceNotesActivity;
import com.cartooninc.avengersnotepad.util.AnimationHelper;
import com.cartooninc.avengersnotepad.util.ExportImportManager;
import com.cartooninc.avengersnotepad.util.FileUtils;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;

import java.io.File;
import java.util.Calendar;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity implements NoteAdapter.Listener {
    public static final String EXTRA_FILTER_FOLDER_ID = "filter_folder_id";
    public static final String EXTRA_FILTER_FOLDER_NAME = "filter_folder_name";
    public static final String EXTRA_FILTER_CATEGORY_ID = "filter_category_id";
    public static final String EXTRA_FILTER_CATEGORY_NAME = "filter_category_name";

    private DrawerLayout drawerLayout;
    private MaterialToolbar toolbar;
    private RecyclerView rvNotes;
    private View emptyState, contextBanner, bulkBar, fabMenu, fabBackdrop;
    private ImageButton fabCreate, btnToggleViewInline;
    private TextView tvNotesHeading, tvGreetingMini, tvEmptyTitle, tvEmptyDesc, tvContextLabel, tvBulkCount;
    private Menu toolbarMenu;

    private NoteRepository repo;
    private SettingsManager settings;
    private SecurityManager security;
    private NoteAdapter adapter;

    private int currentFilter = NoteRepository.FILTER_ALL;
    private Long filterFolderId = null;
    private Long filterCategoryId = null;
    private String contextLabelText = "";
    private boolean fabMenuOpen = false;
    private Note pendingUnlockNote = null;

    private int[] tabIds = {R.id.tab_all, R.id.tab_recent, R.id.tab_lists, R.id.tab_pinned, R.id.tab_favs, R.id.tab_journal, R.id.tab_locked};
    private int[] tabIconIds = {R.id.tab_all_icon, R.id.tab_recent_icon, R.id.tab_lists_icon, R.id.tab_pinned_icon, R.id.tab_favs_icon, R.id.tab_journal_icon, R.id.tab_locked_icon};
    private int[] tabLblIds = {R.id.tab_all_lbl, R.id.tab_recent_lbl, R.id.tab_lists_lbl, R.id.tab_pinned_lbl, R.id.tab_favs_lbl, R.id.tab_journal_lbl, R.id.tab_locked_lbl};
    private int[] tabFilters = {NoteRepository.FILTER_ALL, NoteRepository.FILTER_RECENT_OPENED, NoteRepository.FILTER_CHECKLISTS,
            NoteRepository.FILTER_PINNED, NoteRepository.FILTER_FAVORITES, NoteRepository.FILTER_JOURNAL, NoteRepository.FILTER_LOCKED};

    private final ActivityResultLauncher<Intent> unlockNoteLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && pendingUnlockNote != null) {
                    openEditor(pendingUnlockNote.getId(), false, false, false);
                }
                pendingUnlockNote = null;
            }
    );

    private final ActivityResultLauncher<Intent> importFileLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    importPickedFile(result.getData().getData());
                }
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
        AnimationHelper.popIn(fabCreate);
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

        bulkBar = findViewById(R.id.bulk_bar);
        tvBulkCount = findViewById(R.id.tv_bulk_count);
        fabMenu = findViewById(R.id.fab_menu);
        fabBackdrop = findViewById(R.id.fab_backdrop);
        fabCreate = findViewById(R.id.fab_create);
        btnToggleViewInline = findViewById(R.id.btn_toggle_view_inline);

        rvNotes = findViewById(R.id.rv_notes);
        emptyState = findViewById(R.id.empty_state);
        tvNotesHeading = findViewById(R.id.tv_notes_heading);
        tvGreetingMini = findViewById(R.id.tv_greeting_mini);
        tvEmptyTitle = findViewById(R.id.tv_empty_title);
        tvEmptyDesc = findViewById(R.id.tv_empty_desc);
        contextBanner = findViewById(R.id.context_banner);
        tvContextLabel = findViewById(R.id.tv_context_label);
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
        boolean isGrid = SettingsManager.VIEW_GRID.equals(settings.getViewMode());
        if (isGrid) {
            rvNotes.setLayoutManager(new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));
        } else {
            rvNotes.setLayoutManager(new LinearLayoutManager(this));
        }
        btnToggleViewInline.setImageResource(isGrid ? R.drawable.ic_list : R.drawable.ic_grid);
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
            else if (id == R.id.nav_recent) { currentFilter = NoteRepository.FILTER_RECENT_OPENED; loadData(); }
            else if (id == R.id.nav_pinned) { currentFilter = NoteRepository.FILTER_PINNED; loadData(); }
            else if (id == R.id.nav_favorites) { currentFilter = NoteRepository.FILTER_FAVORITES; loadData(); }
            else if (id == R.id.nav_journal) { currentFilter = NoteRepository.FILTER_JOURNAL; loadData(); }
            else if (id == R.id.nav_calendar) startActivity(new Intent(this, CalendarNotesActivity.class));
            else if (id == R.id.nav_templates) startActivity(new Intent(this, TemplatesActivity.class));
            else if (id == R.id.nav_todo) startActivity(new Intent(this, TodoActivity.class));
            else if (id == R.id.nav_reminders) startActivity(new Intent(this, RemindersActivity.class));
            else if (id == R.id.nav_voice) startActivity(new Intent(this, VoiceNotesActivity.class));
            else if (id == R.id.nav_folders) startActivity(new Intent(this, FoldersActivity.class));
            else if (id == R.id.nav_archive) { currentFilter = NoteRepository.FILTER_ARCHIVE; loadData(); }
            else if (id == R.id.nav_trash) { currentFilter = NoteRepository.FILTER_TRASH; loadData(); }
            else if (id == R.id.nav_backup) startActivity(new Intent(this, SettingsActivity.class));
            else if (id == R.id.nav_settings) startActivity(new Intent(this, SettingsActivity.class));
            else if (id == R.id.nav_tutorial) {
                Intent i = new Intent(this, OnboardingActivity.class);
                i.putExtra(OnboardingActivity.EXTRA_REPLAY, true);
                startActivity(i);
            }
            else if (id == R.id.nav_about_web) openExternalUrl(getString(R.string.url_website_about));
            else if (id == R.id.nav_privacy_web) openExternalUrl(getString(R.string.url_website_privacy));
            else if (id == R.id.nav_terms_web) openExternalUrl(getString(R.string.url_website_terms));
            return true;
        });

        findViewById(R.id.search_bar_card).setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));

        btnToggleViewInline.setOnClickListener(v -> {
            AnimationHelper.pulseTap(v);
            settings.setViewMode(SettingsManager.VIEW_GRID.equals(settings.getViewMode())
                    ? SettingsManager.VIEW_LIST : SettingsManager.VIEW_GRID);
            applyLayoutManager();
        });

        // Icon Filter Tiles
        for (int i = 0; i < tabIds.length; i++) {
            final int filter = tabFilters[i];
            findViewById(tabIds[i]).setOnClickListener(v -> {
                AnimationHelper.pulseTap(v);
                currentFilter = filter;
                filterFolderId = null;
                filterCategoryId = null;
                contextLabelText = "";
                loadData();
            });
        }

        findViewById(R.id.btn_clear_context).setOnClickListener(v -> {
            currentFilter = NoteRepository.FILTER_ALL;
            filterFolderId = null;
            filterCategoryId = null;
            contextLabelText = "";
            loadData();
        });

        // Single prominent Plus (+) FAB -> 5-item Liquid Glass action menu
        fabCreate.setOnClickListener(v -> toggleFabMenu());
        fabBackdrop.setOnClickListener(v -> closeFabMenu());

        findViewById(R.id.fab_opt_new_note).setOnClickListener(v -> {
            closeFabMenu();
            openEditor(-1, false, false, false);
        });
        findViewById(R.id.fab_opt_quick_note).setOnClickListener(v -> {
            closeFabMenu();
            Intent i = new Intent(this, NoteEditorActivity.class);
            i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_COLOR, "violet");
            startActivity(i);
        });
        findViewById(R.id.fab_opt_checklist).setOnClickListener(v -> {
            closeFabMenu();
            openEditor(-1, true, false, false);
        });
        findViewById(R.id.fab_opt_voice).setOnClickListener(v -> {
            closeFabMenu();
            openEditor(-1, false, true, false);
        });
        findViewById(R.id.fab_opt_import).setOnClickListener(v -> {
            closeFabMenu();
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            importFileLauncher.launch(i);
        });

        setupBulkBar();
    }

    private void toggleFabMenu() {
        if (fabMenuOpen) closeFabMenu();
        else {
            fabMenuOpen = true;
            fabBackdrop.setVisibility(View.VISIBLE);
            AnimationHelper.popIn(fabMenu);
            AnimationHelper.rotateView(fabCreate, 45f);
        }
    }

    private void closeFabMenu() {
        if (!fabMenuOpen) return;
        fabMenuOpen = false;
        fabBackdrop.setVisibility(View.GONE);
        AnimationHelper.popOut(fabMenu, null);
        AnimationHelper.rotateView(fabCreate, 0f);
    }

    private void importPickedFile(Uri uri) {
        try {
            String name = FileUtils.getDisplayName(this, uri);
            String lower = name.toLowerCase();
            if (lower.endsWith(".json")) {
                String raw = FileUtils.readTextFromUri(this, uri);
                ExportImportManager.RestoreResult res = ExportImportManager.restoreFromBackupJson(repo, raw, true);
                new AlertDialog.Builder(this)
                        .setTitle("Backup Import Complete")
                        .setMessage("Imported: " + res.imported + "\nSkipped duplicates: " + res.skippedDuplicates + "\nFailed: " + res.failed)
                        .setPositiveButton("OK", null).show();
                loadData();
            } else if (lower.endsWith(".txt") || lower.endsWith(".md")) {
                String text = FileUtils.readTextFromUri(this, uri);
                Note n = new Note();
                n.setTitle(name.replaceFirst("\\.[^.]+$", ""));
                n.setContent(text);
                n.setContentHtml(text.replace("\n", "<br>"));
                long id = repo.saveNote(n, false, "import");
                loadData();
                openEditor(id, false, false, false);
            } else {
                // Attach binary file (PDF/Image/DOCX) safely to a new note
                try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
                catch (Exception ignored) {}
                Note n = new Note();
                n.setTitle(name);
                n.setContent("Imported file attachment: " + name);
                n.setContentHtml("Imported file attachment: " + name);
                long id = repo.saveNote(n, false, "import");
                com.cartooninc.avengersnotepad.model.Attachment att = new com.cartooninc.avengersnotepad.model.Attachment();
                att.setNoteId(id);
                att.setDisplayName(name);
                att.setUriOrPath(uri.toString());
                String mime = FileUtils.getMimeType(this, uri, name);
                att.setMimeType(mime);
                att.setFileSize(FileUtils.getFileSize(this, uri));
                att.setType(FileUtils.resolveAttachmentType(mime, name));
                repo.saveAttachment(att);
                loadData();
                openEditor(id, false, false, false);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Could not import file: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void updateTabSelection() {
        for (int i = 0; i < tabIds.length; i++) {
            boolean selected = (tabFilters[i] == currentFilter) && filterFolderId == null && filterCategoryId == null;
            View tile = findViewById(tabIds[i]);
            ImageView icon = findViewById(tabIconIds[i]);
            TextView lbl = findViewById(tabLblIds[i]);
            tile.setBackgroundResource(selected ? R.drawable.bg_tab_selected : R.drawable.bg_tab_unselected);
            int fg = ContextCompat.getColor(this, selected ? R.color.white : R.color.text_primary);
            icon.setColorFilter(fg);
            lbl.setTextColor(fg);
            lbl.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
    }

    private void setupBulkBar() {
        findViewById(R.id.btn_bulk_close).setOnClickListener(v -> exitSelectionMode());
        findViewById(R.id.btn_bulk_pin).setOnClickListener(v -> {
            repo.bulkUpdateFlag(adapter.getSelectedIds(), "is_pinned", 1);
            exitSelectionMode();
            loadData();
            Toast.makeText(this, "Pinned selected notes", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btn_bulk_folder).setOnClickListener(v -> {
            Set<Long> ids = adapter.getSelectedIds();
            List<Folder> folders = repo.getAllFolders(null, true);
            String[] labels = new String[folders.size() + 1];
            labels[0] = "No Folder";
            for (int i = 0; i < folders.size(); i++) labels[i + 1] = folders.get(i).getName();
            new AlertDialog.Builder(this).setTitle("Move " + ids.size() + " Notes")
                    .setItems(labels, (d, which) -> {
                        repo.bulkMoveToFolder(ids, which == 0 ? null : folders.get(which - 1).getId());
                        exitSelectionMode();
                        loadData();
                    }).show();
        });
        findViewById(R.id.btn_bulk_export).setOnClickListener(v -> {
            try {
                File f = ExportImportManager.exportMultipleNotesToTxt(this, adapter.getSelectedNotes(), repo);
                ExportImportManager.shareFile(this, f, "text/plain", "Export selected notes");
            } catch (Exception e) {
                Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.btn_bulk_trash).setOnClickListener(v -> {
            Set<Long> ids = adapter.getSelectedIds();
            new AlertDialog.Builder(this)
                    .setTitle("Move " + ids.size() + " Notes to Trash?")
                    .setMessage("You can restore them anytime from Trash.")
                    .setPositiveButton("Move to Trash", (d, w) -> {
                        repo.bulkUpdateFlag(ids, "is_trashed", 1);
                        exitSelectionMode();
                        loadData();
                    }).setNegativeButton("Cancel", null).show();
        });
        findViewById(R.id.btn_bulk_more).setOnClickListener(v -> {
            PopupMenu pm = new PopupMenu(this, v);
            pm.getMenu().add(0, 1, 0, "Select All");
            pm.getMenu().add(0, 2, 1, "Add to Favorites");
            pm.getMenu().add(0, 3, 2, "Archive Selected");
            pm.getMenu().add(0, 4, 3, "Set Color");
            pm.setOnMenuItemClickListener(item -> {
                Set<Long> ids = adapter.getSelectedIds();
                if (item.getItemId() == 1) { adapter.selectAll(); updateBulkBar(); }
                else if (item.getItemId() == 2) { repo.bulkUpdateFlag(ids, "is_favorite", 1); exitSelectionMode(); loadData(); }
                else if (item.getItemId() == 3) { repo.bulkUpdateFlag(ids, "is_archived", 1); exitSelectionMode(); loadData(); }
                else if (item.getItemId() == 4) {
                    String[] labels = new String[NoteColorPalette.ITEMS.length];
                    for (int i = 0; i < labels.length; i++) labels[i] = NoteColorPalette.ITEMS[i].label;
                    new AlertDialog.Builder(this).setTitle("Color for Selected Notes")
                            .setItems(labels, (d, w) -> {
                                repo.bulkUpdateColor(ids, NoteColorPalette.ITEMS[w].key);
                                exitSelectionMode();
                                loadData();
                            }).show();
                }
                return true;
            });
            pm.show();
        });
    }

    private void updateBulkBar() {
        if (adapter.isSelectionMode()) {
            bulkBar.setVisibility(View.VISIBLE);
            tvBulkCount.setText(adapter.getSelectedIds().size() + " selected");
        } else {
            bulkBar.setVisibility(View.GONE);
        }
    }

    private void exitSelectionMode() {
        adapter.clearSelection();
        bulkBar.setVisibility(View.GONE);
    }

    private void openExternalUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "No browser available to open link.", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadData() {
        updateTabSelection();

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String name = settings.getUserDisplayName();
        if (!name.isEmpty()) tvGreetingMini.setText("Hi, " + name);
        else tvGreetingMini.setText(hour < 12 ? "Morning" : (hour < 17 ? "Afternoon" : "Evening"));

        String title;
        switch (currentFilter) {
            case NoteRepository.FILTER_RECENT_OPENED: title = "Recently Opened"; break;
            case NoteRepository.FILTER_PINNED: title = getString(R.string.nav_pinned); break;
            case NoteRepository.FILTER_FAVORITES: title = getString(R.string.nav_favorites); break;
            case NoteRepository.FILTER_JOURNAL: title = "Journal & Diary"; break;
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
        tvNotesHeading.setText("My Notes (" + list.size() + ")");

        if (list.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rvNotes.setVisibility(View.GONE);
            switch (currentFilter) {
                case NoteRepository.FILTER_PINNED: tvEmptyTitle.setText(R.string.empty_pinned_title); tvEmptyDesc.setText("Pin important notes to keep them on top."); break;
                case NoteRepository.FILTER_FAVORITES: tvEmptyTitle.setText(R.string.empty_favorites_title); tvEmptyDesc.setText("Star notes you revisit often."); break;
                case NoteRepository.FILTER_ARCHIVE: tvEmptyTitle.setText(R.string.empty_archive_title); tvEmptyDesc.setText("Archived notes stay safely here."); break;
                case NoteRepository.FILTER_TRASH: tvEmptyTitle.setText(R.string.empty_trash_title); tvEmptyDesc.setText("Deleted notes wait here until restored or emptied."); break;
                default: tvEmptyTitle.setText(R.string.empty_notes_title); tvEmptyDesc.setText("Tap the + button to create a note, checklist, voice memo, or import a file."); break;
            }
        } else {
            emptyState.setVisibility(View.GONE);
            rvNotes.setVisibility(View.VISIBLE);
        }
    }

    private void openEditor(long noteId, boolean startChecklist, boolean startVoice, boolean startCamera) {
        Intent i = new Intent(this, NoteEditorActivity.class);
        if (noteId > 0) i.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, noteId);
        if (filterFolderId != null && filterFolderId > 0) i.putExtra(NoteEditorActivity.EXTRA_FOLDER_ID, filterFolderId);
        if (filterCategoryId != null && filterCategoryId > 0) i.putExtra(NoteEditorActivity.EXTRA_CATEGORY_ID, filterCategoryId);
        i.putExtra(NoteEditorActivity.EXTRA_START_CHECKLIST, startChecklist);
        i.putExtra(NoteEditorActivity.EXTRA_START_VOICE, startVoice);
        i.putExtra(NoteEditorActivity.EXTRA_START_CAMERA, startCamera);
        startActivity(i);
    }

    @Override
    public void onNoteClick(Note note) {
        if (adapter.isSelectionMode()) {
            adapter.toggleSelection(note.getId());
            updateBulkBar();
            return;
        }
        if (note.isLocked() && security.hasPin()) {
            pendingUnlockNote = note;
            Intent lockIntent = new Intent(this, LockActivity.class);
            lockIntent.putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_VERIFY_NOTE);
            unlockNoteLauncher.launch(lockIntent);
        } else {
            openEditor(note.getId(), false, false, false);
        }
    }

    @Override
    public void onNoteLongClick(Note note, View anchor) {
        if (adapter.isSelectionMode()) {
            adapter.toggleSelection(note.getId());
            updateBulkBar();
            return;
        }
        PopupMenu popup = new PopupMenu(this, anchor);
        if (note.isTrashed()) {
            popup.getMenu().add(0, 1, 0, "Restore Note");
            popup.getMenu().add(0, 2, 1, "Delete Permanently");
        } else {
            popup.getMenu().add(0, 10, 0, "Select Multiple");
            popup.getMenu().add(0, 3, 1, note.isPinned() ? "Unpin" : "Pin to Top");
            popup.getMenu().add(0, 4, 2, note.isFavorite() ? "Remove Favorite" : "Add to Favorites");
            popup.getMenu().add(0, 11, 3, "Duplicate Note");
            popup.getMenu().add(0, 5, 4, "Move to Folder");
            popup.getMenu().add(0, 6, 5, "Change Color");
            popup.getMenu().add(0, 7, 6, note.isArchived() ? "Unarchive" : "Archive");
            popup.getMenu().add(0, 8, 7, "Share Text");
            popup.getMenu().add(0, 9, 8, "Move to Trash");
        }
        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 10: adapter.startSelection(note.getId()); updateBulkBar(); break;
                case 11:
                    if (!note.isLocked()) {
                        repo.duplicateNote(note.getId());
                        Toast.makeText(this, "Note duplicated", Toast.LENGTH_SHORT).show();
                        loadData();
                    } else Toast.makeText(this, "Unlock note first to duplicate.", Toast.LENGTH_SHORT).show();
                    break;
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
                                .setPositiveButton("Move to Trash", (d, w) -> { repo.updateNoteFlag(note.getId(), "is_trashed", 1); loadData(); })
                                .setNegativeButton("Cancel", null).show();
                    } else { repo.updateNoteFlag(note.getId(), "is_trashed", 1); loadData(); }
                    break;
            }
            return true;
        });
        popup.show();
    }

    private void confirmDeleteForever(Note note) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Forever?")
                .setMessage("Permanently remove \"" + note.getDisplayTitle() + "\"? This cannot be undone.")
                .setPositiveButton("Delete", (d, w) -> { repo.deleteNotePermanently(note.getId()); loadData(); })
                .setNegativeButton("Cancel", null).show();
    }

    private void showMoveFolderDialog(Note note) {
        List<Folder> folders = repo.getAllFolders(null, true);
        String[] labels = new String[folders.size() + 1];
        labels[0] = "No Folder";
        for (int i = 0; i < folders.size(); i++) labels[i + 1] = folders.get(i).getName();
        new AlertDialog.Builder(this).setTitle("Move to Folder")
                .setItems(labels, (d, which) -> {
                    repo.moveNoteToFolder(note.getId(), which == 0 ? null : folders.get(which - 1).getId());
                    loadData();
                }).show();
    }

    private void showColorDialog(Note note) {
        String[] labels = new String[NoteColorPalette.ITEMS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = NoteColorPalette.ITEMS[i].label;
        new AlertDialog.Builder(this).setTitle("Choose Note Color")
                .setItems(labels, (d, which) -> {
                    repo.updateNoteColor(note.getId(), NoteColorPalette.ITEMS[which].key);
                    loadData();
                }).show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        toolbarMenu = menu;
        MenuItem emptyTrash = menu.findItem(R.id.action_empty_trash);
        if (emptyTrash != null) emptyTrash.setVisible(currentFilter == NoteRepository.FILTER_TRASH);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_search) startActivity(new Intent(this, SearchActivity.class));
        else if (id == R.id.action_reminders) startActivity(new Intent(this, RemindersActivity.class));
        else if (id == R.id.sort_updated) { settings.setSortOption(SortOption.UPDATED_DESC); loadData(); }
        else if (id == R.id.sort_created) { settings.setSortOption(SortOption.CREATED_DESC); loadData(); }
        else if (id == R.id.sort_alpha) { settings.setSortOption(SortOption.ALPHA_ASC); loadData(); }
        else if (id == R.id.sort_favorites) { settings.setSortOption(SortOption.FAVORITES_FIRST); loadData(); }
        else if (id == R.id.sort_pinned) { settings.setSortOption(SortOption.PINNED_FIRST); loadData(); }
        else if (id == R.id.action_empty_trash) {
            new AlertDialog.Builder(this).setTitle("Empty Trash?")
                    .setMessage("Permanently delete all notes inside Trash? This cannot be undone.")
                    .setPositiveButton("Empty Trash", (d, w) -> {
                        int count = repo.emptyTrash();
                        Toast.makeText(this, "Deleted " + count + " notes", Toast.LENGTH_SHORT).show();
                        loadData();
                    }).setNegativeButton("Cancel", null).show();
        }
        else if (id == R.id.action_settings) startActivity(new Intent(this, SettingsActivity.class));
        else return super.onOptionsItemSelected(item);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (fabMenuOpen) { closeFabMenu(); }
        else if (adapter.isSelectionMode()) { exitSelectionMode(); }
        else if (drawerLayout.isDrawerOpen(GravityCompat.START)) { drawerLayout.closeDrawer(GravityCompat.START); }
        else { super.onBackPressed(); }
    }
}
