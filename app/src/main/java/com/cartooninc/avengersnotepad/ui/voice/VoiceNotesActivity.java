package com.cartooninc.avengersnotepad.ui.voice;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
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
import com.cartooninc.avengersnotepad.adapter.AttachmentAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Attachment;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.util.AudioRecorderHelper;
import com.cartooninc.avengersnotepad.util.DateUtils;
import com.cartooninc.avengersnotepad.util.ExportImportManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;

import java.io.File;
import java.util.List;

public class VoiceNotesActivity extends AppCompatActivity {
    private NoteRepository repo;
    private AttachmentAdapter adapter;
    private final AudioRecorderHelper audioHelper = new AudioRecorderHelper();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private View recorderCard;
    private TextView tvTimer, tvEmpty;
    private ImageButton btnPause;
    private long playingId = -1;
    private float speed = 1.0f;
    private static final float[] SPEEDS = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f};

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (audioHelper.isRecording()) {
                tvTimer.setText((audioHelper.isPaused() ? "Paused " : "Recording ") + DateUtils.formatDuration(audioHelper.getElapsedMs()));
                handler.postDelayed(this, 500);
            }
        }
    };

    private final ActivityResultLauncher<String> micLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted) startRecording();
                else Toast.makeText(this, "Microphone permission required.", Toast.LENGTH_SHORT).show();
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_notes);

        repo = new NoteRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recorderCard = findViewById(R.id.recorder_card);
        tvTimer = findViewById(R.id.tv_timer);
        tvEmpty = findViewById(R.id.tv_empty);
        btnPause = findViewById(R.id.btn_pause);

        RecyclerView rv = findViewById(R.id.rv_voice);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AttachmentAdapter(new AttachmentAdapter.Listener() {
            @Override
            public void onOpenOrPlay(Attachment att) {
                togglePlay(att);
            }

            @Override
            public void onMore(Attachment att, View anchor) {
                PopupMenu pm = new PopupMenu(VoiceNotesActivity.this, anchor);
                pm.getMenu().add(0, 1, 0, "Rename");
                pm.getMenu().add(0, 2, 1, "Share");
                pm.getMenu().add(0, 3, 2, "Delete");
                pm.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == 1) {
                        EditText et = new EditText(VoiceNotesActivity.this);
                        et.setText(att.getDisplayName());
                        new AlertDialog.Builder(VoiceNotesActivity.this).setTitle("Rename Voice Note").setView(et)
                                .setPositiveButton("Save", (d, w) -> {
                                    String name = et.getText().toString().trim();
                                    if (!name.isEmpty()) {
                                        att.setDisplayName(name);
                                        repo.saveAttachment(att);
                                        loadData();
                                    }
                                }).setNegativeButton("Cancel", null).show();
                    } else if (item.getItemId() == 2) {
                        try {
                            ExportImportManager.shareFile(VoiceNotesActivity.this, new File(att.getUriOrPath()), "audio/mp4", "Share voice note");
                        } catch (Exception e) {
                            Toast.makeText(VoiceNotesActivity.this, "Cannot share: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    } else if (item.getItemId() == 3) {
                        audioHelper.stopPlayback();
                        File f = new File(att.getUriOrPath());
                        if (f.exists()) f.delete();
                        repo.deleteAttachment(att.getId());
                        loadData();
                    }
                    return true;
                });
                pm.show();
            }

            @Override
            public void onSpeedToggle(Attachment att, TextView speedBtn) {
                int idx = 0;
                for (int i = 0; i < SPEEDS.length; i++) if (Math.abs(SPEEDS[i] - speed) < 0.05f) idx = i;
                speed = SPEEDS[(idx + 1) % SPEEDS.length];
                audioHelper.setPlaybackSpeed(speed);
                adapter.setPlayingState(playingId, speed);
            }
        });
        rv.setAdapter(adapter);

        findViewById(R.id.fab_record).setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                startRecording();
            } else {
                micLauncher.launch(Manifest.permission.RECORD_AUDIO);
            }
        });

        btnPause.setOnClickListener(v -> {
            if (audioHelper.isPaused()) {
                audioHelper.resumeRecording();
                btnPause.setImageResource(R.drawable.ic_pause);
            } else if (audioHelper.pauseRecording()) {
                btnPause.setImageResource(R.drawable.ic_play);
            }
        });

        findViewById(R.id.btn_stop).setOnClickListener(v -> stopRecording());
        loadData();
    }

    private void startRecording() {
        try {
            audioHelper.stopPlayback();
            audioHelper.startRecording(this);
            recorderCard.setVisibility(View.VISIBLE);
            btnPause.setImageResource(R.drawable.ic_pause);
            handler.post(timerRunnable);
        } catch (Exception e) {
            Toast.makeText(this, "Recording failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void stopRecording() {
        AudioRecorderHelper.RecordingResult res = audioHelper.stopRecording();
        recorderCard.setVisibility(View.GONE);
        handler.removeCallbacks(timerRunnable);
        if (res != null && res.file != null) {
            Note n = new Note();
            n.setTitle("Voice Note • " + DateUtils.formatRelativeOrDate(System.currentTimeMillis()));
            n.setColorKey("teal");
            long noteId = repo.saveNote(n, false, "manual");
            Attachment att = new Attachment();
            att.setNoteId(noteId);
            att.setType(Attachment.TYPE_AUDIO);
            att.setDisplayName("Recording " + DateUtils.formatTime(System.currentTimeMillis()));
            att.setUriOrPath(res.file.getAbsolutePath());
            att.setMimeType("audio/mp4");
            att.setFileSize(res.file.length());
            att.setDurationMs(res.durationMs);
            repo.saveAttachment(att);
            loadData();
            Toast.makeText(this, "Saved voice recording", Toast.LENGTH_SHORT).show();
        }
    }

    private void togglePlay(Attachment att) {
        if (playingId == att.getId() && audioHelper.isPlaying()) {
            audioHelper.stopPlayback();
            playingId = -1;
            adapter.setPlayingState(-1, speed);
            return;
        }
        try {
            audioHelper.play(att.getUriOrPath(), speed, mp -> runOnUiThread(() -> {
                playingId = -1;
                adapter.setPlayingState(-1, speed);
            }));
            playingId = att.getId();
            adapter.setPlayingState(att.getId(), speed);
        } catch (Exception e) {
            Toast.makeText(this, "Playback failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void loadData() {
        List<Attachment> list = repo.getAllVoiceNotes();
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        audioHelper.releaseAll();
    }
}
