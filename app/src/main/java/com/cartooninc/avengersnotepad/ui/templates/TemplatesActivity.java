package com.cartooninc.avengersnotepad.ui.templates;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.model.NoteTemplate;
import com.cartooninc.avengersnotepad.ui.editor.NoteEditorActivity;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TemplatesActivity extends AppCompatActivity {
    private NoteRepository repo;
    private final List<NoteTemplate> items = new ArrayList<>();
    private TemplateAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        ThemeHelper.applyScreenSecurity(this, settings);
        setContentView(R.layout.activity_templates);

        repo = new NoteRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        RecyclerView rv = findViewById(R.id.rv_templates);
        rv.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new TemplateAdapter();
        rv.setAdapter(adapter);

        findViewById(R.id.fab_new_template).setOnClickListener(v -> showTemplateDialog(null));
        loadData();
    }

    private void loadData() {
        items.clear();
        items.addAll(repo.getAllTemplates());
        adapter.notifyDataSetChanged();
    }

    private void openWithTemplate(NoteTemplate t) {
        Intent i = new Intent(this, NoteEditorActivity.class);
        i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_TITLE, t.getTitleTemplate());
        i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_BODY, t.getBodyTemplate());
        i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_TYPE, t.getNoteType());
        i.putExtra(NoteEditorActivity.EXTRA_TEMPLATE_COLOR, t.getColorKey());
        startActivity(i);
    }

    private void showTemplateDialog(NoteTemplate existing) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);
        EditText etName = new EditText(this);
        etName.setHint("Template name");
        EditText etDesc = new EditText(this);
        etDesc.setHint("Short description");
        EditText etTitle = new EditText(this);
        etTitle.setHint("Default note title");
        EditText etBody = new EditText(this);
        etBody.setHint("Template body structure...");
        etBody.setMinLines(4);
        if (existing != null) {
            etName.setText(existing.getName());
            etDesc.setText(existing.getDescription());
            etTitle.setText(existing.getTitleTemplate());
            etBody.setText(existing.getBodyTemplate());
        }
        layout.addView(etName);
        layout.addView(etDesc);
        layout.addView(etTitle);
        layout.addView(etBody);

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Create Custom Template" : "Edit Template")
                .setView(layout)
                .setPositiveButton("Save", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Enter a template name.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    NoteTemplate t = existing == null ? new NoteTemplate() : existing;
                    t.setName(name);
                    t.setDescription(etDesc.getText().toString().trim());
                    t.setTitleTemplate(etTitle.getText().toString().trim());
                    t.setBodyTemplate(etBody.getText().toString());
                    t.setNoteType(NoteTemplate.TYPE_NOTE);
                    t.setColorKey("sky");
                    t.setCustom(true);
                    repo.saveTemplate(t);
                    loadData();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private class TemplateAdapter extends RecyclerView.Adapter<TemplateAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_template, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            NoteTemplate t = items.get(position);
            h.card.setCardBackgroundColor(NoteColorPalette.getBgColor(TemplatesActivity.this, t.getColorKey()));
            h.tvType.setText(t.isCustom() ? "CUSTOM" : t.getNoteType().toUpperCase(Locale.getDefault()));
            h.tvName.setText(t.getName());
            h.tvDesc.setText(t.getDescription().isEmpty() ? t.getTitleTemplate() : t.getDescription());
            h.itemView.setOnClickListener(v -> openWithTemplate(t));
            h.btnMore.setVisibility(t.isCustom() ? View.VISIBLE : View.GONE);
            h.btnMore.setOnClickListener(v -> {
                PopupMenu pm = new PopupMenu(TemplatesActivity.this, v);
                pm.getMenu().add(0, 1, 0, "Edit");
                pm.getMenu().add(0, 2, 1, "Delete");
                pm.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == 1) showTemplateDialog(t);
                    else { repo.deleteCustomTemplate(t.getId()); loadData(); }
                    return true;
                });
                pm.show();
            });
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            final MaterialCardView card;
            final TextView tvType, tvName, tvDesc;
            final ImageButton btnMore;
            VH(@NonNull View v) {
                super(v);
                card = v.findViewById(R.id.card_template);
                tvType = v.findViewById(R.id.tv_tpl_type);
                tvName = v.findViewById(R.id.tv_tpl_name);
                tvDesc = v.findViewById(R.id.tv_tpl_desc);
                btnMore = v.findViewById(R.id.btn_tpl_more);
            }
        }
    }
}
