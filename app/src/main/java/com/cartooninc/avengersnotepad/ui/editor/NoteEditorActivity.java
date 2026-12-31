package com.cartooninc.avengersnotepad.ui.editor;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.AttachmentAdapter;
import com.cartooninc.avengersnotepad.adapter.ChecklistAdapter;
import com.cartooninc.avengersnotepad.adapter.HistoryAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Attachment;
import com.cartooninc.avengersnotepad.model.Category;
import com.cartooninc.avengersnotepad.model.ChecklistItem;
import com.cartooninc.avengersnotepad.model.Folder;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.model.NoteHistory;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.model.Tag;
import com.cartooninc.avengersnotepad.ui.security.LockActivity;
import com.cartooninc.avengersnotepad.util.AudioRecorderHelper;
import com.cartooninc.avengersnotepad.util.DateUtils;
import com.cartooninc.avengersnotepad.util.ExportImportManager;
import com.cartooninc.avengersnotepad.util.FileUtils;
import com.cartooninc.avengersnotepad.util.ReminderScheduler;
import com.cartooninc.avengersnotepad.util.RichTextHelper;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.TextStatsUtil;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.cartooninc.avengersnotepad.util.UndoRedoHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

public class NoteEditorActivity extends AppCompatActivity {
    public static final String EXTRA_NOTE_ID = "extra_note_id";
    public static final String EXTRA_FOLDER_ID = "extra_folder_id";
    public static final String EXTRA_CATEGORY_ID = "extra_category_id";
    public static final String EXTRA_START_CHECKLIST = "extra_start_checklist";
    public static final String EXTRA_START_VOICE = "extra_start_voice";
    public static final String EXTRA_START_CAMERA = "extra_start_camera";
    public static final String EXTRA_NOTE_DATE = "extra_note_date";
    public static final String EXTRA_TEMPLATE_TITLE = "extra_template_title";
    public static final String EXTRA_TEMPLATE_BODY = "extra_template_body";
    public static final String EXTRA_TEMPLATE_TYPE = "extra_template_type";
    public static final String EXTRA_TEMPLATE_COLOR = "extra_template_color";

    private static final String STATE_NOTE_ID = "state_note_id";
    private static final String STATE_TITLE = "state_title";
    private static final String STATE_HTML = "state_html";

    private File pendingCameraFile = null;
    private Uri pendingCameraUri = null;

    private NoteRepository repo;
    private SettingsManager settings;
    private SecurityManager security;
    private final UndoRedoHelper undoRedo = new UndoRedoHelper(60);
    private final AudioRecorderHelper audioHelper = new AudioRecorderHelper();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private Note note;
    private boolean dirty = false;
    private boolean suppressTextWatcher = false;
    private long playingAttId = -1;
    private float playbackSpeed = 1.0f;
    private static final float[] SPEEDS = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f};

    private MaterialToolbar toolbar;
    private View contentSurface, checklistSection, attachmentsSection, recorderPanel;
    private TextView tvSaveStatus, tvStats, tvChecklistProgress, tvRecTimer;
    private ProgressBar pbChecklist;
    private EditText etTitle, etBody;
    private Chip chipFolder, chipCategory, chipTags, chipReminder;
    private ImageButton btnRecPause;
    private RecyclerView rvChecklist, rvAttachments;
    private ChecklistAdapter checklistAdapter;
    private AttachmentAdapter attachmentAdapter;
    private Menu editorMenu;

    private final Runnable autosaveRunnable = () -> {
        if (dirty) saveNoteNow(true, "autosave");
    };
    private final Runnable recTimerRunnable = new Runnable() {
        @Override
        public void run() {
            if (audioHelper.isRecording()) {
                String label = audioHelper.isPaused() ? "Paused " : "Recording ";
                tvRecTimer.setText(label + DateUtils.formatDuration(audioHelper.getElapsedMs()));
                handler.postDelayed(this, 500);
            }
        }
    };

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    handlePickedAttachment(result.getData().getData());
                }
            }
    );

    private final ActivityResultLauncher<String> micPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted) startVoiceRecording();
                else Toast.makeText(this, "Microphone permission is needed to record voice notes.", Toast.LENGTH_LONG).show();
            }
    );

    private final ActivityResultLauncher<String> cameraPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted) launchCameraCapture();
                else Toast.makeText(this, "Camera permission is needed to take photo attachments.", Toast.LENGTH_LONG).show();
            }
    );

    private final ActivityResultLauncher<Uri> takePictureLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            saved -> {
                if (saved && pendingCameraFile != null && pendingCameraFile.exists()) {
                    Attachment att = new Attachment();
                    att.setNoteId(note.getId());
                    att.setType(Attachment.TYPE_IMAGE);
                    att.setDisplayName("Photo " + DateUtils.formatTime(System.currentTimeMillis()));
                    att.setUriOrPath(pendingCameraUri.toString());
                    att.setMimeType("image/jpeg");
                    att.setFileSize(pendingCameraFile.length());
                    repo.saveAttachment(att);
                    refreshAttachments();
                    Toast.makeText(this, "Photo attached!", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<String> notifPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted) showReminderDialog();
                else Toast.makeText(this, "Notification permission denied — reminders cannot alert you until enabled.", Toast.LENGTH_LONG).show();
            }
    );

    private final ActivityResultLauncher<Intent> setupPinLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && security.hasPin()) {
                    note.setLocked(true);
                    saveNoteNow(false, "manual");
                    updateMenuIcons();
                    Toast.makeText(this, "Note locked & encrypted (AES-256-GCM)", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        ThemeHelper.applyScreenSecurity(this, settings);
        setContentView(R.layout.activity_note_editor);

        repo = new NoteRepository(this);
        security = new SecurityManager(this);

        bindViews();
        initAdapters();
        loadOrCreateNote(savedInstanceState);
        setupTextWatchers();
        setupFormatToolbar();
        setupMetadataChips();
        setupChecklistAndRecorder();

        if (getIntent().getBooleanExtra(EXTRA_START_CHECKLIST, false)) {
            note.setChecklist(true);
            checklistSection.setVisibility(View.VISIBLE);
            showAddChecklistDialog();
        }
        if (getIntent().getBooleanExtra(EXTRA_START_VOICE, false)) {
            requestOrStartRecording();
        }
        if (getIntent().getBooleanExtra(EXTRA_START_CAMERA, false)) {
            requestOrLaunchCamera();
        }
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setTitle("");
        toolbar.setNavigationOnClickListener(v -> finish());

        contentSurface = findViewById(R.id.note_content_surface);
        tvSaveStatus = findViewById(R.id.tv_save_status);
        tvStats = findViewById(R.id.tv_word_char_count);
        etTitle = findViewById(R.id.et_title);
        etBody = findViewById(R.id.et_body);
        etBody.setTextSize(settings.getFontSizeSp());
        etBody.setMovementMethod(LinkMovementMethod.getInstance());
        if (!settings.isSpellcheckEnabled()) {
            etBody.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        }

        chipFolder = findViewById(R.id.chip_folder);
        chipCategory = findViewById(R.id.chip_category);
        chipTags = findViewById(R.id.chip_tags);
        chipReminder = findViewById(R.id.chip_reminder_badge);

        checklistSection = findViewById(R.id.checklist_section);
        tvChecklistProgress = findViewById(R.id.tv_checklist_progress);
        pbChecklist = findViewById(R.id.pb_checklist);
        rvChecklist = findViewById(R.id.rv_checklist);

        recorderPanel = findViewById(R.id.recorder_panel);
        tvRecTimer = findViewById(R.id.tv_rec_timer);
        btnRecPause = findViewById(R.id.btn_rec_pause);

        attachmentsSection = findViewById(R.id.attachments_section);
        rvAttachments = findViewById(R.id.rv_attachments);
    }

    private void initAdapters() {
        checklistAdapter = new ChecklistAdapter(new ChecklistAdapter.Listener() {
            @Override
            public void onToggle(ChecklistItem item, boolean checked) {
                repo.saveChecklistItem(item);
                refreshChecklist();
            }

            @Override
            public void onEdit(ChecklistItem item) {
                showEditChecklistDialog(item);
            }

            @Override
            public void onDelete(ChecklistItem item) {
                repo.deleteChecklistItem(item.getId());
                refreshChecklist();
            }

            @Override
            public void onOrderChanged(List<ChecklistItem> reordered) {
                repo.updateChecklistOrder(reordered);
            }
        }, false, true);
        rvChecklist.setLayoutManager(new LinearLayoutManager(this));
        rvChecklist.setAdapter(checklistAdapter);

        attachmentAdapter = new AttachmentAdapter(new AttachmentAdapter.Listener() {
            @Override
            public void onOpenOrPlay(Attachment att) {
                if (att.isAudio()) togglePlayAudio(att);
                else openAttachment(att);
            }

            @Override
            public void onMore(Attachment att, View anchor) {
                showAttachmentMenu(att, anchor);
            }

            @Override
            public void onSpeedToggle(Attachment att, TextView speedBtn) {
                int idx = 0;
                for (int i = 0; i < SPEEDS.length; i++) {
                    if (Math.abs(SPEEDS[i] - playbackSpeed) < 0.05f) { idx = i; break; }
                }
                playbackSpeed = SPEEDS[(idx + 1) % SPEEDS.length];
                audioHelper.setPlaybackSpeed(playbackSpeed);
                attachmentAdapter.setPlayingState(playingAttId, playbackSpeed);
            }
        });
        rvAttachments.setLayoutManager(new LinearLayoutManager(this));
        rvAttachments.setAdapter(attachmentAdapter);
    }

    private void loadOrCreateNote(Bundle savedState) {
        long noteId = savedState != null ? savedState.getLong(STATE_NOTE_ID, -1)
                : getIntent().getLongExtra(EXTRA_NOTE_ID, -1);

        if (noteId > 0) {
            note = repo.getNoteById(noteId, true);
            if (note != null) repo.markNoteOpened(noteId);
        }
        if (note == null) {
            note = new Note();
            note.setColorKey(settings.getDefaultNoteColor());
            long fId = getIntent().getLongExtra(EXTRA_FOLDER_ID, -1);
            if (fId > 0) note.setFolderId(fId);
            long cId = getIntent().getLongExtra(EXTRA_CATEGORY_ID, -1);
            if (cId > 0) note.setCategoryId(cId);
            long nDate = getIntent().getLongExtra(EXTRA_NOTE_DATE, 0L);
            if (nDate > 0) note.setNoteDate(nDate);

            String tplTitle = getIntent().getStringExtra(EXTRA_TEMPLATE_TITLE);
            String tplBody = getIntent().getStringExtra(EXTRA_TEMPLATE_BODY);
            String tplType = getIntent().getStringExtra(EXTRA_TEMPLATE_TYPE);
            String tplColor = getIntent().getStringExtra(EXTRA_TEMPLATE_COLOR);
            if (tplTitle != null) { note.setTitle(tplTitle); dirty = true; }
            if (tplBody != null) { note.setContent(tplBody); note.setContentHtml(tplBody.replace("\n", "<br>")); dirty = true; }
            if (tplType != null && !tplType.isEmpty()) note.setNoteType(tplType);
            if (tplColor != null && !tplColor.isEmpty()) note.setColorKey(tplColor);

            // Handle ACTION_SEND shared text
            if (Intent.ACTION_SEND.equals(getIntent().getAction()) && "text/plain".equals(getIntent().getType())) {
                String sharedSubject = getIntent().getStringExtra(Intent.EXTRA_SUBJECT);
                String sharedText = getIntent().getStringExtra(Intent.EXTRA_TEXT);
                if (sharedSubject != null) note.setTitle(sharedSubject);
                if (sharedText != null) {
                    note.setContent(sharedText);
                    note.setContentHtml(sharedText.replace("\n", "<br>"));
                }
                dirty = true;
            }
        }

        if (savedState != null) {
            note.setTitle(savedState.getString(STATE_TITLE, note.getTitle()));
            String savedHtml = savedState.getString(STATE_HTML, note.getContentHtml());
            note.setContentHtml(savedHtml);
            note.setContent(TextStatsUtil.stripHtml(savedHtml));
            dirty = true;
        }

        suppressTextWatcher = true;
        etTitle.setText(note.getTitle());
        if (!note.getContentHtml().isEmpty()) {
            etBody.setText(RichTextHelper.fromHtml(note.getContentHtml()));
        } else {
            etBody.setText(note.getContent());
        }
        suppressTextWatcher = false;

        undoRedo.reset(RichTextHelper.toHtml(etBody.getText()), etBody.getSelectionStart());
        applyNoteColor();
        refreshMetadataChips();
        updateWordStats();
        refreshChecklist();
        refreshAttachments();
        tvSaveStatus.setText(note.getId() > 0 ? "Saved • " + DateUtils.formatTime(note.getUpdatedAt()) : "New note • auto-save ready");
    }

    private void ensureNotePersisted() {
        if (note.getId() <= 0) {
            saveNoteNow(false, "autosave");
        }
    }

    private void setupTextWatchers() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (suppressTextWatcher) return;
                markDirty();
                updateWordStats();
                if (!undoRedo.isApplying()) {
                    undoRedo.record(RichTextHelper.toHtml(etBody.getText()), etBody.getSelectionStart());
                }
            }
        };
        etTitle.addTextChangedListener(watcher);
        etBody.addTextChangedListener(watcher);
    }

    private void markDirty() {
        dirty = true;
        tvSaveStatus.setText(R.string.save_status_unsaved);
        tvSaveStatus.setTextColor(ContextCompat.getColor(this, R.color.status_warning));
        handler.removeCallbacks(autosaveRunnable);
        handler.postDelayed(autosaveRunnable, settings.getAutosaveIntervalMs());
    }

    private void saveNoteNow(boolean isAutosave, String reason) {
        handler.removeCallbacks(autosaveRunnable);
        String title = etTitle.getText().toString().trim();
        String plain = etBody.getText().toString();
        String html = RichTextHelper.toHtml(etBody.getText());

        // Don't create empty ghost notes automatically
        if (note.getId() <= 0 && title.isEmpty() && plain.trim().isEmpty()) {
            dirty = false;
            return;
        }

        tvSaveStatus.setText(R.string.save_status_saving);
        note.setTitle(title);
        note.setContent(plain);
        note.setContentHtml(html);
        repo.saveNote(note, !isAutosave || plain.length() > 0, reason);
        dirty = false;

        tvSaveStatus.setText("Saved • " + DateUtils.formatTime(note.getUpdatedAt()));
        tvSaveStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
        updateMenuIcons();
    }

    private void updateWordStats() {
        String text = etBody.getText().toString();
        int wc = TextStatsUtil.countWords(text);
        int cc = TextStatsUtil.countChars(text);
        tvStats.setText(wc + (wc == 1 ? " word" : " words") + " • " + cc + " chars");
    }

    private void applyNoteColor() {
        int bg = NoteColorPalette.getBgColor(this, note.getColorKey());
        contentSurface.setBackgroundColor(bg);
        findViewById(R.id.editor_scroll).setBackgroundColor(bg);
    }

    private void refreshMetadataChips() {
        if (note.getFolderId() != null && note.getFolderId() > 0) {
            Folder found = null;
            for (Folder f : repo.getAllFolders(null, true)) if (f.getId() == note.getFolderId()) found = f;
            chipFolder.setText(found != null ? found.getName() : "Folder");
        } else chipFolder.setText("Folder");

        if (note.getCategoryId() != null && note.getCategoryId() > 0) {
            Category found = null;
            for (Category c : repo.getAllCategories()) if (c.getId() == note.getCategoryId()) found = c;
            chipCategory.setText(found != null ? found.getName() : "Category");
        } else chipCategory.setText("Category");

        List<Tag> tags = note.getId() > 0 ? repo.getTagsForNote(note.getId()) : note.getTags();
        if (tags.isEmpty()) chipTags.setText("Tags");
        else chipTags.setText("#" + tags.get(0).getName() + (tags.size() > 1 ? " +" + (tags.size() - 1) : ""));

        if (note.isHasActiveReminder() && note.getNextReminderAt() > 0) {
            chipReminder.setText(DateUtils.formatRelativeOrDate(note.getNextReminderAt()));
        } else chipReminder.setText("Reminder");
    }

    private void setupMetadataChips() {
        chipFolder.setOnClickListener(v -> showFolderPicker());
        chipCategory.setOnClickListener(v -> showCategoryPicker());
        chipTags.setOnClickListener(v -> showTagsDialog());
        chipReminder.setOnClickListener(v -> checkNotifAndShowReminder());
    }

    private void setupFormatToolbar() {
        findViewById(R.id.fmt_bold).setOnClickListener(v -> { RichTextHelper.toggleStyle(etBody, Typeface.BOLD); afterFormat(); });
        findViewById(R.id.fmt_italic).setOnClickListener(v -> { RichTextHelper.toggleStyle(etBody, Typeface.ITALIC); afterFormat(); });
        findViewById(R.id.fmt_underline).setOnClickListener(v -> { RichTextHelper.toggleUnderline(etBody); afterFormat(); });
        findViewById(R.id.fmt_strike).setOnClickListener(v -> { RichTextHelper.toggleStrikethrough(etBody); afterFormat(); });
        findViewById(R.id.fmt_heading).setOnClickListener(v -> showHeadingDialog());
        findViewById(R.id.fmt_text_color).setOnClickListener(v -> showTextColorDialog(false));
        findViewById(R.id.fmt_highlight).setOnClickListener(v -> showTextColorDialog(true));
        findViewById(R.id.fmt_align_left).setOnClickListener(v -> { RichTextHelper.applyAlignment(etBody, Layout.Alignment.ALIGN_NORMAL); afterFormat(); });
        findViewById(R.id.fmt_align_center).setOnClickListener(v -> { RichTextHelper.applyAlignment(etBody, Layout.Alignment.ALIGN_CENTER); afterFormat(); });
        findViewById(R.id.fmt_align_right).setOnClickListener(v -> { RichTextHelper.applyAlignment(etBody, Layout.Alignment.ALIGN_OPPOSITE); afterFormat(); });
        findViewById(R.id.fmt_bullets).setOnClickListener(v -> { RichTextHelper.toggleBulletPrefix(etBody); afterFormat(); });
        findViewById(R.id.fmt_numbers).setOnClickListener(v -> { RichTextHelper.toggleNumberedList(etBody); afterFormat(); });
        findViewById(R.id.fmt_checklist).setOnClickListener(v -> {
            ensureNotePersisted();
            note.setChecklist(true);
            checklistSection.setVisibility(View.VISIBLE);
            showAddChecklistDialog();
        });
        findViewById(R.id.fmt_quote).setOnClickListener(v -> {
            RichTextHelper.toggleQuote(etBody, NoteColorPalette.getAccentColor(this, note.getColorKey()));
            afterFormat();
        });
        findViewById(R.id.fmt_code).setOnClickListener(v -> { RichTextHelper.toggleCode(etBody); afterFormat(); });
        findViewById(R.id.fmt_link).setOnClickListener(v -> showLinkDialog());
        findViewById(R.id.fmt_attach).setOnClickListener(v -> launchAttachmentPicker());
        findViewById(R.id.fmt_voice).setOnClickListener(v -> requestOrStartRecording());
        findViewById(R.id.fmt_select_all).setOnClickListener(v -> {
            etBody.requestFocus();
            etBody.selectAll();
        });
    }

    private void afterFormat() {
        markDirty();
        undoRedo.record(RichTextHelper.toHtml(etBody.getText()), etBody.getSelectionStart());
    }

    private void showHeadingDialog() {
        String[] labels = {"Heading 1 (XL)", "Heading 2 (Large)", "Heading 3 (Subheading)", "Normal Paragraph", "Small Text"};
        float[] factors = {1.5f, 1.3f, 1.15f, 1.0f, 0.85f};
        boolean[] bolds = {true, true, true, false, false};
        new AlertDialog.Builder(this)
                .setTitle("Heading / Font Size")
                .setItems(labels, (d, which) -> {
                    RichTextHelper.applyRelativeSize(etBody, factors[which], bolds[which]);
                    afterFormat();
                }).show();
    }

    private void showTextColorDialog(boolean highlight) {
        String[] names = highlight
                ? new String[]{"Yellow Highlight", "Lavender Highlight", "Green Highlight", "Pink Highlight", "Clear Highlight"}
                : new String[]{"Purple", "Deep Plum", "Red", "Green", "Amber", "Purple", "Slate", "Clear Color"};
        int[] colors = highlight
                ? new int[]{0x77FDE047, 0x66C4B5FD, 0x6634D399, 0x66FB7185, 0}
                : new int[]{0xFF7C3AED, 0xFF1E1338, 0xFFDC2626, 0xFF059669, 0xFFD97706, 0xFF7C3AED, 0xFF475569, 0};
        new AlertDialog.Builder(this)
                .setTitle(highlight ? "Highlight Color" : "Text Color")
                .setItems(names, (d, which) -> {
                    if (highlight) RichTextHelper.applyHighlight(etBody, colors[which]);
                    else RichTextHelper.applyTextColor(etBody, colors[which]);
                    afterFormat();
                }).show();
    }

    private void showLinkDialog() {
        EditText et = new EditText(this);
        et.setHint("https://example.com");
        et.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        new AlertDialog.Builder(this)
                .setTitle("Insert Hyperlink")
                .setView(et)
                .setPositiveButton("Insert", (d, w) -> {
                    RichTextHelper.applyHyperlink(etBody, et.getText().toString());
                    afterFormat();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void setupChecklistAndRecorder() {
        findViewById(R.id.btn_add_checklist_item).setOnClickListener(v -> showAddChecklistDialog());
        btnRecPause.setOnClickListener(v -> {
            if (audioHelper.isPaused()) {
                audioHelper.resumeRecording();
                btnRecPause.setImageResource(R.drawable.ic_pause);
            } else {
                if (audioHelper.pauseRecording()) {
                    btnRecPause.setImageResource(R.drawable.ic_play);
                } else {
                    Toast.makeText(this, "Pause not supported on this device", Toast.LENGTH_SHORT).show();
                }
            }
        });
        findViewById(R.id.btn_rec_stop).setOnClickListener(v -> stopAndSaveRecording());
    }

    private void refreshChecklist() {
        if (note.getId() <= 0) {
            checklistSection.setVisibility(note.isChecklist() ? View.VISIBLE : View.GONE);
            return;
        }
        List<ChecklistItem> items = repo.getChecklistForNote(note.getId());
        checklistAdapter.setItems(items);
        if (items.isEmpty() && !note.isChecklist()) {
            checklistSection.setVisibility(View.GONE);
        } else {
            checklistSection.setVisibility(View.VISIBLE);
            int done = 0;
            for (ChecklistItem ci : items) if (ci.isChecked()) done++;
            tvChecklistProgress.setText(done + " / " + items.size() + " done");
            pbChecklist.setProgress(items.isEmpty() ? 0 : (done * 100 / items.size()));
        }
    }

    private void showAddChecklistDialog() {
        ensureNotePersisted();
        EditText et = new EditText(this);
        et.setHint("Task description…");
        new AlertDialog.Builder(this)
                .setTitle("Add Checklist Item")
                .setView(et)
                .setPositiveButton("Add", (d, w) -> {
                    String txt = et.getText().toString().trim();
                    if (!txt.isEmpty()) {
                        repo.saveChecklistItem(new ChecklistItem(note.getId(), txt, false, checklistAdapter.getItemCount()));
                        note.setChecklist(true);
                        saveNoteNow(true, "autosave");
                        refreshChecklist();
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void showEditChecklistDialog(ChecklistItem item) {
        EditText et = new EditText(this);
        et.setText(item.getText());
        new AlertDialog.Builder(this)
                .setTitle("Edit Item")
                .setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    String txt = et.getText().toString().trim();
                    if (!txt.isEmpty()) {
                        item.setText(txt);
                        repo.saveChecklistItem(item);
                        refreshChecklist();
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    // ---- Voice Recording ----

    private void requestOrStartRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startVoiceRecording();
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startVoiceRecording() {
        ensureNotePersisted();
        try {
            audioHelper.stopPlayback();
            audioHelper.startRecording(this);
            recorderPanel.setVisibility(View.VISIBLE);
            btnRecPause.setImageResource(R.drawable.ic_pause);
            handler.post(recTimerRunnable);
        } catch (Exception e) {
            Toast.makeText(this, "Could not start recording: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void stopAndSaveRecording() {
        AudioRecorderHelper.RecordingResult res = audioHelper.stopRecording();
        recorderPanel.setVisibility(View.GONE);
        handler.removeCallbacks(recTimerRunnable);
        if (res != null && res.file != null) {
            Attachment att = new Attachment();
            att.setNoteId(note.getId());
            att.setType(Attachment.TYPE_AUDIO);
            att.setDisplayName("Voice Memo " + DateUtils.formatTime(System.currentTimeMillis()));
            att.setUriOrPath(res.file.getAbsolutePath());
            att.setMimeType("audio/mp4");
            att.setFileSize(res.file.length());
            att.setDurationMs(res.durationMs);
            repo.saveAttachment(att);
            refreshAttachments();
            Toast.makeText(this, "Voice note saved (" + DateUtils.formatDuration(res.durationMs) + ")", Toast.LENGTH_SHORT).show();
        }
    }

    private void togglePlayAudio(Attachment att) {
        if (playingAttId == att.getId() && audioHelper.isPlaying()) {
            audioHelper.stopPlayback();
            playingAttId = -1;
            attachmentAdapter.setPlayingState(-1, playbackSpeed);
            return;
        }
        try {
            audioHelper.play(att.getUriOrPath(), playbackSpeed, mp -> runOnUiThread(() -> {
                playingAttId = -1;
                attachmentAdapter.setPlayingState(-1, playbackSpeed);
            }));
            playingAttId = att.getId();
            attachmentAdapter.setPlayingState(att.getId(), playbackSpeed);
        } catch (Exception e) {
            Toast.makeText(this, "Playback failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ---- Attachments (SAF) ----

    private void launchAttachmentPicker() {
        ensureNotePersisted();
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        filePickerLauncher.launch(intent);
    }

    private void handlePickedAttachment(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}
        String name = FileUtils.getDisplayName(this, uri);
        long size = FileUtils.getFileSize(this, uri);
        String mime = FileUtils.getMimeType(this, uri, name);
        String type = FileUtils.resolveAttachmentType(mime, name);

        Attachment att = new Attachment();
        att.setNoteId(note.getId());
        att.setDisplayName(name);
        att.setUriOrPath(uri.toString());
        att.setMimeType(mime);
        att.setFileSize(size);
        att.setType(type);
        repo.saveAttachment(att);
        refreshAttachments();
        Toast.makeText(this, "Attached " + name, Toast.LENGTH_SHORT).show();
    }

    private void refreshAttachments() {
        if (note.getId() <= 0) {
            attachmentsSection.setVisibility(View.GONE);
            return;
        }
        List<Attachment> list = repo.getAttachmentsForNote(note.getId());
        attachmentAdapter.setItems(list);
        attachmentsSection.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openAttachment(Attachment att) {
        try {
            Uri uri = Uri.parse(att.getUriOrPath());
            if (att.isImage()) {
                ImageView iv = new ImageView(this);
                iv.setAdjustViewBounds(true);
                iv.setPadding(24, 24, 24, 24);
                iv.setImageURI(uri);
                new AlertDialog.Builder(this)
                        .setTitle(att.getDisplayName())
                        .setView(iv)
                        .setPositiveButton("Close", null)
                        .setNeutralButton("Open External", (d, w) -> launchExternalUri(uri, att.getMimeType()))
                        .show();
            } else {
                launchExternalUri(uri, att.getMimeType());
            }
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open attachment: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void launchExternalUri(Uri uri, String mime) {
        Intent view = new Intent(Intent.ACTION_VIEW);
        view.setDataAndType(uri, mime.isEmpty() ? "*/*" : mime);
        view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(view, "Open with"));
        } catch (Exception e) {
            Toast.makeText(this, "No app found to open this file type.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAttachmentMenu(Attachment att, View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, 1, 0, "Rename");
        pm.getMenu().add(0, 2, 1, "Share");
        pm.getMenu().add(0, 3, 2, "Remove");
        pm.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                EditText et = new EditText(this);
                et.setText(att.getDisplayName());
                new AlertDialog.Builder(this).setTitle("Rename").setView(et)
                        .setPositiveButton("Save", (d, w) -> {
                            String n = et.getText().toString().trim();
                            if (!n.isEmpty()) {
                                att.setDisplayName(n);
                                repo.saveAttachment(att);
                                refreshAttachments();
                            }
                        }).setNegativeButton("Cancel", null).show();
            } else if (item.getItemId() == 2) {
                try {
                    if (att.isAudio() && new File(att.getUriOrPath()).exists()) {
                        ExportImportManager.shareFile(this, new File(att.getUriOrPath()), "audio/mp4", "Share voice note");
                    } else {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType(att.getMimeType().isEmpty() ? "*/*" : att.getMimeType());
                        send.putExtra(Intent.EXTRA_STREAM, Uri.parse(att.getUriOrPath()));
                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(send, "Share attachment"));
                    }
                } catch (Exception e) {
                    Toast.makeText(this, "Share failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            } else if (item.getItemId() == 3) {
                if (att.isAudio()) {
                    audioHelper.stopPlayback();
                    File f = new File(att.getUriOrPath());
                    if (f.exists()) f.delete();
                }
                repo.deleteAttachment(att.getId());
                refreshAttachments();
            }
            return true;
        });
        pm.show();
    }

    // ---- Pickers & Dialogs ----

    private void showFolderPicker() {
        List<Folder> folders = repo.getAllFolders(null, true);
        String[] names = new String[folders.size() + 1];
        names[0] = "No Folder";
        for (int i = 0; i < folders.size(); i++) names[i + 1] = folders.get(i).getName();
        new AlertDialog.Builder(this)
                .setTitle("Select Folder")
                .setItems(names, (d, which) -> {
                    note.setFolderId(which == 0 ? null : folders.get(which - 1).getId());
                    markDirty();
                    refreshMetadataChips();
                }).show();
    }

    private void showCategoryPicker() {
        List<Category> cats = repo.getAllCategories();
        String[] names = new String[cats.size() + 1];
        names[0] = "No Category";
        for (int i = 0; i < cats.size(); i++) names[i + 1] = cats.get(i).getName();
        new AlertDialog.Builder(this)
                .setTitle("Select Category")
                .setItems(names, (d, which) -> {
                    note.setCategoryId(which == 0 ? null : cats.get(which - 1).getId());
                    markDirty();
                    refreshMetadataChips();
                }).show();
    }

    private void showTagsDialog() {
        ensureNotePersisted();
        List<Tag> current = repo.getTagsForNote(note.getId());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < current.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(current.get(i).getName());
        }
        EditText et = new EditText(this);
        et.setHint("work, urgent, project");
        et.setText(sb.toString());
        new AlertDialog.Builder(this)
                .setTitle("Note Tags (comma separated)")
                .setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    String[] parts = et.getText().toString().split(",");
                    List<String> list = new ArrayList<>();
                    for (String p : parts) if (!p.trim().isEmpty()) list.add(p.trim());
                    repo.setTagsForNote(note.getId(), list);
                    refreshMetadataChips();
                }).setNegativeButton("Cancel", null).show();
    }

    private void checkNotifAndShowReminder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        showReminderDialog();
    }

    private void showReminderDialog() {
        ensureNotePersisted();
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR_OF_DAY, 1);
        new DatePickerDialog(this, (view, y, m, d) -> {
            cal.set(Calendar.YEAR, y);
            cal.set(Calendar.MONTH, m);
            cal.set(Calendar.DAY_OF_MONTH, d);
            new TimePickerDialog(this, (tp, h, min) -> {
                cal.set(Calendar.HOUR_OF_DAY, h);
                cal.set(Calendar.MINUTE, min);
                cal.set(Calendar.SECOND, 0);
                if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
                    Toast.makeText(this, "Please choose a future time.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] rules = {"One-time", "Daily", "Weekly", "Monthly"};
                String[] keys = {Reminder.REPEAT_NONE, Reminder.REPEAT_DAILY, Reminder.REPEAT_WEEKLY, Reminder.REPEAT_MONTHLY};
                new AlertDialog.Builder(this)
                        .setTitle("Repeat Schedule")
                        .setItems(rules, (dlg, which) -> {
                            Reminder r = new Reminder();
                            r.setNoteId(note.getId());
                            r.setTitle(note.getDisplayTitle());
                            r.setMessage(TextStatsUtil.makePreview(etBody.getText().toString(), 100));
                            r.setTriggerAt(cal.getTimeInMillis());
                            r.setRepeatRule(keys[which]);
                            r.setActive(true);
                            repo.saveReminder(r);
                            boolean scheduled = ReminderScheduler.schedule(this, r);
                            if (scheduled) {
                                note.setHasActiveReminder(true);
                                note.setNextReminderAt(r.getTriggerAt());
                                refreshMetadataChips();
                                Toast.makeText(this, "Reminder scheduled for " + DateUtils.formatFull(r.getTriggerAt()), Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(this, "Reminder saved, but AlarmManager could not schedule it on this device.", Toast.LENGTH_LONG).show();
                            }
                        }).show();
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showHistoryDialog() {
        ensureNotePersisted();
        List<NoteHistory> hist = repo.getHistoryForNote(note.getId());
        if (hist.isEmpty()) {
            Toast.makeText(this, "No revision history saved yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setPadding(24, 16, 24, 16);
        AlertDialog[] holder = new AlertDialog[1];
        rv.setAdapter(new HistoryAdapter(hist, h -> {
            suppressTextWatcher = true;
            etTitle.setText(h.getTitle());
            etBody.setText(h.getContentHtml().isEmpty() ? h.getPlainContent() : RichTextHelper.fromHtml(h.getContentHtml()));
            suppressTextWatcher = false;
            saveNoteNow(false, "restore");
            if (holder[0] != null) holder[0].dismiss();
            Toast.makeText(this, "Restored revision from " + DateUtils.formatRelativeOrDate(h.getSavedAt()), Toast.LENGTH_SHORT).show();
        }));
        holder[0] = new AlertDialog.Builder(this)
                .setTitle("Revision History (Tap to Restore)")
                .setView(rv)
                .setNegativeButton("Close", null)
                .show();
    }

    private void showExportDialog() {
        saveNoteNow(false, "manual");
        String[] formats = {"Plain Text (.txt)", "Markdown (.md)", "PDF Document (.pdf)"};
        String[] exts = {"txt", "md", "pdf"};
        String[] mimes = {"text/plain", "text/markdown", "application/pdf"};
        new AlertDialog.Builder(this)
                .setTitle("Export & Share Note")
                .setItems(formats, (d, which) -> {
                    try {
                        List<ChecklistItem> items = repo.getChecklistForNote(note.getId());
                        File f = ExportImportManager.exportNoteToCacheFile(this, note, items, exts[which]);
                        ExportImportManager.shareFile(this, f, mimes[which], "Share " + formats[which]);
                    } catch (Exception e) {
                        Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }).show();
    }

    private void showColorPaletteDialog() {
        String[] names = new String[NoteColorPalette.ITEMS.length];
        for (int i = 0; i < names.length; i++) names[i] = NoteColorPalette.ITEMS[i].label;
        new AlertDialog.Builder(this)
                .setTitle("Choose Note Color")
                .setItems(names, (d, which) -> {
                    note.setColorKey(NoteColorPalette.ITEMS[which].key);
                    applyNoteColor();
                    markDirty();
                }).show();
    }

    private void toggleLockNote() {
        if (!note.isLocked()) {
            if (!security.hasPin()) {
                Intent i = new Intent(this, LockActivity.class);
                i.putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_SETUP_PIN);
                setupPinLauncher.launch(i);
                return;
            }
            note.setLocked(true);
            saveNoteNow(false, "manual");
            Toast.makeText(this, "Note locked & encrypted (AES-256-GCM)", Toast.LENGTH_SHORT).show();
        } else {
            note.setLocked(false);
            saveNoteNow(false, "manual");
            Toast.makeText(this, "Note unlocked", Toast.LENGTH_SHORT).show();
        }
        updateMenuIcons();
    }

    private void showNoteInfo() {
        String info = "Created: " + DateUtils.formatFull(note.getCreatedAt()) + "\n"
                + "Updated: " + DateUtils.formatFull(note.getUpdatedAt()) + "\n"
                + "Words: " + TextStatsUtil.countWords(etBody.getText().toString()) + "\n"
                + "Characters: " + etBody.getText().length() + "\n"
                + "Locked: " + (note.isLocked() ? "Yes (AES-256-GCM encrypted)" : "No") + "\n"
                + "Pinned: " + (note.isPinned() ? "Yes" : "No") + "\n"
                + "Favorite: " + (note.isFavorite() ? "Yes" : "No");
        new AlertDialog.Builder(this)
                .setTitle("Note Information")
                .setMessage(info)
                .setPositiveButton("Close", null)
                .show();
    }

    // ---- Menu ----

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.editor_menu, menu);
        editorMenu = menu;
        updateMenuIcons();
        return true;
    }

    private void updateMenuIcons() {
        if (editorMenu == null || note == null) return;
        MenuItem pin = editorMenu.findItem(R.id.action_pin);
        if (pin != null) pin.setTitle(note.isPinned() ? R.string.action_unpin : R.string.action_pin);
        MenuItem fav = editorMenu.findItem(R.id.action_favorite);
        if (fav != null) fav.setTitle(note.isFavorite() ? "Remove Favorite" : "Add to Favorites");
        MenuItem lock = editorMenu.findItem(R.id.action_lock);
        if (lock != null) lock.setTitle(note.isLocked() ? R.string.action_unlock : R.string.action_lock);
        MenuItem arch = editorMenu.findItem(R.id.action_archive);
        if (arch != null) arch.setTitle(note.isArchived() ? "Unarchive" : "Archive");
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_undo) {
            UndoRedoHelper.Snapshot s = undoRedo.undo();
            if (s != null) applySnapshot(s);
            else Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.action_redo) {
            UndoRedoHelper.Snapshot s = undoRedo.redo();
            if (s != null) applySnapshot(s);
            else Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.action_save) {
            saveNoteNow(false, "manual");
            Toast.makeText(this, "Note saved", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.action_pin) {
            note.setPinned(!note.isPinned());
            saveNoteNow(true, "autosave");
            Toast.makeText(this, note.isPinned() ? "Pinned" : "Unpinned", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.action_favorite) {
            note.setFavorite(!note.isFavorite());
            saveNoteNow(true, "autosave");
            Toast.makeText(this, note.isFavorite() ? "Added to Favorites" : "Removed from Favorites", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.action_duplicate) {
            saveNoteNow(false, "manual");
            long dupId = repo.duplicateNote(note.getId());
            if (dupId > 0) {
                Toast.makeText(this, "Note duplicated!", Toast.LENGTH_SHORT).show();
                Intent dup = new Intent(this, NoteEditorActivity.class);
                dup.putExtra(EXTRA_NOTE_ID, dupId);
                startActivity(dup);
            }
        } else if (id == R.id.action_camera) requestOrLaunchCamera();
        else if (id == R.id.action_note_type) showNoteTypeDialog();
        else if (id == R.id.action_color) showColorPaletteDialog();
        else if (id == R.id.action_reminder) checkNotifAndShowReminder();
        else if (id == R.id.action_lock) toggleLockNote();
        else if (id == R.id.action_history) showHistoryDialog();
        else if (id == R.id.action_share) {
            saveNoteNow(false, "manual");
            ExportImportManager.shareText(this, note.getDisplayTitle(),
                    ExportImportManager.noteToPlainText(note, repo.getChecklistForNote(note.getId())));
        } else if (id == R.id.action_export) showExportDialog();
        else if (id == R.id.action_archive) {
            note.setArchived(!note.isArchived());
            saveNoteNow(false, "manual");
            Toast.makeText(this, note.isArchived() ? "Archived" : "Restored from Archive", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.action_delete) {
            if (note.getId() > 0) {
                new AlertDialog.Builder(this)
                        .setTitle("Move to Trash?")
                        .setMessage("You can restore this note later from Trash.")
                        .setPositiveButton("Move to Trash", (d, w) -> {
                            repo.updateNoteFlag(note.getId(), "is_trashed", 1);
                            dirty = false;
                            finish();
                        })
                        .setNegativeButton("Cancel", null).show();
            } else {
                dirty = false;
                finish();
            }
        } else if (id == R.id.action_info) showNoteInfo();
        else return super.onOptionsItemSelected(item);
        return true;
    }

    private void requestOrLaunchCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCameraCapture() {
        ensureNotePersisted();
        try {
            File dir = new File(getFilesDir(), "camera_photos");
            if (!dir.exists()) dir.mkdirs();
            pendingCameraFile = new File(dir, "photo_" + DateUtils.formatFileStamp() + ".jpg");
            pendingCameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", pendingCameraFile);
            takePictureLauncher.launch(pendingCameraUri);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open camera: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showNoteTypeDialog() {
        String[] labels = {"Standard Note", "Daily Journal", "Personal Diary", "Daily Planner", "Meeting Notes", "Study Notes", "Shopping List", "Pick Calendar Date…"};
        String[] types = {"note", "journal", "diary", "planner", "meeting", "study", "shopping"};
        new AlertDialog.Builder(this).setTitle("Note Type & Date")
                .setItems(labels, (d, which) -> {
                    if (which < types.length) {
                        note.setNoteType(types[which]);
                        markDirty();
                        Toast.makeText(this, "Type set to " + labels[which], Toast.LENGTH_SHORT).show();
                    } else {
                        Calendar cal = Calendar.getInstance();
                        if (note.getNoteDate() > 0) cal.setTimeInMillis(note.getNoteDate());
                        new DatePickerDialog(this, (view, y, m, day) -> {
                            cal.set(y, m, day, 9, 0, 0);
                            note.setNoteDate(cal.getTimeInMillis());
                            markDirty();
                            Toast.makeText(this, "Linked to " + DateUtils.formatFull(note.getNoteDate()), Toast.LENGTH_SHORT).show();
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
                    }
                }).show();
    }

    private void applySnapshot(UndoRedoHelper.Snapshot snap) {
        undoRedo.setApplying(true);
        suppressTextWatcher = true;
        etBody.setText(RichTextHelper.fromHtml(snap.html));
        int pos = Math.min(snap.cursor, etBody.getText().length());
        etBody.setSelection(Math.max(0, pos));
        suppressTextWatcher = false;
        undoRedo.setApplying(false);
        markDirty();
        updateWordStats();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (note != null) outState.putLong(STATE_NOTE_ID, note.getId());
        outState.putString(STATE_TITLE, etTitle.getText().toString());
        outState.putString(STATE_HTML, RichTextHelper.toHtml(etBody.getText()));
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (dirty) saveNoteNow(true, "autosave");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        audioHelper.releaseAll();
    }
}
