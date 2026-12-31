package com.cartooninc.avengersnotepad.ui.todo;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.adapter.ChecklistAdapter;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.ChecklistItem;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

public class TodoActivity extends AppCompatActivity {
    private NoteRepository repo;
    private ChecklistAdapter adapter;
    private TextView tvProgress, tvEmpty;
    private ProgressBar pbTodo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_todo);

        repo = new NoteRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvProgress = findViewById(R.id.tv_progress_label);
        tvEmpty = findViewById(R.id.tv_empty);
        pbTodo = findViewById(R.id.pb_todo);

        RecyclerView rv = findViewById(R.id.rv_todo);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChecklistAdapter(new ChecklistAdapter.Listener() {
            @Override
            public void onToggle(ChecklistItem item, boolean checked) {
                repo.saveChecklistItem(item);
                loadData();
            }

            @Override
            public void onEdit(ChecklistItem item) {
                EditText et = new EditText(TodoActivity.this);
                et.setText(item.getText());
                new AlertDialog.Builder(TodoActivity.this).setTitle("Edit Task").setView(et)
                        .setPositiveButton("Save", (d, w) -> {
                            String t = et.getText().toString().trim();
                            if (!t.isEmpty()) {
                                item.setText(t);
                                repo.saveChecklistItem(item);
                                loadData();
                            }
                        }).setNegativeButton("Cancel", null).show();
            }

            @Override
            public void onDelete(ChecklistItem item) {
                repo.deleteChecklistItem(item.getId());
                loadData();
            }

            @Override
            public void onOrderChanged(List<ChecklistItem> reordered) {
                repo.updateChecklistOrder(reordered);
            }

            @Override
            public void onOpenParentNote(ChecklistItem item) {
                Intent i = new Intent(TodoActivity.this, NoteEditorActivity.class);
                i.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, item.getNoteId());
                startActivity(i);
            }
        }, true, false);
        rv.setAdapter(adapter);

        findViewById(R.id.fab_add_task).setOnClickListener(v -> showQuickTaskDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        List<ChecklistItem> items = repo.getAllChecklistItems();
        adapter.setItems(items);
        int done = 0;
        for (ChecklistItem ci : items) if (ci.isChecked()) done++;
        tvProgress.setText(done + " / " + items.size() + " completed");
        pbTodo.setProgress(items.isEmpty() ? 0 : (done * 100 / items.size()));
        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showQuickTaskDialog() {
        EditText et = new EditText(this);
        et.setHint("What needs to get done?");
        new AlertDialog.Builder(this)
                .setTitle("Add Quick Task")
                .setView(et)
                .setPositiveButton("Add", (d, w) -> {
                    String txt = et.getText().toString().trim();
                    if (!txt.isEmpty()) {
                        // Attach to existing "Quick To-Do List" note or create it
                        List<Note> lists = repo.getNotes(NoteRepository.FILTER_CHECKLISTS, null, null, null);
                        long noteId = -1;
                        for (Note n : lists) {
                            if ("Quick To-Do List".equalsIgnoreCase(n.getTitle())) {
                                noteId = n.getId();
                                break;
                            }
                        }
                        if (noteId <= 0) {
                            Note n = new Note();
                            n.setTitle("Quick To-Do List");
                            n.setChecklist(true);
                            n.setColorKey("mint");
                            noteId = repo.saveNote(n, false, "manual");
                        }
                        repo.saveChecklistItem(new ChecklistItem(noteId, txt, false, 0));
                        loadData();
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }
}
