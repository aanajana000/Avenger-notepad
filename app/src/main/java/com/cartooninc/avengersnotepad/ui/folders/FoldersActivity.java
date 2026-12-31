package com.cartooninc.avengersnotepad.ui.folders;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.model.Category;
import com.cartooninc.avengersnotepad.model.Folder;
import com.cartooninc.avengersnotepad.ui.main.MainActivity;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.cartooninc.avengersnotepad.util.ValidationUtil;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class FoldersActivity extends AppCompatActivity {
    private NoteRepository repo;
    private boolean showingFolders = true;
    private boolean sortAlpha = true;

    private RecyclerView rvItems;
    private TextView tvEmpty;
    private EditText etSearch;
    private View searchRow;
    private ExtendedFloatingActionButton fabAdd;

    private final List<Folder> folders = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();

    private static final String[] COLOR_HEXES = {"#7C3AED", "#EC4899", "#8B5CF6", "#F59E0B", "#10B981", "#6366F1", "#0D9488", "#DC2626"};
    private static final String[] COLOR_NAMES = {"Purple", "Pink", "Lavender", "Amber", "Mint", "Indigo", "Teal", "Crimson"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager settings = new SettingsManager(this);
        ThemeHelper.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_folders);

        repo = new NoteRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvItems = findViewById(R.id.rv_items);
        rvItems.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 2));
        tvEmpty = findViewById(R.id.tv_empty);
        etSearch = findViewById(R.id.et_folder_search);
        searchRow = findViewById(R.id.search_folder_row);
        fabAdd = findViewById(R.id.fab_add);

        TabLayout tabs = findViewById(R.id.tab_layout);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showingFolders = tab.getPosition() == 0;
                searchRow.setVisibility(showingFolders ? View.VISIBLE : View.GONE);
                fabAdd.setText(showingFolders ? "New Folder" : "New Category");
                loadData();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { loadData(); }
        });

        findViewById(R.id.btn_sort_folders).setOnClickListener(v -> {
            sortAlpha = !sortAlpha;
            Toast.makeText(this, sortAlpha ? "Sorted A–Z" : "Sorted by recent", Toast.LENGTH_SHORT).show();
            loadData();
        });

        fabAdd.setOnClickListener(v -> {
            if (showingFolders) showFolderDialog(null);
            else showCategoryDialog(null);
        });

        loadData();
    }

    private void loadData() {
        if (showingFolders) {
            folders.clear();
            folders.addAll(repo.getAllFolders(etSearch.getText().toString(), sortAlpha));
            rvItems.setAdapter(new SimpleAdapter(true));
            tvEmpty.setVisibility(folders.isEmpty() ? View.VISIBLE : View.GONE);
            tvEmpty.setText(R.string.empty_folders_title);
        } else {
            categories.clear();
            categories.addAll(repo.getAllCategories());
            rvItems.setAdapter(new SimpleAdapter(false));
            tvEmpty.setVisibility(categories.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void showFolderDialog(Folder existing) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);
        EditText etName = new EditText(this);
        etName.setHint("Folder name");
        if (existing != null) etName.setText(existing.getName());
        layout.addView(etName);

        final int[] colorIdx = {0};
        if (existing != null) {
            for (int i = 0; i < COLOR_HEXES.length; i++) {
                if (COLOR_HEXES[i].equalsIgnoreCase(existing.getColorHex())) colorIdx[0] = i;
            }
        }
        TextView colorLabel = new TextView(this);
        colorLabel.setPadding(0, 24, 0, 8);
        colorLabel.setText("Color: " + COLOR_NAMES[colorIdx[0]] + " (tap to change)");
        colorLabel.setTextColor(Color.parseColor(COLOR_HEXES[colorIdx[0]]));
        colorLabel.setOnClickListener(v -> {
            colorIdx[0] = (colorIdx[0] + 1) % COLOR_HEXES.length;
            colorLabel.setText("Color: " + COLOR_NAMES[colorIdx[0]] + " (tap to change)");
            colorLabel.setTextColor(Color.parseColor(COLOR_HEXES[colorIdx[0]]));
        });
        layout.addView(colorLabel);

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Create Folder" : "Edit Folder")
                .setView(layout)
                .setPositiveButton("Save", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (!ValidationUtil.isValidFolderName(name)) {
                        Toast.makeText(this, "Enter a valid folder name (1–60 chars).", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Folder f = existing == null ? new Folder() : existing;
                    f.setName(name);
                    f.setColorHex(COLOR_HEXES[colorIdx[0]]);
                    repo.saveFolder(f);
                    loadData();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void showCategoryDialog(Category existing) {
        EditText etName = new EditText(this);
        etName.setHint("Category name");
        if (existing != null) etName.setText(existing.getName());
        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Create Custom Category" : "Rename Category")
                .setView(etName)
                .setPositiveButton("Save", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (!ValidationUtil.isValidFolderName(name)) {
                        Toast.makeText(this, "Enter a valid name.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Category c = existing == null ? new Category() : existing;
                    c.setName(name);
                    c.setColorHex(COLOR_HEXES[categories.size() % COLOR_HEXES.length]);
                    c.setDefault(existing != null && existing.isDefault());
                    repo.saveCategory(c);
                    loadData();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private class SimpleAdapter extends RecyclerView.Adapter<SimpleAdapter.VH> {
        final boolean isFolder;
        SimpleAdapter(boolean isFolder) { this.isFolder = isFolder; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_folder_cat, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            if (isFolder) {
                Folder f = folders.get(position);
                h.tvName.setText(f.getName());
                h.tvCount.setText(f.getNoteCount() + (f.getNoteCount() == 1 ? " note" : " notes"));
                h.ivIcon.setImageResource(R.drawable.ic_folder);
                try { h.ivIcon.setColorFilter(Color.parseColor(f.getColorHex())); } catch (Exception ignored) {}
                h.itemView.setOnClickListener(v -> {
                    Intent i = new Intent(FoldersActivity.this, MainActivity.class);
                    i.putExtra(MainActivity.EXTRA_FILTER_FOLDER_ID, f.getId());
                    i.putExtra(MainActivity.EXTRA_FILTER_FOLDER_NAME, f.getName());
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(i);
                });
                h.btnMore.setOnClickListener(v -> {
                    PopupMenu pm = new PopupMenu(FoldersActivity.this, v);
                    pm.getMenu().add(0, 1, 0, "Rename / Color");
                    pm.getMenu().add(0, 2, 1, "Delete Folder (Keep Notes)");
                    pm.setOnMenuItemClickListener(item -> {
                        if (item.getItemId() == 1) showFolderDialog(f);
                        else {
                            new AlertDialog.Builder(FoldersActivity.this)
                                    .setTitle("Delete Folder?")
                                    .setMessage("Your notes inside \"" + f.getName() + "\" will NOT be deleted — they will move safely to All Notes.")
                                    .setPositiveButton("Delete Folder", (d, w) -> {
                                        repo.deleteFolderKeepNotes(f.getId());
                                        loadData();
                                    })
                                    .setNegativeButton("Cancel", null).show();
                        }
                        return true;
                    });
                    pm.show();
                });
            } else {
                Category c = categories.get(position);
                h.tvName.setText(c.getName() + (c.isDefault() ? "" : " (Custom)"));
                h.tvCount.setText(c.getNoteCount() + (c.getNoteCount() == 1 ? " note" : " notes"));
                h.ivIcon.setImageResource(R.drawable.ic_category);
                try { h.ivIcon.setColorFilter(Color.parseColor(c.getColorHex())); } catch (Exception ignored) {}
                h.itemView.setOnClickListener(v -> {
                    Intent i = new Intent(FoldersActivity.this, MainActivity.class);
                    i.putExtra(MainActivity.EXTRA_FILTER_CATEGORY_ID, c.getId());
                    i.putExtra(MainActivity.EXTRA_FILTER_CATEGORY_NAME, c.getName());
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(i);
                });
                h.btnMore.setVisibility(c.isDefault() ? View.INVISIBLE : View.VISIBLE);
                h.btnMore.setOnClickListener(v -> {
                    PopupMenu pm = new PopupMenu(FoldersActivity.this, v);
                    pm.getMenu().add(0, 1, 0, "Rename");
                    pm.getMenu().add(0, 2, 1, "Delete Category");
                    pm.setOnMenuItemClickListener(item -> {
                        if (item.getItemId() == 1) showCategoryDialog(c);
                        else { repo.deleteCategory(c.getId()); loadData(); }
                        return true;
                    });
                    pm.show();
                });
            }
        }

        @Override
        public int getItemCount() {
            return isFolder ? folders.size() : categories.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ImageView ivIcon;
            final TextView tvName, tvCount;
            final ImageButton btnMore;
            VH(@NonNull View v) {
                super(v);
                ivIcon = v.findViewById(R.id.iv_icon);
                tvName = v.findViewById(R.id.tv_name);
                tvCount = v.findViewById(R.id.tv_count);
                btnMore = v.findViewById(R.id.btn_more);
            }
        }
    }
}
